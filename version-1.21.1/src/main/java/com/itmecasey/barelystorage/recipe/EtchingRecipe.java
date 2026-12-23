package com.itmecasey.barelystorage.recipe;

import com.itmecasey.barelystorage.ModContent;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/** An Etcher recipe: one each of up to three things, in any order, make the result. */
public record EtchingRecipe(List<Ingredient> inputs, ItemStack result, int energy, int time) implements Recipe<EtchingInput> {
    public static final int INPUTS = 3;

    private static final MapCodec<EtchingRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Ingredient.CODEC.listOf(1, INPUTS).fieldOf("ingredients").forGetter(EtchingRecipe::inputs),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(EtchingRecipe::result),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("energy", 2000).forGetter(EtchingRecipe::energy),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("time", 100).forGetter(EtchingRecipe::time)).apply(i, EtchingRecipe::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, EtchingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list(INPUTS)), EtchingRecipe::inputs,
            ItemStack.STREAM_CODEC, EtchingRecipe::result,
            ByteBufCodecs.VAR_INT, EtchingRecipe::energy,
            ByteBufCodecs.VAR_INT, EtchingRecipe::time, EtchingRecipe::new);

    public static final class Serializer implements RecipeSerializer<EtchingRecipe> {
        @Override
        public MapCodec<EtchingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, EtchingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }

    @Override
    public boolean matches(EtchingInput input, Level level) {
        return input.size() == inputs.size() && Etching.fits(inputs, Ingredient::test, input.stacks());
    }

    @Override
    public ItemStack assemble(EtchingInput input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.of(Ingredient.EMPTY, inputs.toArray(Ingredient[]::new));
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
    public RecipeSerializer<EtchingRecipe> getSerializer() {
        return ModContent.ETCHING_SERIALIZER.get();
    }

    @Override
    public RecipeType<EtchingRecipe> getType() {
        return ModContent.ETCHING.get();
    }
}
