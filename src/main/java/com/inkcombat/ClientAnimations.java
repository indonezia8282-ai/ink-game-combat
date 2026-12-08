package com.inkcombat;

import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.UUID;

@Mod.EventBusSubscriber(modid = InkCombatMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ClientAnimations {

    public static final ResourceLocation ANIM_LAYER_ID = new ResourceLocation(InkCombatMod.MODID, "combat_layer");
    public static final ResourceLocation IDLE_LAYER_ID = new ResourceLocation(InkCombatMod.MODID, "idle_layer");

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(ANIM_LAYER_ID, 42, player -> new ModifierLayer<>());
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(IDLE_LAYER_ID, 20, player -> new ModifierLayer<>());
    }

    @SuppressWarnings("unchecked")
    public static void playAnimation(UUID playerId, String animName) {
        if (Minecraft.getInstance().level == null) return;
        Player player = Minecraft.getInstance().level.getPlayerByUUID(playerId);
        if (!(player instanceof AbstractClientPlayer clientPlayer)) return;

        var layer = (ModifierLayer<IAnimation>) PlayerAnimationAccess.getPlayerAssociatedData(clientPlayer).get(ANIM_LAYER_ID);
        if (layer != null) {
            var anim = PlayerAnimationRegistry.getAnimation(new ResourceLocation(InkCombatMod.MODID, animName));
            if (anim != null) {
                layer.setAnimation(new KeyframeAnimationPlayer(anim));
            }
        }
    }

    @Mod.EventBusSubscriber(modid = InkCombatMod.MODID, value = Dist.CLIENT)
    public static class IdleAnimHandler {
        @SuppressWarnings("unchecked")
        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END || Minecraft.getInstance().level == null) return;
            for (Player player : Minecraft.getInstance().level.players()) {
                if (!(player instanceof AbstractClientPlayer clientPlayer)) continue;
                var idleLayer = (ModifierLayer<IAnimation>) PlayerAnimationAccess.getPlayerAssociatedData(clientPlayer).get(IDLE_LAYER_ID);
                if (idleLayer == null) continue;

                boolean holdingKnife = CombatEvents.isKnife(player.getMainHandItem());
                if (holdingKnife && !idleLayer.isActive()) {
                    var idleAnim = PlayerAnimationRegistry.getAnimation(new ResourceLocation(InkCombatMod.MODID, "knife_idle"));
                    if (idleAnim != null) {
                        idleLayer.setAnimation(new KeyframeAnimationPlayer(idleAnim));
                    }
                } else if (!holdingKnife && idleLayer.isActive()) {
                    idleLayer.setAnimation(null);
                }
            }
        }
    }
}