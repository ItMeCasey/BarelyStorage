package com.itmecasey.barelystorage.item;

import com.itmecasey.barelystorage.ItemKey;
import com.itmecasey.barelystorage.Keys;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.version.ModItem;
import com.itmecasey.barelystorage.version.Nbt;
import com.itmecasey.barelystorage.version.StackData;
import java.util.function.Consumer;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * A drive that always holds {@link Integer#MAX_VALUE} of one item. Nothing in the mod makes one: a pack or another mod does, with
 * {@link #of}, a script, or a recipe whose result has the custom data {@code {infinity: "<item id>"}}.
 */
public class InfinityDriveItem extends ModItem {
    public static final long AMOUNT = Integer.MAX_VALUE;
    private static final String ITEM = "infinity";

    public InfinityDriveItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    /** A drive that holds this item, with its enchantments and other data. */
    public static ItemStack of(ItemStack holds, HolderLookup.Provider registries) {
        return of(Keys.of(holds, registries));
    }

    public static ItemStack of(ItemKey holds) {
        ItemStack drive = new ItemStack(ModContent.item("infinity_drive"));
        CompoundTag tag = new CompoundTag();
        tag.putString(ITEM, holds.encode());
        tag.putInt("game", Keys.gameVersion());
        StackData.set(drive, tag);
        return drive;
    }

    /** What a drive holds, or null when it is no Infinity Drive or nothing was written on it. */
    @Nullable
    public static ItemKey holds(ItemStack drive) {
        CompoundTag data = drive.getItem() instanceof InfinityDriveItem ? StackData.get(drive) : null;
        CompoundTag tag = data == null ? new CompoundTag() : data;
        String item = Nbt.getString(tag, ITEM, "");
        // One written by hand has no version and means what the item is called now.
        return item.isEmpty() ? null : Keys.since(Nbt.getInt(tag, "game", Keys.gameVersion())).apply(ItemKey.decode(item));
    }

    @Override
    protected void describe(ItemStack stack, HolderLookup.Provider registries, Consumer<Component> out) {
        ItemKey key = holds(stack);
        if (key != null && registries != null && Keys.exists(key, registries)) {
            out.accept(Keys.stack(key, 1, registries).getHoverName());
        }
    }
}
