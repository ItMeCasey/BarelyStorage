package com.itmecasey.barelystorage.compat;

import java.util.Set;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;

/** JEI's crafting recipes, which each 1.x version has another class for. Both versions have this class with the same names. */
final class JeiCrafting {
    private JeiCrafting() {
    }

    interface Handling {
        <R> void of(RecipeType<R> type, java.util.function.Function<R, Set<Integer>> places);
    }

    /** Calls back with the type of crafting recipes, and what tells the grid slots a recipe uses. */
    static void with(IRecipeTransferHandlerHelper helper, Handling handling) {
        handling.<RecipeHolder<CraftingRecipe>>of(RecipeTypes.CRAFTING, recipe -> helper.getGuiSlotIndexToIngredientMap(recipe).keySet());
    }
}
