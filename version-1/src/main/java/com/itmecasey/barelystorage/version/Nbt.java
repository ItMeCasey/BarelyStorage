package com.itmecasey.barelystorage.version;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

/** Reads saved data with a value for what is missing. */
public final class Nbt {
    private Nbt() {
    }

    public static int getInt(CompoundTag tag, String name, int missing) {
        return tag.contains(name, Tag.TAG_ANY_NUMERIC) ? tag.getInt(name) : missing;
    }

    public static long getLong(CompoundTag tag, String name, long missing) {
        return tag.contains(name, Tag.TAG_ANY_NUMERIC) ? tag.getLong(name) : missing;
    }

    public static boolean getBoolean(CompoundTag tag, String name, boolean missing) {
        return tag.contains(name, Tag.TAG_ANY_NUMERIC) ? tag.getBoolean(name) : missing;
    }

    public static String getString(CompoundTag tag, String name, String missing) {
        return tag.contains(name, Tag.TAG_STRING) ? tag.getString(name) : missing;
    }

    public static ListTag getList(CompoundTag tag, String name) {
        return tag.get(name) instanceof ListTag list ? list : new ListTag();
    }

    /** The numbers, or null when there are none. */
    public static int[] getInts(CompoundTag tag, String name) {
        return tag.contains(name, Tag.TAG_INT_ARRAY) ? tag.getIntArray(name) : null;
    }

    public static void putStrings(CompoundTag tag, String name, Collection<String> texts) {
        ListTag list = new ListTag();
        texts.forEach(text -> list.add(StringTag.valueOf(text)));
        tag.put(name, list);
    }

    public static List<String> getStrings(CompoundTag tag, String name) {
        List<String> texts = new ArrayList<>();
        getList(tag, name).forEach(text -> texts.add(text.getAsString()));
        return texts;
    }

    /** A new tag inside another. */
    public static CompoundTag child(CompoundTag tag, String name) {
        CompoundTag child = new CompoundTag();
        tag.put(name, child);
        return child;
    }
}
