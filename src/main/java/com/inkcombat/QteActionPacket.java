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

import java.util.function.Supplier;

public class QteActionPacket {
    public QteActionPacket() {}

    public static void encode(QteActionPacket msg, FriendlyByteBuf buf) {}

    public static QteActionPacket decode(FriendlyByteBuf buf) {
        return new QteActionPacket();
    }

    public static void handle(QteActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer defender = ctx.get().getSender();
            if (defender == null) return;

            DodgeData data = DodgeData.get(defender.getUUID());
            if (data.qteTicks <= 0 || data.qteOpponent == null) return;

            Entity opponentEntity = defender.serverLevel().getEntity(data.qteOpponent);
            data.qteTicks = 0;
            data.stunTicks = 10; // Держим стойку на время серии ударов до пинка
            data.qteOpponent = null;

            NetworkHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> defender), new QteSyncPacket(false, 0));

            if (opponentEntity instanceof LivingEntity attacker) {
                DodgeData attackerData = DodgeData.get(attacker.getUUID());
                attackerData.stunTicks = 10;

                // Крадем нож из руки атакующего
                ItemStack stolenKnife = attacker.getMainHandItem().copy();
                if (!stolenKnife.isEmpty()) {
                    attacker.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    if (defender.getMainHandItem().isEmpty()) {
                        defender.setItemInHand(InteractionHand.MAIN_HAND, stolenKnife);
                    } else if (!defender.getInventory().add(stolenKnife)) {
                        defender.drop(stolenKnife, false);
                    }
                }

                // Первый удар в серии + запуск комбо-анимации
                attacker.hurt(defender.damageSources().playerAttack(defender), 3.0f);
                defender.displayClientMessage(Component.literal("§a§l[ПЕРЕХВАТ НОЖА! УСПЕХ!]"), true);
                defender.level().playSound(null, defender.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.0f, 1.3f);

                NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> defender), new VisualEffectPacket(defender.getUUID(), 1));
                NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> defender), new PlayAnimPacket(defender.getUUID(), "qte_steal_win"));

                // Запланированный финальный пинок на 0.55 сек анимации (9 тиков)
                data.pendingKickTicks = 9;
                data.pendingKickTarget = attacker.getUUID();
                data.pendingKickPower = 2.3F;
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
