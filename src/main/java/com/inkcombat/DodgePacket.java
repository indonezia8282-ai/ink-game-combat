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
            if (data.cooldownTicks <= 0 && data.iframesTicks <= 0 && data.stunTicks <= 0 && data.state != CombatState.KNOCKDOWN) {
                data.state = CombatState.DODGE;
                data.stateTicks = 12;
                data.iframesTicks = 12;
                data.dodgeLockTicks = 12;
                data.dodgeSucceeded = false;
                data.dodgeHitCounted = false;

                int nextStep = data.dodgeCombo + 1;
                String anim = "dodge_1";
                if (nextStep == 2 || nextStep == 5) anim = "dodge_2";
                else if (nextStep == 3 || nextStep >= 6) anim = "dodge_3_counter";

                NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), new StateSyncPacket(player.getId(), CombatState.DODGE, 12));
                NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), new PlayAnimPacket(player.getUUID(), anim));
                NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), new WorldVfxPacket(player.getX(), player.getY(), player.getZ(), player.getYRot(), 1));
                player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.5f, 1.6f);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}