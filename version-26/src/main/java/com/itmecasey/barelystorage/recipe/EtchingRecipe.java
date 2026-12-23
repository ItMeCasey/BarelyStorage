package com.itmecasey.barelystorage.recipe;

import com.itmecasey.barelystorage.ModContent;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/** An Etcher recipe: one each of up to three things, in any order, make the result. */
public record EtchingRecipe(List<Ingredient> ingredients, ItemStackTemplate result, int energy, int time) implements Recipe<EtchingInput> {
    public static final int INPUTS = 3;

    private static final MapCodec<EtchingRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Ingredient.CODEC.listOf(1, INPUTS).fieldOf("ingredients").forGetter(EtchingRecipe::ingredients),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(EtchingRecipe::result),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("energy", 2000).forGetter(EtchingRecipe::energy),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("time", 100).forGetter(EtchingRecipe::time)).apply(i, EtchingRecipe::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, EtchingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list(INPUTS)), EtchingRecipe::ingredients,
            ItemStackTemplate.STREAM_CODEC, EtchingRecipe::result,
            ByteBufCodecs.VAR_INT, EtchingRecipe::energy,
            ByteBufCodecs.VAR_INT, EtchingRecipe::time, EtchingRecipe::new);

    public static RecipeSerializer<EtchingRecipe> serializer() {
        return new RecipeSerializer<>(CODEC, STREAM_CODEC);
    }

    @Override
    public boolean matches(EtchingInput input, Level level) {
        return input.size() == ingredients.size() && Etching.fits(ingredients, Ingredient::test, input.stacks());
    }

    @Override
    public ItemStack assemble(EtchingInput input) {
        return result.create();
    }

    /** Keeps it out of the recipe book, which has no page for an Etcher. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public String group() {
        return "";
    }

    @Override
    public RecipeSerializer<EtchingRecipe> getSerializer() {
        return ModContent.ETCHING_SERIALIZER.get();
    }

    @Override
    public RecipeType<EtchingRecipe> getType() {
        return ModContent.ETCHING.get();
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }
}
