package com.itmecasey.barelystorage.recipe;

import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.item.CartridgeItem;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;

/** A drive and a bigger core: the bigger drive with everything that was in the old one, and the old core back. */
public record DriveUpgradeRecipe(ShapelessRecipe shown) implements CraftingRecipe {
    public static final class Serializer implements RecipeSerializer<DriveUpgradeRecipe> {
        private static final MapCodec<DriveUpgradeRecipe> CODEC = RecipeSerializer.SHAPELESS_RECIPE.codec().xmap(DriveUpgradeRecipe::new, DriveUpgradeRecipe::shown);
        private static final StreamCodec<RegistryFriendlyByteBuf, DriveUpgradeRecipe> STREAM_CODEC =
                RecipeSerializer.SHAPELESS_RECIPE.streamCodec().map(DriveUpgradeRecipe::new, DriveUpgradeRecipe::shown);

        @Override
        public MapCodec<DriveUpgradeRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, DriveUpgradeRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return shown.matches(input, level);
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack result = shown.assemble(input, registries);
        for (ItemStack stack : input.items()) {
            if (stack.getItem() instanceof CartridgeItem) {
                // Everything a player did to the drive stays: contents, settings and a name.
                result.applyComponents(stack.getComponentsPatch());
            }
        }
        return result;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> left = NonNullList.withSize(input.size(), ItemStack.EMPTY);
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
    public ItemStack getResultItem(HolderLookup.Provider registries) {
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
