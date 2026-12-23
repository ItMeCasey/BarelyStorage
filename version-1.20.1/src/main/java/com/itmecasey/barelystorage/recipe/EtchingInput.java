package com.itmecasey.barelystorage.recipe;

import java.util.List;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/** What lies in an Etcher, without its empty slots. */
public final class EtchingInput extends SimpleContainer {
    private final List<ItemStack> stacks;

    public EtchingInput(List<ItemStack> stacks) {
        super(stacks.toArray(ItemStack[]::new));
        this.stacks = stacks;
    }

    public List<ItemStack> stacks() {
        return stacks;
    }

    public int size() {
        return stacks.size();
    }
}
