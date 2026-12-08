package com.inkcombat;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.Random;
import java.util.function.Supplier;

public class QteActionPacket {
    public final char pressedKey;

    public QteActionPacket(char pressedKey) {
        this.pressedKey = pressedKey;
    }

    public static void encode(QteActionPacket msg, FriendlyByteBuf buf) {
        buf.writeChar(msg.pressedKey);
    }

    public static QteActionPacket decode(FriendlyByteBuf buf) {
        return new QteActionPacket(buf.readChar());
    }

    public static char randomQteKey() {
        char[] keys = {'F', 'R', 'Q'};
        return keys[new Random().nextInt(keys.length)];
    }

    public static void handle(QteActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer defender = ctx.get().getSender();
            if (defender == null) return;

            DodgeData data = DodgeData.get(defender.getUUID());
            if (data.qteTicks <= 0 || data.qteOpponent == null) return;

            // Проверяем, нажал ли игрок правильную букву
            if (Character.toUpperCase(msg.pressedKey) == data.qteExpectedKey) {
                data.qteScore++;
                defender.level().playSound(null, defender.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.9f, 1.7f);
            } else {
                defender.level().playSound(null, defender.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.get(), SoundSource.PLAYERS, 0.9f, 0.6f);
            }

            // Переходим к следующему раунду (всего 3 раунда)
            if (data.qteRound < 3) {
                data.qteRound++;
                data.qteTicks = 22; // 1.1 сек на следующую букву
                data.qteExpectedKey = randomQteKey();
                NetworkHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> defender), new QteSyncPacket(true, 22, data.qteExpectedKey, data.qteRound));
                return;
            }

            // Финал 3-го раунда: подводим итоги схватки за нож
            finishQteBattle(defender, data);
        });
        ctx.get().setPacketHandled(true);
    }

    public static void finishQteBattle(ServerPlayer defender, DodgeData data) {
        Entity opponentEntity = defender.serverLevel().getEntity(data.qteOpponent);
        boolean defenderWon = data.qteScore >= 2; // Победа если попал хотя бы 2 из 3 раз

        data.qteTicks = 0;
        data.qteRound = 0;
        data.stunTicks = 10;
        data.qteOpponent = null;

        NetworkHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> defender), new QteSyncPacket(false, 0, 'F', 1));

        if (opponentEntity instanceof LivingEntity attacker) {
            DodgeData attackerData = DodgeData.get(attacker.getUUID());

            if (defenderWon) {
                // Защитник переиграл атакующего — забирает нож и проводит серию с пинком!
                attackerData.stunTicks = 10;
                ItemStack stolenKnife = attacker.getMainHandItem().copy();
                if (!stolenKnife.isEmpty()) {
                    attacker.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    if (defender.getMainHandItem().isEmpty()) {
                        defender.setItemInHand(InteractionHand.MAIN_HAND, stolenKnife);
                    } else if (!defender.getInventory().add(stolenKnife)) {
                        defender.drop(stolenKnife, false);
                    }
                }

                attacker.hurt(defender.damageSources().playerAttack(defender), 3.0f);
                defender.displayClientMessage(Component.literal("§a§l[ПЕРЕХВАТ НОЖА! " + data.qteScore + "/3]"), true);
                defender.level().playSound(null, defender.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0f, 1.3f);

                NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> defender), new VisualEffectPacket(defender.getUUID(), 1));
                NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> defender), new PlayAnimPacket(defender.getUUID(), "qte_steal_win"));

                data.pendingKickTicks = 9;
                data.pendingKickTarget = attacker.getUUID();
                data.pendingKickPower = 2.4F;
            } else {
                // Атакующий удержал нож и отбросил защитника
                data.stunTicks = 0;
                attackerData.stunTicks = 0;
                defender.hurt(defender.damageSources().mobAttack(attacker), 5.0f);
                double dx = defender.getX() - attacker.getX();
                double dz = defender.getZ() - attacker.getZ();
                defender.knockback(1.6F, -dx, -dz);
                defender.hurtMarked = true;

                defender.displayClientMessage(Component.literal("§c§l[ВРАГ УДЕРЖАЛ НОЖ! " + data.qteScore + "/3]"), true);
                defender.level().playSound(null, defender.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0f, 0.7f);
            }
        }
        data.qteScore = 0;
    }
}
