package com.itmecasey.barelystorage.version;

import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.Nullable;

/** A crafting recipe that matched a grid of nine stacks. */
public record Crafting(CraftingRecipe recipe, ServerLevel level) {
    @Nullable
    public static Crafting find(ServerLevel level, List<ItemStack> grid) {
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input(grid), level).map(found -> new Crafting(found, level)).orElse(null);
    }

    private static CraftingContainer input(List<ItemStack> grid) {
        NonNullList<ItemStack> stacks = NonNullList.withSize(9, ItemStack.EMPTY);
        for (int i = 0; i < stacks.size() && i < grid.size(); i++) {
            stacks.set(i, grid.get(i));
        }
        return new TransientCraftingContainer(new NoMenu(), 3, 3, stacks);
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

    /** A crafting grid of this version belongs to a menu, which it tells of changes. */
    private static final class NoMenu extends AbstractContainerMenu {
        NoMenu() {
            super(null, -1);
        }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }
    }
}
