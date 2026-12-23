package com.itmecasey.barelystorage.block;

import com.itmecasey.barelycore.api.look.BlockLook;
import com.itmecasey.barelycore.api.look.LookBlockEntity;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.StorageNetwork;
import com.itmecasey.barelystorage.machine.InterfaceMachine;
import com.itmecasey.barelystorage.machine.Machine;
import com.itmecasey.barelystorage.menu.NodeMenu;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Containers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** An Interface in a block of its own, that works on every side. */
public class InterfaceBlockEntity extends LookBlockEntity implements Machine.Site {
    private static final List<Direction> FACES = List.of(Direction.values());

    private final InterfaceMachine machine = new InterfaceMachine() {
        @Override
        public NodeMenu.Layout layout() {
            return NodeMenu.Layout.INTERFACE_BLOCK;
        }

        @Override
        public void setSide(Direction side, Side to) {
            super.setSide(side, to);
            // A blocked side is no part of the network, and an Assembler there loses its Interface.
            StorageNetwork.changed(level, worldPosition);
            if (level != null) {
                level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
            }
        }
    };
    private boolean lit;
    private int age;

    public InterfaceBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.INTERFACE_BLOCK.get(), pos, state);
        machine.place(this);
    }

    public InterfaceMachine machine() {
        return machine;
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, InterfaceBlockEntity be) {
        be.machine.tick();
        if (be.age++ % 10 == 0) {
            boolean lit = StorageNetwork.find(level, pos).online();
            if (lit != be.lit) {
                be.lit = lit;
                be.lookChanged();
            }
        }
    }

    @Override
    public BlockLook look() {
        return new BlockLook(List.of(new BlockLook.Model(ModContent.id(lit ? "block/interface_block_on" : "block/interface_block_off"), 0, 0)));
    }

    /** Both models it can show. */
    public static List<Identifier> models() {
        return List.of(ModContent.id("block/interface_block_on"), ModContent.id("block/interface_block_off"));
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
        return Direction.NORTH;
    }

    @Override
    public List<Direction> faces() {
        return FACES;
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
    protected void saveForClients(ValueOutput output) {
        output.putBoolean("lit", lit);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        machine.save(output.child("machine"));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        input.child("machine").ifPresent(machine::load);
        lit = input.getBooleanOr("lit", lit);
        if (level != null && level.isClientSide()) {
            lookChanged();
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null) {
            machine.contents(stack -> Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack));
        }
    }
}
