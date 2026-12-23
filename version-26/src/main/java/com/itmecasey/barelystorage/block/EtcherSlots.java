package com.itmecasey.barelystorage.block;

import com.itmecasey.barelystorage.recipe.EtchingRecipe;
import com.itmecasey.barelystorage.recipe.Etching;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;

/** The Etcher's slots: what goes in, which only takes what some recipe uses together, and what comes out. */
public class EtcherSlots extends SimpleContainer implements WorldlyContainer {
    public static final int OUT = EtchingRecipe.INPUTS;
    private static final int[] ALL = {0, 1, 2, OUT};

    public EtcherSlots() {
        super(OUT + 1);
    }

    /** The server's world, which knows the recipes; {@code null} on the client. */
    protected ServerLevel world() {
        return null;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot < OUT && Etching.usable(world(), with(slot, stack));
    }

    /** What lies in the input slots, with another stack in one of them. */
    private List<ItemStack> with(int slot, ItemStack stack) {
        List<ItemStack> all = new ArrayList<>();
        for (int i = 0; i < OUT; i++) {
            ItemStack there = i == slot ? stack : getItem(i);
            if (!there.isEmpty()) {
                all.add(there);
            }
        }
        return all;
    }

    public List<ItemStack> inputs() {
        return with(-1, ItemStack.EMPTY);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return ALL;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == OUT;
    }
}
