package com.smartstreamlabs.smarttreefeller.logic;

import com.smartstreamlabs.smarttreefeller.config.SmartTreeFellerConfig;
import com.smartstreamlabs.smarttreefeller.util.SaplingUtil;
import com.smartstreamlabs.smarttreefeller.util.TreeBlockUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

public final class TreeDetector {
    private static final List<BlockPos> NEIGHBORS = buildNeighbors();

    private TreeDetector() {
    }

    public static TreeDetectionResult detect(ServerLevel world, BlockPos origin, BlockState originState, SmartTreeFellerConfig config) {
        Set<BlockPos> visited = new HashSet<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        List<BlockPos> logs = new ArrayList<>();
        Map<BlockPos, BlockState> states = new HashMap<>();

        boolean overflow = false;
        queue.add(origin);
        visited.add(origin);

        while (!queue.isEmpty()) {
            BlockPos current = queue.poll();
            BlockState currentState = current.equals(origin) ? originState : world.getBlockState(current);
            if (!TreeBlockUtil.isLog(currentState)) {
                continue;
            }

            logs.add(current.immutable());
            states.put(current.immutable(), currentState);

            if (logs.size() > config.maxLogsPerTree) {
                overflow = true;
                break;
            }

            for (BlockPos offset : NEIGHBORS) {
                BlockPos next = current.offset(offset);
                if (visited.contains(next)) {
                    continue;
                }

                if (!isWithinSearchRadius(origin, next, config.searchRadius)) {
                    continue;
                }

                visited.add(next);
                BlockState nextState = world.getBlockState(next);
                if (TreeBlockUtil.isLog(nextState)) {
                    queue.add(next.immutable());
                }
            }
        }

        logs.sort(Comparator.comparingInt((BlockPos pos) -> pos.getY()).thenComparingInt(pos -> pos.getX()).thenComparingInt(pos -> pos.getZ()));

        BlockPos basePos = findBasePos(logs);
        Block sapling = SaplingUtil.findSapling(states.values());
        TreeMetrics metrics = analyzeMetrics(logs);
        Set<BlockPos> supportingLeaves = collectSupportingLeaves(world, logs, metrics.minY, metrics.maxY, config.leafCheckRadius);

        if (!config.naturalTreesOnly) {
            return new TreeDetectionResult(!overflow && logs.size() > 1, logs, List.copyOf(supportingLeaves), basePos, sapling, supportingLeaves.size());
        }

        int leafCount = supportingLeaves.size();
        boolean valid = !overflow
            && logs.size() > 1
            && leafCount >= config.minimumLeaves
            && metrics.height() >= 3
            && metrics.height() >= metrics.horizontalSpan()
            && metrics.dominantColumnHeight() >= Math.max(2, metrics.height() / 2)
            && metrics.maxLogsOnAnyLayer() <= Math.max(6, metrics.height() * 2);

        return new TreeDetectionResult(valid, logs, List.copyOf(supportingLeaves), basePos, sapling, leafCount);
    }

    private static boolean isWithinSearchRadius(BlockPos origin, BlockPos target, int searchRadius) {
        return Math.abs(target.getX() - origin.getX()) <= searchRadius
            && Math.abs(target.getY() - origin.getY()) <= searchRadius
            && Math.abs(target.getZ() - origin.getZ()) <= searchRadius;
    }

    private static BlockPos findBasePos(List<BlockPos> logs) {
        if (logs.isEmpty()) {
            return BlockPos.ZERO;
        }

        Map<Long, Integer> columnCounts = new HashMap<>();
        for (BlockPos log : logs) {
            long key = (((long) log.getX()) << 32) ^ (log.getZ() & 0xffffffffL);
            columnCounts.merge(key, 1, Integer::sum);
        }

        BlockPos best = logs.get(0);
        int bestCount = -1;
        for (BlockPos log : logs) {
            long key = (((long) log.getX()) << 32) ^ (log.getZ() & 0xffffffffL);
            int count = columnCounts.getOrDefault(key, 0);
            if (count > bestCount || (count == bestCount && log.getY() < best.getY())) {
                bestCount = count;
                best = log;
            }
        }

        return best.immutable();
    }

    private static TreeMetrics analyzeMetrics(List<BlockPos> logs) {
        int minX = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxZ = Integer.MIN_VALUE;
        Map<Integer, Integer> layerCounts = new HashMap<>();
        Map<Long, Integer> columnCounts = new HashMap<>();

        for (BlockPos log : logs) {
            minX = Math.min(minX, log.getX());
            maxX = Math.max(maxX, log.getX());
            minY = Math.min(minY, log.getY());
            maxY = Math.max(maxY, log.getY());
            minZ = Math.min(minZ, log.getZ());
            maxZ = Math.max(maxZ, log.getZ());
            layerCounts.merge(log.getY(), 1, Integer::sum);

            long key = (((long) log.getX()) << 32) ^ (log.getZ() & 0xffffffffL);
            columnCounts.merge(key, 1, Integer::sum);
        }

        int maxLayer = layerCounts.values().stream().max(Integer::compareTo).orElse(0);
        int dominantColumnHeight = columnCounts.values().stream().max(Integer::compareTo).orElse(0);
        int horizontalSpan = Math.max(maxX - minX + 1, maxZ - minZ + 1);
        return new TreeMetrics(minY, maxY, horizontalSpan, dominantColumnHeight, maxLayer);
    }

    private static Set<BlockPos> collectSupportingLeaves(ServerLevel world, List<BlockPos> logs, int minY, int maxY, int leafRadius) {
        int upperThreshold = minY + Math.max(1, (maxY - minY) / 2);
        Set<BlockPos> leaves = new HashSet<>();

        for (BlockPos log : logs) {
            if (log.getY() < upperThreshold) {
                continue;
            }

            for (int x = -leafRadius; x <= leafRadius; x++) {
                for (int y = -leafRadius; y <= leafRadius; y++) {
                    for (int z = -leafRadius; z <= leafRadius; z++) {
                        BlockPos checkPos = log.offset(x, y, z);
                        if (TreeBlockUtil.isLeaves(world.getBlockState(checkPos))) {
                            leaves.add(checkPos.immutable());
                        }
                    }
                }
            }
        }

        return leaves;
    }

    private static List<BlockPos> buildNeighbors() {
        List<BlockPos> offsets = new ArrayList<>();
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    if (x == 0 && y == 0 && z == 0) {
                        continue;
                    }
                    offsets.add(new BlockPos(x, y, z));
                }
            }
        }

        return offsets;
    }

    private record TreeMetrics(int minY, int maxY, int horizontalSpan, int dominantColumnHeight, int maxLogsOnAnyLayer) {
        int height() {
            return maxY - minY + 1;
        }
    }
}
