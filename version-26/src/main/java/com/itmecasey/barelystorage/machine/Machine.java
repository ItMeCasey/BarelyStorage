package com.itmecasey.barelystorage.machine;

import com.itmecasey.barelystorage.ExternalInventory;
import com.itmecasey.barelystorage.Inventories;
import com.itmecasey.barelystorage.ItemKey;
import com.itmecasey.barelystorage.Keys;
import com.itmecasey.barelystorage.Settings;
import com.itmecasey.barelystorage.StorageNetwork;
import com.itmecasey.barelystorage.item.UpgradeItem;
import com.itmecasey.barelystorage.menu.NodeMenu;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * What a bus, an Interface or an Assembler does, apart from the block it is in: four upgrade card slots, a ghost filter and its
 * work. It saves the same way everywhere, so an old block's data loads into the pipe part that takes its place.
 */
public abstract class Machine {
    /** Where a machine stands: a side of a pipe, or a block of its own from an older version. */
    public interface Site {
        Level level();

        BlockPos pos();

        /** The way it faces: the block there is what it works on. */
        Direction facing();

        /** Every way it works. Only an Interface Block works more than one way. */
        default List<Direction> faces() {
            return List.of(facing());
        }

        /** Its contents changed and have to be saved. */
        void changed();

        boolean removed();
    }

    private static final int FORMAT = 2;

    private Site site;
    @Nullable
    private Set<ItemKey> filterKeys;
    /** The ids in the filter, for a Fuzzy card; made together with {@link #filterKeys}. */
    private Set<String> filterIds = Set.of();
    /** Cards that have no place here since a world was converted; they go to the network's storage. */
    private final List<ItemStack> returned = new ArrayList<>();
    public static final int MAX_ROWS = 5;
    private boolean denies;
    private int redstone;
    private int mode;

    public final SimpleContainer upgrades = new SimpleContainer(4) {
        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return stack.getItem() instanceof UpgradeItem card && layout().takes(card.kind());
        }

        @Override
        public void setChanged() {
            super.setChanged();
            configured();
        }
    };
    /** Ghost filter slots: they show items and never hold them. */
    public final SimpleContainer filter = new SimpleContainer(MAX_ROWS * 9) {
        @Override
        public void setChanged() {
            super.setChanged();
            configured();
        }
    };

    /** Puts the machine where it works. */
    public void place(Site site) {
        this.site = site;
    }

    public final Site site() {
        return site;
    }

    protected final Level level() {
        return site == null ? null : site.level();
    }

    protected final void changed() {
        if (site != null) {
            site.changed();
        }
    }

    /** Its cards, filter, patterns or priority changed, which the network has to know. */
    protected final void configured() {
        filterKeys = null;
        changed();
        if (site != null && site.level() != null) {
            StorageNetwork.refresh(site.level(), site.pos());
        }
    }

    /** The inventory it faces, or {@code null}. */
    @Nullable
    public final ExternalInventory inventory() {
        return site == null ? null : inventory(site.facing());
    }

    /** The inventory on one of its sides, or {@code null}. */
    @Nullable
    protected final ExternalInventory inventory(Direction side) {
        Level level = level();
        return level == null || !level.isLoaded(site.pos().relative(side)) ? null : Inventories.at(level, site.pos().relative(side), side.getOpposite());
    }

    /** The screen it has, which also says what cards it takes. */
    public abstract NodeMenu.Layout layout();

    /** One server tick of work. */
    public void tick() {
    }

    public int speed() {
        return 1 + UpgradeItem.count(upgrades, UpgradeItem.Kind.SPEED);
    }

    public int efficiencyCards() {
        return UpgradeItem.count(upgrades, UpgradeItem.Kind.EFFICIENCY);
    }

    public int patternRows() {
        return Math.min(MAX_ROWS, 1 + UpgradeItem.count(upgrades, UpgradeItem.Kind.CAPACITY));
    }

    public int filterRows() {
        return Math.min(MAX_ROWS, 1 + UpgradeItem.count(upgrades, UpgradeItem.Kind.FILTER));
    }

    /** Items named by the active filter rows. */
    public Set<ItemKey> filterKeys(HolderLookup.Provider registries) {
        if (filterKeys != null) {
            return filterKeys;
        }
        Set<ItemKey> keys = new LinkedHashSet<>();
        for (int i = 0; i < filterRows() * 9; i++) {
            ItemStack s = filter.getItem(i);
            if (!s.isEmpty()) {
                keys.add(Keys.of(s, registries));
            }
        }
        filterKeys = keys;
        filterIds = keys.stream().map(ItemKey::id).collect(java.util.stream.Collectors.toUnmodifiableSet());
        return keys;
    }

    /** Whether the filter lets an item through. An empty one lets everything through. */
    public final boolean passes(ItemKey key, HolderLookup.Provider registries) {
        Set<ItemKey> keys = filterKeys(registries);
        return keys.isEmpty() || (keys.contains(key) || fuzzy() && filterIds.contains(key.id())) != denies;
    }

    /** Whether a Fuzzy card makes its filter mean every item of a kind, whatever its damage, enchantments or name. */
    public final boolean fuzzy() {
        return UpgradeItem.count(upgrades, UpgradeItem.Kind.FUZZY) > 0;
    }

    // ---- Settings ----

    public static final int WITH_SIGNAL = 1;
    public static final int WITHOUT_SIGNAL = 2;

    /** Whether the filter names what is left out. */
    public final boolean denies() {
        return denies;
    }

    public final void setDenies(boolean denies) {
        this.denies = denies;
        configured();
    }

    /** 0 ignores redstone, {@link #WITH_SIGNAL} and {@link #WITHOUT_SIGNAL} wait for it. */
    public final int redstone() {
        return redstone;
    }

    public final void setRedstone(int redstone) {
        this.redstone = Math.floorMod(redstone, 3);
        configured();
    }

    /** Whether redstone lets it work. */
    public final boolean running() {
        return redstone == 0 || site != null && site.level() != null && site.level().hasNeighborSignal(site.pos()) == (redstone == WITH_SIGNAL);
    }

    /** One choice of its own that some machines have. */
    public final int mode() {
        return mode;
    }

    public final void setMode(int mode) {
        this.mode = Math.floorMod(mode, modes());
        configured();
    }

    protected int modes() {
        return 1;
    }

    public int priority() {
        return 0;
    }

    public void setPriority(int wanted) {
    }

    /** Items a second at its speed. */
    public final int rate() {
        return 20 * Settings.getInt("nodes.items_per_move") * speed() / Math.max(1, Settings.getInt("nodes.interval_ticks") / speed());
    }

    public void save(ValueOutput output) {
        output.putInt("format", FORMAT);
        output.putBoolean("denies", denies);
        output.putInt("redstone", redstone);
        output.putInt("mode", mode);
        save(output, "upgrades", upgrades);
        save(output, "filter", filter);
        if (!returned.isEmpty()) {
            ValueOutput.TypedOutputList<ItemStack> list = output.list("returned", ItemStack.CODEC);
            returned.forEach(list::add);
        }
    }

    public void load(ValueInput input) {
        denies = input.getBooleanOr("denies", false);
        redstone = Math.floorMod(input.getIntOr("redstone", 0), 3);
        mode = Math.floorMod(input.getIntOr("mode", 0), modes());
        load(input, "upgrades", upgrades);
        load(input, "filter", filter);
        returned.clear();
        input.listOrEmpty("returned", ItemStack.CODEC).forEach(returned::add);
        spreadCards();
        filterKeys = null;
    }

    /** Saves every stack with its slot. */
    protected static void save(ValueOutput output, String name, SimpleContainer from) {
        ContainerHelper.saveAllItems(output.child(name), from.getItems());
    }

    /** Older versions saved a list without slots. */
    protected static void load(ValueInput input, String name, SimpleContainer into) {
        if (input.getIntOr("format", 1) < FORMAT) {
            into.fromItemList(input.listOrEmpty(name, ItemStack.OPTIONAL_CODEC));
            return;
        }
        into.getItems().clear();
        ContainerHelper.loadAllItems(input.childOrEmpty(name), into.getItems());
    }

    /** Older versions put equal cards together in one slot when they loaded, where only one of them worked. */
    private void spreadCards() {
        List<ItemStack> slots = upgrades.getItems();
        for (int i = 0; i < slots.size(); i++) {
            while (slots.get(i).getCount() > 1) {
                ItemStack card = slots.get(i).split(1);
                int free = 0;
                while (free < slots.size() && !slots.get(free).isEmpty()) {
                    free++;
                }
                if (free < slots.size()) {
                    slots.set(free, card);
                } else {
                    returned.add(card);
                }
            }
        }
    }

    /** Sets the cards aside that this machine does not take. {@link #giveBack} hands them to the network. */
    public void sortCards() {
        for (int i = 0; i < upgrades.getContainerSize(); i++) {
            ItemStack card = upgrades.getItem(i);
            if (!card.isEmpty() && !upgrades.canPlaceItem(i, card)) {
                returned.add(upgrades.removeItemNoUpdate(i));
            }
        }
        upgrades.setChanged();
    }

    /** Puts cards that were set aside into the network's storage once it is online, or drops them where it is full. */
    public void giveBack(@Nullable StorageNetwork net) {
        if (returned.isEmpty() || net == null || !net.online()) {
            return;
        }
        BlockPos pos = site.pos();
        for (ItemStack card : List.copyOf(returned)) {
            returned.remove(card);
            Containers.dropItemStack(site.level(), pos.getX(), pos.getY(), pos.getZ(), net.insert(card));
        }
        changed();
    }

    /** The cards that wait for {@link #giveBack}. */
    public List<ItemStack> returned() {
        return List.copyOf(returned);
    }

    /** Hands over everything it holds and leaves it empty. The filter holds nothing. */
    public void contents(Consumer<ItemStack> into) {
        empty(upgrades, into);
        returned.forEach(into);
        returned.clear();
    }

    protected static void empty(Container from, Consumer<ItemStack> into) {
        for (int i = 0; i < from.getContainerSize(); i++) {
            ItemStack stack = from.removeItemNoUpdate(i);
            if (!stack.isEmpty()) {
                into.accept(stack);
            }
        }
        from.setChanged();
    }
}
