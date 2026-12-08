package com.inkcombat;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid = InkCombatMod.MODID)
public class CombatEvents {

    public static final TagKey<Item> KNIVES_TAG = ItemTags.create(new ResourceLocation("forge", "tools/knives"));

    public static boolean isKnife(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return stack.is(InkCombatMod.COMBAT_KNIFE.get()) || stack.is(KNIVES_TAG);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()) return;
        if (!(event.player instanceof ServerPlayer player)) return;

        DodgeData data = DodgeData.get(player.getUUID());
        if (data.iframesTicks > 0) data.iframesTicks--;
        if (data.cooldownTicks > 0) data.cooldownTicks--;
        if (data.dashCooldownTicks > 0) data.dashCooldownTicks--;

        if (data.stunTicks > 0) {
            data.stunTicks--;
            player.setDeltaMovement(0, player.getDeltaMovement().y, 0);
            player.hurtMarked = true;
        }

        // Выполнение синхронного пинка ровно в момент удара ногой в анимации
        if (data.pendingKickTicks > 0) {
            data.pendingKickTicks--;
            if (data.pendingKickTicks == 0 && data.pendingKickTarget != null) {
                Entity target = player.serverLevel().getEntity(data.pendingKickTarget);
                if (target instanceof LivingEntity attacker) {
                    DodgeData.get(attacker.getUUID()).stunTicks = 0;
                    attacker.hurt(player.damageSources().playerAttack(player), 4.0f);

                    double dx = attacker.getX() - player.getX();
                    double dz = attacker.getZ() - player.getZ();
                    attacker.knockback(data.pendingKickPower, -dx, -dz);
                    attacker.setDeltaMovement(attacker.getDeltaMovement().add(0, 0.35, 0));
                    attacker.hurtMarked = true;

                    attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 4));
                    attacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 2));

                    player.level().playSound(null, player.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.6f, 1.6f);
                    NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), new VisualEffectPacket(player.getUUID(), 2));
                }
                data.pendingKickTarget = null;
            }
        }

        if (data.qteTicks > 0) {
            data.qteTicks--;
            if (data.qteTicks == 0) {
                NetworkHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), new QteSyncPacket(false, 0));
                player.displayClientMessage(Component.literal("§c§l[QTE ПРОВАЛЕН!]"), true);
                if (data.qteOpponent != null) {
                    Entity opp = player.serverLevel().getEntity(data.qteOpponent);
                    if (opp instanceof LivingEntity attacker) {
                        DodgeData.get(attacker.getUUID()).stunTicks = 0;
                        player.hurt(player.damageSources().mobAttack(attacker), 4.0f);
                    }
                }
                data.qteOpponent = null;
            }
        }

        if (data.comboResetTicks > 0) {
            data.comboResetTicks--;
            if (data.comboResetTicks == 0 && data.dodgeCombo > 0) {
                data.dodgeCombo = 0;
            }
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getEntity().level().isClientSide()) return;

        if (event.getSource().getEntity() instanceof LivingEntity att) {
            if (DodgeData.get(att.getUUID()).stunTicks > 0) {
                event.setCanceled(true);
                return;
            }
        }

        if (!(event.getEntity() instanceof ServerPlayer defender)) return;
        DodgeData data = DodgeData.get(defender.getUUID());

        if (data.iframesTicks > 0) {
            event.setCanceled(true);
            data.iframesTicks = 0;
            data.dodgeCombo++;
            data.comboResetTicks = 100;

            defender.level().playSound(null, defender.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 1.4f);

            if (data.dodgeCombo >= 3) {
                data.dodgeCombo = 0;
                data.comboResetTicks = 0;

                if (event.getSource().getEntity() instanceof LivingEntity attacker) {
                    if (isKnife(attacker.getMainHandItem())) {
                        int qteDuration = 30;
                        data.qteTicks = qteDuration;
                        data.qteMaxTicks = qteDuration;
                        data.qteOpponent = attacker.getUUID();
                        data.stunTicks = qteDuration;

                        DodgeData.get(attacker.getUUID()).stunTicks = qteDuration;

                        NetworkHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> defender), new QteSyncPacket(true, qteDuration));
                        NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> defender), new VisualEffectPacket(defender.getUUID(), 1));
                        defender.displayClientMessage(Component.literal("§e§l[ЖМИ F ДЛЯ ПЕРЕХВАТА!]"), true);
                        return;
                    }

                    // Обычный контрудар с синхронным пинком через 4 тика (момент замаха ногой)
                    defender.displayClientMessage(Component.literal("§b§l[КОНТРУДАР! 3/3]"), true);
                    NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> defender), new PlayAnimPacket(defender.getUUID(), "counter_kick"));

                    data.pendingKickTicks = 4;
                    data.pendingKickTarget = attacker.getUUID();
                    data.pendingKickPower = 1.9F;
                }
            } else {
                defender.displayClientMessage(Component.literal("§fУворот! §e(" + data.dodgeCombo + "/3)"), true);
                NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> defender), new VisualEffectPacket(defender.getUUID(), 1));
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        DodgeData.remove(event.getEntity().getUUID());
    }
}
