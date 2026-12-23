package com.itmecasey.barelystorage.pipe;

import com.itmecasey.barelystorage.StorageNetwork;
import com.itmecasey.barelystorage.version.ModEntityBlock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** The Storage Pipe: carries the network and holds one part on each side. */
public class StoragePipeBlock extends ModEntityBlock {
    private static final VoxelShape CORE = Block.box(6.5, 6.5, 6.5, 9.5, 9.5, 9.5);

    public StoragePipeBlock(Properties properties) {
        super(properties);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return level.getBlockEntity(pos) instanceof StoragePipeBlockEntity pipe ? pipe.shape() : CORE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StoragePipeBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : (at, pos, now, entity) -> {
            if (entity instanceof StoragePipeBlockEntity pipe) {
                pipe.tick((ServerLevel) at);
            }
        };
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        super.neighborChanged(state, level, pos, block, from, moved);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof StoragePipeBlockEntity pipe) {
            pipe.refresh();
            pipe.parts().neighborChanged();
        }
    }

    @Override
    public boolean isSignalSource(BlockState state) {
        return true;
    }

    /** {@code direction} points from the block that asks to this one. */
    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof StoragePipeBlockEntity pipe ? pipe.parts().signal(direction.getOpposite()) : 0;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        StorageNetwork.changed(level, pos);
    }

    @Override
    protected void removed(Level level, BlockPos pos) {
        StorageNetwork.changed(level, pos);
    }

    @Override
    protected InteractionResult clicked(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return level.getBlockEntity(pos) instanceof StoragePipeBlockEntity pipe && pipe.parts().use(player, hit.getLocation())
                ? InteractionResult.sidedSuccess(level.isClientSide()) : InteractionResult.PASS;
    }

    /** The pipe, and the items of the parts on it. */
    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = new ArrayList<>(super.getDrops(state, params));
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof StoragePipeBlockEntity pipe) {
            pipe.parts().items(drops::add);
        }
        return drops;
    }
}
