package com.smartstreamlabs.smarttreefeller.logic;

import com.smartstreamlabs.smarttreefeller.config.SmartTreeFellerConfig;
import com.smartstreamlabs.smarttreefeller.util.SaplingUtil;
import com.smartstreamlabs.smarttreefeller.util.TreeBlockUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class TreeFellingManager {
    private static final List<FellingTask> TASKS = new ArrayList<>();
    private static final Set<IgnoredBreak> IGNORED_BREAKS = new HashSet<>();

    private TreeFellingManager() {
    }

    public static void startFelling(ServerLevel world, ServerPlayer player, BlockPos origin, TreeDetectionResult result, SmartTreeFellerConfig config) {
        Deque<BlockPos> remainingLogs = new ArrayDeque<>();
        result.logs().stream()
            .filter(pos -> !pos.equals(origin))
            .sorted(Comparator.comparingInt((BlockPos pos) -> pos.getY()).reversed().thenComparingInt(pos -> pos.distManhattan(origin)))
            .forEach(pos -> remainingLogs.addLast(pos.immutable()));

        Deque<BlockPos> remainingLeaves = new ArrayDeque<>();
        result.leaves().stream()
            .filter(pos -> !pos.equals(origin))
            .sorted(Comparator.comparingInt((BlockPos pos) -> pos.getY()).reversed().thenComparingInt(pos -> pos.distManhattan(origin)))
            .forEach(pos -> remainingLeaves.addLast(pos.immutable()));

        if (remainingLogs.isEmpty() && remainingLeaves.isEmpty()) {
            finishTask(world, result.basePos(), result.saplingBlock(), getExtraXp(result.logs().size(), config), config);
            return;
        }

        if (config.playStartSound) {
            world.playSound(null, origin, SoundEvents.AXE_STRIP, SoundSource.PLAYERS, 0.35F, 1.15F);
        }

        if (config.actionBarMessage) {
            player.sendSystemMessage(Component.translatable("message.smarttreefeller.felled"), true);
        }

        int extraXp = getExtraXp(result.logs().size(), config);
        if (!config.antiLagMode) {
            processBreaks(world, player, remainingLogs, remainingLeaves, remainingLogs.size() + remainingLeaves.size(), config);
            finishTask(world, result.basePos(), result.saplingBlock(), extraXp, config);
            return;
        }

        TASKS.add(new FellingTask(world, player, remainingLogs, remainingLeaves, result.basePos(), result.saplingBlock(), extraXp));
    }

    public static void tick(MinecraftServer server) {
        if (TASKS.isEmpty()) {
            return;
        }

        Iterator<FellingTask> iterator = TASKS.iterator();
        while (iterator.hasNext()) {
            FellingTask task = iterator.next();
            if (task.player().isRemoved() || task.world().getServer() != server || !task.player().getUUID().equals(task.playerUuid())) {
                iterator.remove();
                continue;
            }

            processBreaks(task.world(), task.player(), task.remainingLogs(), task.remainingLeaves(), Math.max(1, com.smartstreamlabs.smarttreefeller.SmartTreeFellerMod.CONFIG.logsPerTick), com.smartstreamlabs.smarttreefeller.SmartTreeFellerMod.CONFIG);
            if (task.remainingLogs().isEmpty() && task.remainingLeaves().isEmpty()) {
                finishTask(task.world(), task.basePos(), task.saplingBlock(), task.extraXp(), com.smartstreamlabs.smarttreefeller.SmartTreeFellerMod.CONFIG);
                iterator.remove();
            }
        }
    }

    public static boolean consumeIgnoredBreak(ServerLevel world, ServerPlayer player, BlockPos pos) {
        return IGNORED_BREAKS.remove(new IgnoredBreak(world.dimension().toString(), player.getUUID(), pos.immutable()));
    }

    public static void clear() {
        TASKS.clear();
        IGNORED_BREAKS.clear();
    }

    private static void processBreaks(ServerLevel world, ServerPlayer player, Deque<BlockPos> remainingLogs, Deque<BlockPos> remainingLeaves, int limit, SmartTreeFellerConfig config) {
        int processed = 0;
        while (processed < limit && (!remainingLogs.isEmpty() || !remainingLeaves.isEmpty())) {
            boolean breakingLog = !remainingLogs.isEmpty();
            BlockPos next = breakingLog ? remainingLogs.pollFirst() : remainingLeaves.pollFirst();
            if (next == null) {
                break;
            }

            BlockState nextState = world.getBlockState(next);
            if (breakingLog && !TreeBlockUtil.isLog(nextState)) {
                continue;
            }

            if (!breakingLog && !TreeBlockUtil.isLeaves(nextState)) {
                continue;
            }

            ItemStack tool = player.getMainHandItem();
            if (breakingLog && config.requireAxe && !TreeBlockUtil.isAxe(tool)) {
                break;
            }

            if (!breakingLog) {
                world.destroyBlock(next, false, player, 512);
            } else if (!config.extraDurabilityCost) {
                IGNORED_BREAKS.add(new IgnoredBreak(world.dimension().toString(), player.getUUID(), next.immutable()));
                TreeBlockUtil.breakBlockWithoutToolDamage(world, player, next, nextState, tool.copy());
            } else {
                IGNORED_BREAKS.add(new IgnoredBreak(world.dimension().toString(), player.getUUID(), next.immutable()));
                player.gameMode.destroyBlock(next);
            }

            processed++;
        }
    }

    private static void finishTask(ServerLevel world, BlockPos basePos, Block saplingBlock, int extraXp, SmartTreeFellerConfig config) {
        if (config.autoReplant) {
            SaplingUtil.tryReplant(world, basePos, saplingBlock);
        }

        if (config.extraXpEnabled && extraXp > 0) {
            ExperienceOrb.award(world, Vec3.atCenterOf(basePos), extraXp);
        }
    }

    private static int getExtraXp(int logCount, SmartTreeFellerConfig config) {
        if (!config.extraXpEnabled || config.extraXpPerLog <= 0) {
            return 0;
        }

        return Math.max(0, logCount - 1) * config.extraXpPerLog;
    }

    private record IgnoredBreak(String worldKey, UUID playerUuid, BlockPos pos) {
    }
}
