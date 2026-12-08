package com.inkcombat;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = InkCombatMod.MODID, value = Dist.CLIENT)
public class ClientVisuals {
    private static final Map<UUID, Integer> FLASH_TIMERS = new HashMap<>();
    private static int dashFovTicks = 0;
    private static int shakeTicks = 0;
    private static final ResourceLocation WHITE_TEX = new ResourceLocation("textures/misc/white.png");

    public static void triggerEffect(UUID playerId, int effectType) {
        FLASH_TIMERS.put(playerId, 6); // Белая вспышка на 6 тиков (0.3 сек)
        if (effectType == 2) {
            shakeTicks = 8; // Тряска камеры при контрударе
        }
    }

    public static void triggerDashFov() {
        dashFovTicks = 8; // Увеличение угла обзора при рывке
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        FLASH_TIMERS.entrySet().removeIf(entry -> {
            entry.setValue(entry.getValue() - 1);
            return entry.getValue() <= 0;
        });
        if (dashFovTicks > 0) dashFovTicks--;
        if (shakeTicks > 0) shakeTicks--;
    }

    // Яркая белая вспышка поверх модели игрока при увороте
    @SubscribeEvent
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        Player player = event.getEntity();
        Integer ticks = FLASH_TIMERS.get(player.getUUID());
        if (ticks != null && ticks > 0) {
            PoseStack poseStack = event.getPoseStack();
            MultiBufferSource buffer = event.getMultiBufferSource();
            float alpha = (ticks / 6.0f) * 0.75f;

            poseStack.pushPose();
            var vertexConsumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(WHITE_TEX));
            event.getRenderer().getModel().renderToBuffer(
                    poseStack,
                    vertexConsumer,
                    LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY,
                    1.0f, 1.0f, 1.0f, alpha
            );
            poseStack.popPose();
        }
    }

    // Эффект скорости (FOV) при рывке
    @SubscribeEvent
    public static void onComputeFov(ComputeFovModifierEvent event) {
        if (dashFovTicks > 0) {
            float boost = (dashFovTicks / 8.0f) * 0.15f;
            event.setNewFovModifier(event.getNewFovModifier() + boost);
        }
    }

    // Динамичная тряска камеры при контрударе
    @SubscribeEvent
    public static void onCameraSetup(ViewportEvent.ComputeCameraAngles event) {
        if (shakeTicks > 0 && Minecraft.getInstance().player != null) {
            float intensity = (shakeTicks / 8.0f) * 3.5f;
            float time = Minecraft.getInstance().player.tickCount + (float) event.getPartialTick();
            event.setYaw(event.getYaw() + (float) Math.sin(time * 2.5f) * intensity);
            event.setPitch(event.getPitch() + (float) Math.cos(time * 3.0f) * intensity);
        }
    }
}
