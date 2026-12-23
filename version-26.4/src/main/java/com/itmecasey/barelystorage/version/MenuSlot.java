package com.itmecasey.barelystorage.version;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** A slot of the mod's menus. This version groups slots into sections, which the keyboard and the narrator go by. */
public class MenuSlot extends Slot {
    public MenuSlot(Container container, int slot, int x, int y) {
        super(container, slot, x, y, section(container, slot));
    }

    private static Section section(Container container, int slot) {
        return !(container instanceof Inventory) ? Section.CONTAINER : slot < Inventory.getSelectionSize() ? Section.HOTBAR : Section.INVENTORY;
    }
}
