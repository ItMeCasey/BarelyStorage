package com.itmecasey.barelystorage.item;

import com.itmecasey.barelystorage.Tier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The core of a drive, named by its size like the drive. */
public class CoreItem extends Item {
    private final Tier tier;

    public CoreItem(Tier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.barelystorage.core", CartridgeItem.size(tier));
    }
}
