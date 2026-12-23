package com.itmecasey.barelystorage.version;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** A menu whose shift-clicks respect how much a slot takes. Both 1.x versions have this class with the same names. */
public abstract class ModMenu extends AbstractContainerMenu {
    protected ModMenu(@Nullable MenuType<?> type, int id) {
        super(type, id);
    }

    /** The game itself fills a slot that already has some of the item up to a full stack in this version, whatever the slot's limit is. */
    @Override
    protected boolean moveItemStackTo(ItemStack stack, int from, int to, boolean backwards) {
        boolean moved = false;
        for (int n = 0; n < to - from && stack.isStackable() && !stack.isEmpty(); n++) {
            Slot slot = slots.get(backwards ? to - 1 - n : from + n);
            ItemStack here = slot.getItem();
            int put = here.isEmpty() || !StackData.same(here, stack) ? 0 : Math.min(stack.getCount(), slot.getMaxStackSize(here) - here.getCount());
            if (put > 0) {
                stack.shrink(put);
                here.grow(put);
                slot.setChanged();
                moved = true;
            }
        }
        for (int n = 0; n < to - from && !stack.isEmpty(); n++) {
            Slot slot = slots.get(backwards ? to - 1 - n : from + n);
            if (!slot.hasItem() && slot.mayPlace(stack)) {
                slot.setByPlayer(stack.split(Math.min(stack.getCount(), slot.getMaxStackSize(stack))));
                slot.setChanged();
                // Like the game: the rest is moved when it is asked again.
                return true;
            }
        }
        return moved;
    }
}
