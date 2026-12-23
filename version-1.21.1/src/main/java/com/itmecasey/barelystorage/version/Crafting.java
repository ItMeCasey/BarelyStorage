package com.itmecasey.barelystorage.version;

import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.Nullable;

/** A crafting recipe that matched a grid of nine stacks. */
public record Crafting(CraftingRecipe recipe, ServerLevel level) {
    @Nullable
    public static Crafting find(ServerLevel level, List<ItemStack> grid) {
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input(grid), level).map(found -> new Crafting(found.value(), level)).orElse(null);
    }

    private static CraftingInput input(List<ItemStack> grid) {
        return CraftingInput.of(3, 3, grid);
    }

    public boolean matches(List<ItemStack> grid) {
        return recipe.matches(input(grid), level);
    }

    public ItemStack assemble(List<ItemStack> grid) {
        return recipe.assemble(input(grid), level.registryAccess());
    }

    /** What stays behind, such as empty buckets. */
    public List<ItemStack> left(List<ItemStack> grid) {
        return recipe.getRemainingItems(input(grid));
    }
}
