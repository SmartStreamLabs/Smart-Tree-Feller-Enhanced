package com.smartstreamlabs.smarttreefeller.logic;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;

import java.util.List;

public record TreeDetectionResult(
    boolean valid,
    List<BlockPos> logs,
    List<BlockPos> leaves,
    BlockPos basePos,
    Block saplingBlock,
    int leafCount
) {
}
