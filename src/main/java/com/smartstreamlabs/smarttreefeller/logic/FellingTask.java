package com.smartstreamlabs.smarttreefeller.logic;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;

public final class FellingTask {
    private final ServerLevel world;
    private final ServerPlayer player;
    private final UUID playerUuid;
    private final Deque<BlockPos> remainingLogs;
    private final Deque<BlockPos> remainingLeaves;
    private final BlockPos basePos;
    private final Block saplingBlock;
    private final int extraXp;

    public FellingTask(ServerLevel world, ServerPlayer player, Deque<BlockPos> remainingLogs, Deque<BlockPos> remainingLeaves, BlockPos basePos, Block saplingBlock, int extraXp) {
        this.world = world;
        this.player = player;
        this.playerUuid = player.getUUID();
        this.remainingLogs = new ArrayDeque<>(remainingLogs);
        this.remainingLeaves = new ArrayDeque<>(remainingLeaves);
        this.basePos = basePos.immutable();
        this.saplingBlock = saplingBlock;
        this.extraXp = extraXp;
    }

    public ServerLevel world() {
        return world;
    }

    public ServerPlayer player() {
        return player;
    }

    public UUID playerUuid() {
        return playerUuid;
    }

    public Deque<BlockPos> remainingLogs() {
        return remainingLogs;
    }

    public Deque<BlockPos> remainingLeaves() {
        return remainingLeaves;
    }

    public BlockPos basePos() {
        return basePos;
    }

    public Block saplingBlock() {
        return saplingBlock;
    }

    public int extraXp() {
        return extraXp;
    }
}
