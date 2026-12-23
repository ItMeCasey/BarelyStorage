package com.itmecasey.barelystorage.version;

import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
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
    private Slot fake;

    protected ItemListScreen(M menu, Inventory inventory, Component title, int width, int height) {
        super(menu, inventory, title, width, height);
    }

    /** The item of the list under the pointer, or an empty stack. */
    protected abstract ItemStack listed(double mouseX, double mouseY);

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        fake = null;
        ItemStack stack = listed(mouseX, mouseY);
        if (!stack.isEmpty()) {
            fake = new Slot(new SimpleContainer(stack), 0, 0, 0);
            fake.index = -1;
            hoveredSlot = fake;
        }
    }

    @Override
    protected void slotClicked(@Nullable Slot slot, int slotId, int button, ContainerInput input) {
        if (slot == null || slot != fake) {
            super.slotClicked(slot, slotId, button, input);
        }
    }
}
