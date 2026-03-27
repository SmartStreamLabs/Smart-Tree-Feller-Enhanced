package com.smartstreamlabs.smarttreefeller.event;

import com.smartstreamlabs.smarttreefeller.SmartTreeFellerMod;
import com.smartstreamlabs.smarttreefeller.config.SmartTreeFellerConfig;
import com.smartstreamlabs.smarttreefeller.logic.TreeDetectionResult;
import com.smartstreamlabs.smarttreefeller.logic.TreeDetector;
import com.smartstreamlabs.smarttreefeller.logic.TreeFellingManager;
import com.smartstreamlabs.smarttreefeller.util.TreeBlockUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class SmartTreeFellerBreakHandler {
    private SmartTreeFellerBreakHandler() {
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel serverWorld) || !(event.getPlayer() instanceof ServerPlayer serverPlayer)) {
            return;
        }

        BlockPos pos = event.getPos();
        BlockState state = event.getState();

        SmartTreeFellerConfig config = SmartTreeFellerMod.CONFIG;
        if (config == null || !config.enabled) {
            return;
        }

        if (TreeFellingManager.consumeIgnoredBreak(serverWorld, serverPlayer, pos)) {
            return;
        }

        if (!TreeBlockUtil.isLog(state)) {
            return;
        }

        if (config.requireAxe && !TreeBlockUtil.isAxe(serverPlayer.getMainHandItem())) {
            return;
        }

        if (config.disableWhenSneaking && serverPlayer.isShiftKeyDown()) {
            return;
        }

        if (config.survivalOnly && serverPlayer.gameMode.getGameModeForPlayer() != GameType.SURVIVAL) {
            return;
        }

        TreeDetectionResult result = TreeDetector.detect(serverWorld, pos, state, config);
        if (!result.valid() || result.logs().size() <= 1) {
            return;
        }

        TreeFellingManager.startFelling(serverWorld, serverPlayer, pos, result, config);
    }
}
