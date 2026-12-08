package com.inkcombat;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class DodgePacket {
    public DodgePacket() {}

    public static void encode(DodgePacket msg, FriendlyByteBuf buf) {}

    public static DodgePacket decode(FriendlyByteBuf buf) {
        return new DodgePacket();
    }

    public static void handle(DodgePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            DodgeData data = DodgeData.get(player.getUUID());
            if (data.cooldownTicks <= 0) {
                data.iframesTicks = 10;   // 0.5 сек неуязвимости
                data.cooldownTicks = 20;  // 1 сек перезарядки

                // Небольшой рывок в сторону взгляда (или назад/вбок при движении)
                Vec3 look = player.getLookAngle();
                Vec3 dash = new Vec3(look.x, 0, look.z).normalize().scale(0.65);
                player.setDeltaMovement(player.getDeltaMovement().add(dash.x, 0.15, dash.z));
                player.hurtMarked = true;

                // Звук уворота
                player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.6f, 1.5f);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}

