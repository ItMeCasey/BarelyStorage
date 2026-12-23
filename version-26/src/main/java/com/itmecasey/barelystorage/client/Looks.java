package com.itmecasey.barelystorage.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.client.CoreButton;
import com.itmecasey.barelycore.api.client.widget.GlyphButton;
import com.itmecasey.barelycore.api.client.widget.ToggleGlyphButton;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.gui.GuiMath;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelystorage.menu.TerminalPackets;
import com.itmecasey.barelystorage.menu.TerminalPackets.Tone;
import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Small things the screens draw alike. */
final class Looks {
    /** The height of a job in {@link #jobs}. */
    static final int JOB = 19;

    private Looks() {
    }

    /** Status colors; on a light panel they are darker. */
    static int color(Canvas canvas, Tone tone) {
        int panel = canvas.color(Color.PANEL);
        boolean light = (panel >> 16 & 0xFF) > 128;
        return switch (tone) {
            case QUIET -> canvas.color(Color.TEXT_MUTED);
            case PLAIN -> canvas.color(Color.TEXT);
            case GOOD -> light ? 0xFF147A42 : 0xFF5CD692;
            case WARNING -> light ? 0xFFA85408 : 0xFFF0963C;
            case BAD -> light ? 0xFFB02020 : 0xFFE04A46;
        };
    }

    static void right(Canvas canvas, Component text, int right, int y, int color) {
        canvas.text(text, right - canvas.textWidth(text), y, color);
    }

    /** The text, shortened when it is wider than there is room. */
    static Component cut(Canvas canvas, Component text, int width) {
        if (canvas.textWidth(text) <= width) {
            return text;
        }
        String dots = "...";
        return Component.literal(canvas.font().plainSubstrByWidth(text.getString(), width - canvas.font().width(dots)) + dots);
    }

    static void bar(Canvas canvas, int x, int y, int width, int height, long part, long whole, int color) {
        canvas.fill(x, y, x + width, y + height, canvas.color(Color.TRACK));
        canvas.fill(x, y, x + GuiMath.filled(part, whole, width), y + height, color);
    }

    /** A heading from edge to edge, with a line after it and maybe a number at the right. */
    static void head(Canvas canvas, String name, int y, Component right) {
        Component text = Component.translatable("gui.barelystorage." + name);
        int muted = canvas.color(Color.TEXT_MUTED);
        canvas.text(text, 12, y, muted);
        int end = 174;
        if (right != null) {
            right(canvas, right, 174, y, muted);
            end -= canvas.textWidth(right) + 4;
        }
        canvas.fill(16 + canvas.textWidth(text), y + 4, end, y + 5, canvas.color(Color.BORDER));
    }

    /** The crafting queue in a panel beside a window. */
    static void jobs(Canvas canvas, TerminalPackets.Queue queue, int x, int most) {
        canvas.text(Component.translatable("gui.barelystorage.crafting"), x, 8, canvas.color(Color.TEXT_MUTED));
        if (queue == null) {
            return;
        }
        right(canvas, Component.literal(Integer.toString(queue.jobs().size())), x + 82, 8, canvas.color(Color.TEXT));
        for (int i = 0; i < Math.min(most, queue.jobs().size()); i++) {
            TerminalPackets.Job job = queue.jobs().get(i);
            int y = 20 + i * JOB;
            canvas.itemIn(job.stack(), x, y, 14);
            canvas.text(cut(canvas, job.stack().getHoverName(), 66), x + 17, y, canvas.color(Color.TEXT));
            boolean stuck = job.status().tone().ordinal() >= Tone.WARNING.ordinal();
            bar(canvas, x + 17, y + 11, 65, 2, stuck ? 1 : job.done(), stuck ? 1 : Math.max(1, job.total()), stuck ? color(canvas, job.status().tone()) : canvas.color(Color.ACCENT));
        }
    }

    /** Dim pictures of what belongs in the empty slots from..to. */
    static void empty(Canvas canvas, AbstractContainerMenu menu, int from, int to, ItemStack picture, int left, int top) {
        for (int i = from; i < to; i++) {
            Slot slot = menu.slots.get(i);
            if (slot.isActive() && !slot.hasItem()) {
                canvas.fakeItem(picture, left + slot.x, top + slot.y);
            }
        }
        canvas.nextLayer();
        for (int i = from; i < to; i++) {
            Slot slot = menu.slots.get(i);
            if (slot.isActive() && !slot.hasItem()) {
                canvas.fill(left + slot.x, top + slot.y, left + slot.x + 16, top + slot.y + 16, 0xC8000000 | canvas.color(Color.SLOT) & 0xFFFFFF);
            }
        }
    }

    /** Switches a filter between only these and all but these. */
    static ToggleGlyphButton filterButton(int x, int y, BooleanSupplier denies, Runnable press) {
        return new ToggleGlyphButton(x, y, GlyphButton.SIZE, denies, Glyph.FILTER_BLACKLIST, Glyph.FILTER_WHITELIST,
                Component.translatable("gui.barelystorage.filter_deny"), Component.translatable("gui.barelystorage.filter_allow"), press);
    }

    /** A button with the picture of an item on it. */
    static final class ItemButton extends CoreButton {
        private final ItemStack picture;
        private final BooleanSupplier selected;
        private final Runnable press;

        ItemButton(int x, int y, ItemStack picture, BooleanSupplier selected, Runnable press, Component name) {
            super(x, y, GlyphButton.SIZE, GlyphButton.SIZE, name);
            this.picture = picture;
            this.selected = selected;
            this.press = press;
            setTooltip(Tooltip.create(name));
        }

        @Override
        protected void press() {
            press.run();
        }

        @Override
        protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
            Panels.button(canvas, getX(), getY(), width, height, isHovered(), selected.getAsBoolean());
            canvas.itemIn(picture, getX() + 2, getY() + 2, 8);
        }
    }
}
