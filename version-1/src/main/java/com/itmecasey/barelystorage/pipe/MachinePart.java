package com.itmecasey.barelystorage.pipe;

import com.itmecasey.barelycore.api.look.BlockLook;
import com.itmecasey.barelycore.api.pipe.PipeBox;
import com.itmecasey.barelycore.api.pipe.SidePart;
import com.itmecasey.barelystorage.StorageNetwork;
import com.itmecasey.barelystorage.machine.InterfaceMachine;
import com.itmecasey.barelystorage.machine.Machine;
import com.itmecasey.barelystorage.machine.MachineKind;
import com.itmecasey.barelystorage.machine.SensorMachine;
import com.itmecasey.barelystorage.menu.NodeMenu;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/** A bus or an Interface on one side of a pipe, with its own cards, filter, patterns and screen. */
public class MachinePart extends SidePart implements Machine.Site {
    private final MachineKind kind;
    private final Machine machine;

    public MachinePart(MachineKind kind) {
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

    @Override
    public Direction facing() {
        return side();
    }

    @Override
    public List<BlockLook.Piece> look() {
        return List.of(BlockLook.Model.fromBottom(PartModels.MOUNT, side()), BlockLook.Model.fromBottom(PartModels.of(kind.model()), side()));
    }

    @Override
    public List<PipeBox> boxes() {
        double r = kind.radius();
        return List.of(new PipeBox(8 - r, 0, 8 - r, 8 + r, 1.3, 8 + r), PartModels.MOUNT_BOX);
    }

    @Override
    public void tick(ServerLevel level) {
        if (!machine.returned().isEmpty()) {
            machine.giveBack(StorageNetwork.find(level, pos()));
        }
        machine.tick();
    }

    @Override
    public boolean open(ServerPlayer player) {
        NodeMenu.open(player, kind.layout(), machine, Component.translatable("block.barelystorage." + kind.id()));
        return true;
    }

    @Override
    public int signal() {
        return machine instanceof SensorMachine sensor ? sensor.signal() : 0;
    }

    @Override
    public Container container() {
        return machine instanceof InterfaceMachine feeder ? feeder.stock : null;
    }

    @Override
    public void contents(Consumer<ItemStack> into) {
        machine.contents(into);
    }

    @Override
    public void save(CompoundTag output, HolderLookup.Provider registries) {
        machine.save(output, registries);
    }

    @Override
    public void load(CompoundTag input, HolderLookup.Provider registries) {
        machine.load(input, registries);
    }
}
