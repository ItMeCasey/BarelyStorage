package com.itmecasey.barelystorage.menu;

import com.itmecasey.barelystorage.ModContent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/** The pages of a terminal. Every one but the first needs its module in the terminal. */
public enum TerminalTab {
    ITEMS("storage"), CRAFTING("crafting"), PATTERN("pattern"), QUEUE("queue");

    /** How many modules a terminal takes. */
    public static final int MODULES = values().length - 1;

    private final String name;

    TerminalTab(String name) {
        this.name = name;
    }

    /** The name of its module's item. */
    public String module() {
        return name + "_module";
    }

    /** The name a terminal had that was made with this page. */
    public String terminal() {
        return name + "_terminal";
    }

    public Component title() {
        return Component.translatable("gui.barelystorage.tab." + name);
    }

    public ItemStack moduleStack() {
        return new ItemStack(ModContent.item(module()));
    }

    /** Whether a terminal with these modules has the page. */
    public boolean in(Container modules) {
        if (this == ITEMS) {
            return true;
        }
        for (int i = 0; i < modules.getContainerSize(); i++) {
            if (of(modules.getItem(i)) == this) {
                return true;
            }
        }
        return false;
    }

    /** The page a module adds; {@link #ITEMS} for anything else. */
    public static TerminalTab of(ItemStack stack) {
        for (TerminalTab tab : values()) {
            if (tab != ITEMS && stack.is(ModContent.item(tab.module()))) {
                return tab;
            }
        }
        return ITEMS;
    }

    public static TerminalTab at(int index) {
        return index >= 0 && index < values().length ? values()[index] : ITEMS;
    }
}
