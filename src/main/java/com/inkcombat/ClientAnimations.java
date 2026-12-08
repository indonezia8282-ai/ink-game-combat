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
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.UUID;

@Mod.EventBusSubscriber(modid = InkCombatMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ClientAnimations {

    public static final ResourceLocation ANIM_LAYER_ID = new ResourceLocation(InkCombatMod.MODID, "combat_layer");

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(
                ANIM_LAYER_ID,
                42,
                player -> new ModifierLayer<>()
        );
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
}
