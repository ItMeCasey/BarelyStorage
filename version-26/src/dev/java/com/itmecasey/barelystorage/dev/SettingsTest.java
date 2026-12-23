package com.itmecasey.barelystorage.dev;

import com.itmecasey.barelystorage.ExternalInventory;
import com.itmecasey.barelystorage.Inventories;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.Pattern;
import com.itmecasey.barelystorage.StorageNetwork;
import com.itmecasey.barelystorage.block.AssemblerBlockEntity;
import com.itmecasey.barelystorage.block.CraftingCoreBlockEntity;
import com.itmecasey.barelystorage.block.DriveDockBlockEntity;
import com.itmecasey.barelystorage.block.InterfaceBlockEntity;
import com.itmecasey.barelystorage.block.RackBlockEntity;
import com.itmecasey.barelystorage.item.CartridgeItem;
import com.itmecasey.barelystorage.machine.BusMachine;
import com.itmecasey.barelystorage.machine.ExportMachine;
import com.itmecasey.barelystorage.machine.ImportMachine;
import com.itmecasey.barelystorage.machine.InterfaceMachine;
import com.itmecasey.barelystorage.machine.Machine;
import com.itmecasey.barelystorage.machine.SensorMachine;
import com.itmecasey.barelystorage.menu.DriveDockMenu;
import com.itmecasey.barelystorage.menu.NodeMenu;
import com.itmecasey.barelystorage.menu.RackMenu;
import com.itmecasey.barelystorage.menu.TerminalPackets;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;

/** The settings part of {@link SelfTest}: what the rack, bus, Interface and Assembler screens change, and that it works and stays. */
final class SettingsTest {
    private final ServerLevel level;
    private final BlockPos at;
    private final RackBlockEntity rack;
    private final ServerPlayer player;

    private SettingsTest(ServerLevel level, BlockPos at) {
        this.level = level;
        this.at = at;
        this.rack = SelfTest.rack(at);
        this.player = new ServerPlayer(level.getServer(), level, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "selftest"), ClientInformation.createDefault());
        rack.setEnergy(rack.maxEnergy());
        rack.drives.setItem(0, drive("iron"));
        rack.drives.setItem(9, drive("steel"));
        SelfTest.place(at.east(), ModContent.PIPE);
        SelfTest.tick(rack);
    }

    static void run(ServerLevel level, BlockPos at) {
        BlockPos from = at.offset(-1, -2, -2);
        BlockPos to = at.offset(4, 2, 2);
        SelfTest.clear(from, to);
        SettingsTest test = new SettingsTest(level, at);
        test.drives();
        test.buses();
        test.storageBus();
        test.feeder();
        test.assembler();
        test.stock();
        test.interfaceBlock();
        test.craftingCore();
        test.fuzzy();
        test.stockSensor();
        test.driveDock();
        test.infinityDrive();
        SelfTest.clear(from, to);
    }

    private static ItemStack drive(String tier) {
        return new ItemStack(ModContent.item("cartridge_" + tier));
    }

    private long stored(Item item) {
        return net().pool().count(SelfTest.key(item));
    }

    private StorageNetwork net() {
        return StorageNetwork.find(level, at);
    }

    private long in(int slot, Item item) {
        ItemStack drive = rack.drives.getItem(slot);
        return CartridgeItem.read(drive, ((CartridgeItem) drive.getItem()).tier()).count(SelfTest.key(item));
    }

    private void drives() {
        RackMenu menu = new RackMenu(1, player.getInventory(), rack);
        menu.set(new TerminalPackets.Drive(1, 9, TerminalPackets.Drive.PRIORITY, 5, ItemStack.EMPTY));
        net().insert(new ItemStack(Items.DIRT, 10));
        SelfTest.verdict("a_drive_with_a_higher_priority_fills_first", in(9, Items.DIRT) == 10 && in(0, Items.DIRT) == 0, "tenth=" + in(9, Items.DIRT));
        menu.set(new TerminalPackets.Drive(1, 9, 4, 0, new ItemStack(Items.DIAMOND)));
        net().insert(new ItemStack(Items.STONE, 7));
        net().insert(new ItemStack(Items.DIAMOND, 7));
        SelfTest.verdict("a_drive_filter_takes_only_these", in(9, Items.STONE) == 0 && in(0, Items.STONE) == 7 && in(9, Items.DIAMOND) == 7, "stone=" + in(0, Items.STONE));
        SelfTest.verdict("what_a_filter_shuts_out_still_comes_out", net().extract(SelfTest.key(Items.DIRT), 10).getCount() == 10, "");
        menu.set(new TerminalPackets.Drive(1, 9, TerminalPackets.Drive.DENIES, 1, ItemStack.EMPTY));
        net().insert(new ItemStack(Items.DIAMOND, 3));
        net().insert(new ItemStack(Items.DIRT, 3));
        SelfTest.verdict("a_drive_filter_takes_all_but_these", in(0, Items.DIAMOND) == 3 && in(9, Items.DIRT) == 3, "diamonds=" + in(0, Items.DIAMOND));
        rack.blades.setItem(3, new ItemStack(ModContent.item("ram_blade")));
        CompoundTag saved = rack.saveWithoutMetadata(level.registryAccess());
        RackBlockEntity copy = new RackBlockEntity(at, level.getBlockState(at));
        copy.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
        SelfTest.verdict("a_rack_keeps_slots_and_drive_settings", copy.driveSettings(9).priority() == 5 && copy.driveSettings(9).denies() && copy.driveSettings(9).filter().get(4) != null
                && copy.drives.getItem(9).is(ModContent.item("cartridge_steel")) && copy.drives.getItem(1).isEmpty() && !copy.blades.getItem(3).isEmpty()
                && copy.blades.getItem(0).isEmpty(), copy.driveSettings(9).toString());
        rack.refreshLook();
        CompoundTag sent = rack.getUpdateTag(level.registryAccess());
        SelfTest.verdict("players_get_the_look_of_a_rack_and_not_its_contents", !sent.contains("drives") && rack.look().pieces().size() == 6, sent.toString());
        menu.set(new TerminalPackets.Drive(1, 40, TerminalPackets.Drive.PRIORITY, 5, ItemStack.EMPTY));
        menu.set(new TerminalPackets.Drive(1, 9, 77, 5, ItemStack.EMPTY));
        rack.drives.setItem(9, ItemStack.EMPTY);
        rack.blades.setItem(3, ItemStack.EMPTY);
    }

    private Container barrel(Direction side) {
        level.setBlock(at.east().relative(side), Blocks.BARREL.defaultBlockState(), 3);
        return (Container) level.getBlockEntity(at.east().relative(side));
    }

    private static void work(Machine machine) {
        for (int i = 0; i < 40; i++) {
            machine.tick();
        }
    }

    private NodeMenu menu(NodeMenu.Layout layout, Machine machine) {
        return NodeMenu.server(layout, 1, player.getInventory(), machine);
    }

    private void buses() {
        BlockPos pipe = at.east();
        Container from = barrel(Direction.UP);
        from.setItem(0, new ItemStack(Items.COAL, 5));
        from.setItem(1, new ItemStack(Items.FLINT, 5));
        SelfTest.placeNode(pipe, "import_node", Direction.UP);
        ImportMachine in = SelfTest.machine(pipe, Direction.UP);
        NodeMenu menu = menu(NodeMenu.Layout.IMPORT, in);
        in.filter.setItem(0, new ItemStack(Items.COAL));
        menu.clickMenuButton(player, NodeMenu.DENIES);
        menu.clickMenuButton(player, NodeMenu.REDSTONE);
        work(in);
        boolean waited = stored(Items.FLINT) == 0;
        level.setBlock(pipe.south(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
        work(in);
        level.setBlock(pipe.south(), Blocks.AIR.defaultBlockState(), 3);
        SelfTest.verdict("an_import_bus_waits_for_redstone_and_leaves_out_its_filter", waited && stored(Items.FLINT) == 5 && stored(Items.COAL) == 0 && menu.facedId().equals("minecraft:barrel"),
                "flint=" + stored(Items.FLINT) + " coal=" + stored(Items.COAL) + " faced=" + menu.facedId());
        Container to = barrel(Direction.DOWN);
        SelfTest.placeNode(pipe, "export_node", Direction.DOWN);
        ExportMachine out = SelfTest.machine(pipe, Direction.DOWN);
        NodeMenu exports = menu(NodeMenu.Layout.EXPORT, out);
        exports.setCarried(new ItemStack(Items.FLINT, 9));
        exports.clicked(exports.areaStart(), 0, ContainerInput.PICKUP, player);
        exports.clicked(exports.areaStart() + 9, 0, ContainerInput.PICKUP, player);
        boolean copied = exports.getCarried().getCount() == 9 && out.filter.getItem(0).getCount() == 1 && out.filter.getItem(9).isEmpty();
        exports.setCarried(ItemStack.EMPTY);
        exports.clickMenuButton(player, NodeMenu.MODE);
        out.filter.setItem(1, new ItemStack(Items.STONE));
        out.tick();
        work(out);
        SelfTest.verdict("an_export_bus_takes_turns", copied && to.countItem(Items.FLINT) == 5 && to.countItem(Items.STONE) == 7, "flint=" + to.countItem(Items.FLINT) + " stone=" + to.countItem(Items.STONE));
        SelfTest.clear(pipe.below(), pipe.above());
        SelfTest.place(pipe, ModContent.PIPE);
    }

    private void storageBus() {
        BlockPos pipe = at.east();
        Container chest = barrel(Direction.UP);
        chest.setItem(0, new ItemStack(Items.EMERALD, 6));
        SelfTest.placeNode(pipe, "storage_bus", Direction.UP);
        BusMachine bus = SelfTest.machine(pipe, Direction.UP);
        NodeMenu menu = menu(NodeMenu.Layout.BUS, bus);
        menu.clickMenuButton(player, NodeMenu.MUCH_HIGHER);
        menu.clickMenuButton(player, NodeMenu.LOWER);
        boolean both = stored(Items.EMERALD) == 6 && bus.priority() == 9 && menu.priority() == 9 && menu.rate() == 1;
        menu.clickMenuButton(player, NodeMenu.MODE);
        net().insert(new ItemStack(Items.BONE, 4));
        SelfTest.tick(rack);
        net().pool().refresh(level.getGameTime(), true);
        boolean onlyIn = stored(Items.EMERALD) == 0 && stored(Items.BONE) == 0 && chest.countItem(Items.BONE) == 4;
        menu.clickMenuButton(player, NodeMenu.MODE);
        net().insert(new ItemStack(Items.STRING, 4));
        boolean onlyOut = stored(Items.EMERALD) == 6 && chest.countItem(Items.STRING) == 0 && stored(Items.STRING) == 4;
        SelfTest.verdict("a_storage_bus_goes_both_ways_or_one", both && onlyIn && onlyOut, "both=" + both + " in=" + onlyIn + " out=" + onlyOut);
        SelfTest.clear(pipe.above(), pipe.above());
        SelfTest.clear(pipe, pipe);
        SelfTest.place(pipe, ModContent.PIPE);
    }

    private void feeder() {
        BlockPos pipe = at.east();
        SelfTest.placeNode(pipe, "interface_node", Direction.UP);
        SelfTest.place(pipe.above(), "assembler");
        AssemblerBlockEntity fed = (AssemblerBlockEntity) level.getBlockEntity(pipe.above());
        fed.setStandalone(false);
        fed.refreshLook();
        int pieces = fed.look().pieces().size();
        SelfTest.verdict("an_assembler_shows_a_port_to_its_interface", pieces == 2, "pieces=" + pieces);
        SelfTest.clear(pipe.above(), pipe.above());
        InterfaceMachine feeder = SelfTest.machine(pipe, Direction.UP);
        NodeMenu menu = menu(NodeMenu.Layout.INTERFACE, feeder);
        Pattern glass = SelfTest.pattern(Pattern.Kind.PROCESSING, new ItemStack(Items.GLASS), new ItemStack(Items.SAND));
        feeder.buffer.setItem(0, new ItemStack(Items.SAND));
        boolean before = feeder.canLoad(glass, 1, level.registryAccess());
        menu.clickMenuButton(player, NodeMenu.MODE);
        SelfTest.verdict("an_interface_takes_one_job_at_a_time", before && !feeder.canLoad(glass, 1, level.registryAccess()), "");
        feeder.upgrades.setItem(0, new ItemStack(ModContent.item("upgrade_capacity")));
        feeder.patterns.setItem(13, SelfTest.encoded(glass));
        feeder.upgrades.setItem(0, ItemStack.EMPTY);
        menu = menu(NodeMenu.Layout.INTERFACE, feeder);
        int slot = menu.areaStart() + 13;
        SelfTest.verdict("a_pattern_in_a_closed_row_can_be_taken_out", menu.rows() == 2 && menu.slots.get(slot).mayPickup(player) && !menu.slots.get(slot).mayPlace(SelfTest.encoded(glass)),
                "rows=" + menu.rows());
        SelfTest.clear(pipe, pipe);
        SelfTest.place(pipe, ModContent.PIPE);
    }

    private void stock() {
        BlockPos pipe = at.east();
        SelfTest.placeNode(pipe, "interface_node", Direction.UP);
        InterfaceMachine feeder = SelfTest.machine(pipe, Direction.UP);
        NodeMenu menu = menu(NodeMenu.Layout.INTERFACE, feeder);
        net().insert(new ItemStack(Items.COPPER_INGOT, 64));
        net().insert(new ItemStack(Items.COPPER_INGOT, 64));
        net().insert(new ItemStack(Items.COPPER_INGOT, 22));
        menu.setCarried(new ItemStack(Items.COPPER_INGOT, 5));
        menu.clicked(menu.stockStart() + 2, 0, ContainerInput.PICKUP, player);
        boolean set = menu.target(2) == 5 && menu.getCarried().getCount() == 5;
        menu.setCarried(ItemStack.EMPTY);
        menu.set(new TerminalPackets.Set(1, false, 2, 100));
        for (int i = 0; i < 400; i++) {
            feeder.tick();
        }
        boolean full = feeder.stock.amount(2) == 100 && stored(Items.COPPER_INGOT) == 50;
        ExternalInventory seen = Inventories.at(level, pipe, Direction.UP);
        ItemStack out = seen == null ? ItemStack.EMPTY : seen.extract(2, 10, false);
        ItemStack rest = seen == null ? ItemStack.EMPTY : seen.insert(new ItemStack(Items.BRICK, 12), false);
        boolean other = Inventories.at(level, pipe, Direction.NORTH) == null;
        for (int i = 0; i < 100; i++) {
            feeder.tick();
        }
        SelfTest.verdict("an_interface_keeps_a_stock_and_stores_what_is_put_in", set && full && out.getCount() == 10 && rest.isEmpty() && other
                        && stored(Items.BRICK) == 12 && feeder.stock.amount(2) == 100 && stored(Items.COPPER_INGOT) == 40,
                "set=" + set + " full=" + full + " out=" + out + " bricks=" + stored(Items.BRICK) + " other=" + other + " stock=" + feeder.stock.amount(2));
        CompoundTag saved = ((net.minecraft.world.level.block.entity.BlockEntity) level.getBlockEntity(pipe)).saveWithoutMetadata(level.registryAccess());
        com.itmecasey.barelystorage.pipe.StoragePipeBlockEntity copy = new com.itmecasey.barelystorage.pipe.StoragePipeBlockEntity(pipe, level.getBlockState(pipe));
        copy.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
        InterfaceMachine again = (InterfaceMachine) ((com.itmecasey.barelystorage.pipe.MachinePart) copy.parts().get(Direction.UP)).machine();
        SelfTest.verdict("a_stock_of_more_than_a_stack_is_saved", again.stock.amount(2) == 100 && again.stock.target(2) == 100 && again.stock.wanted(2) != null, "amount=" + again.stock.amount(2));
        menu.clicked(menu.stockStart() + 2, 1, ContainerInput.PICKUP, player);
        for (int i = 0; i < 400; i++) {
            feeder.tick();
        }
        SelfTest.verdict("a_cleared_stock_goes_back", feeder.stock.isEmpty() && stored(Items.COPPER_INGOT) == 140, "copper=" + stored(Items.COPPER_INGOT));
        SelfTest.clear(pipe, pipe);
        SelfTest.place(pipe, ModContent.PIPE);
    }

    private static ItemStack worn(int damage) {
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        pick.setDamageValue(damage);
        return pick;
    }

    private void fuzzy() {
        BlockPos pipe = at.east();
        Container to = barrel(Direction.DOWN);
        SelfTest.placeNode(pipe, "export_node", Direction.DOWN);
        ExportMachine out = SelfTest.machine(pipe, Direction.DOWN);
        out.filter.setItem(0, worn(0));
        net().insert(worn(5));
        net().insert(worn(9));
        work(out);
        boolean exact = to.countItem(Items.IRON_PICKAXE) == 0;
        out.upgrades.setItem(0, new ItemStack(ModContent.item("upgrade_fuzzy")));
        work(out);
        SelfTest.verdict("a_fuzzy_card_ignores_damage", exact && to.countItem(Items.IRON_PICKAXE) == 2, "exact=" + exact + " moved=" + to.countItem(Items.IRON_PICKAXE));
        SelfTest.clear(pipe.below(), pipe);
        SelfTest.place(pipe, ModContent.PIPE);
    }

    private void stockSensor() {
        BlockPos pipe = at.east();
        SelfTest.placeNode(pipe, "stock_sensor", Direction.UP);
        SensorMachine sensor = SelfTest.machine(pipe, Direction.UP);
        NodeMenu menu = menu(NodeMenu.Layout.SENSOR, sensor);
        menu.setCarried(new ItemStack(Items.CLAY_BALL, 3));
        menu.clicked(menu.areaStart(), 0, ContainerInput.PICKUP, player);
        menu.setCarried(ItemStack.EMPTY);
        menu.set(new TerminalPackets.Set(1, false, 0, 10));
        work(sensor);
        int low = level.getSignal(pipe, Direction.DOWN);
        int side = level.getSignal(pipe, Direction.EAST);
        net().insert(new ItemStack(Items.CLAY_BALL, 10));
        work(sensor);
        int enough = level.getSignal(pipe, Direction.DOWN);
        menu.clickMenuButton(player, NodeMenu.MODE);
        work(sensor);
        int atLeast = level.getSignal(pipe, Direction.DOWN);
        SelfTest.verdict("a_stock_sensor_gives_redstone_at_its_amount", low == 15 && side == 0 && enough == 0 && atLeast == 15 && menu.target(0) == 10,
                "low=" + low + " side=" + side + " enough=" + enough + " at_least=" + atLeast + " limit=" + menu.target(0));
        SelfTest.clear(pipe, pipe);
        SelfTest.place(pipe, ModContent.PIPE);
    }

    private void driveDock() {
        BlockPos pos = at.east(2);
        SelfTest.place(pos, "drive_dock");
        DriveDockBlockEntity dock = (DriveDockBlockEntity) level.getBlockEntity(pos);
        dock.drive.setItem(0, new ItemStack(ModContent.item("cartridge_iron")));
        net().insert(new ItemStack(Items.SLIME_BALL, 50));
        long all = net().totalUsed();
        long slime = stored(Items.SLIME_BALL);
        DriveDockMenu menu = new DriveDockMenu(1, player.getInventory(), dock);
        menu.clickMenuButton(player, DriveDockBlockEntity.FILL);
        run(dock);
        long filled = dock.cart().used();
        boolean full = filled > 0 && net().totalUsed() + filled == all && dock.mode() == DriveDockBlockEntity.STOP && stored(Items.SLIME_BALL) < slime;
        CompoundTag saved = dock.saveWithoutMetadata(level.registryAccess());
        DriveDockBlockEntity copy = new DriveDockBlockEntity(pos, level.getBlockState(pos));
        copy.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
        boolean kept = copy.cart() != null && copy.cart().used() == filled;
        menu.clickMenuButton(player, DriveDockBlockEntity.EMPTY);
        run(dock);
        SelfTest.verdict("a_drive_dock_fills_and_empties_a_drive", full && kept && dock.cart().used() == 0 && net().totalUsed() == all && stored(Items.SLIME_BALL) == slime,
                "filled=" + filled + " full=" + full + " kept=" + kept + " left=" + dock.cart().used() + " all=" + all + " now=" + net().totalUsed());
        SelfTest.clear(pos, pos);
    }

    private void infinityDrive() {
        int bay = 9;
        ItemStack before = rack.drives.getItem(bay).copy();
        ItemStack drive = new com.itmecasey.barelystorage.script.StorageApi().infinityDrive("cobblestone");
        rack.drives.setItem(bay, drive);
        long all = Integer.MAX_VALUE;
        long base = stored(Items.COBBLESTONE) - all;
        int got = net().extract(com.itmecasey.barelystorage.ItemKey.of("minecraft:cobblestone"), 64).getCount();
        long afterTaking = stored(Items.COBBLESTONE);
        boolean took = net().insert(new ItemStack(Items.COBBLESTONE, 64)).isEmpty();
        SelfTest.verdict("an_infinity_drive_never_runs_out", base >= 0 && base < 100000 && got == 64 && afterTaking >= all && took && stored(Items.COBBLESTONE) >= all,
                "base=" + base + " got=" + got + " after=" + afterTaking + " took=" + took);
        rack.drives.setItem(bay, before);
        SelfTest.verdict("an_infinity_drive_leaves_with_its_items", stored(Items.COBBLESTONE) < all, "now=" + stored(Items.COBBLESTONE));
    }

    private void run(DriveDockBlockEntity dock) {
        for (int i = 0; i < 200 && dock.mode() != DriveDockBlockEntity.STOP; i++) {
            dock.work();
        }
    }

    private void craftingCore() {
        BlockPos pos = at.east(2);
        SelfTest.clear(pos, pos);
        rack.blades.clearContent();
        rack.refreshEfficiency();
        int before = rack.upkeep();
        SelfTest.place(pos, "crafting_core");
        CraftingCoreBlockEntity core = (CraftingCoreBlockEntity) level.getBlockEntity(pos);
        core.blades.setItem(0, new ItemStack(ModContent.item("basic_core")));
        core.blades.setItem(5, new ItemStack(ModContent.item("ram_blade")));
        core.blades.setItem(11, new ItemStack(ModContent.item("quantum_core")));
        rack.refreshEfficiency();
        SelfTest.verdict("a_crafting_core_adds_its_blades", net().hardware().threads() == 13 && net().hardware().ram() == 168 && net().hardware().maxDepth() == Integer.MAX_VALUE,
                net().hardware().toString());
        SelfTest.verdict("the_rack_pays_for_a_crafting_core", rack.upkeep() == before + 20, before + " -> " + rack.upkeep());
        CompoundTag saved = core.saveWithoutMetadata(level.registryAccess());
        CraftingCoreBlockEntity copy = new CraftingCoreBlockEntity(pos, level.getBlockState(pos));
        copy.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
        SelfTest.verdict("a_crafting_core_keeps_its_slots", copy.hardware().equals(core.hardware()) && !copy.blades.getItem(11).isEmpty(), copy.hardware().toString());
        SelfTest.clear(pos, pos);
        rack.refreshEfficiency();
        SelfTest.verdict("no_core_no_blades", net().hardware().threads() == 0 && rack.upkeep() == before, "");
    }

    private void interfaceBlock() {
        BlockPos pos = at.east(2);
        SelfTest.clear(pos, pos.east());
        SelfTest.place(pos, "interface_block");
        InterfaceMachine feeder = ((InterfaceBlockEntity) level.getBlockEntity(pos)).machine();
        for (Direction side : new Direction[] {Direction.EAST, Direction.UP}) {
            SelfTest.place(pos.relative(side), "assembler");
            ((AssemblerBlockEntity) level.getBlockEntity(pos.relative(side))).setStandalone(false);
        }
        Pattern sticks = SelfTest.pattern(Pattern.Kind.CRAFTING, new ItemStack(Items.STICK, 4), new ItemStack(Items.OAK_PLANKS, 2));
        feeder.patterns.setItem(0, SelfTest.encoded(sticks));
        net().insert(new ItemStack(Items.OAK_PLANKS, 40));
        int first = net().start(sticks, 10);
        int second = net().start(sticks, 10 - first);
        SelfTest.verdict("assemblers_on_an_interface_block_share_the_runs", net().interfaces.size() == 1 && net().fed.size() == 2 && first == 5 && second == 5 && stored(Items.OAK_PLANKS) == 20,
                "fed=" + net().fed.size() + " first=" + first + " second=" + second);
        NodeMenu menu = menu(NodeMenu.Layout.INTERFACE_BLOCK, feeder);
        menu.set(new TerminalPackets.Set(1, true, Direction.UP.get3DDataValue(), InterfaceMachine.Side.BLOCKED.ordinal()));
        boolean one = net().fed.size() == 1;
        menu.set(new TerminalPackets.Set(1, true, Direction.WEST.get3DDataValue(), InterfaceMachine.Side.BLOCKED.ordinal()));
        boolean off = net().interfaces.isEmpty();
        menu.set(new TerminalPackets.Set(1, true, Direction.WEST.get3DDataValue(), InterfaceMachine.Side.BOTH.ordinal()));
        SelfTest.verdict("a_blocked_side_joins_nothing", one && off && net().interfaces.size() == 1, "one=" + one + " off=" + off);
        SelfTest.clear(pos.above(), pos.above());
        SelfTest.clear(pos.east(), pos.east());
        // Two chests take turns, a job each.
        for (Direction side : new Direction[] {Direction.EAST, Direction.SOUTH}) {
            level.setBlock(pos.relative(side), Blocks.BARREL.defaultBlockState(), 3);
        }
        Pattern glass = SelfTest.pattern(Pattern.Kind.PROCESSING, new ItemStack(Items.GLASS), new ItemStack(Items.SAND));
        feeder.patterns.setItem(1, SelfTest.encoded(glass));
        net().insert(new ItemStack(Items.SAND, 8));
        int runs = 0;
        for (int i = 0; i < 400; i++) {
            if (feeder.buffer.isEmpty() && runs < 8 && i % 40 == 0) {
                runs += net().start(glass, 8 - runs);
            }
            feeder.tick();
        }
        int east = ((Container) level.getBlockEntity(pos.east())).countItem(Items.SAND);
        int south = ((Container) level.getBlockEntity(pos.south())).countItem(Items.SAND);
        SelfTest.verdict("machines_on_an_interface_block_take_turns", east + south == 8 && east > 0 && south > 0, "east=" + east + " south=" + south);
        SelfTest.clear(pos.offset(0, 0, 0), pos.offset(1, 1, 1));
    }

    private void assembler() {
        SelfTest.place(at.east(3), "assembler");
        AssemblerBlockEntity assembler = (AssemblerBlockEntity) level.getBlockEntity(at.east(3));
        assembler.setStandalone(false);
        assembler.begin(SelfTest.pattern(Pattern.Kind.CRAFTING, new ItemStack(Items.STICK, 4), new ItemStack(Items.OAK_PLANKS, 2)), 3, null);
        NodeMenu menu = menu(NodeMenu.Layout.ASSEMBLER, assembler.machine());
        boolean shows = menu.result().is(Items.STICK) && menu.slots.get(menu.areaStart()).getItem().is(Items.OAK_PLANKS) && menu.total() > 0 && menu.faced().isAir();
        menu.clicked(menu.slots.size() - 37, 0, ContainerInput.PICKUP, player);
        boolean early = menu.getCarried().isEmpty();
        for (int i = 0; i < 400 && assembler.waiting().isEmpty(); i++) {
            AssemblerBlockEntity.serverTick(level, assembler.getBlockPos(), level.getBlockState(assembler.getBlockPos()), assembler);
        }
        menu.clicked(menu.slots.size() - 37, 0, ContainerInput.PICKUP, player);
        SelfTest.verdict("results_of_a_lone_assembler_can_be_taken_out", shows && early && menu.getCarried().is(Items.STICK) && menu.getCarried().getCount() == 12 && !assembler.busy(),
                "shows=" + shows + " early=" + early + " carried=" + menu.getCarried());
        menu.setCarried(ItemStack.EMPTY);
    }
}
