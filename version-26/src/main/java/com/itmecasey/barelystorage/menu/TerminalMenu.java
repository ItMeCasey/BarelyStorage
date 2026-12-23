package com.itmecasey.barelystorage.menu;

import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.api.layout.UpgradeStripLayout;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.barelystorage.CraftPlan;
import com.itmecasey.barelystorage.ItemKey;
import com.itmecasey.barelystorage.Keys;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.Pattern;
import com.itmecasey.barelystorage.ScriptEvents;
import com.itmecasey.barelystorage.StorageNetwork;
import com.itmecasey.barelystorage.block.RackBlockEntity;
import com.itmecasey.barelystorage.item.PatternItem;
import com.itmecasey.barelystorage.version.MenuSlot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.Nullable;

/**
 * A terminal: the network's items, a crafting grid, a workbench for patterns and the crafting queue, one page for each module in
 * it. The items are not slots: {@link ItemSync} tells the client about them, which searches and sorts them itself.
 */
public class TerminalMenu extends StorageMenu {
    public static final int GRID = 9;
    public static final int OUTPUTS = 6;
    // Slots, in order.
    public static final int CRAFT = 0;
    public static final int RESULT = CRAFT + GRID;
    public static final int INPUT = RESULT + 1;
    public static final int OUTPUT = INPUT + GRID;
    public static final int BLANK = OUTPUT + OUTPUTS;
    public static final int ENCODED = BLANK + 1;
    public static final int MODULE = ENCODED + 1;
    public static final int PLAYER = MODULE + TerminalTab.MODULES;
    // Buttons.
    public static final int SHOW = 0;
    public static final int CLEAR = 10;
    public static final int SAVE = 11;
    public static final int SUBSTITUTES = 12;
    public static final int MAKES_CRAFTING = 20;
    public static final int MAKES_PROCESSING = 21;
    // Numbers the client is told.
    private static final int TAB = 0;
    private static final int ONLINE = 1;
    private static final int FILLED = 2;
    private static final int PROCESSING = 3;
    private static final int TAGS = 4;
    private static final int READY = 5;
    private static final int LACKS = 6;
    private static final int NUMBERS = LACKS + 1;
    /** Size of the window without the rows of items, and its width. */
    public static final int WIDTH = 186;
    public static final int FIXED_HEIGHT = 209;
    public static final int LIST_TOP = 57;
    public static final UpgradeStripLayout STRIP = UpgradeStripLayout.beside(WIDTH, TerminalTab.MODULES);

    @Nullable
    private final TerminalHost host;
    private final Player owner;
    private final ContainerData data = new SimpleContainerData(NUMBERS);
    private final Container modules;
    private final Container craft = new SimpleContainer(GRID);
    private final Container crafted = new SimpleContainer(1);
    private final Container inputs = new SimpleContainer(GRID);
    private final Container outputs = new SimpleContainer(OUTPUTS);
    private final Container blank = new SimpleContainer(1);
    private final Container encoded = new SimpleContainer(1);
    @Nullable
    private RecipeHolder<CraftingRecipe> recipe;
    private final ItemSync sync = new ItemSync();
    private final TerminalItems shown = new TerminalItems();
    private Consumer<CustomPacketPayload> out;
    private int watched;
    private int age;
    @Nullable
    private TerminalPackets.Do preview;

    /** Client side. */
    public TerminalMenu(int id, Inventory inventory) {
        this(id, inventory, null);
    }

    public TerminalMenu(int id, Inventory inventory, @Nullable TerminalHost host) {
        super(ModContent.TERMINAL_MENU.get(), id);
        this.host = host;
        this.owner = inventory.player;
        this.modules = host == null ? new SimpleContainer(TerminalTab.MODULES) : host.modules();
        this.out = payload -> {
            if (owner instanceof ServerPlayer player) {
                BarelyCorePayloads.sendToPlayer(player, payload);
            }
        };
        for (int i = 0; i < GRID; i++) {
            addSlot(new Cell(Use.GHOST, TerminalTab.CRAFTING, craft, i));
        }
        addSlot(new Cell(Use.SHOWN, TerminalTab.CRAFTING, crafted, 0));
        for (int i = 0; i < GRID; i++) {
            addSlot(new Cell(Use.GHOST, TerminalTab.PATTERN, inputs, i));
        }
        for (int i = 0; i < OUTPUTS; i++) {
            addSlot(new Cell(Use.GHOST, TerminalTab.PATTERN, outputs, i));
        }
        addSlot(new Cell(Use.BLANK, TerminalTab.PATTERN, blank, 0));
        addSlot(new Cell(Use.TAKEN, TerminalTab.PATTERN, encoded, 0));
        for (int i = 0; i < TerminalTab.MODULES; i++) {
            addSlot(new Cell(Use.MODULE, null, modules, i));
        }
        for (int i = 0; i < 36; i++) {
            addSlot(new Cell(Use.PLAYER, null, inventory, i < 27 ? i + 9 : i - 27));
        }
        layout(5);
        addDataSlots(data);
        if (host != null) {
            data.set(TAB, (host.tab().in(modules) ? host.tab() : TerminalTab.ITEMS).ordinal());
        }
    }

    private enum Use { GHOST, SHOWN, BLANK, TAKEN, MODULE, PLAYER }

    /** A slot that is only there on its page. */
    private final class Cell extends MenuSlot {
        private final Use use;
        @Nullable
        private final TerminalTab page;

        Cell(Use use, @Nullable TerminalTab page, Container container, int slot) {
            this(use, page, container, slot, 0, 0);
        }

        private Cell(Use use, @Nullable TerminalTab page, Container container, int slot, int x, int y) {
            super(container, slot, x, y);
            this.use = use;
            this.page = page;
        }

        Cell at(int x, int y) {
            Cell moved = new Cell(use, page, container, getContainerSlot(), x, y);
            moved.index = index;
            return moved;
        }

        @Override
        public boolean isActive() {
            return page == null || page == tab();
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return switch (use) {
                case GHOST, SHOWN, TAKEN -> false;
                case BLANK -> blankPattern(stack);
                case MODULE -> (host == null || !host.fixed()) && TerminalTab.of(stack) != TerminalTab.ITEMS && !TerminalTab.of(stack).in(modules);
                case PLAYER -> super.mayPlace(stack);
            };
        }

        @Override
        public boolean mayPickup(Player player) {
            return switch (use) {
                case GHOST, SHOWN -> false;
                case MODULE -> host == null || !host.fixed();
                default -> super.mayPickup(player);
            };
        }

        @Override
        public int getMaxStackSize() {
            return use == Use.MODULE ? 1 : super.getMaxStackSize();
        }
    }

    private static boolean blankPattern(ItemStack stack) {
        return stack.getItem() instanceof PatternItem pattern && pattern.type() == PatternItem.Type.BLANK;
    }

    /** Puts the slots where they are in a window with this many rows of items above a crafting grid. */
    public void layout(int rows) {
        int bottom = height(rows) - 84;
        int bench = bottom - 62;
        for (int i = 0; i < GRID; i++) {
            put(CRAFT + i, 30 + i % 3 * 18, bench + i / 3 * 18);
            put(INPUT + i, 12 + i % 3 * 18, bench + i / 3 * 18);
        }
        put(RESULT, 108, bench + 18);
        for (int i = 0; i < OUTPUTS; i++) {
            put(OUTPUT + i, 84 + i % 2 * 18, bench + i / 2 * 18);
        }
        put(BLANK, 156, bench);
        put(ENCODED, 156, bench + 36);
        for (int i = 0; i < TerminalTab.MODULES; i++) {
            Rect frame = STRIP.slot(i);
            put(MODULE + i, frame.x(), frame.y());
        }
        for (int i = 0; i < 36; i++) {
            put(PLAYER + i, 12 + i % 9 * 18, bottom + i / 9 * 18 + (i < 27 ? 0 : 4));
        }
    }

    public static int height(int rows) {
        return FIXED_HEIGHT + rows * 18;
    }

    /** {@code x} and {@code y} are the corner of the slot's frame. */
    private void put(int slot, int x, int y) {
        slots.set(slot, ((Cell) slots.get(slot)).at(x + 1, y + 1));
    }

    // ---- What the client asks ----

    public TerminalTab tab() {
        return TerminalTab.at(data.get(TAB));
    }

    public boolean has(TerminalTab tab) {
        return tab.in(modules);
    }

    public Container modules() {
        return modules;
    }

    public boolean online() {
        return data.get(ONLINE) != 0;
    }

    /** How full the drives are, in percent. */
    public int filled() {
        return data.get(FILLED);
    }

    public boolean processing() {
        return data.get(PROCESSING) != 0;
    }

    public boolean substitutes() {
        return data.get(TAGS) != 0;
    }

    /** Whether everything for the recipe in the crafting grid is there. */
    public boolean ready() {
        return data.get(READY) != 0;
    }

    public boolean lacks(int gridSlot) {
        return (data.get(LACKS) >> gridSlot & 1) != 0;
    }

    public TerminalItems shown() {
        return shown;
    }

    // ---- Server ----

    /** Only for tests: takes what would be sent. */
    public void sendTo(Consumer<CustomPacketPayload> out) {
        this.out = out;
    }

    private StorageNetwork net() {
        return StorageNetwork.find(host.level(), host.pos());
    }

    @Override
    public void broadcastChanges() {
        if (host != null) {
            refresh();
        }
        super.broadcastChanges();
    }

    private void refresh() {
        StorageNetwork net = net();
        if (!tab().in(modules)) {
            show(TerminalTab.ITEMS);
        }
        data.set(ONLINE, net.online() ? 1 : 0);
        sync.tick(net, lines -> out.accept(new TerminalPackets.Items(containerId, List.copyOf(lines))));
        if (age % 10 == 0) {
            long capacity = net.totalCapacity();
            data.set(FILLED, capacity <= 0 ? 0 : (int) Math.min(100, Math.round(net.totalUsed() * 100.0 / capacity)));
            if (tab() == TerminalTab.QUEUE) {
                out.accept(QueueView.of(containerId, net, watched));
            }
        }
        if (tab() == TerminalTab.CRAFTING && age % 5 == 0) {
            look(net);
        }
        age++;
        if (preview != null) {
            preview(net, preview.subject(), preview.amount());
            preview = null;
        }
    }

    /** Has everything looked at on the next tick instead of when it is due. */
    private void soon() {
        age = 0;
    }

    private void show(TerminalTab tab) {
        data.set(TAB, tab.ordinal());
        host.setTab(tab);
        soon();
    }

    /** What a player did with the items or the queue. */
    public void act(TerminalPackets.Do act, ServerPlayer player) {
        if (host == null) {
            return;
        }
        StorageNetwork net = net();
        ItemKey key = sync.key(act.subject());
        switch (act.act()) {
            case TAKE -> take(net, key, false, player);
            case MOVE -> take(net, key, true, player);
            case PUT -> put(net, false);
            case PUT_ONE -> put(net, true);
            case PREVIEW -> preview = act;
            case CRAFT -> {
                if (key != null) {
                    request(net, key, amount(act.amount()), player);
                }
            }
            case LOCATE -> {
                if (key != null) {
                    int[] places = net.places(key);
                    out.accept(new TerminalPackets.Places(containerId, act.subject(), places[0], places[1]));
                }
            }
            case WATCH -> watched = act.subject();
            default -> queue(net, act);
        }
        soon();
    }

    private static long amount(long wanted) {
        return Math.max(1, Math.min(999_999, wanted));
    }

    private static void queue(StorageNetwork net, TerminalPackets.Do act) {
        RackBlockEntity lead = net.leader();
        if (lead == null) {
            return;
        }
        switch (act.act()) {
            case CANCEL -> lead.scheduler().cancel(act.subject());
            case PAUSE -> lead.scheduler().pause(act.subject(), true);
            case RESUME -> lead.scheduler().pause(act.subject(), false);
            case RAISE -> lead.scheduler().raise(act.subject());
            default -> {
            }
        }
        lead.setChanged();
    }

    private void take(StorageNetwork net, @Nullable ItemKey key, boolean move, ServerPlayer player) {
        if (key == null || !net.online() || !move && !getCarried().isEmpty()) {
            return;
        }
        ItemStack taken = net.extract(key, move ? Keys.maxStack(key, net.registries()) : 1);
        if (taken.isEmpty()) {
            return;
        }
        int count = taken.getCount();
        if (move) {
            moveItemStackTo(taken, PLAYER, slots.size(), true);
            count -= taken.getCount();
            if (!taken.isEmpty()) {
                give(player, net.insert(taken));
            }
        } else {
            setCarried(taken);
        }
        if (count > 0) {
            ScriptEvents.fire("items_taken", "item", key.id(), "count", count, "player", player.getName().getString());
        }
    }

    private void put(StorageNetwork net, boolean one) {
        ItemStack carried = getCarried();
        if (carried.isEmpty() || !net.online()) {
            return;
        }
        ItemStack offer = one ? carried.copyWithCount(1) : carried.copy();
        ItemStack rest = net.insert(offer);
        int left = carried.getCount() - offer.getCount() + rest.getCount();
        setCarried(left <= 0 ? ItemStack.EMPTY : carried.copyWithCount(left));
    }

    private void preview(StorageNetwork net, int serial, long wanted) {
        ItemKey key = sync.key(serial);
        if (key == null) {
            return;
        }
        long amount = amount(wanted);
        CraftPlan plan = net.previewCraft(key, amount);
        List<TerminalPackets.Need> needs = new ArrayList<>();
        for (CraftPlan.Line line : plan.tree) {
            needs.add(new TerminalPackets.Need(line.depth(), Keys.stack(line.key(), 1, net.registries()), line.stored(), line.craft(), line.missing()));
        }
        out.accept(new TerminalPackets.Preview(containerId, serial, amount, needs, plan.ram, net.hardware().ram(), plan.steps.size(),
                QueueView.problem(plan, net.hardware())));
    }

    private void request(StorageNetwork net, ItemKey key, long amount, ServerPlayer player) {
        CraftPlan plan = net.requestCraft(key, amount);
        if (!plan.ok()) {
            ScriptEvents.fire("craft_failed", "item", key.id(), "amount", amount, "player", player.getName().getString(), "message", plan.message);
            player.sendSystemMessage(Component.translatable("message.barelystorage.craft_failed", plan.message));
        } else {
            ScriptEvents.fire("craft_queued", "item", key.id(), "amount", amount, "player", player.getName().getString(), "steps", plan.steps.size());
        }
    }

    // ---- Server: crafting ----

    private void updateResult() {
        if (!(host != null && host.level() instanceof ServerLevel level)) {
            return;
        }
        CraftingInput input = input(craft);
        recipe = recipe(level, input);
        crafted.setItem(0, recipe == null ? ItemStack.EMPTY : recipe.value().assemble(input));
        soon();
    }

    /** For a crafting pattern, shows what its grid makes and what stays behind of it. */
    private void updateOutputs() {
        if (processing() || !(host != null && host.level() instanceof ServerLevel level)) {
            return;
        }
        CraftingInput input = input(inputs);
        RecipeHolder<CraftingRecipe> found = recipe(level, input);
        List<ItemStack> made = new ArrayList<>();
        if (found != null) {
            made.add(found.value().assemble(input));
            for (ItemStack left : found.value().getRemainingItems(input)) {
                if (!left.isEmpty() && made.stream().noneMatch(stack -> merge(stack, left))) {
                    made.add(left.copy());
                }
            }
        }
        for (int i = 0; i < OUTPUTS; i++) {
            outputs.setItem(i, i < made.size() ? made.get(i) : ItemStack.EMPTY);
        }
    }

    private static boolean merge(ItemStack into, ItemStack stack) {
        if (!ItemStack.isSameItemSameComponents(into, stack)) {
            return false;
        }
        into.grow(stack.getCount());
        return true;
    }

    private static CraftingInput input(Container grid) {
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < GRID; i++) {
            items.add(grid.getItem(i).copyWithCount(Math.min(1, grid.getItem(i).getCount())));
        }
        return CraftingInput.of(3, 3, items);
    }

    @Nullable
    private static RecipeHolder<CraftingRecipe> recipe(ServerLevel level, CraftingInput input) {
        Optional<RecipeHolder<CraftingRecipe>> found = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level);
        return found.orElse(null);
    }

    private Map<ItemKey, Long> gridNeeds(StorageNetwork net) {
        Map<ItemKey, Long> need = new LinkedHashMap<>();
        for (int i = 0; i < GRID; i++) {
            if (!craft.getItem(i).isEmpty()) {
                need.merge(Keys.of(craft.getItem(i), net.registries()), 1L, Long::sum);
            }
        }
        return need;
    }

    private long carriedBy(Player player, ItemKey key, StorageNetwork net) {
        long n = 0;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && Keys.of(stack, net.registries()).equals(key)) {
                n += stack.getCount();
            }
        }
        return n;
    }

    /** Marks what the grid needs and neither the network nor the player has. */
    private void look(StorageNetwork net) {
        Map<ItemKey, Long> need = gridNeeds(net);
        int lacks = 0;
        for (int i = 0; i < GRID; i++) {
            if (!craft.getItem(i).isEmpty()) {
                ItemKey key = Keys.of(craft.getItem(i), net.registries());
                lacks |= net.pool().count(key) + carriedBy(owner, key, net) < need.get(key) ? 1 << i : 0;
            }
        }
        data.set(LACKS, lacks);
        data.set(READY, lacks == 0 && !crafted.getItem(0).isEmpty() ? 1 : 0);
    }

    private boolean takeIngredients(StorageNetwork net, Player player) {
        Map<ItemKey, Long> need = gridNeeds(net);
        Map<ItemKey, Long> stored = new LinkedHashMap<>();
        for (Map.Entry<ItemKey, Long> e : need.entrySet()) {
            long there = net.pool().count(e.getKey());
            if (there + carriedBy(player, e.getKey(), net) < e.getValue()) {
                return false;
            }
            stored.put(e.getKey(), Math.min(there, e.getValue()));
        }
        stored.values().removeIf(count -> count <= 0);
        if (!net.takeAll(stored)) {
            return false;
        }
        Inventory inventory = player.getInventory();
        for (Map.Entry<ItemKey, Long> e : need.entrySet()) {
            long left = e.getValue() - stored.getOrDefault(e.getKey(), 0L);
            for (int i = 0; i < inventory.getContainerSize() && left > 0; i++) {
                ItemStack stack = inventory.getItem(i);
                if (!stack.isEmpty() && Keys.of(stack, net.registries()).equals(e.getKey())) {
                    int take = (int) Math.min(left, stack.getCount());
                    stack.shrink(take);
                    left -= take;
                }
            }
        }
        return true;
    }

    /** Crafts once onto the pointer, or up to a stack into the inventory. */
    private void craft(boolean many, ServerPlayer player) {
        StorageNetwork net = net();
        updateResult();
        ItemStack made = crafted.getItem(0);
        if (made.isEmpty() || recipe == null) {
            return;
        }
        int times = many ? Math.max(1, made.getMaxStackSize() / made.getCount()) : 1;
        for (int n = 0; n < times; n++) {
            ItemStack carried = getCarried();
            if (!many && !carried.isEmpty() && (!ItemStack.isSameItemSameComponents(carried, made) || carried.getCount() + made.getCount() > carried.getMaxStackSize())) {
                break;
            }
            if (!takeIngredients(net, player)) {
                break;
            }
            for (ItemStack left : recipe.value().getRemainingItems(input(craft))) {
                if (!left.isEmpty()) {
                    give(player, net.insert(left.copy()));
                }
            }
            ItemStack one = made.copy();
            one.onCraftedBy(player, one.getCount());
            if (many) {
                if (!give(player, one)) {
                    break;
                }
            } else if (carried.isEmpty()) {
                setCarried(one);
            } else {
                carried.grow(one.getCount());
            }
        }
        soon();
    }

    /** Returns whether it went into the inventory; otherwise it is dropped. */
    private static boolean give(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty() || player.getInventory().add(stack)) {
            return true;
        }
        Containers.dropItemStack(player.level(), player.getX(), player.getY(), player.getZ(), stack);
        return false;
    }

    private void ghostClick(Slot slot, int button) {
        Container container = slot.container;
        int index = slot.getContainerSlot();
        boolean counted = container != craft && processing();
        if (container == outputs && !processing()) {
            return;
        }
        ItemStack carried = getCarried();
        ItemStack here = container.getItem(index);
        if (carried.isEmpty()) {
            container.setItem(index, counted && button == 1 && here.getCount() > 1 ? here.copyWithCount(here.getCount() - 1) : ItemStack.EMPTY);
        } else if (counted && button == 1 && ItemStack.isSameItemSameComponents(here, carried)) {
            container.setItem(index, here.copyWithCount(Math.min(here.getCount() + 1, here.getMaxStackSize())));
        } else {
            container.setItem(index, carried.copyWithCount(counted && button == 0 ? carried.getCount() : 1));
        }
        gridChanged(container);
    }

    private void gridChanged(Container container) {
        if (container == craft) {
            updateResult();
        } else {
            updateOutputs();
        }
    }

    /** Fills the grid of the open page, or that of the first page that has one. */
    public void fill(List<ItemStack> grid, List<ItemStack> makes) {
        boolean pattern = !makes.isEmpty() || tab() == TerminalTab.PATTERN || !has(TerminalTab.CRAFTING);
        TerminalTab page = pattern ? TerminalTab.PATTERN : TerminalTab.CRAFTING;
        if (host == null || !has(page)) {
            return;
        }
        if (tab() != page) {
            show(page);
        }
        if (pattern) {
            data.set(PROCESSING, makes.isEmpty() ? 0 : 1);
        }
        Container into = pattern ? inputs : craft;
        for (int i = 0; i < GRID; i++) {
            ItemStack stack = i < grid.size() ? grid.get(i) : ItemStack.EMPTY;
            into.setItem(i, makes.isEmpty() ? stack.copyWithCount(Math.min(1, stack.getCount())) : stack.copy());
        }
        for (int i = 0; pattern && i < OUTPUTS; i++) {
            outputs.setItem(i, i < makes.size() ? makes.get(i).copy() : ItemStack.EMPTY);
        }
        gridChanged(into);
    }

    // ---- Server: patterns ----

    private void encode() {
        if (host == null || blank.getItem(0).isEmpty() || !encoded.getItem(0).isEmpty()) {
            return;
        }
        updateOutputs();
        var registries = host.level().registryAccess();
        Map<ItemKey, Integer> counts = new LinkedHashMap<>();
        Map<ItemKey, Set<ItemKey>> others = new LinkedHashMap<>();
        for (int i = 0; i < GRID; i++) {
            ItemStack stack = inputs.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            ItemKey key = Keys.of(stack, registries);
            counts.merge(key, stack.getCount(), Integer::sum);
            if (substitutes()) {
                others.computeIfAbsent(key, k -> new LinkedHashSet<>()).addAll(alternatives(i, stack));
            }
        }
        List<Pattern.Stack> takes = new ArrayList<>();
        counts.forEach((key, count) -> takes.add(new Pattern.Stack(key, count, new ArrayList<>(others.getOrDefault(key, Set.of())))));
        List<Pattern.Stack> makes = new ArrayList<>();
        for (int i = 0; i < OUTPUTS; i++) {
            ItemStack stack = outputs.getItem(i);
            if (!stack.isEmpty()) {
                makes.add(new Pattern.Stack(Keys.of(stack, registries), stack.getCount()));
            }
        }
        if (takes.isEmpty() || makes.isEmpty()) {
            return;
        }
        ItemStack pattern = new ItemStack(ModContent.item(processing() ? "processing_pattern" : "crafting_pattern"));
        PatternItem.write(pattern, new Pattern(processing() ? Pattern.Kind.PROCESSING : Pattern.Kind.CRAFTING, takes, makes));
        blank.removeItem(0, 1);
        encoded.setItem(0, pattern);
        ScriptEvents.fire("pattern_encoded", "kind", processing() ? "processing" : "crafting",
                "output", makes.getFirst().key().id(), "outputCount", makes.getFirst().count(), "inputs", takes.size());
    }

    /**
     * Other items that may stand in for the one in a grid slot. Crafting patterns: items that share a tag with it and still make the
     * same thing. Processing patterns: the members of the smallest tag (2 to 64 items) it is in.
     */
    private Set<ItemKey> alternatives(int slot, ItemStack ghost) {
        Set<ItemKey> found = new LinkedHashSet<>();
        var registries = host.level().registryAccess();
        Item item = ghost.getItem();
        List<HolderSet.Named<Item>> tags = new ArrayList<>();
        BuiltInRegistries.ITEM.getTags().forEach(tag -> {
            if (tag.size() > 1 && tag.stream().anyMatch(holder -> holder.value() == item)) {
                tags.add(tag);
            }
        });
        if (processing()) {
            tags.stream().filter(tag -> tag.size() <= 64).min(Comparator.comparingInt(HolderSet.Named::size)).ifPresent(tag -> tag.forEach(holder -> {
                if (holder.value() != item) {
                    found.add(Keys.of(new ItemStack(holder.value()), registries));
                }
            }));
            return found;
        }
        if (!(host.level() instanceof ServerLevel level)) {
            return found;
        }
        CraftingInput input = input(inputs);
        RecipeHolder<CraftingRecipe> made = recipe(level, input);
        if (made == null) {
            return found;
        }
        ItemStack result = made.value().assemble(input);
        Set<Item> tried = new HashSet<>(Set.of(item));
        for (HolderSet.Named<Item> tag : tags) {
            for (var holder : tag) {
                if (!tried.add(holder.value())) {
                    continue;
                }
                List<ItemStack> items = new ArrayList<>();
                for (int i = 0; i < GRID; i++) {
                    items.add(i == slot ? new ItemStack(holder.value()) : inputs.getItem(i).copy());
                }
                CraftingInput other = CraftingInput.of(3, 3, items);
                if (made.value().matches(other, level) && ItemStack.isSameItemSameComponents(result, made.value().assemble(other))) {
                    found.add(Keys.of(new ItemStack(holder.value()), registries));
                }
            }
        }
        return found;
    }

    // ---- Clicks ----

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id >= SHOW && id < SHOW + TerminalTab.values().length) {
            TerminalTab tab = TerminalTab.at(id - SHOW);
            if (has(tab)) {
                if (host == null) {
                    data.set(TAB, tab.ordinal());
                } else {
                    show(tab);
                }
            }
            return true;
        }
        if (host == null) {
            return true;
        }
        switch (id) {
            case CLEAR -> {
                if (tab() == TerminalTab.CRAFTING) {
                    craft.clearContent();
                    updateResult();
                } else {
                    inputs.clearContent();
                    outputs.clearContent();
                }
            }
            case SAVE -> encode();
            case SUBSTITUTES -> data.set(TAGS, substitutes() ? 0 : 1);
            case MAKES_CRAFTING, MAKES_PROCESSING -> {
                data.set(PROCESSING, id == MAKES_PROCESSING ? 1 : 0);
                updateOutputs();
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public void clicked(int index, int button, ContainerInput input, Player player) {
        if (index >= 0 && index < slots.size()) {
            Cell cell = (Cell) slots.get(index);
            if (!cell.isActive()) {
                return;
            }
            if (cell.use == Use.GHOST || cell.use == Use.SHOWN) {
                if (player instanceof ServerPlayer server && host != null) {
                    if (cell.use == Use.SHOWN) {
                        if (input == ContainerInput.PICKUP || input == ContainerInput.QUICK_MOVE) {
                            craft(input == ContainerInput.QUICK_MOVE, server);
                        }
                    } else if (input == ContainerInput.PICKUP || input == ContainerInput.QUICK_MOVE) {
                        ghostClick(cell, button);
                    }
                }
                return;
            }
        }
        super.clicked(index, button, input, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (index < PLAYER) {
            if (index < BLANK || !moveItemStackTo(stack, PLAYER, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
            slot.setByPlayer(stack.isEmpty() ? ItemStack.EMPTY : stack);
            return before;
        }
        if (slotsTake(stack)) {
            slot.setByPlayer(stack.isEmpty() ? ItemStack.EMPTY : stack);
            return before;
        }
        if (host == null) {
            return ItemStack.EMPTY;
        }
        ItemStack rest = net().insert(stack.copy());
        if (rest.getCount() == stack.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.setByPlayer(rest);
        // Once is enough: what is left did not fit.
        return ItemStack.EMPTY;
    }

    /** Moves blank patterns and modules to their own slots. */
    private boolean slotsTake(ItemStack stack) {
        if (tab() == TerminalTab.PATTERN && blankPattern(stack) && moveItemStackTo(stack, BLANK, BLANK + 1, false)) {
            return true;
        }
        for (int i = MODULE; i < PLAYER; i++) {
            if (!slots.get(i).hasItem() && slots.get(i).mayPlace(stack)) {
                slots.get(i).setByPlayer(stack.split(1));
                return true;
            }
        }
        return false;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (host != null) {
            sync.stop();
            clearContainer(player, blank);
            clearContainer(player, encoded);
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return host == null || host.stillValid(player);
    }
}
