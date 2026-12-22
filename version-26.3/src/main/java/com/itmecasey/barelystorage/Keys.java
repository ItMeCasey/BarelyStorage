package com.itmecasey.barelystorage;

import com.mojang.serialization.Dynamic;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.Identifier;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Converts between item stacks and the Minecraft-free {@link ItemKey}. */
public final class Keys {
    /** The Minecraft version of the oldest release of this mod, which did not write down what version its texts are from. */
    public static final int FIRST_VERSION = 4790;
    private static final int LIMIT = 16384;
    /** Data components can point into a world's registries, so what was looked up is kept per set of registries. */
    private static final Map<HolderLookup.Provider, Known> KNOWN = new WeakHashMap<>();

    private record Known(Map<Kind, ItemKey> keys, Map<ItemKey, ItemStack> stacks) {
        private record Kind(Item item, DataComponentPatch patch) {
        }
    }

    private Keys() {
    }

    private static Known known(HolderLookup.Provider registries) {
        synchronized (KNOWN) {
            return KNOWN.computeIfAbsent(registries, r -> new Known(new ConcurrentHashMap<>(), new ConcurrentHashMap<>()));
        }
    }

    /** Forgets everything that was looked up: the world is closing. */
    static void clear() {
        synchronized (KNOWN) {
            KNOWN.clear();
        }
    }

    public static ItemKey of(ItemStack stack, HolderLookup.Provider registries) {
        DataComponentPatch patch = stack.getComponentsPatch();
        if (patch.isEmpty()) {
            return ItemKey.of(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        }
        Map<Known.Kind, ItemKey> keys = known(registries).keys();
        Known.Kind kind = new Known.Kind(stack.getItem(), patch);
        ItemKey key = keys.get(kind);
        if (key == null) {
            Tag tag = DataComponentPatch.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), patch).result().orElse(null);
            key = new ItemKey(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), tag == null ? "" : tag.toString());
            if (keys.size() >= LIMIT) {
                keys.clear();
            }
            keys.put(kind, key);
        }
        return key;
    }

    /** One of the item, not to be changed; empty when its mod is missing or its data cannot be read. */
    private static ItemStack one(ItemKey key, HolderLookup.Provider registries) {
        Map<ItemKey, ItemStack> stacks = known(registries).stacks();
        ItemStack stack = stacks.get(key);
        if (stack == null) {
            stack = read(key, registries);
            if (stacks.size() >= LIMIT) {
                stacks.clear();
            }
            stacks.put(key, stack);
        }
        return stack;
    }

    private static ItemStack read(ItemKey key, HolderLookup.Provider registries) {
        Identifier id = Identifier.tryParse(key.id());
        if (!key.isItem() || id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(id));
        if (key.data().isEmpty()) {
            return stack;
        }
        try {
            var patch = DataComponentPatch.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), TagParser.parseCompoundFully(key.data())).result();
            if (patch.isPresent()) {
                stack.applyComponents(patch.get());
                return stack;
            }
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            // The same as data that names something missing.
        }
        return ItemStack.EMPTY;
    }

    /**
     * Whether the item can be made here. One from a mod that is missing, or with data that names something missing, stays in storage
     * as it is until that is back.
     */
    public static boolean exists(ItemKey key, HolderLookup.Provider registries) {
        return !one(key, registries).isEmpty();
    }

    /** A stack of the item, or an empty one when it does not {@link #exists exist} here. */
    public static ItemStack stack(ItemKey key, int count, HolderLookup.Provider registries) {
        return one(key, registries).copyWithCount(count);
    }

    public static int maxStack(ItemKey key, HolderLookup.Provider registries) {
        return Math.max(1, one(key, registries).getMaxStackSize());
    }

    public static int gameVersion() {
        return SharedConstants.getCurrentVersion().dataVersion().version();
    }

    /** Brings items that were saved as text by an older Minecraft version up to date, the way the game does with its own. */
    public static UnaryOperator<ItemKey> since(int version) {
        int now = gameVersion();
        return version >= now ? UnaryOperator.identity() : key -> update(key, version, now);
    }

    private static ItemKey update(ItemKey key, int from, int to) {
        if (!key.isItem()) {
            return key;
        }
        try {
            CompoundTag tag = new CompoundTag();
            tag.putString("id", key.id());
            tag.putInt("count", 1);
            if (!key.data().isEmpty()) {
                tag.put("components", TagParser.parseCompoundFully(key.data()));
            }
            Tag updated = DataFixers.getDataFixer().update(References.ITEM_STACK, new Dynamic<>(NbtOps.INSTANCE, tag), from, to).getValue();
            if (updated instanceof CompoundTag item && !item.getStringOr("id", "").isEmpty()) {
                CompoundTag data = item.getCompoundOrEmpty("components");
                return new ItemKey(item.getStringOr("id", ""), data.isEmpty() ? "" : data.toString());
            }
        } catch (Exception e) {
            // It stays as it was saved, and out of reach if this version cannot read it.
        }
        return key;
    }
}
