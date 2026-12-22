package com.itmecasey.barelystorage.item;

import com.itmecasey.barelycore.api.pipe.SidePart;
import com.itmecasey.barelycore.api.pipe.SidePartItem;
import com.itmecasey.barelycore.api.pipe.SidePartType;
import com.itmecasey.barelystorage.menu.TerminalTab;
import com.itmecasey.barelystorage.pipe.TerminalPart;
import java.util.function.Supplier;
import net.minecraft.world.item.ItemStack;

/** A terminal, or one from an older version, which places a terminal with its module in it. */
public class TerminalItem extends SidePartItem {
    private final TerminalTab tab;

    public TerminalItem(TerminalTab tab, Supplier<SidePartType> type, Properties properties) {
        super(type, properties);
        this.tab = tab;
    }

    @Override
    protected SidePart create(ItemStack stack) {
        return part(partType(), tab);
    }

    public static SidePart part(SidePartType type, TerminalTab tab) {
        SidePart part = type.create();
        return tab == TerminalTab.ITEMS ? part : ((TerminalPart) part).with(tab);
    }
}
