package com.itmecasey.bsworldmaker;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.barelycore.api.pipe.SidePart;
import com.itmecasey.barelycore.api.pipe.SidePartHost;
import com.itmecasey.barelystorage.ItemKey;
import com.itmecasey.barelystorage.Keys;
import com.itmecasey.barelystorage.Pattern;
import com.itmecasey.barelystorage.StorageNetwork;
import com.itmecasey.barelystorage.block.AssemblerBlockEntity;
import com.itmecasey.barelystorage.block.NodeBlock;
import com.itmecasey.barelystorage.block.RackBlockEntity;
import com.itmecasey.barelystorage.block.TerminalBlock;
import com.itmecasey.barelystorage.item.CartridgeItem;
import com.itmecasey.barelystorage.machine.AssemblerMachine;
import com.itmecasey.barelystorage.machine.InterfaceMachine;
import com.itmecasey.barelystorage.machine.Machine;
import com.itmecasey.barelystorage.pipe.MachinePart;
import com.itmecasey.barelystorage.pipe.TerminalPart;
import com.itmecasey.barelystorage.pipe.StoragePipeBlock;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Opens a world of a released version with the build under test and counts everything in it. The networks are kept without power
 * while the old blocks are converted, so nothing but the conversion moves items; then they get it back and finish their crafts. The
 * second start reads the converted world again. Run by {@code make_worlds.py --check}; never part of the mod.
 */
public final class WorldChecker {
    private static final Logger LOGGER = LoggerFactory.getLogger("WorldMaker");
    private static final List<BlockPos> PLACED = new ArrayList<>();
    private static JsonObject saved;
    private static ServerLevel level;
    private static final int LIMIT = 40000;
    private static int ticks = -1;
    private static boolean counted;
    private static int failures;
    private static Map<String, Long> before;

    private WorldChecker() {
    }

    private static Path file(MinecraftServer server, String name) {
        return server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve(name);
    }

    public static void started(MinecraftServer server) {
        level = server.overworld();
        try {
            saved = JsonParser.parseString(Files.readString(file(server, "migration_manifest.json"))).getAsJsonObject();
            for (int cx = -1; cx <= 5; cx++) {
                for (int cz = -1; cz <= 5; cz++) {
                    level.setChunkForced(cx, cz, true);
                }
            }
            for (var one : saved.getAsJsonArray("blocks")) {
                PLACED.add(pos(one.getAsJsonObject()));
                level.getChunkAt(PLACED.getLast());
            }
            if (Files.exists(file(server, "checked.txt"))) {
                compare("second start", read(Files.readString(file(server, "checked.txt"))), totals());
                finish(server);
                return;
            }
            for (var one : saved.getAsJsonArray("blocks")) {
                JsonObject block = one.getAsJsonObject();
                if (level.getBlockEntity(pos(block)) instanceof RackBlockEntity rack) {
                    check(rack.energy() == block.get("energy").getAsInt() && rack.scheduler().jobs().size() == block.get("jobs").getAsInt(), "rack at " + pos(block) + " lost its power or its jobs");
                    rack.setEnergy(0);
                }
            }
            before = expected();
            server.tickRateManager().requestGameToSprint(LIMIT);
            ticks = 0;
        } catch (Exception e) {
            LOGGER.error("WORLDMAKER FAIL check", e);
            server.halt(false);
        }
    }

    public static void tick(MinecraftServer server) {
        if (ticks < 0) {
            return;
        }
        ticks++;
        try {
            if (!counted && (ticks < 60 || ticks < 2000 && working())) {
                return;
            }
            RackBlockEntity main = (RackBlockEntity) level.getBlockEntity(new BlockPos(4, 100, 4));
            if (!counted) {
                counted = true;
                compare("conversion", smelted(before), smelted(totals()));
                converted();
                // The world has less coal than its queued crafts need.
                ((Container) level.getBlockEntity(new BlockPos(8, 100, 4))).setItem(1, new ItemStack(Items.COAL, 64));
                for (BlockPos p : PLACED) {
                    if (level.getBlockEntity(p) instanceof RackBlockEntity rack) {
                        rack.setEnergy(rack.maxEnergy());
                    }
                }
                return;
            }
            RackBlockEntity leader = StorageNetwork.find(level, main.getBlockPos()).leader();
            if (leader == null || !leader.scheduler().jobs().isEmpty()) {
                if (ticks < LIMIT) {
                    if (leader != null) {
                        for (BlockPos p : PLACED) {
                            if (level.getBlockEntity(p) instanceof RackBlockEntity rack) {
                                rack.setEnergy(rack.maxEnergy());
                            }
                        }
                    }
                    return;
                }
                check(false, "the saved crafts did not finish: " + (leader == null ? "offline" : leader.scheduler().save()));
            }
            ticks = -1;
            StorageNetwork net = StorageNetwork.find(level, main.getBlockPos());
            check(net.pool().count(Keys.of(new ItemStack(Items.SHIELD), level.registryAccess())) >= 64, "the 64 shields are not in storage");
            LOGGER.info("WORLDMAKER crafts finished, racks={} buses={} interfaces={} fed assemblers={} old ones={}", net.racks.size(), net.buses.size(), net.interfaces.size(),
                    net.fed.size(), net.assemblers.size());
            Map<String, Long> now = totals();
            // Everything the crafts do not touch is still there, the cards that went to storage included.
            Map<String, Long> kept = new TreeMap<>(smelted(before));
            Map<String, Long> have = new TreeMap<>(smelted(now));
            for (String used : List.of("minecraft:oak_log", "minecraft:oak_planks", "minecraft:stick", "minecraft:shield", "iron", "minecraft:coal")) {
                kept.remove(used);
                have.remove(used);
            }
            compare("crafting", kept, have);
            for (BlockPos p : PLACED) {
                for (Machine machine : machines(p)) {
                    check(machine.returned().isEmpty() || !StorageNetwork.find(level, p).online(), "cards still wait at " + p);
                }
            }
            for (BlockPos p : PLACED) {
                level.getChunkAt(p).markUnsaved();
            }
            StringBuilder text = new StringBuilder();
            now.forEach((key, count) -> text.append(count).append('\t').append(key.replace("\n", "\\n")).append('\n'));
            Files.writeString(file(server, "checked.txt"), text);
            finish(server);
        } catch (Exception e) {
            LOGGER.error("WORLDMAKER FAIL check", e);
            ticks = -1;
            server.halt(false);
        }
    }

    /** Whether an Assembler still works on a run it started before the update. */
    private static boolean working() {
        for (BlockPos p : PLACED) {
            if (level.getBlockEntity(p) instanceof AssemblerBlockEntity assembler && assembler.busy() && assembler.ticksLeft() > 0) {
                return true;
            }
        }
        return false;
    }

    private static void finish(MinecraftServer server) {
        LOGGER.info("WORLDMAKER {} blocks={}", failures == 0 ? "VERIFIED" : "FAIL check", PLACED.size());
        server.halt(false);
    }

    private static void check(boolean ok, String what) {
        if (!ok) {
            failures++;
            LOGGER.error("WORLDMAKER DIFFERENT {}", what);
        }
    }

    private static Map<String, Long> read(String text) {
        Map<String, Long> map = new TreeMap<>();
        text.lines().forEach(line -> map.put(line.substring(line.indexOf('\t') + 1).replace("\\n", "\n"), Long.parseLong(line.substring(0, line.indexOf('\t')))));
        return map;
    }

    private static void compare(String when, Map<String, Long> was, Map<String, Long> is) {
        Map<String, Long> all = new TreeMap<>(was);
        is.forEach(all::putIfAbsent);
        int wrong = 0;
        for (String key : all.keySet()) {
            long a = was.getOrDefault(key, 0L);
            long b = is.getOrDefault(key, 0L);
            if (a != b) {
                wrong++;
                check(false, when + ": " + a + " became " + b + " of " + key);
            }
        }
        LOGGER.info("WORLDMAKER {}: {} kinds of item counted, {} different", when, all.size(), wrong);
    }

    private static BlockPos pos(JsonObject block) {
        String[] p = block.get("pos").getAsString().split(" ");
        return new BlockPos(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]));
    }

    /** What the manifest counted, plus the results of the runs an Assembler had started. */
    private static Map<String, Long> expected() throws Exception {
        Map<String, Long> all = new TreeMap<>();
        saved.getAsJsonObject("totals").entrySet().forEach(e -> all.put(e.getKey(), e.getValue().getAsLong()));
        for (var one : saved.getAsJsonArray("blocks")) {
            JsonObject block = one.getAsJsonObject();
            if (block.get("block").getAsString().equals("barelystorage:assembler")) {
                CompoundTag tag = TagParser.parseCompoundFully(block.get("nbt").getAsString());
                String current = tag.getStringOr("current", "");
                if (!current.isEmpty() && tag.getIntOr("ticks", 0) > 0) {
                    int runs = tag.getIntOr("runs", 0);
                    Pattern.decode(current).outputs().forEach(out -> all.merge(out.key().encode(), (long) out.count() * runs, Long::sum));
                }
            }
        }
        return all;
    }

    /** The furnace keeps working without the network, so raw iron and ingots count as one, and its fuel is left out. */
    private static Map<String, Long> smelted(Map<String, Long> from) {
        Map<String, Long> all = new TreeMap<>(from);
        long iron = 0;
        for (String key : List.of("minecraft:raw_iron", "minecraft:iron_ingot")) {
            Long count = all.remove(key);
            iron += count == null ? 0 : count;
        }
        all.put("iron", iron);
        all.remove("minecraft:coal");
        return all;
    }

    private static List<Machine> machines(BlockPos p) {
        List<Machine> found = new ArrayList<>();
        BlockEntity be = level.getBlockEntity(p);
        if (be instanceof SidePartHost pipe) {
            for (SidePart part : pipe.parts().all()) {
                if (part instanceof MachinePart machine) {
                    found.add(machine.machine());
                }
            }
        } else if (be instanceof AssemblerBlockEntity assembler) {
            found.add(assembler.machine());
        }
        return found;
    }

    private static Map<String, Long> totals() {
        Map<String, Long> all = new TreeMap<>();
        for (BlockPos p : PLACED) {
            BlockEntity be = level.getBlockEntity(p);
            if (be instanceof RackBlockEntity rack) {
                count(rack.drives, all);
                count(rack.blades, all);
            }
            if (be instanceof Container container) {
                count(container, all);
            }
            if (be instanceof AssemblerBlockEntity assembler && assembler.ticksLeft() == 0) {
                assembler.unfinished().forEach(stack -> all.merge(stack.key().encode(), (long) stack.count(), Long::sum));
            }
            for (Machine machine : machines(p)) {
                count(machine.upgrades, all);
                machine.returned().forEach(stack -> count(stack, all));
                if (machine instanceof InterfaceMachine feeder) {
                    count(feeder.buffer, all);
                    count(feeder.patterns, all);
                } else if (machine instanceof AssemblerMachine old) {
                    count(old.patterns, all);
                }
            }
        }
        for (var entity : level.getAllEntities()) {
            if (entity instanceof ItemEntity item) {
                check(false, "on the ground: " + item.getItem());
            }
        }
        return all;
    }

    private static void count(Container container, Map<String, Long> all) {
        for (int i = 0; i < container.getContainerSize(); i++) {
            count(container.getItem(i), all);
        }
    }

    private static void count(ItemStack stack, Map<String, Long> all) {
        if (stack.isEmpty()) {
            return;
        }
        if (stack.getItem() instanceof CartridgeItem c) {
            all.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), 1L, Long::sum);
            CartridgeItem.read(stack, c.tier()).view().forEach((ItemKey k, Long n) -> all.merge(k.encode(), n, Long::sum));
        } else {
            all.merge(Keys.of(stack, level.registryAccess()).encode(), (long) stack.getCount(), Long::sum);
        }
    }

    /** Every old block became a pipe with the right part on the side it faced, and kept its filter and priority. */
    private static void converted() throws Exception {
        int parts = 0;
        for (var one : saved.getAsJsonArray("blocks")) {
            JsonObject block = one.getAsJsonObject();
            BlockPos p = pos(block);
            String id = block.get("block").getAsString().substring(block.get("block").getAsString().indexOf(':') + 1);
            BlockState state = level.getBlockState(p);
            check(!(state.getBlock() instanceof NodeBlock) && !(state.getBlock() instanceof TerminalBlock), "still an old block: " + id + " at " + p);
            if (id.equals("rack_bus_cable")) {
                check(state.getBlock() instanceof StoragePipeBlock && level.getBlockEntity(p) instanceof SidePartHost, "no pipe at " + p);
            }
            if (!id.endsWith("_node") && !id.endsWith("_terminal") && !id.equals("storage_bus")) {
                continue;
            }
            String facing = block.getAsJsonObject("state").get("facing").getAsString();
            SidePart part = level.getBlockEntity(p) instanceof SidePartHost pipe ? pipe.parts().get(net.minecraft.core.Direction.byName(facing)) : null;
            check(part != null && (part instanceof TerminalPart terminal ? terminal.tab().terminal().equals(id) && terminal.tab().in(terminal.modules()) : part.type().id().getPath().equals(id)), id + " at " + p + " has no part on its " + facing + " side");
            parts++;
            if (part instanceof MachinePart machine) {
                CompoundTag was = TagParser.parseCompoundFully(block.get("nbt").getAsString());
                long filters = was.getListOrEmpty("filter").size();
                long has = 0;
                for (int i = 0; i < machine.machine().filter.getContainerSize(); i++) {
                    has += machine.machine().filter.getItem(i).isEmpty() ? 0 : 1;
                }
                check(filters == has, id + " at " + p + " has " + has + " filter items, not " + filters);
                if (machine.machine() instanceof com.itmecasey.barelystorage.machine.BusMachine bus) {
                    check(bus.priority() == com.itmecasey.barelystorage.Priority.fromOld(was.getIntOr("priority", 1)), "priority changed at " + p);
                }
            }
        }
        LOGGER.info("WORLDMAKER conversion: {} parts in place", parts);
    }
}
