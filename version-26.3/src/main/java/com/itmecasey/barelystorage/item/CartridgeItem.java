package com.itmecasey.barelystorage.item;

import com.itmecasey.barelystorage.Cartridge;
import com.itmecasey.barelystorage.ItemKey;
import com.itmecasey.barelystorage.Keys;
import com.itmecasey.barelystorage.Tier;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;

/** A storage cartridge. Its contents live in the item's custom data, so a cartridge keeps its items when carried or moved. */
public class CartridgeItem extends Item {
    private final Tier tier;

    public CartridgeItem(Tier tier, Properties properties) {
        super(properties.stacksTo(1));
        this.tier = tier;
    }

    public Tier tier() {
        return tier;
    }

    /** Named by its size, which the settings can change. */
    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.barelystorage.drive", size(tier));
    }

    /** Reads the contents of a cartridge stack. */
    public static Cartridge read(ItemStack stack, Tier tier) {
        Cartridge c = new Cartridge(tier);
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return c;
        }
        CompoundTag tag = data.copyTag();
        Map<ItemKey, Long> entries = new LinkedHashMap<>();
        UnaryOperator<ItemKey> update = Keys.since(tag.getIntOr("game", Keys.FIRST_VERSION));
        for (net.minecraft.nbt.Tag t : tag.getListOrEmpty("n")) {
            if (t instanceof CompoundTag e) {
                entries.merge(update.apply(ItemKey.decode(e.getStringOr("k", "minecraft:air"))), e.getLongOr("c", 0L), Long::sum);
            }
        }
        c.load(entries);
        return c;
    }

    /** Writes the contents of a cartridge into its stack. */
    public static void write(ItemStack stack, Cartridge c) {
        DriveSettings settings = DriveSettings.of(stack);
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (Map.Entry<ItemKey, Long> e : c.view().entrySet()) {
            CompoundTag one = new CompoundTag();
            one.putString("k", e.getKey().encode());
            one.putLong("c", e.getValue());
            list.add(one);
        }
        tag.putInt("game", Keys.gameVersion());
        tag.put("n", list);
        tag.putLong("used", c.used());
        tag.putInt("types", c.types());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        settings.save(stack);
    }

    /** How full a drive is, from what is written on it: items, then types. */
    public static long[] load(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        CompoundTag tag = data == null ? new CompoundTag() : data.copyTag();
        return new long[] {tag.getLongOr("used", 0L), tag.getIntOr("types", 0)};
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        long used = 0;
        int types = 0;
        if (data != null) {
            CompoundTag tag = data.copyTag();
            used = tag.getLongOr("used", 0L);
            types = tag.getIntOr("types", 0);
        }
        out.accept(Component.translatable("tooltip.barelystorage.cartridge_items", fmt(used), fmt(tier.capacity())));
        out.accept(Component.translatable("tooltip.barelystorage.cartridge_types", types, tier.maxTypes()));
    }

    /** The size a drive is named by, such as 8K or 128M. */
    public static String size(Tier tier) {
        long n = tier.capacity();
        String[] units = {"", "K", "M", "G"};
        int unit = 0;
        double value = n;
        while (value >= 1000 && unit < units.length - 1) {
            value /= n % 1024 == 0 ? 1024 : 1000;
            unit++;
        }
        return (value < 10 && value != Math.rint(value) ? String.format(java.util.Locale.ROOT, "%.1f", value) : Long.toString(Math.round(value))) + units[unit];
    }

    public static String fmt(long n) {
        if (n >= 1_000_000_000L) {
            return String.format(java.util.Locale.ROOT, "%.1fG", n / 1e9);
        }
        if (n >= 1_000_000L) {
            return String.format(java.util.Locale.ROOT, "%.1fM", n / 1e6);
        }
        if (n >= 10_000L) {
            return String.format(java.util.Locale.ROOT, "%.1fk", n / 1e3);
        }
        return Long.toString(n);
    }
}
