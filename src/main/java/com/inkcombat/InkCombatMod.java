package com.inkcombat;

import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

@Mod(InkCombatMod.MODID)
public class InkCombatMod {
    public static final String MODID = "inkcombat";
    public static final Logger LOGGER = LogUtils.getLogger();

    public InkCombatMod() {
        NetworkHandler.register();
        MinecraftForge.EVENT_BUS.register(this);
        LOGGER.info("Ink Game Combat mod initialized!");
    }
}
