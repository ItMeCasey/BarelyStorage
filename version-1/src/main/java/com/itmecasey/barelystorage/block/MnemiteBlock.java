package com.itmecasey.barelystorage.block;

import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.version.Game;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Mnemite on the side of a Living Monolith: a bud, half grown, and the full cluster that gives crystals. */
public class MnemiteBlock extends Block implements SimpleWaterloggedBlock {
    public static final int GROWN = 2;
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, GROWN);
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    /** Width and length of each stage, in pixels. */
    private static final int[][] SIZES = {{4, 5}, {8, 8}, {10, 12}};

    private final Map<Direction, VoxelShape>[] shapes;

    @SuppressWarnings("unchecked")
    public MnemiteBlock(Properties properties) {
        super(properties);
        shapes = new Map[SIZES.length];
        for (int i = 0; i < SIZES.length; i++) {
            double lo = 8 - SIZES[i][0] / 2.0;
            double hi = 16 - lo;
            double out = SIZES[i][1];
            shapes[i] = Map.of(Direction.UP, Block.box(lo, 0, lo, hi, out, hi), Direction.DOWN, Block.box(lo, 16 - out, lo, hi, 16, hi),
                    Direction.SOUTH, Block.box(lo, lo, 0, hi, hi, out), Direction.NORTH, Block.box(lo, lo, 16 - out, hi, hi, 16),
                    Direction.EAST, Block.box(0, lo, lo, out, hi, hi), Direction.WEST, Block.box(16 - out, lo, lo, 16, hi, hi));
        }
        registerDefaultState(stateDefinition.any().setValue(STAGE, 0).setValue(FACING, Direction.UP).setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE, FACING, WATERLOGGED);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes[state.getValue(STAGE)].get(state.getValue(FACING));
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction side = state.getValue(FACING);
        BlockPos at = pos.relative(side.getOpposite());
        return level.getBlockState(at).isFaceSturdy(level, at, side);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos at) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return side == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, side, neighbor, level, pos, at);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace())
                .setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(Fluids.WATER));
    }

    /** What a middle click on it gives. */
    @Override
    public Item asItem() {
        return ModContent.item("mnemite_crystal");
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Game.water() : super.getFluidState(state);
    }
}
