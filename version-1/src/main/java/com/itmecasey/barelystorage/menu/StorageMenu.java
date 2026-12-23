package com.itmecasey.barelystorage.menu;

import com.itmecasey.barelystorage.version.MenuSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Base of the mod's menus: the player's slots, and shift-clicks. */
public abstract class StorageMenu extends AbstractContainerMenu {
    protected StorageMenu(@Nullable MenuType<?> type, int id) {
        super(type, id);
    }

    /** Three rows of inventory and the hotbar. */
    protected final void playerSlots(Inventory inventory, int x, int y) {
        for (int i = 0; i < 36; i++) {
            addSlot(new MenuSlot(inventory, i < 27 ? i + 9 : i - 27, x + i % 9 * 18, y + i / 9 * 18 + (i < 27 ? 0 : 4)));
        }
    }

    /** A shift-click: from the machine to the player, whose slots start at {@code player}, or from the player into the slots from..to. */
    protected final ItemStack move(int index, int player, int from, int to) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (!(index < player ? moveItemStackTo(stack, player, slots.size(), true) : from < to && moveItemStackTo(stack, from, to, false))) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }
}
