package com.inkcombat;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = InkCombatMod.MODID)
public class CombatEvents {

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()) return;

        DodgeData data = DodgeData.get(event.player.getUUID());
        if (data.iframesTicks > 0) data.iframesTicks--;
        if (data.cooldownTicks > 0) data.cooldownTicks--;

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
        if (!(event.getEntity() instanceof ServerPlayer defender)) return;

        DodgeData data = DodgeData.get(defender.getUUID());

        // Если активны I-frames — уклонение сработало!
        if (data.iframesTicks > 0) {
            event.setCanceled(true);
            data.iframesTicks = 0; // Закрываем окно после успешного уворота от 1 удара
            data.dodgeCombo++;
            data.comboResetTicks = 100; // 5 секунд на следующее уклонение в серии

            // Белая вспышка частицами + звук уклонения
            if (defender.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.FLASH, defender.getX(), defender.getY() + 1.0, defender.getZ(), 1, 0, 0, 0, 0);
            }
            defender.level().playSound(null, defender.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 1.4f);

            // Проверяем, достигло ли комбо 3 уворотов
            if (data.dodgeCombo >= 3) {
                data.dodgeCombo = 0;
                data.comboResetTicks = 0;

                defender.displayClientMessage(Component.literal("§b§l[КОНТРУДАР! 3/3]"), true);

                // Если атакующий — живое существо (игрок или моб), отбрасываем и оглушаем его
                if (event.getSource().getEntity() instanceof LivingEntity attacker) {
                    double dx = attacker.getX() - defender.getX();
                    double dz = attacker.getZ() - defender.getZ();
                    attacker.knockback(1.8F, -dx, -dz); // Сильное отбрасывание назад
                    attacker.hurtMarked = true;

                    // Короткое оглушение (замедление + слабость на 1.5 сек)
                    attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 3));
                    attacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 30, 2));

                    defender.level().playSound(null, defender.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.5f, 1.8f);
                }
            } else {
                defender.displayClientMessage(Component.literal("§fУворот! §e(" + data.dodgeCombo + "/3)"), true);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        DodgeData.remove(event.getEntity().getUUID());
    }
}

