package com.inkcombat;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class NetworkHandler {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(InkCombatMod.MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    public static void register() {
        int id = 0;
        INSTANCE.registerMessage(id++, DodgePacket.class, DodgePacket::encode, DodgePacket::decode, DodgePacket::handle);
        INSTANCE.registerMessage(id++, DashPacket.class, DashPacket::encode, DashPacket::decode, DashPacket::handle);
        INSTANCE.registerMessage(id++, VisualEffectPacket.class, VisualEffectPacket::encode, VisualEffectPacket::decode, VisualEffectPacket::handle);
        INSTANCE.registerMessage(id++, QteSyncPacket.class, QteSyncPacket::encode, QteSyncPacket::decode, QteSyncPacket::handle);
        INSTANCE.registerMessage(id++, QteActionPacket.class, QteActionPacket::encode, QteActionPacket::decode, QteActionPacket::handle);
        INSTANCE.registerMessage(id++, PlayAnimPacket.class, PlayAnimPacket::encode, PlayAnimPacket::decode, PlayAnimPacket::handle);
        INSTANCE.registerMessage(id++, WorldVfxPacket.class, WorldVfxPacket::encode, WorldVfxPacket::decode, WorldVfxPacket::handle);
        INSTANCE.registerMessage(id++, StateSyncPacket.class, StateSyncPacket::encode, StateSyncPacket::decode, StateSyncPacket::handle);
    }
}