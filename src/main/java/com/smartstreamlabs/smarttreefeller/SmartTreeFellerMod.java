package com.smartstreamlabs.smarttreefeller;

import com.smartstreamlabs.smarttreefeller.config.SmartTreeFellerConfig;
import com.smartstreamlabs.smarttreefeller.init.SmartTreeFellerEvents;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(SmartTreeFellerMod.MOD_ID)
public final class SmartTreeFellerMod {
    public static final String MOD_ID = "smarttreefeller";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static SmartTreeFellerConfig CONFIG;

    public SmartTreeFellerMod() {
        CONFIG = SmartTreeFellerConfig.load();
        SmartTreeFellerEvents.register();
        LOGGER.info("Smart Tree Feller initialized.");
    }
}
