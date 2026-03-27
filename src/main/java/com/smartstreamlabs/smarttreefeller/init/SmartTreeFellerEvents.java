package com.smartstreamlabs.smarttreefeller.init;

import com.smartstreamlabs.smarttreefeller.event.SmartTreeFellerBreakHandler;
import com.smartstreamlabs.smarttreefeller.logic.TreeFellingManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class SmartTreeFellerEvents {
    private SmartTreeFellerEvents() {
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.register(SmartTreeFellerBreakHandler.class);
        MinecraftForge.EVENT_BUS.register(SmartTreeFellerEvents.class);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            TreeFellingManager.tick(event.getServer());
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        TreeFellingManager.clear();
    }
}
