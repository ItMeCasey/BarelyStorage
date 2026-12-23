package com.itmecasey.barelystorage.compat;

import com.itmecasey.barelycore.api.pipe.SidePart;
import com.itmecasey.barelycore.api.pipe.SidePartHost;
import com.itmecasey.barelystorage.block.NodeBlockEntity;
import com.itmecasey.barelystorage.machine.BusMachine;
import com.itmecasey.barelystorage.machine.ImportMachine;
import com.itmecasey.barelystorage.machine.InterfaceMachine;
import com.itmecasey.barelystorage.machine.Machine;
import com.itmecasey.barelystorage.pipe.MachinePart;
import java.util.function.Consumer;
import com.itmecasey.barelystorage.Hardware;
import com.itmecasey.barelystorage.StorageNetwork;
import com.itmecasey.barelystorage.block.AssemblerBlockEntity;
import com.itmecasey.barelystorage.block.EtcherBlockEntity;
import com.itmecasey.barelystorage.block.RackBlockEntity;
import com.itmecasey.barelystorage.item.CartridgeItem;
import com.itmecasey.smwti.api.CommonRegistration;
import com.itmecasey.smwti.api.ISmwtiPlugin;
import com.itmecasey.smwti.api.SmwtiPlugin;
import net.minecraft.network.chat.Component;

/**
 * The BarelyStorage lines in Show Me What This Is: a rack's power, drives, CPU and RAM load and crafting errors, a Storage Bus
 * priority, an Interface Node buffer, an Assembler's state. The server works the lines out. SMWTI finds this class by its
 * annotation; nothing calls into it, and it is never loaded unless SMWTI is installed.
 */
@SmwtiPlugin
public class BarelyStorageSmwtiPlugin implements ISmwtiPlugin {
    private static final int GOLD = 0xF2B33D;
    private static final int BLUE = 0x7AA8FF;

    @Override
    public void register(CommonRegistration registration) {
        registration.serverBlock((tooltip, level, pos, entity, detailed) -> {
            if (entity instanceof RackBlockEntity rack) {
                if (!rack.online()) {
                    tooltip.add(Component.translatable("smwti.barelystorage.rack_offline"));
                }
                tooltip.add(Component.translatable("smwti.barelystorage.rack_upkeep", rack.upkeep()));
                tooltip.bar(Component.translatable("smwti.barelystorage.rack_drives", CartridgeItem.fmt(rack.used()), CartridgeItem.fmt(rack.capacity()),
                        rack.cartridgeCount()), (double) rack.used() / Math.max(1, rack.capacity()), BLUE);
                StorageNetwork net = StorageNetwork.find(level, pos);
                Hardware hw = net.hardware();
                tooltip.add(Component.translatable("smwti.barelystorage.rack_cpu", hw.threads(), hw.ram(),
                        hw.maxDepth() == Integer.MAX_VALUE ? "∞" : String.valueOf(hw.maxDepth())));
                if (net.leader() == rack && !rack.scheduler().lastError().isEmpty()) {
                    tooltip.add(Component.translatable("smwti.barelystorage.rack_error", rack.scheduler().lastError()));
                }
            } else if (entity instanceof EtcherBlockEntity etcher) {
                tooltip.bar(Component.translatable("smwti.barelystorage.energy", CartridgeItem.fmt(etcher.battery.amount()), CartridgeItem.fmt(etcher.battery.capacity())),
                        (double) etcher.battery.amount() / etcher.battery.capacity(), GOLD);
            } else if (entity instanceof NodeBlockEntity node) {
                machine(tooltip::add, node.machine());
            } else if (entity instanceof SidePartHost pipe) {
                for (SidePart part : pipe.parts().all()) {
                    if (part instanceof MachinePart machine) {
                        machine(tooltip::add, machine.machine());
                    }
                }
            } else if (entity instanceof AssemblerBlockEntity asm) {
                if (asm.busy()) {
                    tooltip.add(Component.translatable("smwti.barelystorage.assembler_busy", asm.ticksLeft()));
                } else {
                    int patterns = 0;
                    for (int i = 0; i < asm.machine().patterns.getContainerSize(); i++) {
                        if (!asm.machine().patterns.getItem(i).isEmpty()) {
                            patterns++;
                        }
                    }
                    tooltip.add(Component.translatable("smwti.barelystorage.assembler_idle", patterns));
                }
            }
        });
    }

    private static void machine(Consumer<Component> tooltip, Machine machine) {
        if (machine instanceof BusMachine bus) {
            tooltip.accept(Component.translatable("smwti.barelystorage.priority", bus.priority()));
        } else if (machine instanceof InterfaceMachine feeder) {
            tooltip.accept(Component.translatable("smwti.barelystorage.buffer", feeder.waiting()));
        } else if (machine instanceof ImportMachine bus) {
            tooltip.accept(Component.translatable(StorageNetwork.find(bus.site().level(), bus.site().pos()).online()
                    ? "message.barelystorage.node_online" : "message.barelystorage.node_offline"));
        }
    }
}
