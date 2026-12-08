package com.inkcombat;

import com.mojang.logging.LogUtils;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

@Mod(InkCombatMod.MODID)
public class InkCombatMod {
    public static final String MODID = "inkcombat";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);

    // Базовый нож (урон 5, высокая скорость атаки)
    public static final RegistryObject<Item> COMBAT_KNIFE = ITEMS.register("knife",
            () -> new SwordItem(Tiers.IRON, 1, -1.6f, new Item.Properties().stacksTo(1)));

    public InkCombatMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modEventBus);
        modEventBus.addListener(this::addCreative);

        NetworkHandler.register();
        MinecraftForge.EVENT_BUS.register(this);
        LOGGER.info("Ink Game Combat mod initialized!");
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(COMBAT_KNIFE);
        }
    }
}
