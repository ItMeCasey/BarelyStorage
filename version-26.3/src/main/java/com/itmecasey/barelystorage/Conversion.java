package com.itmecasey.barelystorage;

import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.barelycore.api.pipe.SidePart;
import com.itmecasey.barelycore.api.pipe.SidePartHost;
import com.itmecasey.barelystorage.block.AssemblerBlockEntity;
import com.itmecasey.barelystorage.block.NodeBlock;
import com.itmecasey.barelystorage.block.NodeBlockEntity;
import com.itmecasey.barelystorage.block.TerminalBlock;
import com.itmecasey.barelystorage.machine.InterfaceMachine;
import com.itmecasey.barelystorage.machine.Machine;
import com.itmecasey.barelystorage.machine.MachineKind;
import com.itmecasey.barelystorage.pipe.MachinePart;
import com.itmecasey.barelystorage.pipe.StoragePipeBlock;
import com.itmecasey.barelystorage.pipe.StoragePipeBlockEntity;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import org.slf4j.Logger;

/**
 * Turns the blocks of older versions into pipes with parts, in place, once their chunk and the blocks around them are loaded. Each
 * new part is written and compared with the old block before the old block goes; one that does not match stays and keeps working.
 * What was done is written to {@code barelystorage/migration.log} in the world folder.
 */
public final class Conversion {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<ServerLevel, Set<BlockPos>> WAITING = new WeakHashMap<>();
    /** Blocks that stay as they are until the game restarts. */
    private static final Map<ServerLevel, Set<BlockPos>> LEFT = new WeakHashMap<>();
    private static final List<String> REPORT = new ArrayList<>();

    private Conversion() {
    }

    static void init() {
        BarelyCoreEvents.chunkLoaded(Conversion::scan);
        BarelyCoreEvents.serverTick(Conversion::tick);
    }

    /** Converts the block at {@code pos} on the next tick its surroundings are loaded. */
    public static void queue(ServerLevel level, BlockPos pos) {
        if (!LEFT.getOrDefault(level, Set.of()).contains(pos)) {
            WAITING.computeIfAbsent(level, l -> new LinkedHashSet<>()).add(pos.immutable());
        }
    }

    private static boolean old(BlockState state) {
        return state.getBlock() instanceof NodeBlock || state.getBlock() instanceof TerminalBlock;
    }

    /** Looks for old blocks in a chunk, and for pipes that were saved before they had a block entity. */
    private static void scan(ServerLevel level, LevelChunk chunk) {
        boolean network = false;
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            if (sections[i].hasOnlyAir() || !sections[i].maybeHas(state -> state.getBlock() instanceof NetNode || state.getBlock() instanceof StoragePipeBlock)) {
                continue;
            }
            network = true;
            int bottom = level.getSectionYFromSectionIndex(i) << 4;
            for (int at = 0; at < 4096; at++) {
                int x = at & 15;
                int y = at >> 8;
                int z = at >> 4 & 15;
                BlockState state = sections[i].getBlockState(x, y, z);
                if (old(state) || state.getBlock() instanceof StoragePipeBlock) {
                    BlockPos pos = new BlockPos(chunk.getPos().getMinBlockX() + x, bottom + y, chunk.getPos().getMinBlockZ() + z);
                    if (old(state) || chunk.getBlockEntity(pos) == null) {
                        queue(level, pos);
                    }
                }
            }
        }
        if (network) {
            StorageNetwork.invalidate();
        }
    }

    private static void tick(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            Set<BlockPos> waiting = WAITING.get(level);
            if (waiting == null || waiting.isEmpty()) {
                continue;
            }
            for (BlockPos pos : List.copyOf(waiting)) {
                if (!level.isLoaded(pos)) {
                    // It is found again when its chunk loads.
                    waiting.remove(pos);
                } else if (surrounded(level, pos)) {
                    waiting.remove(pos);
                    convert(level, pos);
                }
            }
        }
        report(server);
    }

    private static boolean surrounded(ServerLevel level, BlockPos pos) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (!level.isLoaded(pos.relative(side))) {
                return false;
            }
        }
        return true;
    }

    private static void convert(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof NodeBlock && level.getBlockEntity(pos) instanceof NodeBlockEntity node) {
            Direction side = state.getValue(NodeBlock.FACING);
            CompoundTag before = save(level, node.machine());
            MachinePart part = (MachinePart) ModContent.part(node.kind().id()).create();
            part.machine().load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), before));
            if (!save(level, part.machine()).equals(before)) {
                LEFT.computeIfAbsent(level, l -> new LinkedHashSet<>()).add(pos);
                note(level, pos, node.kind().id() + " left as it is: its contents did not read back the same");
                return;
            }
            node.moved();
            if (place(level, pos, side, part)) {
                part.machine().sortCards();
                note(level, pos, node.kind().id() + " is now a part on the " + side + " side of a Storage Pipe"
                        + (part.machine().returned().isEmpty() ? "" : "; cards for the network's storage: " + part.machine().returned()));
            }
        } else if (state.getBlock() instanceof TerminalBlock terminal) {
            Direction side = state.getValue(TerminalBlock.FACING);
            if (place(level, pos, side, ModContent.part(terminal.kind().id()).create())) {
                note(level, pos, terminal.kind().id() + " is now a part on the " + side + " side of a Storage Pipe");
            }
        } else if (level.getBlockEntity(pos) instanceof StoragePipeBlockEntity pipe) {
            // Asking for it made it: older versions saved the pipe as a plain block.
            pipe.setChanged();
        }
    }

    private static boolean place(ServerLevel level, BlockPos pos, Direction side, SidePart part) {
        level.setBlock(pos, ModContent.blocks().get(ModContent.PIPE).defaultBlockState(), Block.UPDATE_ALL);
        if (level.getBlockEntity(pos) instanceof StoragePipeBlockEntity pipe) {
            pipe.parts().add(side, part);
            return true;
        }
        // Cannot happen unless another mod refuses the block. Nothing may be lost even then.
        part.contents(stack -> Block.popResource(level, pos, stack));
        Block.popResource(level, pos, part.item());
        note(level, pos, part.type().id() + " could not be placed and was dropped");
        return false;
    }

    private static CompoundTag save(ServerLevel level, Machine machine) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        machine.save(output);
        return output.buildResult();
    }

    /**
     * Gives an Assembler of an older version an Interface to work for: one it touches, or a new one on a pipe beside it. It stays as it
     * is while there is no pipe, and when it is what holds two halves of a network together.
     */
    public static void assembler(ServerLevel level, AssemblerBlockEntity assembler) {
        BlockPos pos = assembler.getBlockPos();
        if (!surrounded(level, pos)) {
            return;
        }
        InterfaceMachine feeder = assembler.feeder();
        SidePartHost pipe = null;
        Direction side = null;
        for (Direction d : Direction.values()) {
            if (feeder == null && pipe == null && level.getBlockEntity(pos.relative(d)) instanceof SidePartHost host
                    && host.takesPart(ModContent.part(MachineKind.INTERFACE.id()), d.getOpposite())) {
                pipe = host;
                side = d.getOpposite();
            }
        }
        if (feeder == null && pipe == null || holdsTogether(level, pos, feeder == null ? pos.relative(side.getOpposite()) : feeder.site().pos())) {
            return;
        }
        if (feeder != null) {
            if (assembler.handOver(feeder)) {
                note(level, pos, "assembler works for the Interface beside it now");
            }
            return;
        }
        MachinePart part = (MachinePart) ModContent.part(MachineKind.INTERFACE.id()).create();
        pipe.parts().add(side, part);
        assembler.handOver((InterfaceMachine) part.machine());
        note(level, pos, "assembler works for a new Interface on the pipe beside it, which has its patterns and Capacity cards");
    }

    /** Whether some neighbor is joined to {@code home} only through the block at {@code pos}. */
    private static boolean holdsTogether(ServerLevel level, BlockPos pos, BlockPos home) {
        long self = pos.asLong();
        Set<Long> rest = NetGraph.component(home.asLong(), at -> java.util.Arrays.stream(StorageNetwork.neighbors(level, BlockPos.of(at)))
                .filter(next -> next != self).toArray(), StorageNetwork.LIMIT);
        for (long neighbor : StorageNetwork.neighbors(level, pos)) {
            if (!rest.contains(neighbor)) {
                return true;
            }
        }
        return false;
    }

    private static void note(ServerLevel level, BlockPos pos, String what) {
        REPORT.add(level.dimension().identifier() + " " + pos.toShortString() + ": " + what);
    }

    private static void report(MinecraftServer server) {
        if (REPORT.isEmpty()) {
            return;
        }
        Path file = server.getWorldPath(LevelResource.ROOT).resolve("barelystorage").resolve("migration.log");
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, REPORT, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            LOGGER.warn("[BarelyStorage] Could not write {}", file, e);
            REPORT.forEach(line -> LOGGER.info("[BarelyStorage] {}", line));
        }
        REPORT.clear();
    }
}
