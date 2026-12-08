package com.inkcombat;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

public class DashPacket {
    private final float forward;
    private final float strafe;

    public DashPacket(float forward, float strafe) {
        this.forward = forward;
        this.strafe = strafe;
    }

    public static void encode(DashPacket msg, FriendlyByteBuf buf) {
        buf.writeFloat(msg.forward);
        buf.writeFloat(msg.strafe);
    }

    public static DashPacket decode(FriendlyByteBuf buf) {
        return new DashPacket(buf.readFloat(), buf.readFloat());
    }

    public static void handle(DashPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            DodgeData data = DodgeData.get(player.getUUID());
            if (data.dashCooldownTicks <= 0 && data.stunTicks <= 0) {
                data.dashCooldownTicks = 40; // 2 секунды перезарядка рывка

                Vec3 look = player.getLookAngle();
                Vec3 forwardVec = new Vec3(look.x, 0, look.z).normalize();
                Vec3 rightVec = new Vec3(-forwardVec.z, 0, forwardVec.x);

                // Если кнопки движения не нажаты — рывок вперед по взгляду
                float fwd = (msg.forward == 0 && msg.strafe == 0) ? 1.0f : msg.forward;
                float str = msg.strafe;

                Vec3 dashDir = forwardVec.scale(fwd).add(rightVec.scale(-str));
                if (dashDir.lengthSqr() > 0) {
                    dashDir = dashDir.normalize().scale(0.95);
                }

                player.setDeltaMovement(player.getDeltaMovement().add(dashDir.x, 0.2, dashDir.z));
                player.hurtMarked = true;

                NetworkHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), new VisualEffectPacket(player.getUUID(), 1));
                player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.7f, 1.8f);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
