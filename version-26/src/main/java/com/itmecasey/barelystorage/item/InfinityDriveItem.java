package com.itmecasey.barelystorage.item;

import com.itmecasey.barelystorage.ItemKey;
import com.itmecasey.barelystorage.Keys;
import com.itmecasey.barelystorage.ModContent;
import java.util.function.Consumer;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import org.jetbrains.annotations.Nullable;

/**
 * A drive that always holds {@link Integer#MAX_VALUE} of one item. Nothing in the mod makes one: a pack or another mod does, with
 * {@link #of}, a script, or a recipe whose result has the custom data {@code {infinity: "<item id>"}}.
 */
public class InfinityDriveItem extends Item {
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
        drive.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return drive;
    }

    /** What a drive holds, or null when it is no Infinity Drive or nothing was written on it. */
    @Nullable
    public static ItemKey holds(ItemStack drive) {
        CustomData data = drive.getItem() instanceof InfinityDriveItem ? drive.get(DataComponents.CUSTOM_DATA) : null;
        CompoundTag tag = data == null ? new CompoundTag() : data.copyTag();
        String item = tag.getStringOr(ITEM, "");
        // One written by hand has no version and means what the item is called now.
        return item.isEmpty() ? null : Keys.since(tag.getIntOr("game", Keys.gameVersion())).apply(ItemKey.decode(item));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        ItemKey key = holds(stack);
        if (key != null && context.registries() != null && Keys.exists(key, context.registries())) {
            out.accept(Keys.stack(key, 1, context.registries()).getHoverName());
        }
    }
}
