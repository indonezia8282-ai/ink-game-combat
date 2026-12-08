package com.inkcombat;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class StateSyncPacket {
    public final int entityId;
    public final CombatState state;
    public final int stateTicks;

    public StateSyncPacket(int entityId, CombatState state, int stateTicks) {
        this.entityId = entityId;
        this.state = state;
        this.stateTicks = stateTicks;
    }

    public static void encode(StateSyncPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.entityId);
        buf.writeEnum(msg.state);
        buf.writeInt(msg.stateTicks);
    }

    public static StateSyncPacket decode(FriendlyByteBuf buf) {
        return new StateSyncPacket(buf.readInt(), buf.readEnum(CombatState.class), buf.readInt());
    }

    public static void handle(StateSyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientWorldVfx.setEntityState(msg.entityId, msg.state, msg.stateTicks));
        });
        ctx.get().setPacketHandled(true);
    }
}