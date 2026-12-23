package com.itmecasey.barelystorage.version;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** What is written on a stack, and stacks written into a tag. Both 1.x versions have this class with the same names. */
public final class StackData {
    /** The names the mod's own items use. In this version they share a stack's tag with its name, enchantments and other data. */
    private static final Set<String> OWN = Set.of("game", "n", "used", "types", "settings", "p", "infinity");

    private StackData() {
    }

    /** A copy of the mod's own data on a stack, or null. */
    @Nullable
    public static CompoundTag get(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        CompoundTag own = null;
        for (String name : tag == null ? Set.<String>of() : OWN) {
            Tag value = tag.get(name);
            if (value != null) {
                own = own == null ? new CompoundTag() : own;
                own.put(name, value.copy());
            }
        }
        return own;
    }

    public static void set(ItemStack stack, @Nullable CompoundTag tag) {
        OWN.forEach(stack::removeTagKey);
        if (tag != null && !tag.isEmpty()) {
            stack.getOrCreateTag().merge(tag);
        }
    }

    public static boolean same(ItemStack one, ItemStack other) {
        return ItemStack.isSameItemSameTags(one, other);
    }

    /** Everything that tells a stack from a plain one of its item, or null when there is nothing. */
    @Nullable
    public static Object extra(ItemStack stack) {
        // Forge saves what other mods attached to a stack beside its tag.
        CompoundTag saved = stack.save(new CompoundTag());
        saved.remove("id");
        saved.remove("Count");
        if (saved.get("tag") instanceof CompoundTag tag) {
            // A tool gets this as soon as it is made.
            if (tag.contains("Damage") && tag.getInt("Damage") == 0) {
                tag.remove("Damage");
            }
            if (tag.isEmpty()) {
                saved.remove("tag");
            }
        }
        return saved.isEmpty() ? null : saved;
    }

    /** What {@link #extra} returned as text. */
    public static String text(Object extra, HolderLookup.Provider registries) {
        return extra.toString();
    }

    /** One of an item with what {@link #text} wrote, or an empty stack when not all of it can be read. */
    public static ItemStack read(Item item, String text, HolderLookup.Provider registries) {
        try {
            return ItemStack.of(saved(BuiltInRegistries.ITEM.getKey(item).toString(), text));
        } catch (CommandSyntaxException e) {
            return ItemStack.EMPTY;
        }
    }

    /** One of an item the way the game saves it, with what {@link #text} wrote. */
    public static CompoundTag saved(String id, String text) throws CommandSyntaxException {
        CompoundTag saved = text.isEmpty() ? new CompoundTag() : TagParser.parseTag(text);
        saved.putString("id", id);
        saved.putByte("Count", (byte) 1);
        return saved;
    }

    /** What {@link #text} would write for a stack the game saved. */
    public static String data(CompoundTag saved) {
        CompoundTag data = saved.copy();
        data.remove("id");
        data.remove("Count");
        return data.isEmpty() ? "" : data.toString();
    }

    /** Saves every stack with its slot. */
    public static void save(CompoundTag output, String name, NonNullList<ItemStack> stacks, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (int i = 0; i < stacks.size(); i++) {
            if (!stacks.get(i).isEmpty()) {
                CompoundTag saved = one(stacks.get(i), registries);
                saved.putInt("Slot", i);
                list.add(saved);
            }
        }
        Nbt.child(output, name).put("Items", list);
    }

    public static void load(CompoundTag input, String name, NonNullList<ItemStack> into, HolderLookup.Provider registries) {
        for (Tag tag : Nbt.getList(input.getCompound(name), "Items")) {
            int slot = tag instanceof CompoundTag saved ? Nbt.getInt(saved, "Slot", -1) : -1;
            if (slot >= 0 && slot < into.size()) {
                into.set(slot, one((CompoundTag) tag, registries));
            }
        }
    }

    /** The game saves an amount as one byte, which is too small for some of ours. */
    public static CompoundTag one(ItemStack stack, HolderLookup.Provider registries) {
        CompoundTag saved = stack.copyWithCount(1).save(new CompoundTag());
        saved.putInt("Count", stack.getCount());
        return saved;
    }

    /** A saved stack, or an empty one when it cannot be read. */
    public static ItemStack one(CompoundTag saved, HolderLookup.Provider registries) {
        CompoundTag single = saved.copy();
        single.putByte("Count", (byte) 1);
        return ItemStack.of(single).copyWithCount(Nbt.getInt(saved, "Count", 1));
    }

    public static void saveList(CompoundTag output, String name, List<ItemStack> stacks, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        stacks.forEach(stack -> list.add(one(stack, registries)));
        output.put(name, list);
    }

    /** Without the stacks that cannot be read. */
    public static List<ItemStack> loadList(CompoundTag input, String name, HolderLookup.Provider registries) {
        List<ItemStack> stacks = new ArrayList<>();
        for (Tag tag : Nbt.getList(input, name)) {
            ItemStack stack = tag instanceof CompoundTag saved ? one(saved, registries) : ItemStack.EMPTY;
            if (!stack.isEmpty()) {
                stacks.add(stack);
            }
        }
        return stacks;
    }
}
