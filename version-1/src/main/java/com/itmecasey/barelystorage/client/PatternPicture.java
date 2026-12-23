package com.itmecasey.barelystorage.client;

import com.itmecasey.barelycore.api.client.ItemDrawing;
import com.itmecasey.barelystorage.ItemKey;
import com.itmecasey.barelystorage.Keys;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.Pattern;
import com.itmecasey.barelystorage.item.PatternItem;
import com.itmecasey.barelystorage.version.StackData;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/** While the player holds sneak, a pattern is drawn as what it makes. */
final class PatternPicture {
    /** By what is written on the pattern. */
    private static final Map<CompoundTag, ItemStack> RESULTS = new WeakHashMap<>();

    private PatternPicture() {
    }

    static void init() {
        ItemDrawing.replace(() -> ModContent.item("crafting_pattern"), PatternPicture::of);
        ItemDrawing.replace(() -> ModContent.item("processing_pattern"), PatternPicture::of);
    }

    static ItemStack of(ItemStack pattern) {
        return Minecraft.getInstance().level != null && ItemDrawing.sneakHeld() ? result(pattern) : pattern;
    }

    /** What a pattern makes first, or the pattern when nothing is written on it or that item is gone. */
    static synchronized ItemStack result(ItemStack pattern) {
        CompoundTag written = StackData.get(pattern);
        if (written == null) {
            return pattern;
        }
        ItemStack result = RESULTS.computeIfAbsent(written, data -> {
            Pattern read = PatternItem.read(pattern);
            HolderLookup.Provider registries = Minecraft.getInstance().level.registryAccess();
            ItemKey key = read == null || read.outputs().isEmpty() ? null : read.outputs().get(0).key();
            return key == null || !key.isItem() || !Keys.exists(key, registries) ? ItemStack.EMPTY : Keys.stack(key, 1, registries);
        });
        return result.isEmpty() ? pattern : result;
    }
}
