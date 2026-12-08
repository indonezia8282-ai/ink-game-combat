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
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
@Mod.EventBusSubscriber(modid = InkCombatMod.MODID)
public class CombatEvents {
public static final TagKey KNIVES_TAG = ItemTags.create(new ResourceLocation("forge", "tools/knives"));
public static boolean isKnife(ItemStack stack) {
if (stack.isEmpty()) return false;
return stack.is(InkCombatMod.COMBAT_KNIFE.get()) || stack.is(KNIVES_TAG);
}
private static void setEntityState(LivingEntity entity, CombatState newState, int ticks) {
if (entity instanceof ServerPlayer sp) {
DodgeData d = DodgeData.get(sp.getUUID());
d.state = newState;
d.stateTicks = ticks;
}
entity.getPersistentData().putString("InkCombatState", newState.name());
entity.getPersistentData().putInt("InkCombatStateTicks", ticks);
NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), new StateSyncPacket(entity.getId(), newState, ticks));
}
@SubscribeEvent
public static void onLivingTick(LivingEvent.LivingTickEvent event) {
LivingEntity entity = event.getEntity();
if (entity.level().isClientSide() || entity instanceof ServerPlayer) return;
int ticks = entity.getPersistentData().getInt("InkCombatStateTicks");
if (ticks > 0) {
ticks--;
entity.getPersistentData().putInt("InkCombatStateTicks", ticks);
String stateName = entity.getPersistentData().getString("InkCombatState");
if ("KNOCKDOWN".equals(stateName)) {
entity.setDeltaMovement(entity.getDeltaMovement().x * 0.65, entity.getDeltaMovement().y, entity.getDeltaMovement().z * 0.65);
if (ticks == 0) {
setEntityState(entity, CombatState.GETUP, 12);
}
} else if ("GETUP".equals(stateName) && ticks == 0) {
setEntityState(entity, CombatState.IDLE, 0);
} else if (ticks == 0) {
setEntityState(entity, CombatState.IDLE, 0);
}
}
}
@SubscribeEvent
public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()) return;
if (!(event.player instanceof ServerPlayer player)) return;
DodgeData data = DodgeData.get(player.getUUID());
if (data.cooldownTicks > 0) data.cooldownTicks--;
if (data.dashCooldownTicks > 0) data.dashCooldownTicks--;
// Тики конечной машины состояний игрока
if (data.stateTicks > 0) {
data.stateTicks--;
if (data.stateTicks == 0) {
if (data.state == CombatState.KNOCKDOWN) {
setEntityState(player, CombatState.GETUP, 12);
NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), new PlayAnimPacket(player.getUUID(), "getup"));
} else if (data.state == CombatState.GETUP || data.state == CombatState.WINDUP_SLASH || data.state == CombatState.DODGE) {
setEntityState(player, CombatState.IDLE, 0);
}
}
}
if (data.dodgeLockTicks > 0 || data.state == CombatState.KNOCKDOWN || data.state == CombatState.GETUP) {
if (data.dodgeLockTicks > 0) data.dodgeLockTicks--;
player.setDeltaMovement(0, player.getDeltaMovement().y, 0);
player.hurtMarked = true;
}
if (data.iframesTicks > 0) {
data.iframesTicks--;
if (data.iframesTicks == 0) {
if (!data.dodgeSucceeded) {
data.cooldownTicks = 140;
setEntityState(player, CombatState.STUN_COOLDOWN, 140);
player.displayClientMessage(Component.literal("§7[Уклонение впустую — откат 7 сек]"), true);
} else {
data.cooldownTicks = 10;
setEntityState(player, CombatState.IDLE, 0);
}
}
}
if (data.stunTicks > 0) {
data.stunTicks--;
player.setDeltaMovement(0, player.getDeltaMovement().y, 0);
player.hurtMarked = true;
}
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
attacker.setDeltaMovement(attacker.getDeltaMovement().add(0, 0.38, 0));
attacker.hurtMarked = true;
// Переводим цель в состояние KNOCKDOWN (50 тиков = 2.5 сек)
setEntityState(attacker, CombatState.KNOCKDOWN, 50);
attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 62, 6));
attacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 62, 4));
if (attacker instanceof ServerPlayer targetSp) {
NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> targetSp), new PlayAnimPacket(targetSp.getUUID(), "knockdown"));
}
NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), new WorldVfxPacket(attacker.getX(), attacker.getY(), attacker.getZ(), player.getYRot(), 1));
player.level().playSound(null, player.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.6f, 1.6f);
NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), new VisualEffectPacket(player.getUUID(), 2));
}
data.pendingKickTarget = null;
}
}
if (data.qteTicks > 0) {
data.qteTicks--;
if (data.qteTicks == 0) {
if (data.qteRound < 3) {
data.qteRound++;
data.qteTicks = 24;
data.qteExpectedKey = QteActionPacket.randomQteKey(data.qteExpectedKey);
data.qteOffsetX = QteActionPacket.randomOffsetX();
data.qteOffsetY = QteActionPacket.randomOffsetY();
NetworkHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), new QteSyncPacket(true, 24, data.qteExpectedKey, data.qteRound, data.qteOffsetX, data.qteOffsetY));
} else {
QteActionPacket.finishQteBattle(player, data);
}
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
String st = att.getPersistentData().getString("InkCombatState");
if (DodgeData.get(att.getUUID()).stunTicks > 0 || "KNOCKDOWN".equals(st) || "GETUP".equals(st)) {
event.setCanceled(true);
return;
}
if (isKnife(att.getMainHandItem())) {
setEntityState(att, CombatState.WINDUP_SLASH, 8);
NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> att), new WorldVfxPacket(att.getX(), att.getY(), att.getZ(), att.getYRot(), 2));
if (att instanceof ServerPlayer attackerPlayer) {
NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> attackerPlayer), new PlayAnimPacket(attackerPlayer.getUUID(), "knife_slash"));
}
}
}
if (!(event.getEntity() instanceof ServerPlayer defender)) return;
DodgeData data = DodgeData.get(defender.getUUID());
if (data.iframesTicks > 0) {
event.setCanceled(true);
if (data.dodgeHitCounted) return;
data.dodgeHitCounted = true;
data.dodgeSucceeded = true;
data.dodgeCombo++;
data.comboResetTicks = 160;
defender.level().playSound(null, defender.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 1.3f + (data.dodgeCombo * 0.1f));
NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> defender), new VisualEffectPacket(defender.getUUID(), 1));
NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> defender), new WorldVfxPacket(defender.getX(), defender.getY(), defender.getZ(), defender.getYRot(), 1));
if (data.dodgeCombo == 1 || data.dodgeCombo == 2 || data.dodgeCombo == 4 || data.dodgeCombo == 5) {
defender.displayClientMessage(Component.literal("§fУворот! §e(" + data.dodgeCombo + "/6)"), true);
return;
}
if (data.dodgeCombo == 3) {
defender.displayClientMessage(Component.literal("§b§l[БЛОК И ПИНОК! 3/6]"), true);
if (event.getSource().getEntity() instanceof LivingEntity attacker) {
data.pendingKickTicks = 6;
data.pendingKickTarget = attacker.getUUID();
data.pendingKickPower = 2.0F;
}
return;
}
if (data.dodgeCombo >= 6) {
data.dodgeCombo = 0;
data.comboResetTicks = 0;
if (event.getSource().getEntity() instanceof LivingEntity attacker) {
if (isKnife(attacker.getMainHandItem())) {
double angle = Math.toRadians(defender.getYRot());
double targetX = defender.getX() - Math.sin(angle) * 1.1;
double targetZ = defender.getZ() + Math.cos(angle) * 1.1;
attacker.teleportTo(targetX, defender.getY(), targetZ);
int roundDuration = 24;
data.qteTicks = roundDuration;
data.qteRound = 1;
data.qteScore = 0;
data.qteExpectedKey = QteActionPacket.randomQteKey(' ');
data.qteOffsetX = QteActionPacket.randomOffsetX();
data.qteOffsetY = QteActionPacket.randomOffsetY();
data.qteOpponent = attacker.getUUID();
data.stunTicks = 80;
DodgeData.get(attacker.getUUID()).stunTicks = 80;
NetworkHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> defender), new QteSyncPacket(true, roundDuration, data.qteExpectedKey, 1, data.qteOffsetX, data.qteOffsetY));
NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> defender), new PlayAnimPacket(defender.getUUID(), "qte_struggle"));
if (attacker instanceof ServerPlayer attackerSp) {
NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> attackerSp), new PlayAnimPacket(attackerSp.getUUID(), "qte_struggle"));
}
defender.displayClientMessage(Component.literal("§e§l[БОРЬБА ЗА НОЖ! ЖМИ БУКВЫ!]"), true);
return;
}
defender.displayClientMessage(Component.literal("§b§l[ФИНАЛЬНЫЙ ПИНОК! 6/6]"), true);
data.pendingKickTicks = 6;
data.pendingKickTarget = attacker.getUUID();
data.pendingKickPower = 2.3F;
}
}
return;
}
if (data.dodgeCombo > 0 && event.getSource().getEntity() instanceof LivingEntity) {
data.dodgeCombo = 0;
data.comboResetTicks = 0;
defender.displayClientMessage(Component.literal("§c[Комбо уклонений сброшено!]"), true);
}
}
@SubscribeEvent
public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
DodgeData.remove(event.getEntity().getUUID());
}
}