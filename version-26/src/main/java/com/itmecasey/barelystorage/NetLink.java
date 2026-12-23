package com.itmecasey.barelystorage;

import com.itmecasey.barelycore.api.pipe.NetworkPipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/** What can be part of a storage network: this mod's machines, and any pipe that carries storage, ours or another mod's. */
public final class NetLink {
    private NetLink() {
    }

    /** Whether the block at {@code pos} can be part of a network at all. */
    public static boolean member(Level level, BlockPos pos) {
        return level.getBlockState(pos).getBlock() instanceof NetNode
                || level.getBlockEntity(pos) instanceof NetworkPipe pipe && pipe.carries(NetworkPipe.STORAGE);
    }

    /** Whether the block at {@code pos} takes the network through its {@code side}. */
    public static boolean joins(Level level, BlockPos pos, Direction side) {
        var state = level.getBlockState(pos);
        if (state.getBlock() instanceof NetNode node) {
            return node.connects(level, pos, state, side);
        }
        return level.getBlockEntity(pos) instanceof NetworkPipe pipe && pipe.joins(NetworkPipe.STORAGE, side);
    }
}
