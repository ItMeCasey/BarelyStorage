package com.itmecasey.barelystorage.version;

import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** A screen with a list of items. A slot stands for the item under the pointer, so recipe viewers know what it is on. */
public abstract class ItemListScreen<M extends AbstractContainerMenu> extends CoreContainerScreen<M> {
    @Nullable
    private Fake fake;

    protected ItemListScreen(M menu, Inventory inventory, Component title, int width, int height) {
        super(menu, inventory, title, width, height);
    }

    /** The item of the list under the pointer, or an empty stack. */
    protected abstract ItemStack listed(double mouseX, double mouseY);

    @Override
    @Nullable
    protected SlotWidget getHoveredSlot() {
        ItemStack stack = listed(minecraft.mouseHandler.getScaledXPos(minecraft.getWindow()), minecraft.mouseHandler.getScaledYPos(minecraft.getWindow()));
        if (stack.isEmpty()) {
            fake = null;
            return super.getHoveredSlot();
        }
        if (fake == null || fake.slot().getItem() != stack) {
            fake = new Fake(stack, minecraft);
        }
        return fake;
    }

    @Override
    protected void slotClicked(@Nullable SlotWidget slot, int slotId, int button, ContainerInput input) {
        if (!(slot instanceof Fake)) {
            super.slotClicked(slot, slotId, button, input);
        }
    }

    /** Only answers what the pointer is on: it is never drawn, and nothing can be put into it. */
    private static final class Fake extends SlotWidget {
        Fake(ItemStack stack, Minecraft minecraft) {
            super(slot(stack), minecraft, 0, 0, 0, defaultTooltip(minecraft));
        }

        private static Slot slot(ItemStack stack) {
            Slot slot = new MenuSlot(new SimpleContainer(stack), 0, 0, 0) {
                @Override
                public boolean mayPlace(ItemStack placed) {
                    return false;
                }
            };
            slot.index = -1;
            return slot;
        }

        @Override
        public void clickSlot(ContainerInput input) {
        }

        @Override
        public void onStopHovering() {
        }
    }
}
