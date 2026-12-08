package com.inkcombat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = InkCombatMod.MODID, value = Dist.CLIENT)
public class ClientQteHud {
    private static boolean active = false;
    private static int remainingTicks = 0;
    private static int maxTicks = 1;

    public static void setQteState(boolean isActive, int duration) {
        active = isActive;
        remainingTicks = duration;
        maxTicks = Math.max(1, duration);
    }

    public static boolean isQteActive() {
        return active && remainingTicks > 0;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && active) {
            remainingTicks--;
            if (remainingTicks <= 0) {
                active = false;
            }
        }
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiOverlayEvent.Post event) {
        if (!isQteActive()) return;
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics gui = event.getGuiGraphics();

        int centerX = mc.getWindow().getGuiScaledWidth() / 2;
        int centerY = mc.getWindow().getGuiScaledHeight() / 2 - 25;

        float progress = (float) remainingTicks / (float) maxTicks;
        int outerRadius = (int) (18 + 26 * progress);

        int segments = 36;
        for (int i = 0; i < segments; i++) {
            double angle = (2 * Math.PI * i) / segments;
            int px = centerX + (int) (Math.cos(angle) * outerRadius);
            int py = centerY + (int) (Math.sin(angle) * outerRadius);
            int color = progress < 0.35f ? 0xFFFF3333 : 0xFF33FF77;
            gui.fill(px - 1, py - 1, px + 2, py + 2, color);
        }

        gui.fill(centerX - 12, centerY - 12, centerX + 12, centerY + 12, 0xCC111111);
        gui.renderOutline(centerX - 12, centerY - 12, 24, 24, 0xFFFFFFFF);
        gui.drawCenteredString(mc.font, "§lF", centerX, centerY - 4, 0xFFFFFF);
    }
}
