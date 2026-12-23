package com.itmecasey.barelystorage.machine;

import com.itmecasey.barelystorage.item.PatternItem;
import com.itmecasey.barelystorage.menu.NodeMenu;
import java.util.function.Consumer;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/**
 * An Assembler's cards, and the patterns of one from an older version that has no Interface yet. The patterns move into the first
 * Interface it touches; a new Assembler takes none.
 */
public class AssemblerMachine extends Machine {
    /** Whether it still works the old way: on the network by itself, with its own patterns. */
    public boolean standalone;
    public final SimpleContainer patterns = new SimpleContainer(MAX_ROWS * 9) {
        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return standalone && slot < patternRows() * 9 && stack.getItem() instanceof PatternItem item && item.type() == PatternItem.Type.CRAFTING;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            configured();
        }
    };

    @Override
    public void save(CompoundTag output, HolderLookup.Provider registries) {
        super.save(output, registries);
        save(output, registries, "patterns", patterns);
    }

    @Override
    public void load(CompoundTag input, HolderLookup.Provider registries) {
        super.load(input, registries);
        load(input, registries, "patterns", patterns);
    }

    @Override
    public void contents(Consumer<ItemStack> into) {
        super.contents(into);
        empty(patterns, into);
    }

    @Override
    public NodeMenu.Layout layout() {
        return NodeMenu.Layout.ASSEMBLER;
    }
}
