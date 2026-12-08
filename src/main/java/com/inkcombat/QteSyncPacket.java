package com.inkcombat;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class QteSyncPacket {
    public final boolean active;
    public final int durationTicks;

    public QteSyncPacket(boolean active, int durationTicks) {
        this.active = active;
        this.durationTicks = durationTicks;
    }

    public static void encode(QteSyncPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.active);
        buf.writeInt(msg.durationTicks);
    }

    public static QteSyncPacket decode(FriendlyByteBuf buf) {
        return new QteSyncPacket(buf.readBoolean(), buf.readInt());
    }

    public static void handle(QteSyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientQteHud.setQteState(msg.active, msg.durationTicks));
        });
        ctx.get().setPacketHandled(true);
    }
}
