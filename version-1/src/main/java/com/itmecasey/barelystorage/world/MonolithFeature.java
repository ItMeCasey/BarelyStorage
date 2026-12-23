package com.itmecasey.barelystorage.world;

import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.block.MnemiteBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** A Monolith: a dark slab half buried in the ground, with one or two living blocks in it that crystals grow on. */
public final class MonolithFeature extends Feature<NoneFeatureConfiguration> {
    public MonolithFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    private static final TagKey<Block> GROUND = TagKey.create(Registries.BLOCK, ModContent.id("monolith_ground"));
    private static final int BURIED = 3;

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        Direction along = random.nextBoolean() ? Direction.EAST : Direction.SOUTH;
        int width = 2 + random.nextInt(2);
        int height = 3 + random.nextInt(2);
        BlockPos start = origin.relative(along, -(width / 2));
        for (int i = 0; i < width; i++) {
            // Flat enough that no end hangs in the air, and never on a roof or in water.
            BlockPos foot = start.relative(along, i);
            if (!level.getBlockState(foot).canBeReplaced() || !level.getFluidState(foot).isEmpty()
                    || !level.getBlockState(foot.below()).is(GROUND) && !level.getBlockState(foot.below(2)).is(GROUND)) {
                return false;
            }
        }
        BlockState stone = ModContent.block("monolith").defaultBlockState();
        BlockState living = ModContent.block("living_monolith").defaultBlockState();
        int lit = random.nextInt(width);
        int second = random.nextInt(3) == 0 ? Math.floorMod(lit + 1, width) : -1;
        int broken = random.nextBoolean() ? 0 : width - 1;
        for (int i = 0; i < width; i++) {
            int top = i == broken ? height - 1 : height;
            for (int y = -BURIED; y < top; y++) {
                boolean alive = i == lit && y == 1 || i == second && y == 0;
                level.setBlock(start.relative(along, i).above(y), alive ? living : stone, Block.UPDATE_CLIENTS);
            }
        }
        grow(level, random, start.relative(along, lit).above(), along);
        if (second >= 0) {
            grow(level, random, start.relative(along, second), along);
        }
        return true;
    }

    /** Crystals on both flat sides, at least one of them full. */
    private static void grow(WorldGenLevel level, RandomSource random, BlockPos living, Direction along) {
        Direction front = random.nextBoolean() ? along.getClockWise() : along.getCounterClockWise();
        for (Direction side : new Direction[] {front, front.getOpposite()}) {
            BlockPos at = living.relative(side);
            if (level.isEmptyBlock(at)) {
                level.setBlock(at, ModContent.block("mnemite").defaultBlockState().setValue(MnemiteBlock.FACING, side)
                        .setValue(MnemiteBlock.STAGE, side == front ? MnemiteBlock.GROWN : random.nextInt(MnemiteBlock.GROWN + 1)), Block.UPDATE_CLIENTS);
            }
        }
    }
}
