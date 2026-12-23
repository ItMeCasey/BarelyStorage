package com.itmecasey.barelystorage.menu;

import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.api.layout.UpgradeStripLayout;
import com.itmecasey.barelystorage.ExternalInventory;
import com.itmecasey.barelystorage.ItemKey;
import com.itmecasey.barelystorage.Keys;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.Pattern;
import com.itmecasey.barelystorage.StorageNetwork;
import com.itmecasey.barelystorage.block.AssemblerBlockEntity;
import com.itmecasey.barelystorage.item.UpgradeItem;
import com.itmecasey.barelystorage.machine.InterfaceMachine;
import com.itmecasey.barelystorage.machine.Machine;
import com.itmecasey.barelystorage.machine.SensorMachine;
import com.itmecasey.barelystorage.machine.Stock;
import com.itmecasey.barelystorage.version.MenuSlot;
import com.itmecasey.barelystorage.version.StackData;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * The menu of a bus, an Interface or an Assembler: upgrade cards, then its filter, its patterns with what waits to go in, or what it
 * is making. Rows open with Filter or Capacity cards; the client gives the window a height for the rows there are.
 */
public class NodeMenu extends StorageMenu {
    public enum Layout {
        INTERFACE(UpgradeItem.Kind.SPEED, UpgradeItem.Kind.CAPACITY, UpgradeItem.Kind.EFFICIENCY),
        INTERFACE_BLOCK(UpgradeItem.Kind.SPEED, UpgradeItem.Kind.CAPACITY, UpgradeItem.Kind.EFFICIENCY),
        ASSEMBLER(UpgradeItem.Kind.SPEED, UpgradeItem.Kind.EFFICIENCY),
        BUS(UpgradeItem.Kind.FILTER, UpgradeItem.Kind.FUZZY, UpgradeItem.Kind.EFFICIENCY),
        IMPORT(UpgradeItem.Kind.SPEED, UpgradeItem.Kind.FILTER, UpgradeItem.Kind.FUZZY, UpgradeItem.Kind.EFFICIENCY),
        EXPORT(UpgradeItem.Kind.SPEED, UpgradeItem.Kind.FILTER, UpgradeItem.Kind.FUZZY, UpgradeItem.Kind.EFFICIENCY),
        SENSOR(UpgradeItem.Kind.FUZZY);

        private final List<UpgradeItem.Kind> cards;

        Layout(UpgradeItem.Kind... cards) {
            this.cards = List.of(cards);
        }

        /** Whether its card slots take a kind of card. */
        public boolean takes(UpgradeItem.Kind card) {
            return cards.contains(card);
        }

        /** The cards it takes. */
        public List<ItemStack> cards() {
            return cards.stream().map(card -> new ItemStack(ModContent.item("upgrade_" + card.key()))).toList();
        }

        /** Whether it is an Interface, with patterns and a stock. */
        public boolean stocks() {
            return this == INTERFACE || this == INTERFACE_BLOCK;
        }

        /** Whether it has a filter: places that show an item and hold none. */
        public boolean filters() {
            return this == BUS || this == IMPORT || this == EXPORT || this == SENSOR;
        }
    }

    public static final int UPGRADES = 4;
    public static final int WIDTH = 186;
    public static final UpgradeStripLayout STRIP = UpgradeStripLayout.beside(WIDTH, UPGRADES);
    private static final int WAITING = 9;

    // Buttons
    public static final int DENIES = 0;
    public static final int REDSTONE = 1;
    public static final int MODE = 2;
    public static final int LOWER = 3;
    public static final int HIGHER = 4;
    public static final int MUCH_LOWER = 5;
    public static final int MUCH_HIGHER = 6;

    // Values
    private static final int V_ONLINE = 0;
    private static final int V_ROWS = 1;
    private static final int V_DENIES = 2;
    private static final int V_REDSTONE = 3;
    private static final int V_MODE = 4;
    private static final int V_PRIORITY = 5;
    private static final int V_FACED = 6;
    private static final int V_RATE = 7;
    private static final int V_DONE = 8;
    private static final int V_TOTAL = 9;
    private static final int V_TARGET = 10;
    private static final int V_AMOUNT = V_TARGET + Stock.SLOTS;
    private static final int V_SIDE = V_AMOUNT + Stock.SLOTS;
    private static final int V_NEIGHBOR = V_SIDE + 6;
    private static final int COUNT = V_NEIGHBOR + 6;

    private final Layout layout;
    @Nullable
    private final Machine machine;
    private final int[] now = new int[COUNT];
    private final Values values;
    /** The filter or the patterns; for an Assembler its ingredients and then what it makes. */
    private final Container area;
    /** One of each item the stock slots keep, to show. */
    private final Container stock = new SimpleContainer(Stock.SLOTS);
    private int age;

    private NodeMenu(MenuType<?> type, Layout layout, int id, Inventory inventory, @Nullable Machine machine, Container upgrades, Container area,
                     @Nullable Container buffer) {
        super(type, id);
        this.layout = layout;
        this.machine = machine;
        this.area = area;
        this.values = machine == null ? Values.client(COUNT) : Values.server(COUNT, index -> now[index]);
        read();
        for (int i = 0; i < UPGRADES; i++) {
            addSlot(new Place(upgrades, i, Use.CARD));
        }
        for (int i = 0; buffer != null && i < WAITING; i++) {
            addSlot(new Place(buffer, i, Use.WAITING));
        }
        for (int i = 0; buffer != null && i < Stock.SLOTS; i++) {
            addSlot(new Place(stock, i, Use.STOCK));
        }
        for (int i = 0; i < (layout == Layout.SENSOR ? 1 : area.getContainerSize()); i++) {
            addSlot(new Place(area, i, layout.filters() ? Use.FILTER : layout.stocks() ? Use.PATTERN : i < 9 ? Use.SHOWN : Use.RESULT));
        }
        for (int i = 0; i < 36; i++) {
            addSlot(new Place(inventory, i < 27 ? i + 9 : i - 27, Use.PLAYER));
        }
        layout(1);
        addDataSlots(values.data());
    }

    private enum Use { CARD, WAITING, STOCK, FILTER, PATTERN, SHOWN, RESULT, PLAYER }

    private final class Place extends MenuSlot {
        private final Use use;

        Place(Container container, int slot, Use use) {
            this(container, slot, use, 0, 0);
        }

        private Place(Container container, int slot, Use use, int x, int y) {
            super(container, slot, x, y);
            this.use = use;
        }

        Place at(int x, int y) {
            Place moved = new Place(container, getContainerSlot(), use, x + 1, y + 1);
            moved.index = index;
            return moved;
        }

        @Override
        public boolean isActive() {
            return use != Use.FILTER && use != Use.PATTERN || getContainerSlot() < rows() * 9;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return switch (use) {
                case CARD -> stack.getItem() instanceof UpgradeItem card && layout.takes(card.kind());
                case PATTERN -> isActive() && (machine == null ? PATTERNS.canPlaceItem(0, stack) : container.canPlaceItem(getContainerSlot(), stack));
                case STOCK, FILTER, SHOWN, RESULT -> false;
                case WAITING, PLAYER -> true;
            };
        }

        @Override
        public boolean mayPickup(Player player) {
            return use != Use.STOCK && use != Use.FILTER && use != Use.SHOWN && use != Use.RESULT;
        }

        @Override
        public int getMaxStackSize() {
            return use == Use.CARD || use == Use.PATTERN ? 1 : super.getMaxStackSize();
        }
    }

    /** What fits in a pattern place, for the client. */
    private static final Container PATTERNS = new InterfaceMachine().patterns;

    // ---- Where everything is ----

    /** The top of the filter or pattern rows. */
    public int areaTop() {
        return switch (layout) {
            case INTERFACE, INTERFACE_BLOCK -> 28;
            case ASSEMBLER -> 40;
            case SENSOR -> 18;
            case BUS -> 70;
            case IMPORT, EXPORT -> 54;
        };
    }

    /** The top of the stock slots of an Interface with this many rows. */
    public int stockTop(int rows) {
        return areaTop() + rows * 18 + 14;
    }

    /** The height of the window with this many rows. */
    public int height(int rows) {
        return switch (layout) {
            case INTERFACE, INTERFACE_BLOCK -> stockTop(rows) + 50 + 18 + 6 + 84;
            case ASSEMBLER -> 194;
            case SENSOR -> 158;
            default -> areaTop() + rows * 18 + 6 + 84;
        };
    }

    /** Puts the slots where they are in a window with this many rows. */
    public void layout(int rows) {
        int player = slots.size() - 36;
        int start = areaStart();
        for (int i = 0; i < slots.size(); i++) {
            int x;
            int y;
            if (i < UPGRADES) {
                Rect frame = STRIP.slot(i);
                x = frame.x();
                y = frame.y();
            } else if (i < start) {
                x = 12 + (i - UPGRADES) % 9 * 18;
                y = stockTop(rows) + (i < UPGRADES + WAITING ? 50 : 0);
            } else if (i >= player) {
                x = 12 + (i - player) % 9 * 18;
                y = height(rows) - 84 + (i - player) / 9 * 18 + (i - player < 27 ? 0 : 4);
            } else if (layout == Layout.ASSEMBLER) {
                int k = i - start;
                x = k == 9 ? 108 : 30 + k % 3 * 18;
                y = k == 9 ? 58 : 40 + k / 3 * 18;
            } else {
                x = 12 + (i - start) % 9 * 18;
                y = areaTop() + (i - start) / 9 * 18;
            }
            slots.set(i, ((Place) slots.get(i)).at(x, y));
        }
    }

    // ---- What the screen asks ----

    public Layout layout() {
        return layout;
    }

    public int areaStart() {
        return UPGRADES + (layout.stocks() ? WAITING + Stock.SLOTS : 0);
    }

    /** The rows that are open, or still have a pattern in them. */
    public int rows() {
        return Math.max(1, values.get(V_ROWS));
    }

    public boolean online() {
        return values.get(V_ONLINE) != 0;
    }

    public boolean denies() {
        return values.get(V_DENIES) != 0;
    }

    public int redstone() {
        return values.get(V_REDSTONE);
    }

    public int mode() {
        return values.get(V_MODE);
    }

    public int priority() {
        return values.get(V_PRIORITY);
    }

    /** The block it works on; air when there is none. An Assembler has the Interface it works for here. */
    public BlockState faced() {
        return Block.stateById(values.get(V_FACED));
    }

    /** Items a second, or for a Storage Bus how many kinds it adds. */
    public int rate() {
        return values.get(V_RATE);
    }

    public int done() {
        return values.get(V_DONE);
    }

    public int total() {
        return values.get(V_TOTAL);
    }

    /** The redstone a Stock Sensor gives. */
    public int signal() {
        return rate();
    }

    /** The first stock slot's place among the slots. */
    public int stockStart() {
        return UPGRADES + WAITING;
    }

    /** The amount a stock slot should have; 0 when it is not set. */
    public int target(int slot) {
        return values.get(V_TARGET + slot);
    }

    /** The amount a stock slot has now. */
    public int amount(int slot) {
        return values.get(V_AMOUNT + slot);
    }

    /** What a side of an Interface Block does. */
    public InterfaceMachine.Side side(Direction side) {
        InterfaceMachine.Side[] all = InterfaceMachine.Side.values();
        return all[Math.floorMod(values.get(V_SIDE + side.get3DDataValue()), all.length)];
    }

    /** The block on a side of an Interface Block. */
    public BlockState neighbor(Direction side) {
        return Block.stateById(values.get(V_NEIGHBOR + side.get3DDataValue()));
    }

    /** What an Assembler makes. */
    public ItemStack result() {
        return area.getItem(9);
    }

    // ---- On the server ----

    /** Opens a machine's screen. */
    public static void open(Player player, Layout layout, Machine machine, Component title) {
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> server(layout, id, inv, machine), title));
    }

    public static NodeMenu server(Layout layout, int id, Inventory inventory, Machine machine) {
        Container area = layout == Layout.ASSEMBLER ? new SimpleContainer(10) : machine instanceof InterfaceMachine feeder ? feeder.patterns : machine.filter;
        return new NodeMenu(type(layout), layout, id, inventory, machine, machine.upgrades, area, machine instanceof InterfaceMachine feeder ? feeder.buffer : null);
    }

    public static NodeMenu client(Layout layout, int id, Inventory inventory) {
        return new NodeMenu(type(layout), layout, id, inventory, null, new SimpleContainer(UPGRADES),
                new SimpleContainer(layout == Layout.ASSEMBLER ? 10 : Machine.MAX_ROWS * 9), layout.stocks() ? new SimpleContainer(WAITING) : null);
    }

    private static MenuType<NodeMenu> type(Layout layout) {
        return switch (layout) {
            case ASSEMBLER -> ModContent.ASSEMBLER_MENU.get();
            case INTERFACE -> ModContent.INTERFACE_MENU.get();
            case INTERFACE_BLOCK -> ModContent.INTERFACE_BLOCK_MENU.get();
            case BUS -> ModContent.BUS_MENU.get();
            case IMPORT -> ModContent.IMPORT_MENU.get();
            case EXPORT -> ModContent.EXPORT_MENU.get();
            case SENSOR -> ModContent.SENSOR_MENU.get();
        };
    }

    @Nullable
    private AssemblerBlockEntity assembler() {
        return layout == Layout.ASSEMBLER && machine != null && machine.site() instanceof AssemblerBlockEntity assembler ? assembler : null;
    }

    private void read() {
        if (machine == null) {
            return;
        }
        Machine.Site site = machine.site();
        HolderLookup.Provider registries = site.level().registryAccess();
        now[V_DENIES] = machine.denies() ? 1 : 0;
        now[V_REDSTONE] = machine.redstone();
        now[V_MODE] = machine.mode();
        now[V_PRIORITY] = machine.priority();
        now[V_ROWS] = layout.stocks() ? Math.max(machine.patternRows(), used() / 9 + 1) : machine.filterRows();
        AssemblerBlockEntity assembler = assembler();
        if (assembler != null) {
            InterfaceMachine feeder = assembler.feeder();
            StorageNetwork net = feeder != null ? StorageNetwork.find(site.level(), feeder.site().pos())
                    : assembler.standalone() ? StorageNetwork.find(site.level(), site.pos()) : null;
            now[V_ONLINE] = net != null && net.online() ? 1 : 0;
            now[V_FACED] = feeder == null ? 0 : Block.getId(ModContent.blocks().get(feeder.layout() == Layout.INTERFACE_BLOCK ? "interface_block" : "interface_node").defaultBlockState());
            now[V_TOTAL] = assembler.busy() ? Math.max(1, assembler.ticksTotal()) : 0;
            now[V_DONE] = assembler.busy() ? now[V_TOTAL] - assembler.ticksLeft() : 0;
            show(assembler, registries);
            return;
        }
        now[V_ONLINE] = StorageNetwork.find(site.level(), site.pos()).online() ? 1 : 0;
        if (machine instanceof SensorMachine sensor) {
            now[V_TARGET] = sensor.limit();
            now[V_AMOUNT] = (int) Math.min(Integer.MAX_VALUE, sensor.amount(StorageNetwork.find(site.level(), site.pos())));
            now[V_RATE] = sensor.signal();
            return;
        }
        BlockState faced = site.level().getBlockState(site.pos().relative(site.facing()));
        now[V_FACED] = faced.isAir() ? Block.getId(Blocks.AIR.defaultBlockState()) : Block.getId(faced);
        if (machine instanceof InterfaceMachine feeder) {
            for (int i = 0; i < Stock.SLOTS; i++) {
                now[V_TARGET + i] = feeder.stock.target(i);
                now[V_AMOUNT + i] = feeder.stock.amount(i);
                ItemKey key = feeder.stock.wanted(i);
                ItemStack held = feeder.stock.getItem(i);
                ItemStack shown = key != null && Keys.exists(key, registries) ? Keys.stack(key, 1, registries) : held.isEmpty() ? ItemStack.EMPTY : held.copyWithCount(1);
                if (!ItemStack.matches(shown, stock.getItem(i))) {
                    stock.setItem(i, shown);
                }
            }
            for (Direction side : site.faces().size() > 1 ? site.faces() : List.<Direction>of()) {
                now[V_SIDE + side.get3DDataValue()] = feeder.side(side).ordinal();
                now[V_NEIGHBOR + side.get3DDataValue()] = Block.getId(site.level().getBlockState(site.pos().relative(side)));
            }
        }
        now[V_RATE] = layout == Layout.BUS ? kinds(registries) : machine.rate();
    }

    /** The last place with a pattern in it. */
    private int used() {
        int last = 0;
        for (int i = 0; i < area.getContainerSize(); i++) {
            last = area.getItem(i).isEmpty() ? last : i;
        }
        return last;
    }

    private int kinds(HolderLookup.Provider registries) {
        ExternalInventory inventory = machine.inventory();
        Set<ItemKey> kinds = new HashSet<>();
        for (int i = 0; inventory != null && i < inventory.slots(); i++) {
            ItemStack stack = inventory.get(i);
            if (!stack.isEmpty()) {
                ItemKey key = Keys.of(stack, registries);
                if (machine.passes(key, registries)) {
                    kinds.add(key);
                }
            }
        }
        return kinds.size();
    }

    private void show(AssemblerBlockEntity assembler, HolderLookup.Provider registries) {
        Pattern making = assembler.current();
        List<Pattern.Stack> in = making == null ? List.of() : making.inputs();
        List<Pattern.Stack> out = making == null ? List.of() : assembler.waiting().isEmpty() ? making.outputs() : assembler.waiting();
        for (int i = 0; i < 9; i++) {
            set(i, i < in.size() ? in.get(i) : null, registries);
        }
        set(9, out.isEmpty() ? null : out.get(0), registries);
    }

    private void set(int slot, @Nullable Pattern.Stack stack, HolderLookup.Provider registries) {
        ItemStack shown = stack == null ? ItemStack.EMPTY : Keys.stack(stack.key(), Math.min(stack.count(), Keys.maxStack(stack.key(), registries)), registries);
        if (!ItemStack.matches(shown, area.getItem(slot))) {
            area.setItem(slot, shown);
        }
    }

    @Override
    public void broadcastChanges() {
        if (machine != null && !machine.site().removed() && (age++ % 10 == 0 || layout == Layout.ASSEMBLER)) {
            read();
        }
        super.broadcastChanges();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id > MUCH_HIGHER) {
            return false;
        }
        if (machine != null) {
            switch (id) {
                case DENIES -> machine.setDenies(!machine.denies());
                case REDSTONE -> machine.setRedstone(machine.redstone() + 1);
                case MODE -> machine.setMode(machine.mode() + 1);
                case LOWER -> machine.setPriority(machine.priority() - 1);
                case HIGHER -> machine.setPriority(machine.priority() + 1);
                case MUCH_LOWER -> machine.setPriority(machine.priority() - 10);
                default -> machine.setPriority(machine.priority() + 10);
            }
            read();
        }
        return true;
    }

    /** Changes an Interface or a Stock Sensor, as the player asked. */
    public void set(TerminalPackets.Set ask) {
        if (machine instanceof SensorMachine sensor && !ask.side()) {
            sensor.setLimit(ask.value());
            read();
            return;
        }
        if (!(machine instanceof InterfaceMachine feeder)) {
            return;
        }
        if (ask.side()) {
            if (ask.index() >= 0 && ask.index() < 6 && machine.site().faces().size() > 1) {
                feeder.setSide(Direction.from3DDataValue(ask.index()), InterfaceMachine.Side.values()[Math.floorMod(ask.value(), InterfaceMachine.Side.values().length)]);
            }
        } else if (ask.index() >= 0 && ask.index() < Stock.SLOTS) {
            feeder.stock.want(ask.index(), feeder.stock.wanted(ask.index()), ask.value());
        }
        read();
    }

    /** A filter place copies what the pointer carries, and an empty pointer clears it. */
    @Override
    public void clicked(int slotIndex, int button, ClickType input, Player player) {
        if (slotIndex >= 0 && slotIndex < slots.size() && slots.get(slotIndex) instanceof Place place) {
            if (place.use == Use.FILTER) {
                if (place.isActive() && (input == ClickType.PICKUP || input == ClickType.QUICK_MOVE)) {
                    area.setItem(place.getContainerSlot(), getCarried().isEmpty() ? ItemStack.EMPTY : getCarried().copyWithCount(1));
                }
                return;
            }
            if (place.use == Use.STOCK) {
                // What the pointer carries sets the item and its amount; a right click with nothing clears it.
                if (machine instanceof InterfaceMachine feeder && input == ClickType.PICKUP && (!getCarried().isEmpty() || button == 1)) {
                    ItemStack carried = getCarried();
                    feeder.stock.want(place.getContainerSlot(), carried.isEmpty() ? null : Keys.of(carried, machine.site().level().registryAccess()), carried.getCount());
                    read();
                }
                return;
            }
            if (place.use == Use.RESULT) {
                AssemblerBlockEntity assembler = assembler();
                if (assembler != null && getCarried().isEmpty() && input == ClickType.PICKUP) {
                    setCarried(assembler.takeResult());
                    read();
                }
                return;
            }
        }
        super.clicked(slotIndex, button, input, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        int mine = slots.size() - 36;
        if (index < mine && !slots.get(index).mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slots.get(index).getItem();
        if (index >= mine && layout.filters() && !(stack.getItem() instanceof UpgradeItem)) {
            // Into the filter, as an example of what it means.
            int places = Math.min(rows() * 9, mine - areaStart());
            for (int i = 0; i < places && !stack.isEmpty(); i++) {
                if (StackData.same(area.getItem(i), stack)) {
                    return ItemStack.EMPTY;
                }
            }
            for (int i = 0; i < places && !stack.isEmpty(); i++) {
                if (area.getItem(i).isEmpty()) {
                    area.setItem(i, stack.copyWithCount(1));
                    break;
                }
            }
            return ItemStack.EMPTY;
        }
        if (stack.getItem() instanceof UpgradeItem) {
            return move(index, mine, 0, UPGRADES);
        }
        return move(index, mine, areaStart(), layout.stocks() ? mine : areaStart());
    }

    @Override
    public boolean stillValid(Player player) {
        if (machine == null) {
            return true;
        }
        Machine.Site site = machine.site();
        return !site.removed() && player.distanceToSqr(site.pos().getX() + 0.5, site.pos().getY() + 0.5, site.pos().getZ() + 0.5) <= 64.0;
    }

    /** The registry name of the faced block's item, for tests. */
    public String facedId() {
        return BuiltInRegistries.BLOCK.getKey(faced().getBlock()).toString();
    }
}
