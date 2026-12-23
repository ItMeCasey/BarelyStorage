package com.itmecasey.barelystorage.machine;

import com.itmecasey.barelystorage.menu.NodeMenu;
import com.itmecasey.barelystorage.item.PatternItem;
import java.util.function.Consumer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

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
    public void save(ValueOutput output) {
        super.save(output);
        save(output, "patterns", patterns);
    }

    @Override
    public void load(ValueInput input) {
        super.load(input);
        load(input, "patterns", patterns);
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
