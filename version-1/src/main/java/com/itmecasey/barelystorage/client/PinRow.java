package com.itmecasey.barelystorage.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.client.widget.HoverInfo;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.gui.GuiMath;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelystorage.menu.TerminalItems;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** The pinned items, which stay above the list. The pin at the left pins what the pointer carries, or the picked item. */
final class PinRow extends CoreWidget implements HoverInfo {
    private final TerminalView view;
    private final BiConsumer<TerminalItems.Item, MouseKey> press;

    PinRow(int x, int y, TerminalView view, BiConsumer<TerminalItems.Item, MouseKey> press) {
        super(x, y, (TerminalView.PINS + 1) * Panels.SLOT, Panels.SLOT, Component.translatable("gui.barelystorage.pins"));
        this.view = view;
        this.press = press;
    }

    /** The pin under the pointer, or -1. */
    private int at(double x, double y) {
        return isMouseOver(x, y) ? (int) (x - getX()) / Panels.SLOT - 1 : -1;
    }

    ItemStack hovered(double x, double y) {
        int pin = at(x, y);
        return pin < 0 ? ItemStack.EMPTY : TerminalView.pinStack(pin);
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        int y = getY();
        boolean onPin = isMouseOver(mouseX, mouseY) && at(mouseX, mouseY) < 0;
        Panels.button(canvas, getX(), y, Panels.SLOT, Panels.SLOT, onPin, false);
        canvas.glyphIn(Glyph.PIN, getX(), y, Panels.SLOT, Panels.SLOT, canvas.color(Color.TEXT_MUTED));
        for (int i = 0; i < TerminalView.PINS; i++) {
            int x = getX() + (i + 1) * Panels.SLOT;
            Panels.slot(canvas, x, y);
            ItemStack stack = TerminalView.pinStack(i);
            if (!stack.isEmpty()) {
                canvas.fakeItem(stack, x + 1, y + 1);
            }
        }
        canvas.nextLayer();
        for (int i = 0; i < TerminalView.PINS; i++) {
            int x = getX() + (i + 1) * Panels.SLOT;
            if (i == at(mouseX, mouseY)) {
                canvas.fill(x + 1, y + 1, x + 17, y + 17, canvas.color(Color.HOVER));
            }
            if (!TerminalView.pinStack(i).isEmpty()) {
                TerminalItems.Item item = view.pin(i);
                canvas.smallText(Component.literal(GuiMath.compact(item == null ? 0 : item.count)), x + 17, y + 17, 0xFFFFFFFF);
            }
        }
    }

    @Override
    protected boolean click(double x, double y, MouseKey key) {
        int pin = at(x, y);
        ItemStack carried = view.menu.getCarried();
        if (pin >= 0) {
            press.accept(view.pin(pin), key);
        } else if (!carried.isEmpty()) {
            TerminalView.pin(carried);
        } else if (view.picked() != null) {
            TerminalView.pin(view.picked().stack);
        }
        return true;
    }

    @Override
    public List<Component> tooltip(int mouseX, int mouseY) {
        ItemStack stack = hovered(mouseX, mouseY);
        return stack.isEmpty() ? List.of() : net.minecraft.client.gui.screens.Screen.getTooltipFromItem(Minecraft.getInstance(), stack);
    }
}
