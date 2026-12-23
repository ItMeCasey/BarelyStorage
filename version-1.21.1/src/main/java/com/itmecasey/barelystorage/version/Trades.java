package com.itmecasey.barelystorage.version;

import com.itmecasey.barelystorage.ModContent;
import java.util.Arrays;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

/** What the wandering trader sells. Versions from 26.1 on have a data file for it. */
public final class Trades {
    /** The list most of a trader's offers come from. */
    public static final int COMMON = 1;

    private Trades() {
    }

    /** Called while the mod is being constructed, before the loaders copy the game's own trades. */
    public static void add() {
        VillagerTrades.WANDERING_TRADER_TRADES.compute(COMMON, (level, offers) -> {
            VillagerTrades.ItemListing[] more = Arrays.copyOf(offers, offers.length + 1);
            more[offers.length] = (trader, random) -> new MerchantOffer(new ItemCost(Items.EMERALD, 3), new ItemStack(ModContent.item("mnemite_crystal"), 2), 6, 1, 0.05F);
            return more;
        });
    }
}
