package com.itmecasey.barelystorage.dev;

import com.itmecasey.barelystorage.Cartridge;
import com.itmecasey.barelystorage.Dev;
import com.itmecasey.barelystorage.ItemKey;
import com.itmecasey.barelystorage.Keys;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.StorageNetwork;
import com.itmecasey.barelystorage.Tier;
import com.itmecasey.barelystorage.block.RackBlockEntity;
import com.itmecasey.barelystorage.item.CartridgeItem;
import com.itmecasey.barelystorage.machine.Machine;
import com.itmecasey.barelystorage.pipe.MachinePart;
import com.itmecasey.barelystorage.pipe.StoragePipeBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Times a large network at server start when {@code BARELYSTORAGE_BENCH} is set: 1600 pipes, 8 racks with 64 full drives, 40 Storage
 * Buses on chests, 20 Import and 20 Export Buses and an open terminal. Prints {@code BENCH <what> <microseconds>} lines.
 */
public final class Benchmark {
    private static final Logger LOGGER = LoggerFactory.getLogger("BarelyStorage");
    private static final int SIZE = 40;

    private Benchmark() {
    }

    public static boolean requested() {
        return System.getenv("BARELYSTORAGE_BENCH") != null && Dev.ENABLED;
    }

    public static void run(MinecraftServer server) {
        ServerLevel level = server.overworld();
        BlockPos start = new BlockPos(0, 200, 0);
        for (BlockPos pos : BlockPos.betweenClosed(start, start.offset(SIZE - 1, 1, SIZE - 1))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS);
        }
        for (BlockPos pos : BlockPos.betweenClosed(start, start.offset(SIZE - 1, 0, SIZE - 1))) {
            level.setBlock(pos, ModContent.blocks().get(ModContent.PIPE).defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        List<RackBlockEntity> racks = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            BlockPos pos = start.offset(i * 5, 1, 0);
            level.setBlock(pos, ModContent.blocks().get("server_rack").defaultBlockState(), Block.UPDATE_CLIENTS);
            RackBlockEntity rack = (RackBlockEntity) level.getBlockEntity(pos);
            for (int d = 0; d < 8; d++) {
                ItemStack drive = new ItemStack(ModContent.item("cartridge_gold"));
                Cartridge contents = new Cartridge(Tier.GOLD);
                for (int t = 0; t < 60; t++) {
                    contents.insert(new ItemKey("minecraft:stone", "{\"minecraft:custom_name\":\"Item " + (i * 480 + d * 60 + t) + "\"}"), 1000, false);
                }
                contents.insert(ItemKey.of("minecraft:cobblestone"), 1000, false);
                CartridgeItem.write(drive, contents);
                rack.drives.setItem(d, drive);
            }
            rack.setEnergy(rack.maxEnergy());
            racks.add(rack);
        }
        List<Machine> machines = new ArrayList<>();
        for (int i = 0; i < 80; i++) {
            BlockPos pipe = start.offset(i % 20 * 2, 0, 5 + i / 20 * 5);
            BlockPos chestAt = pipe.above();
            level.setBlock(chestAt, Blocks.CHEST.defaultBlockState(), Block.UPDATE_CLIENTS);
            ChestBlockEntity chest = (ChestBlockEntity) level.getBlockEntity(chestAt);
            String part = i < 40 ? "storage_bus" : i < 60 ? "import_node" : "export_node";
            for (int s = 0; i < 40 && s < 27; s++) {
                ItemStack stack = new ItemStack(Items.DIRT, 64);
                if (s % 3 == 0) {
                    stack.set(DataComponents.CUSTOM_NAME, Component.literal("Dirt " + i + " " + s));
                }
                chest.setItem(s, stack);
            }
            MachinePart made = (MachinePart) ModContent.part(part).create();
            ((StoragePipeBlockEntity) level.getBlockEntity(pipe)).parts().add(Direction.UP, made);
            if (i >= 60) {
                made.machine().filter.setItem(0, new ItemStack(Items.COBBLESTONE));
            }
            machines.add(made.machine());
        }
        for (RackBlockEntity rack : racks) {
            RackBlockEntity.serverTick(level, rack.getBlockPos(), rack.getBlockState(), rack);
        }
        BlockPos at = start.offset(20, 0, 20);
        ItemKey cobble = ItemKey.of("minecraft:cobblestone");
        LOGGER.info("BENCH network: {} racks, {} buses, {} kinds, {} cobblestone", net(level, at).racks.size(), net(level, at).buses.size(),
                net(level, at).pool().view().size(), net(level, at).pool().count(cobble));
        time("walk after a change", 40, i -> {
            StorageNetwork.changed(level, at);
            net(level, at);
        });
        time("find", 400, i -> net(level, at));
        time("list everything", 100, i -> net(level, at).pool().view().size());
        time("count one item", 400, i -> net(level, at).pool().count(cobble));
        time("insert and take 64", 400, i -> {
            net(level, at).insert(new ItemStack(Items.COBBLESTONE, 64));
            net(level, at).extract(cobble, 64);
        });
        time("one tick of racks and buses", 200, i -> {
            tickWorld(level);
            for (RackBlockEntity rack : racks) {
                rack.setEnergy(rack.maxEnergy());
                RackBlockEntity.serverTick(level, rack.getBlockPos(), rack.getBlockState(), rack);
            }
            machines.forEach(Machine::tick);
        });
        BenchTerminal.run(level, at);
        LOGGER.info("BENCH DONE");
    }

    /** Moves the game clock, so what is done once a tick is done again. */
    static void tickWorld(ServerLevel level) {
        ((net.minecraft.world.level.storage.ServerLevelData) level.getLevelData()).setGameTime(level.getGameTime() + 1);
    }

    private static StorageNetwork net(ServerLevel level, BlockPos at) {
        return StorageNetwork.find(level, at);
    }

    static void time(String what, int times, IntConsumer run) {
        for (int i = 0; i < times / 4; i++) {
            run.accept(i);
        }
        long from = System.nanoTime();
        for (int i = 0; i < times; i++) {
            run.accept(i);
        }
        LOGGER.info(String.format(Locale.ROOT, "BENCH %s: %.1f us", what, (System.nanoTime() - from) / 1000.0 / times));
    }
}
