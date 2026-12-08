package com.inkcombat;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public class VisualEffectPacket {
    public final UUID playerId;
    public final int effectType; // 1 = уворот (белая вспышка), 2 = контрудар (вспышка + тряска камеры)

    public VisualEffectPacket(UUID playerId, int effectType) {
        this.playerId = playerId;
        this.effectType = effectType;
    }

    public static void encode(VisualEffectPacket msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.playerId);
        buf.writeInt(msg.effectType);
    }

    public static VisualEffectPacket decode(FriendlyByteBuf buf) {
        return new VisualEffectPacket(buf.readUUID(), buf.readInt());
    }

    public static void handle(VisualEffectPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientVisuals.triggerEffect(msg.playerId, msg.effectType));
        });
        ctx.get().setPacketHandled(true);
    }
}
