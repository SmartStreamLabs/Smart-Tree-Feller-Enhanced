package com.smartstreamlabs.smarttreefeller.util;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

public final class SaplingUtil {
    private static final Map<String, Block> SAPLINGS = new LinkedHashMap<>();

    static {
        SAPLINGS.put("oak", Blocks.OAK_SAPLING);
        SAPLINGS.put("spruce", Blocks.SPRUCE_SAPLING);
        SAPLINGS.put("birch", Blocks.BIRCH_SAPLING);
        SAPLINGS.put("jungle", Blocks.JUNGLE_SAPLING);
        SAPLINGS.put("acacia", Blocks.ACACIA_SAPLING);
        SAPLINGS.put("dark_oak", Blocks.DARK_OAK_SAPLING);
        SAPLINGS.put("mangrove", Blocks.MANGROVE_PROPAGULE);
        SAPLINGS.put("azalea", Blocks.AZALEA);
        SAPLINGS.put("flowering_azalea", Blocks.FLOWERING_AZALEA);
    }

    private SaplingUtil() {
    }

    public static Block findSapling(Collection<BlockState> logStates) {
        for (BlockState state : logStates) {
            ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
            String path = id.getPath();
            for (Map.Entry<String, Block> entry : SAPLINGS.entrySet()) {
                if (path.contains(entry.getKey())) {
                    return entry.getValue();
                }
            }
        }

        return null;
    }

    public static boolean tryReplant(ServerLevel world, BlockPos basePos, Block saplingBlock) {
        if (!(saplingBlock instanceof SaplingBlock) && saplingBlock != Blocks.MANGROVE_PROPAGULE && saplingBlock != Blocks.AZALEA && saplingBlock != Blocks.FLOWERING_AZALEA) {
            return false;
        }

        if (!world.getBlockState(basePos).isAir()) {
            return false;
        }

        BlockState saplingState = saplingBlock.defaultBlockState();
        if (!saplingState.canSurvive(world, basePos)) {
            return false;
        }

        return world.setBlock(basePos, saplingState, Block.UPDATE_ALL);
    }
}
