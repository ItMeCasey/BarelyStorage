package com.itmecasey.barelystorage.block;

import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.machine.Machine;
import com.itmecasey.barelystorage.machine.MachineKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A bus or Interface in a block of its own, from before they were pipe parts. It keeps working until it is converted. */
public class NodeBlockEntity extends BlockEntity implements Machine.Site {
    private final MachineKind kind;
    private final Machine machine;
    private boolean moved;

    public NodeBlockEntity(MachineKind kind, BlockPos pos, BlockState state) {
        super(ModContent.oldNode(kind), pos, state);
        this.kind = kind;
        this.machine = kind.create();
        machine.place(this);
    }

    public MachineKind kind() {
        return kind;
    }

    public Machine machine() {
        return machine;
    }

    /** Its contents are in the part that takes its place now, so nothing drops when the block goes. */
    public void moved() {
        moved = true;
    }

    @Override
    public Level level() {
        return level;
    }

    @Override
    public BlockPos pos() {
        return worldPosition;
    }

    @Override
    public Direction facing() {
        return getBlockState().getValue(NodeBlock.FACING);
    }

    @Override
    public void changed() {
        setChanged();
    }

    @Override
    public boolean removed() {
        return isRemoved();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        machine.save(output);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        machine.load(input);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null && !moved) {
            machine.contents(stack -> net.minecraft.world.Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack));
        }
    }
}
