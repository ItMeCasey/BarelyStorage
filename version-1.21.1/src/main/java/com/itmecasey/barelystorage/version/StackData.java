package com.itmecasey.barelystorage.version;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jetbrains.annotations.Nullable;

/** What is written on a stack, and stacks written into a tag. Both 1.x versions have this class with the same names. */
public final class StackData {
    private StackData() {
    }

    /** A copy of the mod's own data on a stack, or null. */
    @Nullable
    public static CompoundTag get(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? null : data.copyTag();
    }

    public static void set(ItemStack stack, @Nullable CompoundTag tag) {
        if (tag == null) {
            stack.remove(DataComponents.CUSTOM_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
    }

    public static boolean same(ItemStack one, ItemStack other) {
        return ItemStack.isSameItemSameComponents(one, other);
    }

    /** Everything that tells a stack from a plain one of its item, or null when there is nothing. */
    @Nullable
    public static Object extra(ItemStack stack) {
        DataComponentPatch patch = stack.getComponentsPatch();
        return patch.isEmpty() ? null : patch;
    }

    /** What {@link #extra} returned as text. */
    public static String text(Object extra, HolderLookup.Provider registries) {
        Tag tag = DataComponentPatch.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), (DataComponentPatch) extra).result().orElse(null);
        return tag == null ? "" : tag.toString();
    }

    /** One of an item with what {@link #text} wrote, or an empty stack when not all of it can be read. */
    public static ItemStack read(Item item, String text, HolderLookup.Provider registries) {
        try {
            ItemStack stack = new ItemStack(item);
            var patch = DataComponentPatch.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), TagParser.parseTag(text)).result();
            patch.ifPresent(stack::applyComponents);
            return patch.isPresent() ? stack : ItemStack.EMPTY;
        } catch (CommandSyntaxException e) {
            // The same as data that names something missing.
            return ItemStack.EMPTY;
        }
    }

    /** One of an item the way the game saves it, with what {@link #text} wrote. */
    public static CompoundTag saved(String id, String text) throws CommandSyntaxException {
        CompoundTag saved = new CompoundTag();
        saved.putString("id", id);
        saved.putInt("count", 1);
        if (!text.isEmpty()) {
            saved.put("components", TagParser.parseTag(text));
        }
        return saved;
    }

    /** What {@link #text} would write for a stack the game saved. */
    public static String data(CompoundTag saved) {
        CompoundTag data = saved.getCompound("components");
        return data.isEmpty() ? "" : data.toString();
    }

    /** Saves every stack with its slot. */
    public static void save(CompoundTag output, String name, NonNullList<ItemStack> stacks, HolderLookup.Provider registries) {
        ContainerHelper.saveAllItems(Nbt.child(output, name), stacks, registries);
    }

    public static void load(CompoundTag input, String name, NonNullList<ItemStack> into, HolderLookup.Provider registries) {
        ContainerHelper.loadAllItems(input.getCompound(name), into, registries);
    }

    public static Tag one(ItemStack stack, HolderLookup.Provider registries) {
        return stack.save(registries);
    }

    /** A saved stack, or an empty one when it cannot be read. */
    public static ItemStack one(CompoundTag saved, HolderLookup.Provider registries) {
        return ItemStack.parseOptional(registries, saved);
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
