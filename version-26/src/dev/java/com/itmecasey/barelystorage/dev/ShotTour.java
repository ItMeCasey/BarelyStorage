package com.itmecasey.barelystorage.dev;

import com.itmecasey.barelystorage.Dev;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.Pattern;
import com.itmecasey.barelystorage.StorageNetwork;
import com.itmecasey.barelystorage.version.Screens;
import com.itmecasey.barelycore.api.pipe.SidePart;
import com.itmecasey.barelycore.api.pipe.SidePartHost;
import com.itmecasey.barelystorage.block.AssemblerBlockEntity;
import com.itmecasey.barelystorage.machine.InterfaceMachine;
import com.itmecasey.barelystorage.pipe.MachinePart;
import com.itmecasey.barelystorage.block.RackBlockEntity;
import com.itmecasey.barelystorage.item.PatternItem;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelystorage.item.TerminalItem;
import com.itmecasey.barelystorage.menu.TerminalMenu;
import com.itmecasey.barelystorage.menu.TerminalTab;
import com.itmecasey.barelystorage.pipe.TerminalPart;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Development-only camera tour: opens a fresh superflat world, builds a small server room, and saves screenshots of the blocks
 * and every screen into {@code run/screenshots} as {@code barelystorage_<name>.png}, then quits. Does nothing unless the
 * environment variable {@code BARELYSTORAGE_SHOTS} is set. It never touches the real mouse or keyboard: it calls the game's own
 * handlers (screen character input, container clicks) from inside the game.
 */
public final class ShotTour {
    private static final Logger LOGGER = LoggerFactory.getLogger("BarelyStorage");
    private static final boolean ENABLED = System.getenv("BARELYSTORAGE_SHOTS") != null;
    private static final boolean PLAY = "play".equals(System.getenv("BARELYSTORAGE_SHOTS"));
    private static final boolean BEI = "bei".equals(System.getenv("BARELYSTORAGE_SHOTS"));
    private static final boolean SEARCH = "search".equals(System.getenv("BARELYSTORAGE_SHOTS"));
    private static final boolean LOOK = "look".equals(System.getenv("BARELYSTORAGE_SHOTS"));
    private static final boolean SCALES = "scales".equals(System.getenv("BARELYSTORAGE_SHOTS"));
    private static final boolean JEI = "jei".equals(System.getenv("BARELYSTORAGE_SHOTS"));
    private static final boolean REI = "rei".equals(System.getenv("BARELYSTORAGE_SHOTS"));
    private static final boolean STACK = "stack".equals(System.getenv("BARELYSTORAGE_SHOTS"));
    private static final boolean GUIDE = "guide".equals(System.getenv("BARELYSTORAGE_SHOTS"));
    private static final boolean BOOK = "book".equals(System.getenv("BARELYSTORAGE_SHOTS"));
    private static final boolean CLICKS = "clicks".equals(System.getenv("BARELYSTORAGE_SHOTS"));
    private static final boolean BSOURCE = "bsource".equals(System.getenv("BARELYSTORAGE_SHOTS"));
    private static final String WORLD = "barelystorage_shots";
    private static int refillTimer;

    private enum Stage { WAITING_FOR_MENU, LOADING_WORLD, TOURING, DONE }

    private record Step(int delay, Runnable action) {
    }

    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static Stage stage = Stage.WAITING_FOR_MENU;
    private static int idle;
    private static int wait;
    private static int ground;
    private static boolean pauseOnLostFocus;

    private ShotTour() {
    }

    public static void tick() {
        if (!ENABLED || stage == Stage.DONE) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (!PLAY && minecraft.mouseHandler.isMouseGrabbed()) {
            minecraft.mouseHandler.releaseMouse();
        }
        switch (stage) {
            case WAITING_FOR_MENU -> waitForMenu(minecraft);
            case LOADING_WORLD -> waitForWorld(minecraft);
            case TOURING -> {
                runSteps();
                if (PLAY) {
                    refill();
                }
            }
            default -> {
            }
        }
    }

    private static void waitForMenu(Minecraft minecraft) {
        if (DevView.loading() || minecraft.level != null || Screens.current() == null || ++idle < 20) {
            return;
        }
        pauseOnLostFocus = minecraft.options.pauseOnLostFocus;
        minecraft.options.pauseOnLostFocus = false;
        if (!PLAY) {
            // The size of an ordinary window, so the screens are seen as players see them.
            minecraft.getWindow().setWindowed(1920, 1080);
        }
        LevelStorageSource source = minecraft.getLevelSource();
        if (source.levelExists(WORLD)) {
            try (LevelStorageSource.LevelStorageAccess access = source.createAccess(WORLD)) {
                access.deleteLevel();
            } catch (IOException e) {
                LOGGER.warn("BARELYSTORAGE-SHOTS could not delete the old world", e);
            }
        }
        LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE,
                new LevelSettings.DifficultySettings(PLAY ? Difficulty.PEACEFUL : Difficulty.NORMAL, false, false), true, WorldDataConfiguration.DEFAULT);
        stage = Stage.LOADING_WORLD;
        idle = 0;
        LOGGER.info("BARELYSTORAGE-SHOTS creating world");
        minecraft.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(0L, false, false),
                registries -> registries.lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), new TitleScreen());
    }

    private static void waitForWorld(Minecraft minecraft) {
        if (minecraft.level == null || minecraft.player == null || Screens.current() != null
                || minecraft.getSingleplayerServer() == null || ++idle < 40) {
            return;
        }
        ground = minecraft.level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
        LOGGER.info("BARELYSTORAGE-SHOTS in the world, ground at y={}", ground);
        plan();
        stage = Stage.TOURING;
    }

    private static void runSteps() {
        if (wait > 0) {
            wait--;
            return;
        }
        Step step = STEPS.poll();
        if (step == null) {
            return;
        }
        step.action().run();
        Step next = STEPS.peek();
        wait = next == null ? 0 : next.delay();
    }

    // ---- The tour ----

    private static void put(String block, int x, int y, int z, String props) {
        server(String.format(Locale.ROOT, "setblock %d %d %d barelystorage:%s%s", x, y, z, block, props));
    }

    private static void plan() {
        int y = ground;
        then(0, () -> {
            server("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false", "gamerule spawn_monsters false",
                    "difficulty peaceful", "time set noon", "weather clear", "kill @e[type=!player,type=!item]", "clear @p");
            player().getAbilities().flying = false;
            Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON);
        });
        // The server room: rack, cable, storage terminal, cable, pattern terminal, cable, assembler.
        then(4, () -> {
            server("fill -3 " + (y - 1) + " -3 14 " + (y - 1) + " 4 minecraft:smooth_stone");
            put("server_rack", 0, y, 0, "[facing=north]");
            put("rack_bus_cable", 1, y, 0, "");
            put("storage_terminal", 2, y, 0, "[facing=north]");
            put("rack_bus_cable", 3, y, 0, "");
            put("pattern_terminal", 4, y, 0, "[facing=north]");
            put("rack_bus_cable", 5, y, 0, "");
            put("assembler", 6, y, 0, "");
            put("queue_terminal", 4, y + 1, 0, "[facing=north]");
            put("crafting_terminal", 5, y + 1, 0, "[facing=north]");
            put("server_rack", 0, y + 1, 0, "[facing=north]");
            put("rack_bus_cable", 1, y + 1, 0, "");
            put("storage_bus", 2, y + 1, 0, "[facing=east]");
            server("setblock 3 " + (y + 1) + " 0 minecraft:chest");
            // Interface and import nodes around a furnace.
            put("rack_bus_cable", 8, y, 0, "");
            put("rack_bus_cable", 8, y + 1, 0, "");
            put("rack_bus_cable", 8, y + 2, 0, "");
            server("setblock 9 " + (y + 1) + " 0 minecraft:furnace[facing=north]");
            put("interface_node", 9, y + 2, 0, "[facing=down]");
            put("import_node", 9, y, 0, "[facing=up]");
            put("rack_bus_cable", 7, y, 0, "");
        });
        then(10, () -> onServer(server -> {
            ServerLevel level = server.overworld();
            RackBlockEntity r = (RackBlockEntity) level.getBlockEntity(new BlockPos(0, y, 0));
            r.drives.setItem(0, new ItemStack(ModContent.item("cartridge_obsidian")));
            r.drives.setItem(1, new ItemStack(ModContent.item("cartridge_gold")));
            r.drives.setItem(2, new ItemStack(ModContent.item("cartridge_steel")));
            r.drives.setItem(3, new ItemStack(ModContent.item("cartridge_iron")));
            r.blades.setItem(0, new ItemStack(ModContent.item("basic_core")));
            r.setEnergy(r.maxEnergy() * 3 / 4);
            RackBlockEntity top = (RackBlockEntity) level.getBlockEntity(new BlockPos(0, y + 1, 0));
            top.drives.setItem(0, new ItemStack(ModContent.item("cartridge_quantum")));
            top.setEnergy(top.maxEnergy() / 2);
        }));
        then(30, () -> onServer(server -> {
            ServerLevel level = server.overworld();
            // Distinct items with varied counts for the terminal (the racks have ticked online by now).
            StorageNetwork net = StorageNetwork.find(level, new BlockPos(0, y, 0));
            List<Item> pool = List.of(Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND, Items.COBBLESTONE, Items.OAK_PLANKS, Items.REDSTONE,
                    Items.COAL, Items.COPPER_INGOT, Items.LAPIS_LAZULI, Items.QUARTZ, Items.STICK, Items.OAK_LOG, Items.GLASS, Items.SAND,
                    Items.GRAVEL, Items.STONE, Items.DIRT, Items.EMERALD, Items.OBSIDIAN, Items.BLAZE_ROD, Items.ENDER_PEARL, Items.BONE,
                    Items.STRING, Items.LEATHER, Items.WHEAT, Items.CARROT, Items.APPLE, Items.BREAD, Items.IRON_PICKAXE, Items.DIAMOND_SWORD,
                    Items.GOLD_BLOCK, Items.IRON_BLOCK, Items.HOPPER, Items.CHEST, Items.PAPER, Items.SLIME_BALL, Items.GUNPOWDER,
                    Items.NETHERITE_SCRAP, Items.AMETHYST_SHARD, Items.GLOWSTONE_DUST, Items.RAW_IRON, Items.RAW_GOLD, Items.RAW_COPPER);
            int i = 0;
            for (Item item : pool) {
                int count = new int[] {1280, 64, 7, 5000, 320, 903, 15, 2048, 40, 99, 9}[i % 11] * (1 + i % 3);
                net.insert(new ItemStack(item, count));
                i++;
            }
            AssemblerBlockEntity a = (AssemblerBlockEntity) level.getBlockEntity(new BlockPos(6, y, 0));
            a.setStandalone(true);
            a.machine().patterns.setItem(0, encoded(Pattern.Kind.CRAFTING, new ItemStack(Items.OAK_PLANKS, 4), new ItemStack(Items.OAK_LOG)));
            a.machine().patterns.setItem(1, encoded(Pattern.Kind.CRAFTING, new ItemStack(Items.STICK, 4), new ItemStack(Items.OAK_PLANKS, 2)));
            a.machine().patterns.setItem(2, encoded(Pattern.Kind.CRAFTING, new ItemStack(Items.IRON_PICKAXE), new ItemStack(Items.IRON_INGOT, 3), new ItemStack(Items.STICK, 2)));
            if (level.getBlockEntity(new BlockPos(9, y + 2, 0)) instanceof SidePartHost pipe && pipe.parts().get(Direction.DOWN) instanceof MachinePart part
                    && part.machine() instanceof InterfaceMachine node) {
                node.patterns.setItem(0, encoded(Pattern.Kind.PROCESSING, new ItemStack(Items.IRON_INGOT), new ItemStack(Items.RAW_IRON)));
            }
            a.machine().patterns.setItem(4, encoded(Pattern.Kind.CRAFTING, new ItemStack(Items.OAK_SLAB, 6), new ItemStack(Items.OAK_PLANKS, 3)));
            a.machine().patterns.setItem(5, encoded(Pattern.Kind.CRAFTING, new ItemStack(Items.BARREL), new ItemStack(Items.OAK_PLANKS, 6), new ItemStack(Items.OAK_SLAB, 2)));
            LOGGER.info("BARELYSTORAGE-SHOTS stocked: {} items types", net.pool().view().size());
        }));
        if (BSOURCE) {
            then(30, () -> moveTo(new Vec3(2.5, y + 1.0, -2.0), new Vec3(2.5, y + 0.5, 0.5)));
            then(5, () -> LOGGER.info("BARELYSTORAGE-SHOTS bsource with no terminal open: {}", beiTotals()));
            then(10, () -> open(new BlockPos(2, y, 0)));
            then(50, () -> LOGGER.info("BARELYSTORAGE-SHOTS bsource with the terminal open: {}", beiTotals()));
            then(2, () -> close());
            then(10, () -> LOGGER.info("BARELYSTORAGE-SHOTS bsource after closing: {}", beiTotals()));
            then(20, () -> {
                Minecraft minecraft = Minecraft.getInstance();
                minecraft.options.pauseOnLostFocus = pauseOnLostFocus;
                LOGGER.info("BARELYSTORAGE-SHOTS DONE");
                stage = Stage.DONE;
                minecraft.stop();
            });
            return;
        }
        if (GUIDE) {
            guideSteps(y);
            return;
        }
        if (BOOK) {
            bookSteps(y);
            return;
        }
        if (CLICKS) {
            clickSteps(y);
            return;
        }
        if (STACK) {
            stackSteps(y);
            return;
        }
        if (JEI || REI) {
            jeiSteps(y);
            return;
        }
        if (SCALES) {
            scaleSteps(y);
            return;
        }
        if (LOOK) {
            lookSteps(y);
            return;
        }
        if (SEARCH) {
            searchSteps(y);
            return;
        }
        if (BEI) {
            beiSteps(y);
            return;
        }
        if (PLAY) {
            then(10, () -> {
                StringBuilder sb = new StringBuilder();
                for (String name : ModContent.items().keySet()) {
                    server("give @p barelystorage:" + name + (name.contains("pattern") ? " 16" : name.equals("rack_bus_cable") ? " 64" : ""));
                }
                server("give @p minecraft:iron_ingot 64", "give @p minecraft:redstone 64", "give @p minecraft:raw_iron 64", "give @p minecraft:coal 64",
                        "give @p minecraft:oak_log 64", "give @p minecraft:oak_planks 64", "give @p minecraft:cobblestone 64", "give @p minecraft:furnace 4",
                        "give @p minecraft:chest 4", "give @p minecraft:hopper 4", "give @p minecraft:diamond 32", "give @p minecraft:gold_ingot 64");
                server("tp @a 4.5 " + y + " -4 0 12", "gamemode creative @a");
                LOGGER.info("BARELYSTORAGE-SHOTS play mode ready");
            });
            return;
        }
        then(30, () -> moveTo(new Vec3(4.0, y + 2.4, -8.0), new Vec3(4.0, y + 1.2, 0.5)));
        shoot("room_overview", 30);
        then(2, () -> moveTo(new Vec3(0.5, y + 1.6, -3.0), new Vec3(0.5, y + 1.0, 0.5)));
        shoot("rack_front", 20);
        then(2, () -> moveTo(new Vec3(3.0, y + 0.9, -2.6), new Vec3(3.0, y + 0.5, 0.5)));
        shoot("terminals_front", 20);
        then(2, () -> moveTo(new Vec3(6.0, y + 1.2, -2.6), new Vec3(6.0, y + 0.6, 0.5)));
        shoot("assembler_front", 20);
        then(2, () -> moveTo(new Vec3(9.3, y + 1.6, -3.4), new Vec3(9.0, y + 1.0, 0.5)));
        shoot("nodes_with_furnace", 20);
        then(2, () -> moveTo(new Vec3(2.5, y + 2.4, -3.2), new Vec3(2.5, y + 1.0, 0.5)));
        shoot("bus_and_cables", 20);
        // One pipe with five parts, from both sides, and pipes that run straight, turn, split and end.
        then(2, () -> onServer(server -> {
            ServerLevel level = server.overworld();
            level.setBlock(new BlockPos(-6, y + 2, 0), ModContent.blocks().get(ModContent.PIPE).defaultBlockState(), 3);
            if (level.getBlockEntity(new BlockPos(-6, y + 2, 0)) instanceof SidePartHost pipe) {
                pipe.parts().add(Direction.NORTH, TerminalItem.part(ModContent.part(ModContent.TERMINAL), TerminalTab.CRAFTING));
                pipe.parts().add(Direction.EAST, ModContent.part("interface_node").create());
                pipe.parts().add(Direction.UP, ModContent.part("import_node").create());
                pipe.parts().add(Direction.WEST, ModContent.part("export_node").create());
                pipe.parts().add(Direction.SOUTH, ModContent.part("storage_bus").create());
            }
            for (int[] at : new int[][] {{-12, 1, 0}, {-11, 1, 0}, {-10, 1, 0}, {-9, 1, 0}, {-9, 2, 0}, {-9, 3, 0}, {-10, 3, 0}, {-11, 2, 0}}) {
                level.setBlock(new BlockPos(at[0], y + at[1], at[2]), ModContent.blocks().get(ModContent.PIPE).defaultBlockState(), 3);
            }
        }));
        then(2, () -> moveTo(new Vec3(-7.0, y + 3.6, -1.8), new Vec3(-5.5, y + 2.5, 0.5)));
        shoot("five_parts_front", 20);
        then(2, () -> moveTo(new Vec3(-3.6, y + 1.8, 2.4), new Vec3(-5.5, y + 2.5, 0.5)));
        shoot("five_parts_back", 20);
        then(2, () -> moveTo(new Vec3(-9.5, y + 2.6, -3.2), new Vec3(-10.0, y + 2.3, 0.5)));
        shoot("pipes_straight_corner_split", 20);
        then(2, () -> onServer(server -> machines(server.overworld(), new BlockPos(20, y, 0))));
        then(40, () -> moveTo(new Vec3(21.4, y + 1.6, -2.2), new Vec3(21.2, y + 0.9, 0.5)));
        shoot("machines_front", 30);
        then(2, () -> moveTo(new Vec3(23.0, y + 1.7, 2.6), new Vec3(21.2, y + 0.8, 0.5)));
        shoot("machines_back", 20);
        then(2, () -> open(new BlockPos(20, y, 3)));
        then(20, () -> {
            if (Screens.current() instanceof com.itmecasey.barelystorage.client.NodeScreen screen) {
                screen.devOpen(1);
            }
        });
        shoot("gui_interface_block", 20);
        then(2, () -> close());
        then(2, () -> moveTo(new Vec3(19.4, y + 1.4, 0.9), new Vec3(18.5, y + 0.6, 3.0)));
        shoot("crafting_core", 20);
        then(2, () -> open(new BlockPos(18, y, 3)));
        shoot("gui_crafting_core", 30);
        then(2, () -> close());
        then(2, () -> moveTo(new Vec3(18.0, y + 1.7, 1.2), new Vec3(17.5, y + 0.5, 3.4)));
        shoot("drive_dock", 20);
        then(2, () -> open(new BlockPos(17, y, 3)));
        shoot("gui_drive_dock", 30);
        then(2, () -> close());
        then(2, () -> onServer(server -> mnemite(server.overworld(), new BlockPos(30, y, 0))));
        then(40, () -> moveTo(new Vec3(30.2, y + 2.2, -4.6), new Vec3(30.5, y + 0.6, 1.0)));
        shoot("mnemite_and_etchers", 30);
        then(2, () -> open(new BlockPos(31, y, -1)));
        shoot("gui_etcher", 20);
        then(2, () -> close());

        // Screens.
        then(2, () -> moveTo(new Vec3(0.5, y + 1.0, -2.0), new Vec3(0.5, y + 0.5, 0.5)));
        then(5, () -> open(new BlockPos(0, y, 0)));
        shoot("gui_rack", 30);
        then(2, () -> rack(r -> r.devPick(0)));
        shoot("gui_rack_drive", 10);
        then(2, () -> rack(com.itmecasey.barelystorage.client.RackScreen::devQueue));
        shoot("gui_rack_queue", 10);
        then(2, () -> close());
        // One terminal with every module.
        then(2, () -> onServer(server -> {
            if (server.overworld().getBlockEntity(new BlockPos(2, y, 0)) instanceof SidePartHost pipe && pipe.parts().all().getFirst() instanceof TerminalPart part) {
                part.with(TerminalTab.CRAFTING).with(TerminalTab.PATTERN).with(TerminalTab.QUEUE).setTab(TerminalTab.ITEMS);
            }
        }));
        then(10, () -> open(new BlockPos(2, y, 0)));
        then(40, () -> terminal(t -> {
            for (String id : new String[] {"iron_ingot", "redstone", "diamond", "cobblestone"}) {
                t.devPin("minecraft:" + id);
            }
        }));
        shoot("gui_terminal_small", 10);
        then(2, () -> terminal(t -> t.devHeight(2)));
        then(2, () -> terminal(t -> t.devPress("minecraft:iron_ingot", MouseKey.RIGHT)));
        shoot("gui_terminal_large_picked", 40);
        then(2, () -> terminal(t -> t.devHeight(3)));
        shoot("gui_terminal_full", 10);
        then(2, () -> terminal(t -> t.devHeight(1)));
        then(2, () -> typeIntoScreen("ingot"));
        shoot("gui_terminal_search", 10);
        then(2, () -> terminal(t -> t.devSetSearch("")));
        then(2, () -> terminal(t -> t.devPress("minecraft:barrel", MouseKey.LEFT)));
        shoot("gui_terminal_preview", 20);
        then(2, () -> terminal(t -> t.devKeyEscape()));
        then(2, () -> terminal(t -> t.devShow(TerminalTab.CRAFTING)));
        then(10, () -> setGrid(1, Items.OAK_PLANKS));
        then(2, () -> setGrid(4, Items.OAK_PLANKS));
        shoot("gui_terminal_crafting", 30);
        then(2, () -> setGrid(0, Items.NETHERITE_INGOT));
        shoot("gui_terminal_crafting_missing", 30);
        then(2, () -> terminal(t -> t.devShow(TerminalTab.PATTERN)));
        then(10, () -> onServer(server -> fillPatternGrid(server)));
        shoot("gui_terminal_pattern", 30);
        for (String theme : new String[] {"light", "monolith"}) {
            then(2, () -> com.itmecasey.barelycore.api.client.Themes.select(theme));
            shoot("gui_terminal_pattern_" + theme, 10);
        }
        then(2, () -> com.itmecasey.barelycore.api.client.Themes.select("dark"));
        then(2, () -> onServer(server -> {
            StorageNetwork net = StorageNetwork.find(server.overworld(), new BlockPos(0, y, 0));
            net.requestCraft(com.itmecasey.barelystorage.Keys.of(new ItemStack(Items.IRON_PICKAXE), server.registryAccess()), 24);
            net.requestCraft(com.itmecasey.barelystorage.Keys.of(new ItemStack(Items.OAK_SLAB), server.registryAccess()), 600);
        }));
        then(2, () -> terminal(t -> t.devShow(TerminalTab.QUEUE)));
        shoot("gui_terminal_queue", 40);
        then(2, () -> close());
        then(10, () -> open(new BlockPos(6, y, 0)));
        shoot("gui_assembler", 30);
        then(2, () -> close());
        then(2, () -> moveTo(new Vec3(9.3, y + 1.6, -2.5), new Vec3(9.3, y + 1.0, 0.5)));
        then(10, () -> open(new BlockPos(9, y + 2, 0)));
        shoot("gui_interface", 30);
        then(2, () -> close());
        // The same pattern twice in the hand: as it is, and while sneak is held. A key pressed by the tour does not count in a screen.
        then(2, () -> onServer(server -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            ItemStack pattern = new ItemStack(ModContent.item("crafting_pattern"));
            com.itmecasey.barelystorage.item.PatternItem.write(pattern, new com.itmecasey.barelystorage.Pattern(com.itmecasey.barelystorage.Pattern.Kind.PROCESSING,
                    List.of(new com.itmecasey.barelystorage.Pattern.Stack(com.itmecasey.barelystorage.ItemKey.of("minecraft:iron_ingot"), 1)),
                    List.of(new com.itmecasey.barelystorage.Pattern.Stack(com.itmecasey.barelystorage.ItemKey.of("minecraft:hopper"), 1))));
            player.getInventory().setItem(4, pattern);
        }));
        shoot("pattern_hotbar", 20);
        then(2, () -> Minecraft.getInstance().options.keyShift.setDown(true));
        shoot("pattern_hotbar_sneak", 10);
        then(2, () -> Minecraft.getInstance().options.keyShift.setDown(false));
        then(10, () -> open(new BlockPos(9, y, 0)));
        shoot("gui_import", 30);
        then(2, () -> close());
        then(2, () -> moveTo(new Vec3(2.5, y + 1.6, -2.5), new Vec3(2.5, y + 1.0, 0.5)));
        then(10, () -> open(new BlockPos(2, y + 1, 0)));
        shoot("gui_bus", 30);
        then(2, () -> close());
        then(2, () -> moveTo(new Vec3(0.5, y + 1.0, -2.0), new Vec3(0.5, y + 0.5, 0.5)));
        // A deep job on a basic core: Thread Exhaustion shows on the rack screen.
        then(5, () -> onServer(server -> {
            ServerLevel level = server.overworld();
            StorageNetwork net = StorageNetwork.find(level, new BlockPos(0, y, 0));
            net.requestCraft(com.itmecasey.barelystorage.Keys.of(new ItemStack(Items.BARREL), level.registryAccess()), 4);
        }));
        then(30, () -> open(new BlockPos(0, y, 0)));
        shoot("gui_rack_halted", 40);
        then(2, () -> close());
        then(10, () -> open(new BlockPos(4, y + 1, 0)));
        shoot("gui_queue_halted", 40);
        then(2, () -> close());
        then(20, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.options.pauseOnLostFocus = pauseOnLostFocus;
            LOGGER.info("BARELYSTORAGE-SHOTS DONE");
            stage = Stage.DONE;
            minecraft.stop();
        });
    }

    private static String beiTotals() {
        try {
            var m = Class.forName("com.itmecasey.bei.project.InventoryScanner").getMethod("snapshot", net.minecraft.world.entity.player.Player.class);
            java.util.Map<?, ?> totals = (java.util.Map<?, ?>) m.invoke(null, Minecraft.getInstance().player);
            return "cobblestone=" + totals.get(Items.COBBLESTONE) + " iron_ingot=" + totals.get(Items.IRON_INGOT) + " items=" + totals.size();
        } catch (ReflectiveOperationException e) {
            return "failed " + e;
        }
    }

    /** A click as the real client sends it: through the game mode, so the packet goes to the server. */
    private static void clientClick(int slot, ContainerInput input) {
        Minecraft minecraft = Minecraft.getInstance();
        var screen = Screens.current();
        if (screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> container) {
            minecraft.gameMode.handleContainerInput(container.getMenu().containerId, slot, 0, input, minecraft.player);
        }
    }

    private static void logState(String label, Item item) {
        onServer(server -> {
            ServerPlayer p = server.getPlayerList().getPlayers().get(0);
            ServerLevel level = server.overworld();
            long network = StorageNetwork.find(level, new BlockPos(0, ground, 0)).pool().count(com.itmecasey.barelystorage.Keys.of(new ItemStack(item), level.registryAccess()));
            int held = 0;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                if (p.getInventory().getItem(i).is(item)) {
                    held += p.getInventory().getItem(i).getCount();
                }
            }
            if (p.containerMenu.getCarried().is(item)) {
                held += p.containerMenu.getCarried().getCount();
            }
            LOGGER.info("BARELYSTORAGE-SHOTS clicks {}: {} network={} player={}", label, item.getDescriptionId(), network, held);
        });
    }

    private static void clickSteps(int y) {
        // 1. Storage Terminal: shift-click the first list item through the client.
        then(30, () -> moveTo(new Vec3(2.5, y + 1.0, -2.0), new Vec3(2.5, y + 0.5, 0.5)));
        then(10, () -> open(new BlockPos(2, y, 0)));
        then(40, () -> logState("before the click", Items.COBBLESTONE));
        then(10, () -> {
            terminal(t -> {
                if (!t.devPress("minecraft:cobblestone", MouseKey.LEFT)) {
                    LOGGER.error("BARELYSTORAGE-SHOTS clicks: cobblestone not in the list");
                }
            });
        });
        then(30, () -> logState("after the click", Items.COBBLESTONE));
        shoot("clicks_storage_after_take", 2);
        then(2, () -> close());
        // 2. Crafting Terminal: three wheat in the top row, click the result.
        then(10, () -> open(new BlockPos(5, y + 1, 0)));
        then(20, () -> {
            setGrid(0, Items.WHEAT);
            setGrid(1, Items.WHEAT);
            setGrid(2, Items.WHEAT);
        });
        then(30, () -> logState("crafting before", Items.BREAD));
        then(10, () -> {
            var screen = Screens.current();
            if (screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> c && c.getMenu() instanceof TerminalMenu menu) {
                clientClick(TerminalMenu.RESULT, ContainerInput.QUICK_MOVE);
            }
        });
        then(30, () -> logState("crafting after shift-click on the result", Items.BREAD));
        shoot("clicks_crafting_after_craft", 2);
        then(2, () -> close());
        // 3. Pattern Terminal: blank pattern in, grid set, press encode through the client.
        then(10, () -> open(new BlockPos(4, y, 0)));
        then(20, () -> {
            setGrid(0, Items.WHEAT);
            setGrid(1, Items.WHEAT);
            setGrid(2, Items.WHEAT);
        });
        then(10, () -> onServer(server -> {
            ServerPlayer p = server.getPlayerList().getPlayers().get(0);
            if (p.containerMenu instanceof TerminalMenu menu) {
                menu.slots.get(TerminalMenu.BLANK).set(new ItemStack(ModContent.item("blank_pattern")));
                menu.broadcastChanges();
            }
        }));
        then(20, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.gameMode.handleInventoryButtonClick(minecraft.player.containerMenu.containerId, TerminalMenu.SAVE);
        });
        then(30, () -> onServer(server -> {
            ServerPlayer p = server.getPlayerList().getPlayers().get(0);
            if (p.containerMenu instanceof TerminalMenu menu) {
                LOGGER.info("BARELYSTORAGE-SHOTS clicks pattern after encode: blank slot holds {}, next slot holds {} {}", menu.slots.get(TerminalMenu.BLANK).getItem().getItem().getDescriptionId(),
                        menu.slots.get(TerminalMenu.ENCODED).getItem().getItem().getDescriptionId(), menu.slots.get(TerminalMenu.ENCODED).getItem().getTooltipLines(net.minecraft.world.item.Item.TooltipContext.EMPTY, null, net.minecraft.world.item.TooltipFlag.NORMAL).size());
            }
        }));
        shoot("clicks_pattern_after_encode", 2);
        then(2, () -> close());
        then(20, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.options.pauseOnLostFocus = pauseOnLostFocus;
            LOGGER.info("BARELYSTORAGE-SHOTS DONE");
            stage = Stage.DONE;
            minecraft.stop();
        });
    }

    /** Every page of the guide book, opened the way a player does. */
    private static void bookSteps(int y) {
        then(2, () -> moveTo(new Vec3(4.0, y + 2.4, -8.0), new Vec3(4.0, y + 1.2, 0.5)));
        then(5, () -> onServer(server -> server.getPlayerList().getPlayers().get(0).setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(ModContent.item("guide_book")))));
        shoot("book_held", 20);
        then(2, () -> Minecraft.getInstance().gameMode.useItem(player(), net.minecraft.world.InteractionHand.MAIN_HAND));
        int pages = com.itmecasey.barelystorage.GuideBook.load().chapters.stream().mapToInt(chapter -> chapter.pages.size()).sum();
        for (int i = 0; i < pages; i++) {
            boolean last = i == pages - 1;
            then(5, () -> guide(book -> LOGGER.info("BARELYSTORAGE-SHOTS page {}", book.devPage())));
            shoot(String.format(Locale.ROOT, "book_%02d", i), 2);
            then(2, () -> guide(book -> {
                if (book.turn(1) == last) {
                    LOGGER.error("BARELYSTORAGE-SHOTS the book has another number of pages than its file");
                }
            }));
        }
        // the pages turn back too, and a chapter opens at its first page
        then(5, () -> guide(book -> {
            for (int i = 1; i < pages; i++) {
                book.turn(-1);
            }
            LOGGER.info("BARELYSTORAGE-SHOTS back at {}, before it: {}", book.devPage(), book.turn(-1));
            book.open(3);
            LOGGER.info("BARELYSTORAGE-SHOTS chapter 4 opens at {}", book.devPage());
        }));
        // with a recipe viewer installed, a click on an item opens its recipes, a right click what it is used in
        for (boolean uses : new boolean[] {false, true}) {
            then(5, () -> guide(book -> {
                book.open(8);
                for (int i = 0; i < 3; i++) {
                    book.turn(1);
                }
            }));
            then(5, () -> guide(book -> book.devClick(uses ? 4 : 9, uses)));
            shoot("book_click_" + (uses ? "uses" : "recipes"), 20);
            then(2, () -> LOGGER.info("BARELYSTORAGE-SHOTS a click on an item opened {}", Screens.current() == null ? "nothing" : Screens.current().getClass().getName()));
            then(2, ShotTour::close);
            then(5, () -> Minecraft.getInstance().gameMode.useItem(player(), net.minecraft.world.InteractionHand.MAIN_HAND));
        }
        then(5, ShotTour::close);
        finish();
    }

    private static void guide(java.util.function.Consumer<com.itmecasey.barelystorage.client.GuideScreen> with) {
        if (Screens.current() instanceof com.itmecasey.barelystorage.client.GuideScreen screen) {
            with.accept(screen);
        } else {
            LOGGER.error("BARELYSTORAGE-SHOTS the guide book is not open");
        }
    }

    private static void finish() {
        then(20, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.options.pauseOnLostFocus = pauseOnLostFocus;
            LOGGER.info("BARELYSTORAGE-SHOTS DONE");
            stage = Stage.DONE;
            minecraft.stop();
        });
    }

    /** The pictures of the guide book: each thing on a plain floor, square in the middle of the frame. scripts/guide.py cuts them out. */
    private static void guideSteps(int y) {
        then(2, () -> {
            DevView.hud(true);
            Minecraft.getInstance().options.fov().set(40);
            server("fill -20 " + (y - 1) + " 34 110 " + (y - 1) + " 46 minecraft:smooth_stone", "fill -20 " + y + " 47 110 " + (y + 9) + " 47 minecraft:white_concrete");
        });
        then(5, () -> onServer(server -> {
            ServerLevel level = server.overworld();
            BlockPos at = new BlockPos(-16, y, 42);
            // the network: racks, pipes, a terminal, a chest with a Storage Bus
            rack(level, at, 6, true);
            rack(level, at.above(), 3, false);
            pipe(level, at.west(1));
            pipe(level, at.west(2), Direction.NORTH, ModContent.TERMINAL);
            pipe(level, at.west(2).above(), Direction.WEST, "storage_bus");
            level.setBlock(at.west(3).above(), net.minecraft.world.level.block.Blocks.BARREL.defaultBlockState(), 3);
            level.setBlock(at.west(3), ModContent.block("crafting_core").defaultBlockState(), 3);
            blades(level, at.west(3), 8);
            // Monoliths with Mnemite, and one full cluster close up
            BlockPos stone = new BlockPos(-4, y, 42);
            for (int i = 0; i < 11; i++) {
                level.setBlock(stone.offset(i % 3, i / 3, 0), ModContent.block(i == 4 || i == 0 ? "living_monolith" : "monolith").defaultBlockState(), 3);
            }
            grow(level, stone.offset(1, 1, 0), Direction.NORTH, 3);
            grow(level, stone, Direction.NORTH, 2);
            grow(level, stone, Direction.EAST, 0);
            BlockPos living = new BlockPos(6, y, 42);
            level.setBlock(living, ModContent.block("living_monolith").defaultBlockState(), 3);
            grow(level, living, Direction.UP, 3);
            grow(level, living, Direction.NORTH, 2);
            grow(level, living, Direction.WEST, 1);
            // Etcher at work
            BlockPos etch = new BlockPos(14, y, 42);
            level.setBlock(etch, ModContent.block("etcher").defaultBlockState(), 3);
            var etcher = (com.itmecasey.barelystorage.block.EtcherBlockEntity) level.getBlockEntity(etch);
            etcher.battery.set(40000);
            etcher.slots.setItem(0, new ItemStack(ModContent.item("blank_wafer"), 64));
            etcher.slots.setItem(1, new ItemStack(Items.DIAMOND, 64));
            etcher.slots.setItem(2, new ItemStack(Items.ENDER_PEARL, 16));
            rack(level, new BlockPos(20, y, 42), 8, true);
            BlockPos dockAt = new BlockPos(26, y, 42);
            level.setBlock(dockAt, ModContent.block("drive_dock").defaultBlockState(), 3);
            ((com.itmecasey.barelystorage.block.DriveDockBlockEntity) level.getBlockEntity(dockAt)).drive.setItem(0, new ItemStack(ModContent.item("cartridge_gold")));
            rack(level, dockAt.west(), 5, true);
            // pipes that turn and split
            BlockPos run = new BlockPos(33, y, 42);
            for (int[] p : new int[][] {{0, 0}, {1, 0}, {2, 0}, {3, 0}, {1, 1}, {1, 2}, {2, 2}, {3, 1}}) {
                pipe(level, run.offset(p[0], p[1], 0));
            }
            BlockPos parts = new BlockPos(41, y + 1, 42);
            pipe(level, parts, Direction.NORTH, ModContent.TERMINAL, Direction.EAST, "interface_node", Direction.UP, "import_node", Direction.WEST, "export_node");
            pipe(level, new BlockPos(47, y, 42), Direction.NORTH, ModContent.TERMINAL);
            rack(level, new BlockPos(46, y, 42), 6, true);
            // the buses, each on a pipe with the block it faces
            scene(level, new BlockPos(53, y, 42), "import_node", net.minecraft.world.level.block.Blocks.FURNACE);
            scene(level, new BlockPos(59, y, 42), "export_node", net.minecraft.world.level.block.Blocks.BLAST_FURNACE);
            scene(level, new BlockPos(65, y, 42), "storage_bus", net.minecraft.world.level.block.Blocks.BARREL);
            scene(level, new BlockPos(71, y, 42), "interface_node", net.minecraft.world.level.block.Blocks.SMOKER);
            BlockPos block = new BlockPos(77, y, 42);
            level.setBlock(block, ModContent.block("interface_block").defaultBlockState(), 3);
            level.setBlock(block.west(), net.minecraft.world.level.block.Blocks.FURNACE.defaultBlockState(), 3);
            level.setBlock(block.above(), net.minecraft.world.level.block.Blocks.FURNACE.defaultBlockState(), 3);
            level.setBlock(block.east(), net.minecraft.world.level.block.Blocks.BLAST_FURNACE.defaultBlockState(), 3);
            BlockPos craft = new BlockPos(83, y, 42);
            pipe(level, craft.east(), Direction.WEST, "interface_node");
            level.setBlock(craft, ModContent.block("assembler").defaultBlockState(), 3);
            AssemblerBlockEntity assembler = (AssemblerBlockEntity) level.getBlockEntity(craft);
            assembler.setStandalone(false);
            assembler.begin(PatternItem.read(encoded(Pattern.Kind.CRAFTING, new ItemStack(Items.IRON_PICKAXE), new ItemStack(Items.STICK))), 64, Direction.EAST);
            BlockPos core = new BlockPos(88, y, 42);
            level.setBlock(core, ModContent.block("crafting_core").defaultBlockState(), 3);
            blades(level, core, 12);
            pipe(level, core.east());
            rack(level, core.east(2), 4, true);
        }));
        picture("network", -17, 0.95, 3.7, 0.35);
        picture("monolith", -2.5, 1.9, 4.3, 0.45);
        picture("mnemite", 6.5, 0.8, 2.2, 0.5);
        picture("etcher", 14.5, 0.45, 1.5, 0.5);
        picture("rack", 20.5, 0.45, 1.5, 0.5);
        picture("dock", 26.0, 0.4, 1.9, 0.3);
        picture("pipes", 35, 1.4, 3.6, 0.35);
        picture("parts", 41.5, 1.45, 1.7, 0.6);
        picture("terminal", 47.1, 0.5, 1.9, 0.3);
        picture("import", 53.8, 0.5, 2.0, 0.95);
        picture("export", 59.8, 0.5, 2.0, 0.95);
        picture("storage_bus", 65.8, 0.5, 2.0, 0.95);
        picture("interface", 71.8, 0.5, 2.0, 0.95);
        picture("interface_block", 77.5, 0.9, 2.9, 0.4);
        picture("assembler", 83.8, 0.5, 1.9, 0.5);
        picture("crafting_core", 88.5, 0.45, 1.5, 0.45);
        finish();
    }

    /** One picture that shows {@code size} blocks around a point of the row of things, from the front and a little from the side and above. */
    private static void picture(String name, double x, double up, double size, double side) {
        Vec3 target = new Vec3(x, ground + up, 42.5);
        Vec3 from = new Vec3(-side, 0.42, -1).normalize().scale(0.5 + size / 2 / Math.tan(Math.toRadians(20)));
        then(2, () -> moveTo(target.add(from), target));
        shoot("guide_" + name, 25);
    }

    private static void rack(ServerLevel level, BlockPos at, int drives, boolean blades) {
        String[] tiers = {"obsidian", "gold", "quantum", "steel", "iron"};
        level.setBlock(at, ModContent.block("server_rack").defaultBlockState(), 3);
        RackBlockEntity rack = (RackBlockEntity) level.getBlockEntity(at);
        rack.setEnergy(rack.maxEnergy());
        for (int i = 0; i < drives; i++) {
            rack.drives.setItem(i, new ItemStack(ModContent.item("cartridge_" + tiers[i % 5])));
        }
        if (blades) {
            rack.blades.setItem(0, new ItemStack(ModContent.item("basic_core")));
            rack.blades.setItem(1, new ItemStack(ModContent.item("ram_blade")));
            rack.blades.setItem(2, new ItemStack(ModContent.item("quantum_core")));
        }
    }

    private static void blades(ServerLevel level, BlockPos at, int count) {
        var core = (com.itmecasey.barelystorage.block.CraftingCoreBlockEntity) level.getBlockEntity(at);
        String[] kinds = {"quantum_core", "ram_blade", "basic_core"};
        for (int i = 0; i < count; i++) {
            core.blades.setItem(i, new ItemStack(ModContent.item(kinds[i % 3])));
        }
    }

    private static void grow(ServerLevel level, BlockPos living, Direction side, int times) {
        for (int i = 0; i < times; i++) {
            com.itmecasey.barelystorage.block.LivingMonolithBlock.grow(level, living, side);
        }
    }

    /** A pipe with parts, given as side, name, side, name. */
    private static void pipe(ServerLevel level, BlockPos at, Object... parts) {
        level.setBlock(at, ModContent.block(ModContent.PIPE).defaultBlockState(), 3);
        for (int i = 0; i < parts.length; i += 2) {
            ((SidePartHost) level.getBlockEntity(at)).parts().add((Direction) parts[i], ModContent.part((String) parts[i + 1]).create());
        }
    }

    /** A machine, a part that faces it, and the pipe to a rack. */
    private static void scene(ServerLevel level, BlockPos at, String part, net.minecraft.world.level.block.Block machine) {
        level.setBlock(at.east(), machine.defaultBlockState(), 3);
        pipe(level, at, Direction.EAST, part);
        pipe(level, at.west());
        rack(level, at.west(2), 6, true);
    }

    private static void stackSteps(int y) {
        then(5, () -> {
            server("setblock 0 " + y + " 8 minecraft:smooth_stone", "setblock 2 " + y + " 8 minecraft:smooth_stone", "setblock 4 " + y + " 8 minecraft:smooth_stone",
                    "setblock 6 " + y + " 8 minecraft:smooth_stone", "setblock 8 " + y + " 8 minecraft:smooth_stone");
        });
        then(5, () -> {
            put("server_rack", 0, y + 1, 8, "[facing=north]");
            put("storage_terminal", 2, y + 1, 8, "[facing=north]");
            put("assembler", 4, y + 1, 8, "");
            put("rack_bus_cable", 6, y + 1, 8, "");
            put("interface_node", 8, y + 1, 8, "[facing=down]");
        });
        then(30, () -> moveTo(new Vec3(4.5, y + 2.6, 4.6), new Vec3(4.5, y + 1.0, 8.5)));
        shoot("stack_front_high", 40);
        then(2, () -> moveTo(new Vec3(4.5, y + 1.55, 5.0), new Vec3(4.5, y + 1.0, 8.5)));
        shoot("stack_front_low", 40);
        then(20, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.options.pauseOnLostFocus = pauseOnLostFocus;
            LOGGER.info("BARELYSTORAGE-SHOTS DONE");
            stage = Stage.DONE;
            minecraft.stop();
        });
    }

    private static void jeiSteps(int y) {
        then(30, () -> moveTo(new Vec3(5.5, y + 2.0, -2.0), new Vec3(5.5, y + 1.5, 0.5)));
        then(10, () -> open(new BlockPos(5, y + 1, 0)));
        then(60, () -> {
            try {
                Class.forName("com.itmecasey.barelystorage.neoforge.dev." + (REI ? "ReiProbe" : "JeiProbe")).getMethod("run", net.minecraft.client.gui.screens.Screen.class).invoke(null, Screens.current());
            } catch (ReflectiveOperationException e) {
                LOGGER.error("BARELYSTORAGE-SHOTS jei probe failed", e);
            }
        });
        then(15, () -> onServer(server -> {
            ServerPlayer p = server.getPlayerList().getPlayers().get(0);
            if (p.containerMenu instanceof TerminalMenu menu) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < TerminalMenu.GRID; i++) {
                    sb.append(menu.slots.get((menu.tab() == TerminalTab.PATTERN ? TerminalMenu.INPUT : TerminalMenu.CRAFT) + i).getItem().getItem().getDescriptionId()).append(' ');
                }
                LOGGER.info("BARELYSTORAGE-SHOTS jei grid after transfer: {}", sb);
            }
        }));
        shoot((REI ? "rei" : "jei") + "_grid_after_transfer", 5);
        then(2, () -> close());
        then(20, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.options.pauseOnLostFocus = pauseOnLostFocus;
            LOGGER.info("BARELYSTORAGE-SHOTS DONE");
            stage = Stage.DONE;
            minecraft.stop();
        });
    }

    private static void scaleSteps(int y) {
        then(30, () -> moveTo(new Vec3(4.5, y + 1.0, -2.0), new Vec3(4.5, y + 0.5, 0.5)));
        then(10, () -> open(new BlockPos(4, y, 0)));
        for (int sc : new int[] {1, 2, 4}) {
            then(10, () -> {
                Minecraft minecraft = Minecraft.getInstance();
                var window = minecraft.getWindow();
                window.setGuiScale(window.calculateScale(sc, minecraft.isEnforceUnicode()));
                if (Screens.current() != null) {
                    Screens.current().resize(window.getGuiScaledWidth(), window.getGuiScaledHeight());
                }
            });
            shoot("scale_" + sc + "_pattern_terminal", 30);
        }
        then(2, () -> close());
        then(10, () -> open(new BlockPos(9, y + 2, 0)));
        shoot("scale_4_interface", 30);
        then(20, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.options.pauseOnLostFocus = pauseOnLostFocus;
            LOGGER.info("BARELYSTORAGE-SHOTS DONE");
            stage = Stage.DONE;
            minecraft.stop();
        });
    }

    private static void lookAt(String name, Vec3 eye, Vec3 target) {
        then(2, () -> moveTo(eye, target));
        then(50, () -> LOGGER.info("BARELYSTORAGE-SHOTS look {} hit={}", name, Minecraft.getInstance().hitResult));
        shoot("look_" + name, 2);
    }

    /** Switches the SMWTI overlay on for this run only, in memory (the dev folder's config file keeps its own setting). */
    private static void smwtiOn() {
        try {
            var f = Class.forName("com.itmecasey.smwti.SmwtiConfig").getDeclaredField("ENABLED");
            f.setAccessible(true);
            Object value = f.get(null);
            for (var m : value.getClass().getMethods()) {
                if (m.getName().equals("set") && m.getParameterCount() == 1) {
                    m.invoke(value, true);
                    break;
                }
            }
            LOGGER.info("BARELYSTORAGE-SHOTS smwti overlay on for this run");
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LOGGER.warn("BARELYSTORAGE-SHOTS could not switch the SMWTI overlay on: {}", e.toString());
        }
    }

    private static void lookSteps(int y) {
        then(2, ShotTour::smwtiOn);
        lookAt("rack", new Vec3(0.5, y + 1.0, -2.0), new Vec3(0.5, y + 0.5, 0.5));
        lookAt("assembler", new Vec3(6.5, y + 1.2, -1.5), new Vec3(6.5, y + 0.5, 0.5));
        lookAt("interface_node", new Vec3(9.5, y + 3.6, -1.5), new Vec3(9.5, y + 2.5, 0.5));
        lookAt("storage_bus_north", new Vec3(2.8, y + 1.5, -1.2), new Vec3(2.8, y + 1.5, 0.5));
        lookAt("import_node_east", new Vec3(11.0, y + 0.85, 0.5), new Vec3(9.5, y + 0.85, 0.5));
        then(20, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.options.pauseOnLostFocus = pauseOnLostFocus;
            LOGGER.info("BARELYSTORAGE-SHOTS DONE");
            stage = Stage.DONE;
            minecraft.stop();
        });
    }

    private static String beiBox() {
        try {
            Class<?> c = Class.forName("com.itmecasey.bei.client.BrowserPanel");
            var f = c.getDeclaredField("box");
            f.setAccessible(true);
            return ((net.minecraft.client.gui.components.EditBox) f.get(null)).getValue();
        } catch (ReflectiveOperationException e) {
            return "?" + e;
        }
    }

    private static void beiTypeInBox(String text) {
        try {
            Class<?> c = Class.forName("com.itmecasey.bei.client.BrowserPanel");
            var f = c.getDeclaredField("box");
            f.setAccessible(true);
            ((net.minecraft.client.gui.components.EditBox) f.get(null)).setValue(text);
        } catch (ReflectiveOperationException e) {
            LOGGER.error("BARELYSTORAGE-SHOTS bei box failed", e);
        }
    }

    private static void searchLog(String label) {
        var screen = Screens.current();
        String terminal = screen instanceof com.itmecasey.barelystorage.client.TerminalScreen t ? t.devSearchText() : "(no terminal)";
        LOGGER.info("BARELYSTORAGE-SHOTS search {}: terminal='{}' bei='{}'", label, terminal, beiBox());
    }

    private static void searchSteps(int y) {
        then(30, () -> moveTo(new Vec3(2.5, y + 1.0, -2.0), new Vec3(2.5, y + 0.5, 0.5)));
        then(10, () -> open(new BlockPos(2, y, 0)));
        then(30, () -> {
            var screen = Screens.current();
            if (screen instanceof com.itmecasey.barelystorage.client.TerminalScreen t) {
                LOGGER.info("BARELYSTORAGE-SHOTS search sync on={}", t.devToggleSync());
            }
        });
        then(10, () -> {
            if (Screens.current() instanceof com.itmecasey.barelystorage.client.TerminalScreen t) {
                t.devSetSearch("iron");
            }
        });
        then(20, () -> searchLog("after typing in the terminal"));
        shoot("search_typed_in_terminal", 5);
        then(2, () -> beiTypeInBox("gold"));
        then(20, () -> searchLog("after typing in BEI"));
        shoot("search_typed_in_bei", 5);
        then(2, () -> close());
        then(20, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.options.pauseOnLostFocus = pauseOnLostFocus;
            LOGGER.info("BARELYSTORAGE-SHOTS DONE");
            stage = Stage.DONE;
            minecraft.stop();
        });
    }

    // ---- BEI recipe popup and the plus button (reached by reflection: BEI is not a compile dependency) ----

    private static Object beiStatic(String field) throws ReflectiveOperationException {
        var f = Class.forName("com.itmecasey.bei.client.RecipePopup").getDeclaredField(field);
        f.setAccessible(true);
        return f.get(null);
    }

    private static void beiOpenBread() {
        try {
            Class.forName("com.itmecasey.bei.client.RecipePopup").getMethod("open", Item.class, boolean.class).invoke(null, Items.BREAD, false);
        } catch (ReflectiveOperationException e) {
            LOGGER.error("BARELYSTORAGE-SHOTS bei open failed", e);
        }
    }

    private static void beiReport(String label) {
        try {
            List<?> plus = (List<?>) beiStatic("PLUS");
            List<?> dimmed = (List<?>) beiStatic("DIMMED");
            LOGGER.info("BARELYSTORAGE-SHOTS bei {}: plus buttons={} dimmed={} screen={}", label, plus.size(), dimmed.size(),
                    Screens.current() == null ? "none" : Screens.current().getClass().getSimpleName());
        } catch (ReflectiveOperationException e) {
            LOGGER.error("BARELYSTORAGE-SHOTS bei report failed", e);
        }
    }

    private static void beiClickPlus() {
        try {
            List<?> plus = (List<?>) beiStatic("PLUS");
            if (plus.isEmpty()) {
                LOGGER.error("BARELYSTORAGE-SHOTS bei click: no plus button drawn");
                return;
            }
            Object first = plus.get(0);
            var rx = first.getClass().getDeclaredMethod("x");
            var ry = first.getClass().getDeclaredMethod("y");
            rx.setAccessible(true);
            ry.setAccessible(true);
            int x = (Integer) rx.invoke(first) + 6;
            int yy = (Integer) ry.invoke(first) + 6;
            var event = new net.minecraft.client.input.MouseButtonEvent(x, yy, new net.minecraft.client.input.MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0));
            Object consumed = Class.forName("com.itmecasey.bei.client.RecipePopup").getMethod("mouseClicked", net.minecraft.client.input.MouseButtonEvent.class).invoke(null, event);
            LOGGER.info("BARELYSTORAGE-SHOTS bei click at {},{} consumed={}", x, yy, consumed);
        } catch (ReflectiveOperationException e) {
            LOGGER.error("BARELYSTORAGE-SHOTS bei click failed", e);
        }
    }

    private static void beiSteps(int y) {
        then(30, () -> moveTo(new Vec3(4.5, y + 1.0, -2.0), new Vec3(4.5, y + 0.5, 0.5)));
        then(10, () -> open(new BlockPos(4, y, 0)));
        then(30, ShotTour::beiOpenBread);
        then(20, () -> beiReport("pattern terminal"));
        shoot("bei_plus_enabled", 5);
        then(2, ShotTour::beiClickPlus);
        then(15, () -> onServer(server -> {
            ServerPlayer p = server.getPlayerList().getPlayers().get(0);
            if (p.containerMenu instanceof TerminalMenu menu) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < TerminalMenu.GRID; i++) {
                    sb.append(menu.slots.get((menu.tab() == TerminalTab.PATTERN ? TerminalMenu.INPUT : TerminalMenu.CRAFT) + i).getItem().getItem().getDescriptionId()).append(' ');
                }
                LOGGER.info("BARELYSTORAGE-SHOTS bei grid after click: {}", sb);
            }
        }));
        shoot("bei_grid_after_click", 5);
        then(2, () -> close());
        then(10, () -> Screens.open(new net.minecraft.client.gui.screens.inventory.InventoryScreen(player())));
        then(20, ShotTour::beiOpenBread);
        then(20, () -> beiReport("inventory screen"));
        shoot("bei_plus_inventory", 5);
        then(2, () -> close());
        then(20, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.options.pauseOnLostFocus = pauseOnLostFocus;
            LOGGER.info("BARELYSTORAGE-SHOTS DONE");
            stage = Stage.DONE;
            minecraft.stop();
        });
    }

    /** Play mode: keeps the two racks charged so the room keeps working while someone plays. */
    private static void refill() {
        if (++refillTimer % 100 != 0) {
            return;
        }
        server("kill @e[type=!player,type=!item]", "time set noon", "weather clear");
        onServer(server -> {
            ServerLevel level = server.overworld();
            for (int dy = 0; dy <= 1; dy++) {
                if (level.getBlockEntity(new BlockPos(0, ground + dy, 0)) instanceof RackBlockEntity r) {
                    r.setEnergy(r.maxEnergy());
                }
            }
        });
    }

    private static ItemStack encoded(Pattern.Kind kind, ItemStack out, ItemStack... in) {
        var reg = Minecraft.getInstance().getSingleplayerServer().registryAccess();
        List<Pattern.Stack> inputs = new java.util.ArrayList<>();
        for (ItemStack s : in) {
            inputs.add(new Pattern.Stack(com.itmecasey.barelystorage.Keys.of(s, reg), s.getCount()));
        }
        ItemStack stack = new ItemStack(ModContent.item(kind == Pattern.Kind.CRAFTING ? "crafting_pattern" : "processing_pattern"));
        PatternItem.write(stack, new Pattern(kind, inputs, List.of(new Pattern.Stack(com.itmecasey.barelystorage.Keys.of(out, reg), out.getCount()))));
        return stack;
    }

    private static void fillPatternGrid(MinecraftServer server) {
        ServerPlayer p = server.getPlayerList().getPlayers().get(0);
        if (!(p.containerMenu instanceof TerminalMenu menu)) {
            return;
        }
        List<ItemStack> grid = new java.util.ArrayList<>();
        for (Item item : new Item[] {Items.OAK_PLANKS, Items.OAK_PLANKS, Items.OAK_PLANKS, Items.AIR, Items.STICK, Items.AIR, Items.AIR, Items.STICK, Items.AIR}) {
            grid.add(new ItemStack(item));
        }
        menu.fill(grid, List.of());
        menu.clickMenuButton(p, TerminalMenu.SUBSTITUTES);
        menu.slots.get(TerminalMenu.BLANK).set(new ItemStack(ModContent.item("blank_pattern"), 48));
        menu.broadcastChanges();
    }

    /** Sets one grid slot of the open terminal and leaves the others as they are. */
    private static void setGrid(int slot, Item item) {
        onServer(server -> {
            ServerPlayer p = server.getPlayerList().getPlayers().get(0);
            if (p.containerMenu instanceof TerminalMenu menu) {
                List<ItemStack> grid = new java.util.ArrayList<>();
                int from = menu.tab() == TerminalTab.PATTERN ? TerminalMenu.INPUT : TerminalMenu.CRAFT;
                for (int i = 0; i < TerminalMenu.GRID; i++) {
                    grid.add(i == slot ? new ItemStack(item) : menu.slots.get(from + i).getItem().copy());
                }
                menu.fill(grid, List.of());
                menu.broadcastChanges();
            }
        });
    }

    /** A Monolith from the world with every stage of Mnemite, and an Etcher without energy, with it, and at work. */
    private static void mnemite(net.minecraft.server.level.ServerLevel level, BlockPos at) {
        for (int x = -3; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                level.setBlock(at.offset(x, -1, z), net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState(), 3);
            }
        }
        com.itmecasey.barelystorage.world.MonolithFeature.place(level, net.minecraft.util.RandomSource.create(4), at.offset(1, 0, 3));
        BlockPos living = at.offset(-2, 0, 1);
        level.setBlock(living, ModContent.block("living_monolith").defaultBlockState(), 3);
        for (Direction side : new Direction[] {Direction.UP, Direction.NORTH, Direction.EAST, Direction.WEST}) {
            for (int i = 0; i < (side == Direction.UP ? 3 : side == Direction.NORTH ? 2 : side == Direction.EAST ? 3 : 1); i++) {
                com.itmecasey.barelystorage.block.LivingMonolithBlock.grow(level, living, side);
            }
        }
        for (int i = 0; i < 3; i++) {
            BlockPos pos = at.offset(i - 1, 0, -1);
            level.setBlock(pos, ModContent.block("etcher").defaultBlockState(), 3);
            var etcher = (com.itmecasey.barelystorage.block.EtcherBlockEntity) level.getBlockEntity(pos);
            etcher.battery.set(i == 0 ? 0 : 28000);
            if (i == 2) {
                etcher.slots.setItem(0, new ItemStack(ModContent.item("blank_wafer"), 64));
                etcher.slots.setItem(1, new ItemStack(Items.DIAMOND, 64));
                etcher.slots.setItem(2, new ItemStack(Items.ENDER_PEARL, 16));
                etcher.slots.setItem(3, new ItemStack(ModContent.item("quantum_chip"), 3));
                etcher.upgrades.setItem(1, new ItemStack(ModContent.item("upgrade_efficiency")));
            }
        }
    }

    /** Racks with every kind of drive, light and blade facing each way, and an Interface with Assemblers at work. */
    private static void machines(net.minecraft.server.level.ServerLevel level, BlockPos at) {
        String[] tiers = {"iron", "steel", "gold", "obsidian", "quantum"};
        Direction[] ways = {Direction.NORTH, Direction.WEST, Direction.SOUTH, Direction.EAST};
        for (int i = 0; i < 4; i++) {
            BlockPos pos = at.offset(i % 2 - 1, i / 2, 0);
            level.setBlock(pos, ModContent.blocks().get("server_rack").defaultBlockState().setValue(com.itmecasey.barelystorage.block.RackBlock.FACING, i < 2 ? ways[0] : ways[i]), 3);
            RackBlockEntity rack = (RackBlockEntity) level.getBlockEntity(pos);
            rack.setEnergy(i == 1 ? 0 : rack.maxEnergy());
            for (int k = 0; k < 10; k++) {
                if (k != 7) {
                    ItemStack drive = new ItemStack(ModContent.item("cartridge_" + tiers[k % 5]));
                    if (k == 5) {
                        com.itmecasey.barelystorage.Cartridge full = new com.itmecasey.barelystorage.Cartridge(com.itmecasey.barelystorage.Tier.IRON);
                        full.insert(com.itmecasey.barelystorage.Keys.of(new ItemStack(Items.DIRT), level.registryAccess()), full.capacity(), false);
                        com.itmecasey.barelystorage.item.CartridgeItem.write(drive, full);
                    }
                    rack.drives.setItem(k, drive);
                }
            }
            rack.blades.setItem(0, new ItemStack(ModContent.item("basic_core")));
            rack.blades.setItem(1, new ItemStack(ModContent.item("ram_blade")));
            rack.blades.setItem(2, new ItemStack(ModContent.item("quantum_core")));
        }
        // A rack, an Interface Block beside it, and a machine on its other sides.
        BlockPos block = at.offset(0, 0, 3);
        level.setBlock(block.west(), ModContent.blocks().get("server_rack").defaultBlockState(), 3);
        RackBlockEntity store = (RackBlockEntity) level.getBlockEntity(block.west());
        store.setEnergy(store.maxEnergy());
        store.drives.setItem(0, new ItemStack(ModContent.item("cartridge_gold")));
        level.setBlock(block, ModContent.blocks().get("interface_block").defaultBlockState(), 3);
        level.setBlock(block.east(), net.minecraft.world.level.block.Blocks.FURNACE.defaultBlockState(), 3);
        level.setBlock(block.above(), net.minecraft.world.level.block.Blocks.HOPPER.defaultBlockState(), 3);
        level.setBlock(block.south(), ModContent.blocks().get("assembler").defaultBlockState(), 3);
        ((AssemblerBlockEntity) level.getBlockEntity(block.south())).setStandalone(false);
        com.itmecasey.barelystorage.machine.InterfaceMachine feeder = ((com.itmecasey.barelystorage.block.InterfaceBlockEntity) level.getBlockEntity(block)).machine();
        int slot = 0;
        for (ItemStack stack : new ItemStack[] {new ItemStack(Items.IRON_INGOT, 64), new ItemStack(Items.REDSTONE, 41), new ItemStack(Items.COAL, 64), new ItemStack(Items.GLASS)}) {
            var key = com.itmecasey.barelystorage.Keys.of(stack, level.registryAccess());
            store.cart(0).insert(key, slot == 2 ? 400 : slot == 3 ? 0 : stack.getCount(), false);
            feeder.stock.want(slot++, key, slot == 3 ? 128 : 64);
        }
        feeder.patterns.setItem(0, encoded(Pattern.Kind.CRAFTING, new ItemStack(Items.STICK, 4), new ItemStack(Items.OAK_PLANKS, 2)));
        feeder.setSide(Direction.UP, com.itmecasey.barelystorage.machine.InterfaceMachine.Side.IN);
        feeder.setSide(Direction.EAST, com.itmecasey.barelystorage.machine.InterfaceMachine.Side.OUT);
        feeder.setSide(Direction.DOWN, com.itmecasey.barelystorage.machine.InterfaceMachine.Side.BLOCKED);
        level.setBlock(block.west(2), ModContent.block("crafting_core").defaultBlockState(), 3);
        var core = (com.itmecasey.barelystorage.block.CraftingCoreBlockEntity) level.getBlockEntity(block.west(2));
        String[] blades = {"quantum_core", "quantum_core", "basic_core", "basic_core", "ram_blade", "ram_blade", "ram_blade", "ram_blade"};
        for (int i = 0; i < blades.length; i++) {
            core.blades.setItem(i, new ItemStack(ModContent.item(blades[i])));
        }
        level.setBlock(block.west(3), ModContent.block("drive_dock").defaultBlockState(), 3);
        var dock = (com.itmecasey.barelystorage.block.DriveDockBlockEntity) level.getBlockEntity(block.west(3));
        dock.drive.setItem(0, new ItemStack(ModContent.item("cartridge_gold")));
        dock.setMode(com.itmecasey.barelystorage.block.DriveDockBlockEntity.FILL);
        BlockPos pipe = at.offset(1, 0, 0);
        level.setBlock(pipe, ModContent.blocks().get(ModContent.PIPE).defaultBlockState(), 3);
        for (Direction side : new Direction[] {Direction.EAST, Direction.UP}) {
            ((SidePartHost) level.getBlockEntity(pipe)).parts().add(side, ModContent.part("interface_node").create());
            level.setBlock(pipe.relative(side), ModContent.blocks().get("assembler").defaultBlockState(), 3);
            AssemblerBlockEntity assembler = (AssemblerBlockEntity) level.getBlockEntity(pipe.relative(side));
            assembler.setStandalone(false);
            assembler.begin(PatternItem.read(encoded(Pattern.Kind.CRAFTING, side == Direction.UP ? new ItemStack(Items.IRON_PICKAXE) : new ItemStack(Items.PISTON), new ItemStack(Items.STICK))), 64, side.getOpposite());
        }
        level.setBlock(at.offset(3, 1, 0), ModContent.blocks().get("assembler").defaultBlockState(), 3);
        ((AssemblerBlockEntity) level.getBlockEntity(at.offset(3, 1, 0))).setStandalone(false);
    }

    private static void rack(java.util.function.Consumer<com.itmecasey.barelystorage.client.RackScreen> with) {
        if (Screens.current() instanceof com.itmecasey.barelystorage.client.RackScreen screen) {
            with.accept(screen);
        } else {
            LOGGER.error("BARELYSTORAGE-SHOTS no rack is open");
        }
    }

    private static void terminal(java.util.function.Consumer<com.itmecasey.barelystorage.client.TerminalScreen> with) {
        if (Screens.current() instanceof com.itmecasey.barelystorage.client.TerminalScreen screen) {
            with.accept(screen);
        } else {
            LOGGER.error("BARELYSTORAGE-SHOTS no terminal is open");
        }
    }

    private static void open(BlockPos pos) {
        onServer(server -> {
            ServerPlayer p = server.getPlayerList().getPlayers().get(0);
            ServerLevel level = server.overworld();
            // A click on the part that sits on the pipe there, or on the block itself.
            Vec3 point = Vec3.atCenterOf(pos);
            if (level.getBlockEntity(pos) instanceof SidePartHost pipe && !pipe.parts().isEmpty()) {
                SidePart part = pipe.parts().all().getFirst();
                point = point.add(Vec3.atLowerCornerOf(part.side().getUnitVec3i()).scale(0.4));
            }
            var result = level.getBlockState(pos).useWithoutItem(level, p, new BlockHitResult(point, Direction.NORTH, pos, false));
            LOGGER.info("BARELYSTORAGE-SHOTS open {} block={} result={} menu={}", pos, level.getBlockState(pos).getBlock().getDescriptionId(), result, p.containerMenu.getClass().getSimpleName());
        });
    }

    private static void close() {
        Minecraft minecraft = Minecraft.getInstance();
        if (Screens.current() != null) {
            Screens.current().onClose();
        }
    }

    private static void typeIntoScreen(String text) {
        Minecraft minecraft = Minecraft.getInstance();
        if (Screens.current() != null) {
            for (char c : text.toCharArray()) {
                Screens.current().charTyped(new CharacterEvent(c));
            }
        }
    }

    static void moveTo(Vec3 eye, Vec3 target) {
        Vec3 d = target.subtract(eye);
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
        server(String.format(Locale.ROOT, "tp @a %.3f %.3f %.3f %.2f %.2f", eye.x, eye.y - 1.62, eye.z, yaw, pitch));
        LocalPlayer player = player();
        player.snapTo(eye.x, eye.y - 1.62, eye.z, yaw, pitch);
        player.setYHeadRot(yaw);
        player.setDeltaMovement(Vec3.ZERO);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
    }

    static void shoot(String name, int delay) {
        then(delay, DevView::clearMessages);
        then(2, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            LOGGER.info("BARELYSTORAGE-SHOTS {}", name);
            Screenshot.grab(minecraft.gameDirectory, "barelystorage_" + name + ".png", DevView.frame(), 1,
                    message -> LOGGER.info("BARELYSTORAGE-SHOTS saved {}", name));
        });
    }

    static void then(int delay, Runnable action) {
        STEPS.add(new Step(delay, action));
    }

    private static LocalPlayer player() {
        return Minecraft.getInstance().player;
    }

    static void onServer(java.util.function.Consumer<MinecraftServer> action) {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server != null) {
            server.execute(() -> action.accept(server));
        }
    }

    static void server(String... commands) {
        onServer(server -> {
            for (String command : commands) {
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
            }
        });
    }

    static {
        if (Dev.ENABLED && ENABLED) {
            LOGGER.info("BARELYSTORAGE-SHOTS enabled");
        }
    }
}
