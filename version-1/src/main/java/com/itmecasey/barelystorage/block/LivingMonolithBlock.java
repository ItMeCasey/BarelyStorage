package com.itmecasey.barelystorage.block;

import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.Settings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/** The lit part of a Monolith. Mnemite grows on its sides, and grows back after it is picked. */
public class LivingMonolithBlock extends Block {
    public LivingMonolithBlock(Properties properties) {
        super(properties.randomTicks());
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(Settings.getInt("mnemite.growth_chance")) == 0) {
            grow(level, pos, Direction.getRandom(random));
        }
    }

    /** Lets the crystal on one side grow one stage. */
    public static void grow(ServerLevel level, BlockPos pos, Direction side) {
        BlockPos at = pos.relative(side);
        BlockState there = level.getBlockState(at);
        Block mnemite = ModContent.block("mnemite");
        if (there.isAir() || there.is(Blocks.WATER) && there.getFluidState().getAmount() == FluidState.AMOUNT_FULL) {
            level.setBlockAndUpdate(at, mnemite.defaultBlockState().setValue(MnemiteBlock.FACING, side)
                    .setValue(MnemiteBlock.WATERLOGGED, there.getFluidState().is(Fluids.WATER)));
        } else if (there.is(mnemite) && there.getValue(MnemiteBlock.FACING) == side && there.getValue(MnemiteBlock.STAGE) < MnemiteBlock.GROWN) {
            level.setBlockAndUpdate(at, there.setValue(MnemiteBlock.STAGE, there.getValue(MnemiteBlock.STAGE) + 1));
        }
    }
}
