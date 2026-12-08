package com.inkcombat;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

public class ClientEvents {

    public static final KeyMapping DODGE_KEY = new KeyMapping(
            "key.inkcombat.dodge",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            "key.categories.inkcombat"
    );

    public static final KeyMapping DASH_KEY = new KeyMapping(
            "key.inkcombat.dash",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_LEFT_ALT,
            "key.categories.inkcombat"
    );

    public static final KeyMapping QTE_KEY = new KeyMapping(
            "key.inkcombat.qte",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_F,
            "key.categories.inkcombat"
    );

    @Mod.EventBusSubscriber(modid = InkCombatMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class ClientModBusEvents {
        @SubscribeEvent
        public static void onKeyRegister(RegisterKeyMappingsEvent event) {
            event.register(DODGE_KEY);
            event.register(DASH_KEY);
            event.register(QTE_KEY);
        }
    }

    @Mod.EventBusSubscriber(modid = InkCombatMod.MODID, value = Dist.CLIENT)
    public static class ClientForgeEvents {
        @SubscribeEvent
        public static void onKeyInput(InputEvent.Key event) {
            if (Minecraft.getInstance().player == null || event.getAction() != GLFW.GLFW_PRESS) return;

            // Во время QTE-мини-игры считываем нажатие F, R или Q
            if (ClientQteHud.isQteActive()) {
                int key = event.getKey();
                if (key == GLFW.GLFW_KEY_F) {
                    NetworkHandler.INSTANCE.sendToServer(new QteActionPacket('F'));
                    return;
                } else if (key == GLFW.GLFW_KEY_R) {
                    NetworkHandler.INSTANCE.sendToServer(new QteActionPacket('R'));
                    return;
                } else if (key == GLFW.GLFW_KEY_Q) {
                    NetworkHandler.INSTANCE.sendToServer(new QteActionPacket('Q'));
                    return;
                }
            }

            if (DASH_KEY.consumeClick()) {
                var input = Minecraft.getInstance().player.input;
                NetworkHandler.INSTANCE.sendToServer(new DashPacket(input.forwardImpulse, input.leftImpulse));
                ClientVisuals.triggerDashFov();
                return;
            }

            if (DODGE_KEY.consumeClick()) {
                var input = Minecraft.getInstance().player.input;
                NetworkHandler.INSTANCE.sendToServer(new DodgePacket(input.forwardImpulse, input.leftImpulse));
            }
        }
    }
}
