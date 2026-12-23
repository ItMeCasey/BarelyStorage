package com.itmecasey.barelystorage.version;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;

/** A slot of the mod's menus. */
public class MenuSlot extends Slot {
    public MenuSlot(Container container, int slot, int x, int y) {
        super(container, slot, x, y);
    }
}
