package com.inkcombat;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public class PlayAnimPacket {
    public final UUID playerId;
    public final String animName;

    public PlayAnimPacket(UUID playerId, String animName) {
        this.playerId = playerId;
        this.animName = animName;
    }

    public static void encode(PlayAnimPacket msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.playerId);
        buf.writeUtf(msg.animName);
    }

    public static PlayAnimPacket decode(FriendlyByteBuf buf) {
        return new PlayAnimPacket(buf.readUUID(), buf.readUtf());
    }

    public static void handle(PlayAnimPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientAnimations.playAnimation(msg.playerId, msg.animName));
        });
        ctx.get().setPacketHandled(true);
    }
}
