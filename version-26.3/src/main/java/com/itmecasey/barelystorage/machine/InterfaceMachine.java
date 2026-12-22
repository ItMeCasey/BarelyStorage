package com.itmecasey.barelystorage.machine;

import com.itmecasey.barelystorage.menu.NodeMenu;
import com.itmecasey.barelystorage.ExternalInventory;
import com.itmecasey.barelystorage.Keys;
import com.itmecasey.barelystorage.Pattern;
import com.itmecasey.barelystorage.Settings;
import com.itmecasey.barelystorage.block.AssemblerBlockEntity;
import com.itmecasey.barelystorage.item.PatternItem;
import java.util.function.Consumer;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * An Interface: holds the patterns of what it faces, and a 1x9 buffer the network fills with that machine's ingredients, which it
 * feeds into the machine. Processing patterns run in the machine it faces; crafting patterns run in the Assembler it faces.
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
            changed();
            com.itmecasey.barelystorage.StorageNetwork.invalidate();
        }
    };
    private int age;

    /** How many items wait to go into the machine. */
    public int waiting() {
        int items = 0;
        for (int i = 0; i < buffer.getContainerSize(); i++) {
            items += buffer.getItem(i).getCount();
        }
        return items;
    }

    /** True when this node holds the given pattern. */
    public boolean holds(Pattern pattern) {
        for (int i = 0; i < patternRows() * 9; i++) {
            if (pattern.equals(PatternItem.read(patterns.getItem(i)))) {
                return true;
            }
        }
        return false;
    }

    public boolean canLoad(Pattern pattern, int runs, HolderLookup.Provider reg) {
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
            int max = Keys.maxStack(in.key());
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
        int speed = speed();
        if (++age % Math.max(1, Settings.getInt("nodes.interval_ticks") / speed) != 0 || buffer.isEmpty()) {
            return;
        }
        ExternalInventory inv = inventory();
        if (inv == null) {
            return;
        }
        int budget = Settings.getInt("nodes.items_per_move") * speed;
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
                buffer.setChanged();
            }
        }
    }

    /** The Assembler it faces, or {@code null}. */
    @Nullable
    public AssemblerBlockEntity assembler() {
        Level level = level();
        return level != null && level.getBlockEntity(site().pos().relative(site().facing())) instanceof AssemblerBlockEntity assembler ? assembler : null;
    }

    @Override
    public void save(ValueOutput output) {
        super.save(output);
        save(output, "buffer", buffer);
        save(output, "patterns", patterns);
    }

    @Override
    public void load(ValueInput input) {
        super.load(input);
        load(input, "buffer", buffer);
        load(input, "patterns", patterns);
    }

    @Override
    public void contents(Consumer<ItemStack> into) {
        super.contents(into);
        empty(buffer, into);
        empty(patterns, into);
    }

    @Override
    public NodeMenu.Layout layout() {
        return NodeMenu.Layout.INTERFACE;
    }
}
