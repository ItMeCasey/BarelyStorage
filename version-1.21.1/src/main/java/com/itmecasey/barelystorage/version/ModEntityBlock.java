package com.itmecasey.barelystorage.version;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A block with a block entity: what a click on it does, and what happens when it goes. */
public abstract class ModEntityBlock extends BaseEntityBlock {
    protected ModEntityBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return MapCodec.unit(this);
    }

    /** A click, with or without an item that does nothing by itself here. */
    protected abstract InteractionResult clicked(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit);

    /** On the server, after the block was replaced by another. */
    protected void removed(Level level, BlockPos pos) {
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return clicked(state, level, pos, player, hit);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean movedByPiston) {
        boolean gone = !state.is(next.getBlock());
        if (gone && level.getBlockEntity(pos) instanceof Removable entity) {
            entity.removing();
        }
        super.onRemove(state, level, pos, next, movedByPiston);
        if (gone) {
            removed(level, pos);
        }
    }
}
