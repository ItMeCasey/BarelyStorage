package com.itmecasey.barelystorage.recipe;

import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.barelystorage.ModContent;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiPredicate;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;

/** The Etcher's recipes: found quickly on the server, and sent to players, whose game no longer gets recipes by itself. */
public final class Etching {
    /** A recipe as players see it, with every item each ingredient takes. */
    public record Entry(Identifier id, List<List<ItemStack>> inputs, ItemStack output, int energy, int time) {
        private static final StreamCodec<RegistryFriendlyByteBuf, Entry> CODEC = StreamCodec.composite(Identifier.STREAM_CODEC, Entry::id,
                ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list()).apply(ByteBufCodecs.list(EtchingRecipe.INPUTS)), Entry::inputs,
                ItemStack.OPTIONAL_STREAM_CODEC, Entry::output, ByteBufCodecs.VAR_INT, Entry::energy, ByteBufCodecs.VAR_INT, Entry::time, Entry::new);
    }

    public record Sync(List<Entry> recipes) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(ModContent.id("etching"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Sync> CODEC = StreamCodec.composite(Entry.CODEC.apply(ByteBufCodecs.list()), Sync::recipes, Sync::new);

        @Override
        public Type<Sync> type() {
            return TYPE;
        }
    }

    private static RecipeManager from;
    private static List<EtchingRecipe> recipes = List.of();
    private static volatile List<Entry> known = List.of();
    /** Set by the client: told when the recipes players see are others. */
    public static volatile Runnable onSync = () -> {
    };

    private Etching() {
    }

    public static void init() {
        BarelyCorePayloads.playToClient(Sync.TYPE, Sync.CODEC, (sync, player) -> {
            known = List.copyOf(sync.recipes);
            onSync.run();
        });
        BarelyCoreEvents.datapackSync((ServerPlayer player) -> {
            from = null;
            BarelyCorePayloads.sendToPlayer(player, new Sync(entries(player.level())));
        });
    }

    /** Every recipe, on the server. */
    public static synchronized List<EtchingRecipe> all(ServerLevel level) {
        RecipeManager now = level.getServer().getRecipeManager();
        if (now != from) {
            recipes = now.getRecipes().stream().filter(holder -> holder.value() instanceof EtchingRecipe).map(holder -> (EtchingRecipe) holder.value()).toList();
            from = now;
        }
        return recipes;
    }

    private static List<Entry> entries(ServerLevel level) {
        return level.getServer().getRecipeManager().getRecipes().stream().filter(holder -> holder.value() instanceof EtchingRecipe)
                .sorted(Comparator.comparing(holder -> holder.id().identifier().toString())).map(holder -> {
                    EtchingRecipe recipe = (EtchingRecipe) holder.value();
                    return new Entry(holder.id().identifier(), recipe.ingredients().stream().map(one -> one.items().map(item -> new ItemStack(item.value())).toList()).toList(),
                            recipe.result().create(), recipe.energy(), recipe.time());
                }).toList();
    }

    /** The recipes the server sent, on the client. */
    public static List<Entry> known() {
        return known;
    }

    /** Whether some recipe takes all of these together, maybe with more. Without a server level it asks the recipes players know. */
    public static boolean usable(ServerLevel level, List<ItemStack> stacks) {
        if (level != null) {
            return all(level).stream().anyMatch(recipe -> fits(recipe.ingredients(), (one, stack) -> one.test(stack), stacks));
        }
        return known.stream().anyMatch(entry -> fits(entry.inputs, (items, stack) -> items.stream().anyMatch(item -> item.is(stack.getItem())), stacks));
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
