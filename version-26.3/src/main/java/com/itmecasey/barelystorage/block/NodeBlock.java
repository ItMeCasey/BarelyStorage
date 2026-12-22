package com.itmecasey.barelystorage.block;

import com.itmecasey.barelystorage.Conversion;
import com.itmecasey.barelystorage.NetLink;
import com.itmecasey.barelystorage.NetNode;
import com.itmecasey.barelystorage.StorageNetwork;
import com.itmecasey.barelystorage.machine.MachineKind;
import com.itmecasey.barelystorage.menu.NodeMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** A bus or Interface as a block of its own, as it was before pipe parts. Old worlds have them until {@link Conversion} turns them into parts. */
public class NodeBlock extends BaseEntityBlock implements NetNode {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    private final MachineKind kind;

    public NodeBlock(MachineKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        BlockState state = stateDefinition.any().setValue(FACING, Direction.NORTH);
        for (Direction d : Direction.values()) {
            state = state.setValue(side(d), false);
        }
        registerDefaultState(state);
    }

    private static BooleanProperty side(Direction d) {
        return switch (d) {
            case DOWN -> BlockStateProperties.DOWN;
            case UP -> BlockStateProperties.UP;
            case NORTH -> BlockStateProperties.NORTH;
            case SOUTH -> BlockStateProperties.SOUTH;
            case WEST -> BlockStateProperties.WEST;
            case EAST -> BlockStateProperties.EAST;
        };
    }

    public MachineKind kind() {
        return kind;
    }


    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
        for (Direction d : Direction.values()) {
            builder.add(side(d));
        }
    }

    /** Which sides have a cable or other node to join, so the model can draw an arm toward it. */
    private BlockState withConnections(net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        for (Direction d : Direction.values()) {
            boolean joined = d != facing && level instanceof Level real && NetLink.joins(real, pos.relative(d), d.getOpposite());
            state = state.setValue(side(d), joined);
        }
        return state;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable net.minecraft.world.level.redstone.Orientation orientation, boolean moved) {
        super.neighborChanged(state, level, pos, block, orientation, moved);
        if (!level.isClientSide()) {
            BlockState next = withConnections(level, pos, state);
            if (next != state) {
                level.setBlock(pos, next, 3);
            }
            StorageNetwork.changed(level, pos);
        }
    }

    /** The node faces the block it was placed against. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return withConnections(context.getLevel(), context.getClickedPos(), defaultBlockState().setValue(FACING, context.getClickedFace().getOpposite()));
    }

    @Override
    public boolean connects(Level level, BlockPos pos, BlockState state, Direction side) {
        return side != state.getValue(FACING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case DOWN -> Block.box(2, 0, 2, 14, 5, 14);
            case UP -> Block.box(2, 11, 2, 14, 16, 14);
            case NORTH -> Block.box(2, 2, 0, 14, 14, 5);
            case SOUTH -> Block.box(2, 2, 11, 14, 14, 16);
            case WEST -> Block.box(0, 2, 2, 5, 14, 14);
            case EAST -> Block.box(11, 2, 2, 16, 14, 14);
        };
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NodeBlockEntity(kind, pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : (at, pos, now, entity) -> {
            if (entity instanceof NodeBlockEntity node) {
                Conversion.queue((ServerLevel) at, pos);
                node.machine().tick();
            }
        };
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        StorageNetwork.changed(level, pos);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        StorageNetwork.changed(level, pos);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof NodeBlockEntity node) {
            NodeMenu.open(player, kind.layout(), node.machine(), Component.translatable(getDescriptionId()));
        }
        return InteractionResult.SUCCESS;
    }
}
