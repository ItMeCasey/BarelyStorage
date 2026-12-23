package com.itmecasey.barelystorage.recipe;

import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

/** What lies in an Etcher, without its empty slots. */
public record EtchingInput(List<ItemStack> stacks) implements RecipeInput {
    @Override
    public ItemStack getItem(int slot) {
        return stacks.get(slot);
    }

    @Override
    public int size() {
        return stacks.size();
    }
}
