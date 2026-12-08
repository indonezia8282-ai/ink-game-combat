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
    private static char currentKey = 'F';
    private static int currentRound = 1;

    public static void setQteState(boolean isActive, int duration, char keyChar, int round) {
        active = isActive;
        remainingTicks = duration;
        maxTicks = Math.max(1, duration);
        currentKey = keyChar;
        currentRound = round;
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
        int centerY = mc.getWindow().getGuiScaledHeight() / 2 - 28;

        float progress = (float) remainingTicks / (float) maxTicks;
        int targetRadius = 15;
        int outerRadius = (int) (targetRadius + 28 * progress);

        // Внутренний белый круг-цель (идеальный тайминг когда внешнее кольцо доходит до него)
        for (int i = 0; i < 36; i++) {
            double angle = (2 * Math.PI * i) / 36.0;
            int tx = centerX + (int) (Math.cos(angle) * targetRadius);
            int ty = centerY + (int) (Math.sin(angle) * targetRadius);
            gui.fill(tx, ty, tx + 1, ty + 1, 0xAAFFFFFF);
        }

        // Сужающееся кольцо тайминга
        for (int i = 0; i < 48; i++) {
            double angle = (2 * Math.PI * i) / 48.0;
            int px = centerX + (int) (Math.cos(angle) * outerRadius);
            int py = centerY + (int) (Math.sin(angle) * outerRadius);
            int color = (progress <= 0.45f && progress >= 0.05f) ? 0xFF33FF77 : 0xFFFFCC33;
            gui.fill(px - 1, py - 1, px + 2, py + 2, color);
        }

        // Центральная кнопка с буквой и индикатор раунда (1/3, 2/3, 3/3)
        gui.fill(centerX - 11, centerY - 11, centerX + 11, centerY + 11, 0xDD111111);
        gui.renderOutline(centerX - 11, centerY - 11, 22, 22, 0xFFFFFFFF);
        gui.drawCenteredString(mc.font, "§l" + currentKey, centerX, centerY - 4, 0xFFFFFF);
        gui.drawCenteredString(mc.font, "§e" + currentRound + "/3", centerX, centerY + 16, 0xFFFF55);
    }
}
