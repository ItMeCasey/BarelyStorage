package com.itmecasey.barelystorage.machine;

import com.itmecasey.barelystorage.ExternalInventory;
import com.itmecasey.barelystorage.Keys;
import com.itmecasey.barelystorage.NetLink;
import com.itmecasey.barelystorage.Pattern;
import com.itmecasey.barelystorage.Settings;
import com.itmecasey.barelystorage.StorageNetwork;
import com.itmecasey.barelystorage.block.AssemblerBlockEntity;
import com.itmecasey.barelystorage.item.PatternItem;
import com.itmecasey.barelystorage.menu.NodeMenu;
import com.itmecasey.barelystorage.version.Nbt;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * An Interface: holds the patterns of what it faces, and a 1x9 buffer the network fills with that machine's ingredients, which it
 * feeds into the machine. Processing patterns run in the machine it faces; crafting patterns run in the Assembler it faces. It also
 * keeps a {@link Stock} ready for its neighbors. An Interface Block does all of this on six sides, each with its own setting.
 */
public class InterfaceMachine extends Machine {
    public final SimpleContainer buffer = new SimpleContainer(9) {
        @Override
        public void setChanged() {
            super.setChanged();
            changed();
        }
    };
    /** The patterns for what it faces; rows beyond {@link #patternRows()} are locked until Capacity cards open them. */
    public final SimpleContainer patterns = new SimpleContainer(MAX_ROWS * 9) {
        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return slot < patternRows() * 9 && stack.getItem() instanceof PatternItem item && item.type() != PatternItem.Type.BLANK;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            configured();
        }
    };
    public final Stock stock = new Stock(this);
    private final Side[] sides = new Side[6];
    /** The side that gets what is in the buffer, until the buffer is empty, so one job stays in one machine. */
    private int turn;
    private boolean begun;
    private int age;

    /** What a side of an Interface Block does. */
    public enum Side {
        BOTH, IN, OUT, BLOCKED
    }

    public InterfaceMachine() {
        java.util.Arrays.fill(sides, Side.BOTH);
    }

    public Side side(Direction side) {
        return sides[side.get3DDataValue()];
    }

    public void setSide(Direction side, Side to) {
        sides[side.get3DDataValue()] = to;
        configured();
    }

    /** Whether a neighbor may put things in through a side, to be stored. */
    boolean takesIn(Direction side) {
        return site().faces().contains(side) && side(side).ordinal() <= Side.IN.ordinal();
    }

    /** Whether a side gives out the stock and works on patterns. */
    public boolean givesOut(Direction side) {
        return site().faces().contains(side) && (side(side) == Side.BOTH || side(side) == Side.OUT);
    }

    boolean hasRoom(ItemStack stack) {
        StorageNetwork net = level() == null ? null : StorageNetwork.find(level(), site().pos());
        return net != null && net.online() && net.pool().insert(Keys.of(stack, net.registries()), 1, true) > 0;
    }

    /** The sides with a machine that patterns can run in. */
    private List<Direction> machines() {
        List<Direction> out = new ArrayList<>();
        for (Direction side : site().faces()) {
            BlockPos at = site().pos().relative(side);
            if (givesOut(side) && !(level().getBlockEntity(at) instanceof AssemblerBlockEntity) && !NetLink.member(level(), at) && inventory(side) != null) {
                out.add(side);
            }
        }
        return out;
    }

    /** How many machines share the work of a pattern; at least 1. */
    public int workers() {
        return Math.max(1, site().faces().size() == 1 ? 1 : machines().size());
    }

    /** How many items wait to go into the machine. */
    public int waiting() {
        int items = 0;
        for (int i = 0; i < buffer.getContainerSize(); i++) {
            items += buffer.getItem(i).getCount();
        }
        return items;
    }

    /** Mode 1: a new job waits until the last one's ingredients are in the machine. */
    @Override
    protected int modes() {
        return 2;
    }

    public boolean canLoad(Pattern pattern, int runs, HolderLookup.Provider reg) {
        if (!running() || mode() == 1 && !buffer.isEmpty()) {
            return false;
        }
        SimpleContainer copy = new SimpleContainer(9);
        for (int i = 0; i < 9; i++) {
            copy.setItem(i, buffer.getItem(i).copy());
        }
        return add(copy, pattern, runs, reg);
    }

    public void load(Pattern pattern, int runs, HolderLookup.Provider reg) {
        add(buffer, pattern, runs, reg);
        changed();
    }

    private static boolean add(SimpleContainer target, Pattern pattern, int runs, HolderLookup.Provider reg) {
        for (Pattern.Stack in : pattern.inputs()) {
            long left = (long) in.count() * runs;
            int max = Keys.maxStack(in.key(), reg);
            while (left > 0) {
                int chunk = (int) Math.min(max, left);
                ItemStack rest = target.addItem(Keys.stack(in.key(), chunk, reg));
                if (!rest.isEmpty()) {
                    return false;
                }
                left -= chunk;
            }
        }
        return true;
    }

    @Override
    public void tick() {
        if (!running()) {
            return;
        }
        int speed = speed();
        if (++age % Math.max(1, Settings.getInt("nodes.interval_ticks") / speed) != 0) {
            return;
        }
        int budget = Settings.getInt("nodes.items_per_move") * speed;
        stock.work(StorageNetwork.find(level(), site().pos()), budget);
        if (buffer.isEmpty()) {
            if (begun) {
                begun = false;
                turn++;
            }
            return;
        }
        ExternalInventory inv;
        if (site().faces().size() == 1) {
            inv = inventory();
        } else {
            List<Direction> machines = machines();
            inv = machines.isEmpty() ? null : inventory(machines.get(Math.floorMod(turn, machines.size())));
        }
        if (inv == null) {
            return;
        }
        boolean fed = false;
        for (int i = 0; i < buffer.getContainerSize() && budget > 0; i++) {
            ItemStack s = buffer.getItem(i);
            if (s.isEmpty()) {
                continue;
            }
            ItemStack offer = s.copyWithCount(Math.min(budget, s.getCount()));
            ItemStack rest = inv.insert(offer, false);
            int moved = offer.getCount() - rest.getCount();
            if (moved > 0) {
                s.shrink(moved);
                budget -= moved;
                fed = true;
                buffer.setChanged();
            }
        }
        if (fed) {
            begun = true;
        } else if (!begun) {
            // This machine takes nothing now; another may.
            turn++;
        }
    }

    /** The Assemblers that work for it. */
    public List<AssemblerBlockEntity> assemblers() {
        Level level = level();
        List<AssemblerBlockEntity> out = new ArrayList<>();
        for (Direction side : level == null ? List.<Direction>of() : site().faces()) {
            BlockPos at = site().pos().relative(side);
            if (givesOut(side) && level.isLoaded(at) && level.getBlockEntity(at) instanceof AssemblerBlockEntity assembler && !assembler.standalone()) {
                out.add(assembler);
            }
        }
        return out;
    }

    @Override
    public void save(CompoundTag output, HolderLookup.Provider registries) {
        super.save(output, registries);
        save(output, registries, "buffer", buffer);
        save(output, registries, "patterns", patterns);
        output.putInt("game", Keys.gameVersion());
        stock.save(output, registries);
        output.putIntArray("sides", java.util.Arrays.stream(sides).mapToInt(Side::ordinal).toArray());
    }

    @Override
    public void load(CompoundTag input, HolderLookup.Provider registries) {
        super.load(input, registries);
        load(input, registries, "buffer", buffer);
        load(input, registries, "patterns", patterns);
        stock.load(input, registries, Keys.since(Nbt.getInt(input, "game", Keys.FIRST_VERSION)));
        int[] saved = input.getIntArray("sides");
        for (int i = 0; i < sides.length; i++) {
            sides[i] = i < saved.length ? Side.values()[Math.floorMod(saved[i], Side.values().length)] : Side.BOTH;
        }
    }

    @Override
    public void contents(Consumer<ItemStack> into) {
        super.contents(into);
        empty(buffer, into);
        empty(patterns, into);
        stock.contents(into);
    }

    @Override
    public NodeMenu.Layout layout() {
        return NodeMenu.Layout.INTERFACE;
    }
}
