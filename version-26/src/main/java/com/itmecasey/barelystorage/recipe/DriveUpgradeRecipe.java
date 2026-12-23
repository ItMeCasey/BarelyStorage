package com.itmecasey.barelystorage.recipe;

import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.item.CartridgeItem;
import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.level.Level;

/** A drive and a bigger core: the bigger drive with everything that was in the old one, and the old core back. */
public record DriveUpgradeRecipe(ShapelessRecipe shown) implements CraftingRecipe {
    public static RecipeSerializer<DriveUpgradeRecipe> serializer() {
        MapCodec<DriveUpgradeRecipe> codec = ShapelessRecipe.MAP_CODEC.xmap(DriveUpgradeRecipe::new, DriveUpgradeRecipe::shown);
        return new RecipeSerializer<>(codec, ShapelessRecipe.STREAM_CODEC.map(DriveUpgradeRecipe::new, DriveUpgradeRecipe::shown));
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return shown.matches(input, level);
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack result = shown.assemble(input);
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
    public String group() {
        return shown.group();
    }

    @Override
    public boolean showNotification() {
        return shown.showNotification();
    }

    @Override
    public PlacementInfo placementInfo() {
        return shown.placementInfo();
    }

    @Override
    public List<RecipeDisplay> display() {
        return shown.display();
    }
}
