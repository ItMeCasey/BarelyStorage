package com.itmecasey.barelystorage.version;

import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** A screen whose items only show: nothing can be taken out or put in, but a click on one does something. */
public abstract class ShownItemsScreen<M extends AbstractContainerMenu> extends CoreContainerScreen<M> {
    protected ShownItemsScreen(M menu, Inventory inventory, Component title, int width, int height) {
        super(menu, inventory, title, width, height);
    }

    protected abstract void clicked(ItemStack stack, boolean right);

    @Override
    protected void slotClicked(@Nullable SlotWidget slot, int slotId, int button, ContainerInput input) {
        if (slot != null && slot.slot().hasItem() && input == ContainerInput.PICKUP) {
            clicked(slot.slot().getItem().copyWithCount(1), button == 1);
        }
    }
}
