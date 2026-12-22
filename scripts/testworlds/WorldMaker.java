package com.itmecasey.bsworldmaker;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.itmecasey.barelystorage.Cartridge;
import com.itmecasey.barelystorage.ItemKey;
import com.itmecasey.barelystorage.Keys;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.Pattern;
import com.itmecasey.barelystorage.Settings;
import com.itmecasey.barelystorage.StorageNetwork;
import com.itmecasey.barelystorage.block.AssemblerBlockEntity;
import com.itmecasey.barelystorage.block.InterfaceNodeBlockEntity;
import com.itmecasey.barelystorage.block.RackBlockEntity;
import com.itmecasey.barelystorage.block.StorageBusBlockEntity;
import com.itmecasey.barelystorage.block.UpgradeableBlockEntity;
import com.itmecasey.barelystorage.item.CartridgeItem;
import com.itmecasey.barelystorage.item.PatternItem;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Builds the test world for the migration test, with a released BarelyStorage jar doing all the saving. It places every block, fills
 * drives, cards, filters and patterns, starts crafts, waits until they are half done, writes {@code migration_manifest.json} into the
 * world folder in the same tick and stops the server. Run by {@code make_worlds.py}; never part of the mod.
 */
public final class WorldMaker {
    private static final Logger LOGGER = LoggerFactory.getLogger("WorldMaker");
    private static final int Y = 100;
    private static final String[] NODES = {"storage_bus", "interface_node", "import_node", "export_node"};
    private static final String[] TERMINALS = {"storage_terminal", "crafting_terminal", "pattern_terminal", "queue_terminal"};
    private static final List<BlockPos> PLACED = new ArrayList<>();
    private static ServerLevel level;
    private static BlockPos main;
    private static int ticks = -1;

    private WorldMaker() {
    }

    public static void started(MinecraftServer server) {
        level = server.overworld();
        for (int cx = -1; cx <= 5; cx++) {
            for (int cz = -1; cz <= 5; cz++) {
                level.setChunkForced(cx, cz, true);
            }
        }
        if (System.getenv("BSWM_VERIFY") != null) {
            verify(server);
            server.halt(false);
            return;
        }
        try {
            mainNetwork();
            longNetwork();
            unpowered();
            facings();
            chests();
            ticks = 0;
        } catch (RuntimeException e) {
            LOGGER.error("WORLDMAKER FAIL while building", e);
            server.halt(false);
        }
    }

    public static void tick(MinecraftServer server) {
        if (ticks < 0) {
            return;
        }
        ticks++;
        if (ticks == 5) {
            // One job at a time runs: this one needs the assembler and the furnace together, the others wait in the queue.
            order(Items.SHIELD, 64);
            order(Items.OAK_PLANKS, 2000);
            order(Items.IRON_INGOT, 40);
            order(Items.STICK, 64);
        }
        if (ticks < 30) {
            return;
        }
        RackBlockEntity rack = StorageNetwork.find(level, main).leader();
        boolean assembling = assemblerBusy();
        boolean smelting = level.getBlockEntity(main.offset(4, 0, 0)) instanceof Container c && !c.getItem(0).isEmpty();
        boolean ready = rack != null && rack.scheduler().jobs().size() == 4 && assembling && smelting;
        if (!ready && ticks < 900) {
            return;
        }
        ticks = -1;
        try {
            if (!ready) {
                throw new IllegalStateException("no half done craft: assembling=" + assembling + " smelting=" + smelting + " queue="
                        + (rack == null ? "offline" : rack.scheduler().save()));
            }
            manifest(server);
        } catch (IOException | RuntimeException e) {
            LOGGER.error("WORLDMAKER FAIL", e);
        }
        server.halt(false);
    }

    private static boolean assemblerBusy() {
        for (BlockPos p : PLACED) {
            if (level.getBlockEntity(p) instanceof AssemblerBlockEntity a && a.saveWithoutMetadata(level.registryAccess()).contains("current")) {
                return true;
            }
        }
        return false;
    }

    private static void order(Item item, int count) {
        var plan = StorageNetwork.find(level, main).requestCraft(key(new ItemStack(item)), count);
        if (!plan.ok()) {
            throw new IllegalStateException("craft of " + count + " " + item + " refused: " + plan.message);
        }
    }

    // ---- the world

    /** One network with everything: two racks, every drive and blade, all nodes, terminals and both kinds of assembler, mid craft. */
    private static void mainNetwork() {
        main = new BlockPos(4, Y, 4);
        RackBlockEntity a = rack(main);
        RackBlockEntity b = rack(main.north());
        cable(main.offset(1, 0, 0), main.offset(1, 3, 0));
        cable(main.offset(1, 3, 0), main.offset(1, 3, 24));
        a.blades.setItem(0, new ItemStack(ModContent.item("quantum_core")));
        a.blades.setItem(1, new ItemStack(ModContent.item("ram_blade")));
        a.blades.setItem(2, new ItemStack(ModContent.item("basic_core")));
        b.blades.setItem(3, new ItemStack(ModContent.item("quantum_core")));
        // Full by count, full by types, almost full with counts past 100 million, mixed with special items, and empty.
        a.drives.setItem(0, drive("iron", Map.of(new ItemStack(Items.COBBLESTONE), 8192L)));
        Map<ItemStack, Long> types = new LinkedHashMap<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (types.size() < 32 && item != Items.AIR && item != Items.OAK_LOG && item != Items.RAW_IRON && item != Items.OAK_PLANKS) {
                types.put(new ItemStack(item), 3L + types.size());
            }
        }
        a.drives.setItem(1, drive("steel", types));
        a.drives.setItem(2, drive("quantum", Map.of(new ItemStack(Items.STONE), 134_000_000L, new ItemStack(Items.DIRT), 1L)));
        a.drives.setItem(3, drive("obsidian", specials()));
        Map<ItemStack, Long> supplies = new LinkedHashMap<>();
        supplies.put(new ItemStack(Items.OAK_LOG), 5000L);
        supplies.put(new ItemStack(Items.RAW_IRON), 700L);
        a.drives.setItem(5, drive("gold", supplies));
        b.drives.setItem(0, new ItemStack(ModContent.item("cartridge_gold")));
        b.drives.setItem(7, drive("iron", Map.of(new ItemStack(Items.EMERALD), 77L)));
        a.setEnergy(a.maxEnergy());
        b.setEnergy(b.maxEnergy() / 3);

        // A furnace with an Interface above and an Import Node below, all on the cable at x+1.
        BlockPos furnace = main.offset(4, 0, 0);
        put(furnace, Blocks.FURNACE.defaultBlockState());
        cable(main.offset(1, 1, 0), main.offset(3, 1, 0));
        ((Container) level.getBlockEntity(furnace)).setItem(1, new ItemStack(Items.COAL, 12));
        InterfaceNodeBlockEntity feed = (InterfaceNodeBlockEntity) node(furnace.above(), "interface_node", Direction.DOWN);
        feed.patterns.setItem(0, pattern(Pattern.Kind.PROCESSING, new ItemStack(Items.IRON_INGOT), new ItemStack(Items.RAW_IRON)));
        cable(main.offset(1, -1, 0), main.offset(3, -1, 0));
        node(furnace.below(), "import_node", Direction.UP);

        // One assembler on the cable, one that touches only the rack.
        AssemblerBlockEntity asm = assembler(main.offset(1, 3, 3).east());
        asm.patterns.setItem(0, pattern(Pattern.Kind.CRAFTING, new ItemStack(Items.OAK_PLANKS, 4), new ItemStack(Items.OAK_LOG)));
        asm.patterns.setItem(4, pattern(Pattern.Kind.CRAFTING, new ItemStack(Items.STICK, 4), new ItemStack(Items.OAK_PLANKS, 2)));
        asm.patterns.setItem(8, pattern(Pattern.Kind.CRAFTING, new ItemStack(Items.SHIELD), new ItemStack(Items.OAK_PLANKS, 6), new ItemStack(Items.IRON_INGOT)));
        cards(asm, "capacity", "efficiency", "capacity", null);
        asm.patterns.setItem(20, pattern(Pattern.Kind.CRAFTING, new ItemStack(Items.TORCH, 4), new ItemStack(Items.COAL), new ItemStack(Items.STICK)));
        AssemblerBlockEntity lone = assembler(main.west());
        lone.patterns.setItem(0, pattern(Pattern.Kind.CRAFTING, new ItemStack(Items.CHEST), new ItemStack(Items.OAK_PLANKS, 8)));
        cards(lone, "efficiency", "efficiency", null, "speed");

        // Storage Bus, Export Node and a second Interface with full settings, each on its own container.
        for (int i = 0; i < 3; i++) {
            BlockPos chest = main.offset(3, 3, 7 + i * 3);
            put(chest, Blocks.CHEST.defaultBlockState());
            Container inside = (Container) level.getBlockEntity(chest);
            inside.setItem(4, new ItemStack(Items.DIAMOND, 11 + i));
            StorageBusBlockEntity bus = (StorageBusBlockEntity) node(chest.west(), "storage_bus", Direction.EAST);
            for (int k = 0; k < i; k++) {
                bus.cyclePriority();
            }
            cards(bus, "filter", i == 1 ? "filter" : null, null, "speed");
            bus.filter.setItem(0, new ItemStack(Items.DIAMOND));
            bus.filter.setItem(10, named(new ItemStack(Items.PAPER), "Filter row two"));
        }
        BlockPos barrel = main.offset(3, 3, 17);
        put(barrel, Blocks.BARREL.defaultBlockState());
        UpgradeableBlockEntity export = (UpgradeableBlockEntity) node(barrel.west(), "export_node", Direction.EAST);
        export.filter.setItem(2, new ItemStack(Items.EMERALD));
        cards(export, "speed", "speed", "speed", "filter");
        put(main.offset(3, 3, 20), Blocks.OBSIDIAN.defaultBlockState());
        InterfaceNodeBlockEntity stuck = (InterfaceNodeBlockEntity) node(main.offset(2, 3, 20), "interface_node", Direction.EAST);
        stuck.buffer.setItem(0, new ItemStack(Items.GOLD_INGOT, 9));
        stuck.buffer.setItem(1, special(Items.NETHERITE_PICKAXE, "Stuck in the Interface"));
        stuck.patterns.setItem(1, pattern(Pattern.Kind.PROCESSING, new ItemStack(Items.GLASS), new ItemStack(Items.SAND)));
        stuck.patterns.setItem(12, pattern(Pattern.Kind.PROCESSING, new ItemStack(Items.BRICK), new ItemStack(Items.CLAY_BALL)));
        cards(stuck, "capacity", "speed", "efficiency", "filter");
        for (int i = 0; i < 4; i++) {
            put(main.offset(0, 3, 7 + i * 2), block(TERMINALS[i]));
        }
    }

    /** A second network whose cable crosses three chunk borders. */
    private static void longNetwork() {
        BlockPos p = new BlockPos(14, Y, 40);
        RackBlockEntity r = rack(p);
        r.drives.setItem(0, drive("steel", Map.of(new ItemStack(Items.REDSTONE), 4321L)));
        r.setEnergy(123_456);
        cable(p.east(), p.east(40));
        RackBlockEntity far = rack(p.east(41));
        far.drives.setItem(2, drive("gold", Map.of(new ItemStack(Items.LAPIS_LAZULI), 9999L)));
        far.setEnergy(1000);
        put(p.east(18).above(), block("storage_terminal"));
        put(p.east(33).south(2), Blocks.CHEST.defaultBlockState());
        node(p.east(33).south(), "storage_bus", Direction.SOUTH);
    }

    private static void unpowered() {
        RackBlockEntity r = rack(new BlockPos(30, Y, 6));
        r.drives.setItem(6, drive("obsidian", Map.of(new ItemStack(Items.QUARTZ), 1_234_567L)));
        r.blades.setItem(1, new ItemStack(ModContent.item("ram_blade")));
        put(new BlockPos(31, Y, 6), block("storage_terminal"));
    }

    /** Every block in every direction it can face, alone, with a card in each block that takes them. */
    private static void facings() {
        int row = 0;
        for (String name : ModContent.blocks().keySet()) {
            BlockState base = block(name);
            Property<?> facing = base.getProperties().stream().filter(q -> q.getName().equals("facing")).findFirst().orElse(null);
            int i = 0;
            for (Object value : facing == null ? List.<Object>of("") : facing.getPossibleValues()) {
                BlockPos p = new BlockPos(30 + i++ * 3, Y, 12 + row * 2);
                put(p, facing == null ? base : with(base, facing, value));
                if (level.getBlockEntity(p) instanceof UpgradeableBlockEntity u) {
                    cards(u, "speed", null, "filter", null);
                }
            }
            row++;
        }
    }

    /** Old items at rest: every item of the mod, filled drives, a filled drive in a shulker box, written patterns. */
    private static void chests() {
        BlockPos p = new BlockPos(56, Y, 6);
        put(p, Blocks.BARREL.defaultBlockState());
        put(p.above(), Blocks.BARREL.defaultBlockState());
        Container all = (Container) level.getBlockEntity(p);
        Container more = (Container) level.getBlockEntity(p.above());
        int i = 0;
        for (Item item : ModContent.items().values()) {
            ItemStack stack = new ItemStack(item);
            stack.setCount(Math.min(stack.getMaxStackSize(), 5 + i));
            (i < 27 ? all : more).setItem(i % 27, stack);
            i++;
        }
        more.setItem(20, drive("gold", Map.of(new ItemStack(Items.DIAMOND), 555L, special(Items.DIAMOND_SWORD, "In a drive in a barrel"), 2L)));
        ItemStack box = new ItemStack(Items.SHULKER_BOX);
        box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(drive("iron", Map.of(new ItemStack(Items.GOLD_NUGGET), 321L)), new ItemStack(ModContent.item("server_rack"), 3))));
        more.setItem(21, box);
        more.setItem(22, pattern(Pattern.Kind.CRAFTING, new ItemStack(Items.CRAFTING_TABLE), new ItemStack(Items.OAK_PLANKS, 4)));
        more.setItem(23, pattern(Pattern.Kind.PROCESSING, new ItemStack(Items.IRON_NUGGET, 9), new ItemStack(Items.IRON_INGOT), new ItemStack(Items.COAL)));
    }

    private static Map<ItemStack, Long> specials() {
        Map<ItemStack, Long> m = new LinkedHashMap<>();
        m.put(special(Items.DIAMOND_PICKAXE, "Old Faithful"), 1L);
        m.put(special(Items.BOW, "Name with \"quotes\" and \u00fcml\u00e4ute"), 3L);
        ItemStack worn = new ItemStack(Items.IRON_SHOVEL);
        worn.setDamageValue(17);
        m.put(worn, 2L);
        m.put(drive("iron", Map.of(new ItemStack(Items.APPLE), 42L)), 1L);
        ItemStack box = new ItemStack(Items.SHULKER_BOX);
        box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.TNT, 64), special(Items.ELYTRA, "Boxed"))));
        m.put(box, 1L);
        m.put(pattern(Pattern.Kind.CRAFTING, new ItemStack(Items.LADDER, 3), new ItemStack(Items.STICK, 7)), 4L);
        for (Item item : ModContent.items().values()) {
            m.put(new ItemStack(item), 6L);
        }
        return m;
    }

    // ---- helpers

    private static BlockState block(String name) {
        return ModContent.blocks().get(name).defaultBlockState();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BlockState with(BlockState state, Property property, Object value) {
        return state.setValue(property, (Comparable) value);
    }

    private static void put(BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 3);
        if (!PLACED.contains(pos)) {
            PLACED.add(pos.immutable());
        }
    }

    private static RackBlockEntity rack(BlockPos pos) {
        put(pos, block("server_rack"));
        return (RackBlockEntity) level.getBlockEntity(pos);
    }

    private static AssemblerBlockEntity assembler(BlockPos pos) {
        put(pos, block("assembler"));
        return (AssemblerBlockEntity) level.getBlockEntity(pos);
    }

    private static void cable(BlockPos from, BlockPos to) {
        for (BlockPos p : BlockPos.betweenClosed(from, to)) {
            put(p, block("rack_bus_cable"));
        }
    }

    private static BlockEntity node(BlockPos pos, String name, Direction facing) {
        BlockState base = block(name);
        put(pos, with(base, base.getProperties().stream().filter(q -> q.getName().equals("facing")).findFirst().orElseThrow(), facing));
        return level.getBlockEntity(pos);
    }

    private static void cards(UpgradeableBlockEntity be, String... kinds) {
        for (int i = 0; i < kinds.length; i++) {
            be.upgrades.setItem(i, kinds[i] == null ? ItemStack.EMPTY : new ItemStack(ModContent.item("upgrade_" + kinds[i])));
        }
    }

    private static ItemKey key(ItemStack stack) {
        return Keys.of(stack, level.registryAccess());
    }

    private static ItemStack drive(String tier, Map<ItemStack, Long> items) {
        ItemStack stack = new ItemStack(ModContent.item("cartridge_" + tier));
        Cartridge c = new Cartridge(((CartridgeItem) stack.getItem()).tier());
        Map<ItemKey, Long> keys = new LinkedHashMap<>();
        items.forEach((item, count) -> keys.put(key(item), count));
        c.load(keys);
        long sum = keys.values().stream().mapToLong(Long::longValue).sum();
        if (c.used() != sum || c.types() != keys.size()) {
            throw new IllegalStateException(tier + " drive took " + c.used() + " of " + sum);
        }
        CartridgeItem.write(stack, c);
        return stack;
    }

    private static ItemStack pattern(Pattern.Kind kind, ItemStack out, ItemStack... in) {
        List<Pattern.Stack> inputs = new ArrayList<>();
        for (ItemStack s : in) {
            inputs.add(new Pattern.Stack(key(s), s.getCount()));
        }
        ItemStack stack = new ItemStack(ModContent.item(kind == Pattern.Kind.CRAFTING ? "crafting_pattern" : "processing_pattern"));
        PatternItem.write(stack, new Pattern(kind, inputs, List.of(new Pattern.Stack(key(out), out.getCount()))));
        return stack;
    }

    private static ItemStack named(ItemStack stack, String name) {
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private static ItemStack special(Item item, String name) {
        ItemStack stack = named(new ItemStack(item), name);
        var enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        stack.enchant(enchantments.getOrThrow(Enchantments.UNBREAKING), 3);
        stack.enchant(enchantments.getOrThrow(Enchantments.MENDING), 1);
        stack.setDamageValue(5);
        return stack;
    }

    // ---- what the migration test compares with

    /** Reads a saved world back before its first tick and compares it with the manifest stored in it. */
    private static void verify(MinecraftServer server) {
        try {
            JsonObject saved = com.google.gson.JsonParser.parseString(Files.readString(file(server))).getAsJsonObject();
            for (var one : saved.getAsJsonArray("blocks")) {
                String[] p = one.getAsJsonObject().get("pos").getAsString().split(" ");
                BlockPos pos = new BlockPos(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]));
                level.getChunkAt(pos);
                PLACED.add(pos);
            }
            JsonObject now = read();
            int wrong = 0;
            for (int i = 0; i < PLACED.size(); i++) {
                var before = saved.getAsJsonArray("blocks").get(i);
                var after = now.getAsJsonArray("blocks").get(i);
                if (!comparable(before).equals(comparable(after))) {
                    wrong++;
                    LOGGER.error("WORLDMAKER DIFFERENT\n  saved {}\n  now   {}", before, after);
                }
            }
            boolean same = wrong == 0 && saved.get("totals").equals(now.get("totals"));
            LOGGER.info("WORLDMAKER {} blocks={} different={}", same ? "VERIFIED" : "FAIL verify", PLACED.size(), wrong);
        } catch (IOException | RuntimeException e) {
            LOGGER.error("WORLDMAKER FAIL verify", e);
        }
    }

    /** The released mod reloads equal cards from separate slots as one stack, so cards are compared by the block's item counts only. */
    private static String comparable(com.google.gson.JsonElement block) {
        return block.toString().replaceAll("upgrades:\\[[^\\]]*\\]", "");
    }

    private static Path file(MinecraftServer server) {
        return server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("migration_manifest.json");
    }

    private static void manifest(MinecraftServer server) throws IOException {
        // The mod does not mark a rack as changed when it uses power, so its chunk could be saved with an older number.
        PLACED.forEach(p -> level.getChunkAt(p).markUnsaved());
        Files.writeString(file(server), new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(read()) + "\n");
        LOGGER.info("WORLDMAKER DONE blocks={}", PLACED.size());
    }

    private static JsonObject read() {
        JsonObject root = new JsonObject();
        JsonArray blocks = new JsonArray();
        Map<String, Long> totals = new TreeMap<>();
        for (BlockPos p : PLACED) {
            JsonObject one = new JsonObject();
            BlockState state = level.getBlockState(p);
            one.addProperty("pos", p.getX() + " " + p.getY() + " " + p.getZ());
            one.addProperty("block", BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
            JsonObject props = new JsonObject();
            for (Property<?> q : state.getProperties()) {
                props.addProperty(q.getName(), String.valueOf(state.getValue(q)));
            }
            one.add("state", props);
            BlockEntity be = level.getBlockEntity(p);
            if (be != null) {
                one.addProperty("nbt", be.saveWithoutMetadata(level.registryAccess()).toString());
                List<Container> containers = new ArrayList<>();
                if (be instanceof RackBlockEntity r) {
                    containers.add(r.drives);
                    containers.add(r.blades);
                    one.addProperty("energy", r.energy());
                    one.addProperty("jobs", r.scheduler().jobs().size());
                }
                if (be instanceof UpgradeableBlockEntity u) {
                    containers.add(u.upgrades);
                }
                if (be instanceof InterfaceNodeBlockEntity n) {
                    containers.add(n.buffer);
                    containers.add(n.patterns);
                }
                if (be instanceof AssemblerBlockEntity a) {
                    containers.add(a.patterns);
                    a.saveWithoutMetadata(level.registryAccess()).getString("pending").ifPresent(text -> Pattern.decode(text).inputs()
                            .forEach(s -> totals.merge(s.key().encode(), (long) s.count(), Long::sum)));
                }
                if (be instanceof Container c) {
                    containers.add(c);
                }
                Map<String, Long> items = new TreeMap<>();
                for (Container c : containers) {
                    for (int i = 0; i < c.getContainerSize(); i++) {
                        count(c.getItem(i), totals, items);
                    }
                }
                JsonObject held = new JsonObject();
                items.forEach(held::addProperty);
                one.add("items", held);
            }
            blocks.add(one);
        }
        root.add("blocks", blocks);
        JsonObject sums = new JsonObject();
        totals.forEach(sums::addProperty);
        root.add("totals", sums);
        JsonObject settings = new JsonObject();
        for (String name : System.getenv("BSWM_SETTINGS").split(",")) {
            settings.addProperty(name, Settings.getInt(name));
        }
        root.add("settings", settings);
        return root;
    }

    /** Counts a stack. A drive counts as an empty drive plus what is in it, so its contents may move without failing the test. */
    private static void count(ItemStack stack, Map<String, Long> totals, Map<String, Long> items) {
        if (stack.isEmpty()) {
            return;
        }
        items.merge(key(stack).encode(), (long) stack.getCount(), Long::sum);
        if (stack.getItem() instanceof CartridgeItem c) {
            totals.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), 1L, Long::sum);
            CartridgeItem.read(stack, c.tier()).view().forEach((k, n) -> totals.merge(k.encode(), n, Long::sum));
        } else {
            totals.merge(key(stack).encode(), (long) stack.getCount(), Long::sum);
        }
    }
}
