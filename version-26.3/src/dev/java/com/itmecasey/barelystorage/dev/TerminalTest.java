package com.itmecasey.barelystorage.dev;

import com.itmecasey.barelycore.api.pipe.SidePartHost;
import com.itmecasey.barelystorage.ItemKey;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.Pattern;
import com.itmecasey.barelystorage.StorageNetwork;
import com.itmecasey.barelystorage.block.RackBlockEntity;
import com.itmecasey.barelystorage.item.CartridgeItem;
import com.itmecasey.barelystorage.item.PatternItem;
import com.itmecasey.barelystorage.item.TerminalItem;
import com.itmecasey.barelystorage.menu.TerminalMenu;
import com.itmecasey.barelystorage.menu.TerminalPackets;
import com.itmecasey.barelystorage.menu.TerminalPackets.Act;
import com.itmecasey.barelystorage.menu.TerminalTab;
import com.itmecasey.barelystorage.pipe.TerminalPart;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The terminal part of {@link SelfTest}: what a player does in one, and what the client is told. */
final class TerminalTest {
    private final ServerLevel level;
    private final BlockPos at;
    private final RackBlockEntity rack;
    private final TerminalPart terminal;
    private final ServerPlayer player;
    private TerminalMenu menu;
    /** What the client knows, by the item's number. */
    private final Map<Integer, TerminalPackets.Line> known = new HashMap<>();
    private final List<CustomPacketPayload> sent = new ArrayList<>();

    private TerminalTest(ServerLevel level, BlockPos at) {
        this.level = level;
        this.at = at;
        this.rack = SelfTest.rack(at);
        rack.drives.setItem(0, new ItemStack(ModContent.item("cartridge_gold")));
        rack.blades.setItem(0, new ItemStack(ModContent.item("quantum_core")));
        rack.setEnergy(rack.maxEnergy());
        SelfTest.placeNode(at.east(), ModContent.TERMINAL, Direction.UP);
        this.terminal = (TerminalPart) ((SidePartHost) level.getBlockEntity(at.east())).parts().get(Direction.UP);
        SelfTest.tick(rack);
        this.player = new ServerPlayer(level.getServer(), level, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "selftest"), ClientInformation.createDefault());
    }

    static void run(ServerLevel level, BlockPos at) {
        BlockPos from = at.offset(-1, -1, -1);
        BlockPos to = at.offset(4, 2, 1);
        SelfTest.clear(from, to);
        TerminalTest test = new TerminalTest(level, at);
        test.items();
        test.crafting();
        test.patterns();
        test.queue();
        test.modules();
        SelfTest.clear(from, to);
    }

    private void open() {
        known.clear();
        sent.clear();
        menu = new TerminalMenu(1, player.getInventory(), terminal);
        menu.sendTo(sent::add);
        look();
    }

    /** One tick, with everything sent going through its packet. */
    private List<TerminalPackets.Line> look() {
        sent.clear();
        menu.broadcastChanges();
        List<TerminalPackets.Line> lines = new ArrayList<>();
        for (CustomPacketPayload payload : List.copyOf(sent)) {
            if (payload instanceof TerminalPackets.Items items) {
                lines.addAll(through(TerminalPackets.Items.CODEC, items).lines());
            }
        }
        for (TerminalPackets.Line line : lines) {
            known.merge(line.serial(), line, (before, now) -> new TerminalPackets.Line(now.serial(), before.stack(), now.count(), now.craftable()));
        }
        return lines;
    }

    private <T> T through(StreamCodec<RegistryFriendlyByteBuf, T> codec, T value) {
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
        codec.encode(buffer, value);
        T back = codec.decode(buffer);
        if (buffer.readableBytes() != 0) {
            throw new IllegalStateException(buffer.readableBytes() + " bytes left of " + value);
        }
        return back;
    }

    private <T extends CustomPacketPayload> T last(Class<T> type) {
        return sent.stream().filter(type::isInstance).map(type::cast).reduce((a, b) -> b).orElse(null);
    }

    private TerminalPackets.Line line(Item item) {
        return known.values().stream().filter(line -> line.stack().is(item)).findFirst().orElse(null);
    }

    private long shown(Item item) {
        return line(item) == null ? -1 : line(item).count();
    }

    private long stored(Item item) {
        return StorageNetwork.find(level, at).pool().count(SelfTest.key(item));
    }

    private void act(Act act, int subject, long amount) {
        menu.act(through(TerminalPackets.Do.CODEC, new TerminalPackets.Do(1, act, subject, amount)), player);
    }

    private void store(Item item, int count) {
        StorageNetwork.find(level, at).insert(new ItemStack(item, count));
    }

    private void items() {
        store(Items.COBBLESTONE, 100);
        store(Items.DIAMOND, 5);
        open();
        SelfTest.verdict("terminal_list_shows_the_stored_items", shown(Items.COBBLESTONE) == 100 && shown(Items.DIAMOND) == 5 && known.size() == 2,
                "cobblestone=" + shown(Items.COBBLESTONE) + " diamond=" + shown(Items.DIAMOND) + " kinds=" + known.size());
        SelfTest.verdict("nothing_is_sent_while_nothing_changes", look().isEmpty() && look().isEmpty(), "");
        int serial = line(Items.COBBLESTONE).serial();
        act(Act.MOVE, serial, 0);
        List<TerminalPackets.Line> lines = look();
        int held = player.getInventory().countItem(Items.COBBLESTONE);
        SelfTest.verdict("shift_click_moves_a_stack_to_the_inventory", stored(Items.COBBLESTONE) == 36 && held == 64, "network=" + stored(Items.COBBLESTONE) + " player=" + held);
        SelfTest.verdict("only_the_changed_item_is_sent_again", lines.size() == 1 && lines.getFirst().stack().isEmpty() && lines.getFirst().count() == 36, lines.toString());
        act(Act.TAKE, serial, 0);
        SelfTest.verdict("a_click_takes_one", stored(Items.COBBLESTONE) == 35 && menu.getCarried().getCount() == 1, "carried=" + menu.getCarried());
        menu.setCarried(new ItemStack(Items.COBBLESTONE, 10));
        act(Act.PUT_ONE, 0, 0);
        int left = menu.getCarried().getCount();
        act(Act.PUT, 0, 0);
        look();
        SelfTest.verdict("what_the_pointer_carries_goes_in", left == 9 && menu.getCarried().isEmpty() && shown(Items.COBBLESTONE) == 45, "left=" + left + " shown=" + shown(Items.COBBLESTONE));
        ItemStack drive = rack.drives.getItem(0);
        long inItem = CartridgeItem.read(drive, ((CartridgeItem) drive.getItem()).tier()).count(SelfTest.key(Items.COBBLESTONE));
        SelfTest.verdict("the_drive_item_agrees_with_the_list", inItem == 45, "item=" + inItem);
        act(Act.LOCATE, serial, 0);
        TerminalPackets.Places places = through(TerminalPackets.Places.CODEC, last(TerminalPackets.Places.class));
        SelfTest.verdict("an_item_is_found_in_its_rack", places.racks() == 1 && places.chests() == 0, places.toString());
        // The rack loses its drive and gets it back: the list follows.
        rack.drives.setItem(0, ItemStack.EMPTY);
        look();
        long without = shown(Items.COBBLESTONE);
        rack.drives.setItem(0, drive);
        look();
        SelfTest.verdict("the_list_follows_a_drive_that_is_taken_out", without == 0 && shown(Items.COBBLESTONE) == 45, "without=" + without + " with=" + shown(Items.COBBLESTONE));
        act(Act.TAKE, 9999, 0);
        act(Act.CRAFT, -5, 1);
        SelfTest.verdict("numbers_that_mean_nothing_do_nothing", menu.getCarried().isEmpty(), "");
        close();
    }

    private void close() {
        // A player without a connection cannot be given what is left in these.
        menu.slots.get(TerminalMenu.BLANK).set(ItemStack.EMPTY);
        menu.slots.get(TerminalMenu.ENCODED).set(ItemStack.EMPTY);
        menu.setCarried(ItemStack.EMPTY);
        menu.removed(player);
        player.getInventory().clearContent();
    }

    private static List<ItemStack> cake() {
        List<ItemStack> grid = new ArrayList<>();
        for (Item item : new Item[] {Items.MILK_BUCKET, Items.MILK_BUCKET, Items.MILK_BUCKET, Items.SUGAR, Items.EGG, Items.SUGAR, Items.WHEAT, Items.WHEAT, Items.WHEAT}) {
            grid.add(new ItemStack(item));
        }
        return grid;
    }

    private void crafting() {
        terminal.with(TerminalTab.CRAFTING);
        store(Items.OAK_PLANKS, 64);
        for (int i = 0; i < 3; i++) {
            store(Items.MILK_BUCKET, 1);
        }
        store(Items.SUGAR, 2);
        store(Items.EGG, 1);
        store(Items.WHEAT, 3);
        open();
        List<ItemStack> sticks = new ArrayList<>(java.util.Collections.nCopies(9, ItemStack.EMPTY));
        sticks.set(1, new ItemStack(Items.OAK_PLANKS));
        sticks.set(4, new ItemStack(Items.OAK_PLANKS));
        menu.fill(through(TerminalPackets.Fill.CODEC, new TerminalPackets.Fill(1, sticks, List.of())).grid(), List.of());
        look();
        boolean ready = menu.ready();
        menu.clicked(TerminalMenu.RESULT, 0, ContainerInput.PICKUP, player);
        int one = menu.getCarried().getCount();
        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(TerminalMenu.RESULT, 0, ContainerInput.QUICK_MOVE, player);
        int many = player.getInventory().countItem(Items.STICK);
        SelfTest.verdict("crafting_page_crafts_from_the_network", ready && one == 4 && many == 64 && stored(Items.OAK_PLANKS) == 64 - 34,
                "ready=" + ready + " one=" + one + " many=" + many + " planks=" + stored(Items.OAK_PLANKS));
        menu.fill(cake(), List.of());
        menu.clicked(TerminalMenu.RESULT, 0, ContainerInput.PICKUP, player);
        look();
        SelfTest.verdict("empty_buckets_stay_after_crafting", menu.getCarried().is(Items.CAKE) && stored(Items.BUCKET) == 3 && stored(Items.MILK_BUCKET) == 0,
                "carried=" + menu.getCarried() + " buckets=" + stored(Items.BUCKET));
        menu.setCarried(ItemStack.EMPTY);
        look();
        menu.clicked(TerminalMenu.RESULT, 0, ContainerInput.PICKUP, player);
        SelfTest.verdict("nothing_is_crafted_without_ingredients", menu.getCarried().isEmpty() && !menu.ready() && menu.lacks(0) && stored(Items.BUCKET) == 3, "lacks milk=" + menu.lacks(0));
        close();
    }

    private void patterns() {
        terminal.with(TerminalTab.PATTERN);
        open();
        player.getInventory().setItem(9, new ItemStack(ModContent.item("blank_pattern"), 5));
        menu.quickMoveStack(player, TerminalMenu.PLAYER);
        int blanks = menu.slots.get(TerminalMenu.BLANK).getItem().getCount();
        menu.fill(cake(), List.of());
        menu.clickMenuButton(player, TerminalMenu.SAVE);
        Pattern cake = PatternItem.read(menu.slots.get(TerminalMenu.ENCODED).getItem());
        SelfTest.verdict("a_pattern_knows_what_stays_behind", blanks == 5 && cake != null && cake.kind() == Pattern.Kind.CRAFTING && cake.outputCount(SelfTest.key(Items.CAKE)) == 1
                && cake.outputCount(SelfTest.key(Items.BUCKET)) == 3 && menu.slots.get(TerminalMenu.BLANK).getItem().getCount() == 4, "blanks=" + blanks + " " + cake);
        menu.slots.get(TerminalMenu.ENCODED).set(ItemStack.EMPTY);
        List<ItemStack> chest = new ArrayList<>(java.util.Collections.nCopies(9, new ItemStack(Items.OAK_PLANKS)));
        chest.set(4, ItemStack.EMPTY);
        menu.fill(chest, List.of());
        menu.clickMenuButton(player, TerminalMenu.SUBSTITUTES);
        menu.clickMenuButton(player, TerminalMenu.SAVE);
        Pattern any = PatternItem.read(menu.slots.get(TerminalMenu.ENCODED).getItem());
        SelfTest.verdict("substitutes_take_any_planks", any != null && any.inputs().getFirst().count() == 8 && any.inputs().getFirst().candidates().contains(SelfTest.key(Items.BIRCH_PLANKS)),
                any == null ? "none" : "candidates=" + any.inputs().getFirst().candidates().size());
        menu.slots.get(TerminalMenu.ENCODED).set(ItemStack.EMPTY);
        List<ItemStack> makes = new ArrayList<>();
        for (Item item : new Item[] {Items.IRON_NUGGET, Items.GOLD_NUGGET, Items.FLINT, Items.CLAY_BALL, Items.BRICK, Items.BONE_MEAL}) {
            makes.add(new ItemStack(item, 2));
        }
        TerminalPackets.Fill fill = through(TerminalPackets.Fill.CODEC, new TerminalPackets.Fill(1, List.of(new ItemStack(Items.GRAVEL, 16)), makes));
        menu.fill(fill.grid(), fill.outputs());
        menu.clickMenuButton(player, TerminalMenu.SAVE);
        Pattern sieve = PatternItem.read(menu.slots.get(TerminalMenu.ENCODED).getItem());
        SelfTest.verdict("a_processing_pattern_has_six_results", sieve != null && sieve.kind() == Pattern.Kind.PROCESSING && sieve.outputs().size() == 6
                && sieve.inputs().getFirst().count() == 16, String.valueOf(sieve == null ? null : sieve.outputs().size()));
        close();
    }

    private void queue() {
        SelfTest.placeNode(at.east(2), "interface_node", Direction.EAST);
        SelfTest.place(at.east(3), "assembler");
        com.itmecasey.barelystorage.machine.InterfaceMachine feeder = SelfTest.machine(at.east(2), Direction.EAST);
        feeder.patterns.setItem(0, SelfTest.encoded(SelfTest.pattern(Pattern.Kind.CRAFTING, new ItemStack(Items.HOPPER), new ItemStack(Items.IRON_INGOT, 5), new ItemStack(Items.CHEST))));
        feeder.patterns.setItem(1, SelfTest.encoded(SelfTest.pattern(Pattern.Kind.CRAFTING, new ItemStack(Items.CHEST), new ItemStack(Items.OAK_PLANKS, 8))));
        store(Items.IRON_INGOT, 3);
        SelfTest.tick(rack);
        terminal.with(TerminalTab.QUEUE);
        open();
        TerminalPackets.Line hopper = line(Items.HOPPER);
        SelfTest.verdict("what_can_be_made_is_in_the_list", hopper != null && hopper.craftable() && hopper.count() == 0, String.valueOf(hopper));
        act(Act.PREVIEW, hopper.serial(), 1);
        look();
        TerminalPackets.Preview preview = through(TerminalPackets.Preview.CODEC, last(TerminalPackets.Preview.class));
        List<TerminalPackets.Need> needs = preview.needs();
        SelfTest.verdict("a_preview_goes_on_after_a_missing_item", needs.size() == 3 && needs.get(0).stored() == 3 && needs.get(0).missing() == 2 && needs.get(1).craft() == 1
                && needs.get(2).depth() == 1 && needs.get(2).stored() == 8 && !preview.problem().getString().isEmpty(), needs.toString());
        store(Items.IRON_INGOT, 7);
        store(Items.OAK_PLANKS, 32);
        act(Act.PREVIEW, hopper.serial(), 2);
        look();
        preview = last(TerminalPackets.Preview.class);
        SelfTest.verdict("a_preview_that_works_has_no_problem", preview.problem().getString().isEmpty() && preview.steps() == 2, preview.toString());
        act(Act.CRAFT, hopper.serial(), 2);
        act(Act.CRAFT, line(Items.CHEST).serial(), 1);
        for (int i = 0; i < 5; i++) {
            SelfTest.tick(rack);
        }
        act(Act.WATCH, 0, 0);
        look();
        TerminalPackets.Queue queue = through(TerminalPackets.Queue.CODEC, last(TerminalPackets.Queue.class));
        SelfTest.verdict("the_queue_page_shows_jobs_and_steps", queue.jobs().size() == 2 && queue.steps().size() == 2 && queue.maxThreads() > 0 && queue.jobs().get(0).stack().is(Items.HOPPER),
                queue.toString());
        int first = queue.jobs().get(0).id();
        int second = queue.jobs().get(1).id();
        act(Act.PAUSE, first, 0);
        boolean next = rack.scheduler().head().id == second;
        act(Act.RESUME, first, 0);
        act(Act.RAISE, second, 0);
        boolean raised = rack.scheduler().jobs().getFirst().id == second;
        act(Act.CANCEL, first, 0);
        act(Act.CANCEL, second, 0);
        SelfTest.verdict("jobs_can_wait_go_first_and_be_canceled", next && raised && rack.scheduler().jobs().isEmpty(), "next=" + next + " raised=" + raised);
        close();
    }

    private void modules() {
        open();
        SelfTest.verdict("a_terminal_opens_on_its_last_page", menu.tab() == TerminalTab.QUEUE, menu.tab().name());
        player.getInventory().setItem(9, TerminalTab.CRAFTING.moduleStack());
        ItemStack twice = menu.quickMoveStack(player, TerminalMenu.PLAYER);
        long asItem = stored(ModContent.item(TerminalTab.CRAFTING.module()));
        SelfTest.verdict("a_second_module_of_a_kind_does_not_go_in", twice.isEmpty() && asItem == 1, "stored=" + asItem);
        int queue = -1;
        for (int i = 0; i < TerminalTab.MODULES; i++) {
            queue = TerminalTab.of(terminal.modules().getItem(i)) == TerminalTab.QUEUE ? i : queue;
        }
        menu.clicked(TerminalMenu.MODULE + queue, 0, ContainerInput.PICKUP, player);
        look();
        SelfTest.verdict("taking_a_module_out_closes_its_page", menu.tab() == TerminalTab.ITEMS && !menu.has(TerminalTab.QUEUE) && menu.getCarried().is(ModContent.item("queue_module")),
                "tab=" + menu.tab() + " carried=" + menu.getCarried());
        menu.setCarried(ItemStack.EMPTY);
        close();
        ItemStack old = new ItemStack(ModContent.item("pattern_terminal"));
        TerminalPart part = (TerminalPart) TerminalItem.part(((TerminalItem) old.getItem()).partType(), TerminalTab.PATTERN);
        List<ItemStack> inside = new ArrayList<>();
        part.contents(inside::add);
        SelfTest.verdict("an_old_terminal_brings_its_module", part.item().is(ModContent.item(ModContent.TERMINAL)) && inside.size() == 1 && inside.getFirst().is(ModContent.item("pattern_module")),
                part.item() + " with " + inside);
    }
}
