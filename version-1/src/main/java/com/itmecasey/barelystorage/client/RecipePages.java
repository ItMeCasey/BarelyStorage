package com.itmecasey.barelystorage.client;

import java.util.TreeMap;
import java.util.function.BiConsumer;
import net.minecraft.world.item.ItemStack;

/** Opens the recipes or uses of an item in the installed recipe viewer. The compat plugins register here with the numbers of {@link SearchSync}. */
public final class RecipePages {
    private static final TreeMap<Integer, BiConsumer<ItemStack, Boolean>> VIEWERS = new TreeMap<>();

    private RecipePages() {
    }

    public static synchronized void register(int viewer, BiConsumer<ItemStack, Boolean> open) {
        VIEWERS.put(viewer, open);
    }

    public static synchronized void open(ItemStack stack, boolean uses) {
        if (!VIEWERS.isEmpty()) {
            VIEWERS.lastEntry().getValue().accept(stack, uses);
        }
    }
}
