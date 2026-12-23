package com.itmecasey.barelystorage.recipe;

import com.itmecasey.barelystorage.ModContent;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import org.jetbrains.annotations.Nullable;

/** The Etcher's recipes, on the server and as players know them. The game sends recipes to players by itself in this version. */
public final class Etching {
    /** A recipe as players see it, with every item each ingredient takes. */
    public record Entry(ResourceLocation id, List<List<ItemStack>> inputs, ItemStack output, int energy, int time) {
    }

    /** Set by the client: the recipes of the world it is in, or null. */
    public static volatile Supplier<@Nullable RecipeManager> client = () -> null;

    private Etching() {
    }

    /** Every recipe, on the server. */
    public static List<EtchingRecipe> all(ServerLevel level) {
        return level.getRecipeManager().getAllRecipesFor(ModContent.ETCHING.get()).stream().map(RecipeHolder::value).toList();
    }

    /** The recipes players know, on the client. */
    public static List<Entry> known() {
        RecipeManager recipes = client.get();
        return recipes == null ? List.of() : recipes.getAllRecipesFor(ModContent.ETCHING.get()).stream().sorted(Comparator.comparing(holder -> holder.id().toString())).map(holder -> {
            EtchingRecipe recipe = holder.value();
            return new Entry(holder.id(), recipe.inputs().stream().map(one -> List.of(one.getItems())).toList(), recipe.result().copy(), recipe.energy(), recipe.time());
        }).toList();
    }

    /** Whether some recipe takes all of these together, maybe with more. Without a server level it asks the recipes players know. */
    public static boolean usable(ServerLevel level, List<ItemStack> stacks) {
        if (level != null) {
            return all(level).stream().anyMatch(recipe -> fits(recipe.inputs(), (one, stack) -> one.test(stack), stacks));
        }
        return known().stream().anyMatch(entry -> fits(entry.inputs, (items, stack) -> items.stream().anyMatch(item -> item.is(stack.getItem())), stacks));
    }

    /** Whether each stack can go to an ingredient of its own. */
    static <T> boolean fits(List<T> ingredients, BiPredicate<T, ItemStack> test, List<ItemStack> stacks) {
        return stacks.size() <= ingredients.size() && fits(ingredients, test, stacks, 0, 0);
    }

    private static <T> boolean fits(List<T> ingredients, BiPredicate<T, ItemStack> test, List<ItemStack> stacks, int next, int taken) {
        if (next == stacks.size()) {
            return true;
        }
        for (int i = 0; i < ingredients.size(); i++) {
            if ((taken >> i & 1) == 0 && test.test(ingredients.get(i), stacks.get(next)) && fits(ingredients, test, stacks, next + 1, taken | 1 << i)) {
                return true;
            }
        }
        return false;
    }
}
