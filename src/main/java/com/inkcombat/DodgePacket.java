package com.inkcombat;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

public class DodgePacket {
    private final float forward;
    private final float strafe;

    public DodgePacket(float forward, float strafe) {
        this.forward = forward;
        this.strafe = strafe;
    }

    public static void encode(DodgePacket msg, FriendlyByteBuf buf) {
        buf.writeFloat(msg.forward);
        buf.writeFloat(msg.strafe);
    }

    public static DodgePacket decode(FriendlyByteBuf buf) {
        return new DodgePacket(buf.readFloat(), buf.readFloat());
    }

    public static void handle(DodgePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            DodgeData data = DodgeData.get(player.getUUID());
            if (data.cooldownTicks <= 0 && data.stunTicks <= 0) {
                data.iframesTicks = 10;   // 0.5 сек неуязвимости
                data.cooldownTicks = 18;  // 0.9 сек перезарядка

                // Уклонение на месте: выбираем направление наклона корпуса по нажатой клавише A / D / S
                String anim = "dodge_back";
                if (msg.strafe > 0.1f) anim = "dodge_left";
                else if (msg.strafe < -0.1f) anim = "dodge_right";

                NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), new PlayAnimPacket(player.getUUID(), anim));
                player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.5f, 1.6f);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
