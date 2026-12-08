package com.inkcombat;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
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
            if (data.cooldownTicks <= 0) {
                data.iframesTicks = 10;
                data.cooldownTicks = 20;

                Vec3 look = player.getLookAngle();
                Vec3 forwardVec = new Vec3(look.x, 0, look.z).normalize();
                Vec3 rightVec = new Vec3(-forwardVec.z, 0, forwardVec.x);

                float fwd = (msg.forward == 0 && msg.strafe == 0) ? -1.0f : msg.forward;
                float str = msg.strafe;

                Vec3 dashDir = forwardVec.scale(fwd).add(rightVec.scale(-str));
                if (dashDir.lengthSqr() > 0) {
                    dashDir = dashDir.normalize().scale(0.75);
                }

                player.setDeltaMovement(player.getDeltaMovement().add(dashDir.x, 0.18, dashDir.z));
                player.hurtMarked = true;

                String anim = "dodge_back";
                if (str > 0.1f) anim = "dodge_left";
                else if (str < -0.1f) anim = "dodge_right";

                NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), new PlayAnimPacket(player.getUUID(), anim));
                player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.6f, 1.5f);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
