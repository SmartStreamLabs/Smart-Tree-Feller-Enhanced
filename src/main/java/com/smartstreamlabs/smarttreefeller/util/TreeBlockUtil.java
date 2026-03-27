package com.smartstreamlabs.smarttreefeller.util;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class TreeBlockUtil {
    private TreeBlockUtil() {
    }

    public static boolean isAxe(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof AxeItem;
    }

    public static boolean isLog(BlockState state) {
        return state.is(BlockTags.LOGS);
    }

    public static boolean isLeaves(BlockState state) {
        return state.is(BlockTags.LEAVES);
    }

    public static void breakBlockWithoutToolDamage(ServerLevel world, ServerPlayer player, BlockPos pos, BlockState state, ItemStack tool) {
        BlockEntity blockEntity = state.hasBlockEntity() ? world.getBlockEntity(pos) : null;
        state.getBlock().playerWillDestroy(world, pos, state, player);

        // Mirror the important parts of vanilla server-side mining while using a copied tool stack.
        boolean removed = world.removeBlock(pos, false);
        if (!removed) {
            return;
        }

        state.getBlock().destroy(world, pos, state);
        state.getBlock().playerDestroy(world, player, pos, state, blockEntity, tool);
    }
}
