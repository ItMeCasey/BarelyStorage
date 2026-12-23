package com.itmecasey.barelystorage.recipe;

import com.google.gson.JsonObject;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.item.CartridgeItem;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;

/** A drive and a bigger core: the bigger drive with everything that was in the old one, and the old core back. */
public record DriveUpgradeRecipe(ShapelessRecipe shown) implements CraftingRecipe {
    public static final class Serializer implements RecipeSerializer<DriveUpgradeRecipe> {
        @Override
        public DriveUpgradeRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new DriveUpgradeRecipe(RecipeSerializer.SHAPELESS_RECIPE.fromJson(id, json));
        }

        @Override
        public DriveUpgradeRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new DriveUpgradeRecipe(RecipeSerializer.SHAPELESS_RECIPE.fromNetwork(id, buf));
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, DriveUpgradeRecipe recipe) {
            RecipeSerializer.SHAPELESS_RECIPE.toNetwork(buf, recipe.shown);
        }
    }

    @Override
    public ResourceLocation getId() {
        return shown.getId();
    }

    @Override
    public boolean matches(CraftingContainer input, Level level) {
        return shown.matches(input, level);
    }

    @Override
    public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
        ItemStack result = shown.assemble(input, registries);
        for (ItemStack stack : input.getItems()) {
            if (stack.getItem() instanceof CartridgeItem && stack.hasTag()) {
                // Everything a player did to the drive stays: contents, settings and a name.
                result.getOrCreateTag().merge(stack.getTag());
            }
        }
        return result;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer input) {
        NonNullList<ItemStack> left = NonNullList.withSize(input.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < left.size(); i++) {
            if (input.getItem(i).getItem() instanceof CartridgeItem drive) {
                left.set(i, new ItemStack(ModContent.item("storage_core_" + drive.tier().id())));
            }
        }
        return left;
    }

    @Override
    public RecipeSerializer<DriveUpgradeRecipe> getSerializer() {
        return ModContent.DRIVE_UPGRADE.get();
    }

    @Override
    public CraftingBookCategory category() {
        return shown.category();
    }

    @Override
    public String getGroup() {
        return shown.getGroup();
    }

    @Override
    public boolean showNotification() {
        return shown.showNotification();
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return shown.getResultItem(registries);
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return shown.getIngredients();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return shown.canCraftInDimensions(width, height);
    }
}
