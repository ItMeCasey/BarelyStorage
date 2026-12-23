package com.itmecasey.barelystorage.client;

import com.itmecasey.barelystorage.version.MenuSlot;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/** The items of the recipes on a page, as slots, so recipe viewers treat them like any other item. Client only, never synced. */
public class GuideMenu extends AbstractContainerMenu {
    /** The slots of one recipe: nine places and the result. */
    static final int SLOTS = 10;
    static final int RECIPES = 2;
    final SimpleContainer shown = new SimpleContainer(SLOTS * RECIPES);

    public GuideMenu() {
        super(null, -1);
        for (int n = 0; n < shown.getContainerSize(); n++) {
            addSlot(new MenuSlot(shown, n, x(n) + 1, y(n) + 1) {
                @Override
                public boolean isActive() {
                    return hasItem();
                }

                @Override
                public boolean mayPickup(Player player) {
                    return false;
                }

                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
    }

    /** The left edge of a slot's frame, from the left of the window. */
    static int x(int slot) {
        int n = slot % SLOTS;
        return GuideScreen.GRID_X + (n == SLOTS - 1 ? 100 : n % 3 * 20);
    }

    static int y(int slot) {
        int n = slot % SLOTS;
        return GuideScreen.recipeY(slot / SLOTS) + 12 + (n == SLOTS - 1 ? 20 : n / 3 * 20);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}
