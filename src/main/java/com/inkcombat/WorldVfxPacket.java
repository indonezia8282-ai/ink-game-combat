package com.inkcombat;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class WorldVfxPacket {
    public final double x;
    public final double y;
    public final double z;
    public final float yaw;
    public final int vfxType;

    public WorldVfxPacket(double x, double y, double z, float yaw, int vfxType) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.vfxType = vfxType;
    }

    public static void encode(WorldVfxPacket msg, FriendlyByteBuf buf) {
        buf.writeDouble(msg.x);
        buf.writeDouble(msg.y);
        buf.writeDouble(msg.z);
        buf.writeFloat(msg.yaw);
        buf.writeInt(msg.vfxType);
    }

    public static WorldVfxPacket decode(FriendlyByteBuf buf) {
        return new WorldVfxPacket(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readInt());
    }

    public static void handle(WorldVfxPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientWorldVfx.spawnVfx(msg.x, msg.y, msg.z, msg.yaw, msg.vfxType));
        });
        ctx.get().setPacketHandled(true);
    }
}