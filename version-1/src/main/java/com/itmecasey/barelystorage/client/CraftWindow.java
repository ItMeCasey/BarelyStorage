package com.itmecasey.barelystorage.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.client.TextField;
import com.itmecasey.barelycore.api.client.widget.GlyphButton;
import com.itmecasey.barelycore.api.client.widget.PopupWindow;
import com.itmecasey.barelycore.api.client.widget.Scroller;
import com.itmecasey.barelycore.api.client.widget.TextButton;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.gui.GuiMath;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelystorage.menu.TerminalItems;
import com.itmecasey.barelystorage.menu.TerminalPackets.Act;
import com.itmecasey.barelystorage.menu.TerminalPackets.Tone;
import com.itmecasey.barelystorage.menu.TerminalPackets;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Asks how many to make and shows what that takes: from storage, to craft, and what is missing. */
final class CraftWindow extends PopupWindow {
    private static final int WIDTH = 224;
    private static final int HEIGHT = 206;
    private static final int LIST_TOP = 41;
    private static final int LIST_HEIGHT = 122;
    private static final int ROW = 17;
    private static final int LIMIT = 999_999;

    private final TerminalView view;
    private TerminalItems.Item item;
    private long amount = 1;
    private TextField field;
    private TextButton start;

    CraftWindow(TerminalView view) {
        super(WIDTH, HEIGHT, Component.empty());
        this.view = view;
    }

    void open(TerminalItems.Item item) {
        this.item = item;
        amount = 1;
        view.menu.shown().preview = null;
        open();
        ask();
    }

    private void ask() {
        view.send(Act.PREVIEW, item.serial, amount);
    }

    private void set(long wanted) {
        long now = Math.max(1, Math.min(LIMIT, wanted));
        if (now != amount) {
            amount = now;
            ask();
        }
        if (!field.getValue().equals(Long.toString(now))) {
            field.setValue(Long.toString(now));
        }
    }

    private void step(int by) {
        Minecraft minecraft = Minecraft.getInstance();
        int times = Screen.hasShiftDown() ? 10 : Screen.hasControlDown() ? 100 : 1;
        // From 1 up it goes to round numbers.
        set(by > 0 && amount == 1 && times > 1 ? times : amount + (long) by * times);
    }

    @Override
    protected void initWidgets() {
        int x = left();
        int y = top();
        add(GlyphButton.plain(x + 104, y + 11, GlyphButton.SIZE, Glyph.MINUS, () -> false, () -> step(-1), Component.translatable("gui.barelystorage.less")));
        field = new TextField(x + 118, y + 10, 46, Component.translatable("gui.barelystorage.amount"), text -> {
            String digits = text.replaceAll("[^0-9]", "");
            if (!digits.isEmpty()) {
                set(Long.parseLong(digits.substring(0, Math.min(9, digits.length()))));
            }
        });
        field.setMaxLength(6);
        field.setValue(Long.toString(amount));
        add(field);
        add(GlyphButton.plain(x + 166, y + 11, GlyphButton.SIZE, Glyph.PLUS, () -> false, () -> step(1), Component.translatable("gui.barelystorage.more")));
        add(new Needs(x + 8, y + LIST_TOP));
        add(new TextButton(x + 8, y + 187, 101, Component.translatable("gui.cancel"), this::close));
        start = add(new TextButton(x + 115, y + 187, 101, Component.translatable("gui.barelystorage.start"), () -> {
            view.send(Act.CRAFT, item.serial, amount);
            close();
        }));
    }

    /** What the server answered for the amount in the field; null while it has not. */
    private TerminalPackets.Preview preview() {
        TerminalPackets.Preview preview = view.menu.shown().preview;
        return preview != null && preview.serial() == item.serial ? preview : null;
    }

    @Override
    protected void drawContents(Canvas canvas, int mouseX, int mouseY) {
        int x = left();
        int y = top();
        int muted = canvas.color(Color.TEXT_MUTED);
        int plain = canvas.color(Color.TEXT);
        Panels.slot(canvas, x + 8, y + 8);
        canvas.fakeItem(item.stack, x + 9, y + 9);
        canvas.text(Looks.cut(canvas, item.stack.getHoverName(), 70), x + 31, y + 13, plain);
        Looks.right(canvas, Component.translatable("gui.barelystorage.need.stored"), x + 134, y + 31, muted);
        Looks.right(canvas, Component.translatable("gui.barelystorage.need.craft"), x + 170, y + 31, muted);
        Looks.right(canvas, Component.translatable("gui.barelystorage.need.missing"), x + 214, y + 31, muted);
        TerminalPackets.Preview preview = preview();
        start.active = preview != null && preview.amount() == amount && preview.problem().getString().isEmpty();
        if (preview == null) {
            return;
        }
        if (!preview.problem().getString().isEmpty()) {
            canvas.text(Looks.cut(canvas, preview.problem(), WIDTH - 16), x + 8, y + 171, Looks.color(canvas, Tone.BAD));
            return;
        }
        canvas.text(Component.literal("RAM"), x + 8, y + 171, muted);
        Looks.bar(canvas, x + 30, y + 173, 50, 3, preview.ram(), Math.max(1, preview.maxRam()), canvas.color(Color.ACCENT));
        canvas.text(Component.literal(preview.ram() + "/" + preview.maxRam()), x + 84, y + 171, plain);
        Component steps = Component.translatable("gui.barelystorage.steps");
        canvas.text(steps, x + 140, y + 171, muted);
        canvas.text(Component.literal(Integer.toString(preview.steps())), x + 144 + canvas.textWidth(steps), y + 171, plain);
    }

    /** The ingredient tree. */
    private final class Needs extends CoreWidget {
        private final Scroller scroller = new Scroller(() -> rows().size() * ROW, LIST_HEIGHT - 2, ROW);
        private boolean dragging;

        Needs(int x, int y) {
            super(x, y, WIDTH - 16, LIST_HEIGHT, Component.empty());
        }

        private List<TerminalPackets.Need> rows() {
            TerminalPackets.Preview preview = preview();
            return preview == null ? List.of() : preview.needs();
        }

        @Override
        protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
            int x = getX();
            int y = getY();
            Panels.field(canvas, x, y, width, height);
            canvas.enableScissor(x + 1, y + 1, x + width - 1, y + height - 1);
            int row = y + 1 - scroller.value();
            for (TerminalPackets.Need need : rows()) {
                if (row > y - ROW && row < y + height) {
                    draw(canvas, need, x, row);
                }
                row += ROW;
            }
            canvas.disableScissor();
            scroller.draw(canvas, x + width - 1 - Scroller.WIDTH, y + 1, height - 2);
        }

        private void draw(Canvas canvas, TerminalPackets.Need need, int x, int y) {
            int bad = Looks.color(canvas, Tone.BAD);
            int muted = canvas.color(Color.TEXT_MUTED);
            if (need.missing() > 0) {
                canvas.fill(x + 1, y, x + width - 1, y + ROW, 0x32000000 | bad & 0xFFFFFF);
            }
            int indent = Math.min(5, need.depth()) * 9;
            canvas.itemIn(need.stack(), x + 4 + indent, y + 2, 13);
            canvas.text(Looks.cut(canvas, need.stack().getHoverName(), 78 - indent), x + 21 + indent, y + 5, canvas.color(Color.TEXT));
            Looks.right(canvas, Component.literal(GuiMath.compact(need.stored())), x + 126, y + 5, need.stored() > 0 ? canvas.color(Color.TEXT) : muted);
            Looks.right(canvas, Component.literal(need.craft() > 0 ? GuiMath.compact(need.craft()) : "-"), x + 162, y + 5, need.craft() > 0 ? canvas.color(Color.ACCENT) : muted);
            Looks.right(canvas, Component.literal(need.missing() > 0 ? GuiMath.compact(need.missing()) : "-"), x + 201, y + 5, need.missing() > 0 ? bad : muted);
        }

        @Override
        protected boolean click(double x, double y, MouseKey key) {
            if (x >= getX() + width - 1 - Scroller.WIDTH) {
                dragging = true;
                scroller.grab(y, getY() + 1, height - 2);
            }
            return true;
        }

        @Override
        protected void drag(double x, double y) {
            if (dragging) {
                scroller.drag(y, getY() + 1, height - 2);
            }
        }

        @Override
        protected void release() {
            dragging = false;
            scroller.release();
        }

        @Override
        protected boolean scroll(double amount) {
            scroller.wheel(amount);
            return true;
        }
    }
}
