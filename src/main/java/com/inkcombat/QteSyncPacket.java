package com.inkcombat;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;
public class QteSyncPacket {
public final boolean active;
public final int durationTicks;
public final char keyChar;
public final int round;
public final int offsetX;
public final int offsetY;
public QteSyncPacket(boolean active, int durationTicks, char keyChar, int round, int offsetX, int offsetY) {
this.active = active;
this.durationTicks = durationTicks;
this.keyChar = keyChar;
this.round = round;
this.offsetX = offsetX;
this.offsetY = offsetY;
}
public static void encode(QteSyncPacket msg, FriendlyByteBuf buf) {
buf.writeBoolean(msg.active);
buf.writeInt(msg.durationTicks);
buf.writeChar(msg.keyChar);
buf.writeInt(msg.round);
buf.writeInt(msg.offsetX);
buf.writeInt(msg.offsetY);
}
public static QteSyncPacket decode(FriendlyByteBuf buf) {
return new QteSyncPacket(buf.readBoolean(), buf.readInt(), buf.readChar(), buf.readInt(), buf.readInt(), buf.readInt());
}
public static void handle(QteSyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
ctx.get().enqueueWork(() -> {
DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientQteHud.setQteState(msg.active, msg.durationTicks, msg.keyChar, msg.round, msg.offsetX, msg.offsetY));
});
ctx.get().setPacketHandled(true);
}
}