package com.itmecasey.barelystorage.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.itmecasey.barelystorage.ModContent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

/** An Etcher recipe: one each of up to three things, in any order, make the result. */
public record EtchingRecipe(ResourceLocation id, List<Ingredient> inputs, ItemStack result, int energy, int time) implements Recipe<EtchingInput> {
    public static final int INPUTS = 3;

    public static final class Serializer implements RecipeSerializer<EtchingRecipe> {
        @Override
        public EtchingRecipe fromJson(ResourceLocation id, JsonObject json) {
            JsonArray list = GsonHelper.getAsJsonArray(json, "ingredients");
            if (list.isEmpty() || list.size() > INPUTS) {
                throw new JsonSyntaxException("An etching recipe has 1 to " + INPUTS + " ingredients, not " + list.size());
            }
            List<Ingredient> inputs = new ArrayList<>();
            list.forEach(one -> inputs.add(Ingredient.fromJson(one, false)));
            return new EtchingRecipe(id, List.copyOf(inputs), ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result")),
                    positive(json, "energy", 2000), positive(json, "time", 100));
        }

        private static int positive(JsonObject json, String name, int missing) {
            int value = GsonHelper.getAsInt(json, name, missing);
            if (value <= 0) {
                throw new JsonSyntaxException("The " + name + " of a recipe must be more than 0, not " + value);
            }
            return value;
        }

        @Override
        public EtchingRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new EtchingRecipe(id, buf.readList(Ingredient::fromNetwork), buf.readItem(), buf.readVarInt(), buf.readVarInt());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, EtchingRecipe recipe) {
            buf.writeCollection(recipe.inputs, (to, one) -> one.toNetwork(to));
            buf.writeItem(recipe.result);
            buf.writeVarInt(recipe.energy);
            buf.writeVarInt(recipe.time);
        }
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public boolean matches(EtchingInput input, Level level) {
        return input.size() == inputs.size() && Etching.fits(inputs, Ingredient::test, input.stacks());
    }

    @Override
    public ItemStack assemble(EtchingInput input, RegistryAccess registries) {
        return result.copy();
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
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
