package com.itmecasey.barelystorage.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.client.widget.ExtraArea;
import com.itmecasey.barelycore.api.client.widget.GlyphButton;
import com.itmecasey.barelycore.api.client.widget.HoverInfo;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelystorage.menu.TerminalItems;
import com.itmecasey.barelystorage.menu.TerminalPackets.Tone;
import com.itmecasey.barelystorage.menu.TerminalPackets;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;

/** The picked item beside the terminal: how much there is, how fast it changes and where it is. */
final class ItemCard extends CoreWidget implements HoverInfo, ExtraArea {
    static final int WIDTH = 88;
    static final int HEIGHT = 86;
    private static final int BUTTONS = 69;

    private final TerminalView view;
    private final Consumer<TerminalItems.Item> craft;

    ItemCard(int x, int y, TerminalView view, Consumer<TerminalItems.Item> craft) {
        super(x, y, WIDTH, HEIGHT, Component.empty());
        this.view = view;
        this.craft = craft;
    }

    @Override
    public List<Rect> areas() {
        return view.picked() == null ? List.of() : List.of(new Rect(getX(), getY(), WIDTH, HEIGHT));
    }

    @Override
    public boolean isMouseOver(double x, double y) {
        return view.picked() != null && super.isMouseOver(x, y);
    }

    /** 0 is the craft button, 1 the pin, -1 neither. */
    private int button(double x, double y) {
        for (int i = 0; i < 2; i++) {
            if (new Rect(getX() + 5 + i * 14, getY() + BUTTONS, GlyphButton.SIZE, GlyphButton.SIZE).contains(x, y)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        TerminalItems.Item item = view.picked();
        if (item == null) {
            return;
        }
        int x = getX();
        int y = getY();
        Panels.panel(canvas, x, y, WIDTH, HEIGHT);
        Panels.slot(canvas, x + 5, y + 8);
        canvas.fakeItem(item.stack, x + 6, y + 9);
        canvas.text(Looks.cut(canvas, item.stack.getHoverName(), WIDTH - 30), x + 26, y + 9, canvas.color(Color.TEXT));
        canvas.text(Component.literal(String.format("%,d", item.count)), x + 26, y + 18, canvas.color(Color.ACCENT));
        Long rate = view.perMinute();
        TerminalPackets.Places places = view.menu.shown().places;
        boolean known = places != null && places.serial() == item.serial;
        line(canvas, 0, Glyph.TICKS, "per_minute", rate == null ? "-" : String.format("%+,d", rate),
                rate == null || rate == 0 ? Tone.PLAIN : rate > 0 ? Tone.GOOD : Tone.WARNING);
        line(canvas, 1, Glyph.STORAGE, "racks", known ? Integer.toString(places.racks()) : "-", Tone.PLAIN);
        line(canvas, 2, Glyph.CHEST, "chests", known ? Integer.toString(places.chests()) : "-", Tone.PLAIN);
        int over = button(mouseX, mouseY);
        for (int i = 0; i < 2; i++) {
            boolean on = i == 1 && TerminalView.isPinned(item.stack);
            Panels.button(canvas, x + 5 + i * 14, y + BUTTONS, GlyphButton.SIZE, GlyphButton.SIZE, i == over && (i == 1 || item.craftable), on);
            canvas.glyphIn(i == 0 ? Glyph.CRAFT_ALL : Glyph.PIN, x + 5 + i * 14, y + BUTTONS, GlyphButton.SIZE, GlyphButton.SIZE,
                    canvas.color(on ? Color.ACCENT : i == 0 && !item.craftable ? Color.TEXT_MUTED : Color.TEXT));
        }
    }

    private void line(Canvas canvas, int row, Glyph glyph, String name, String value, Tone tone) {
        int y = getY() + 32 + row * 11;
        canvas.glyph(glyph, getX() + 5, y, canvas.color(Color.TEXT_MUTED));
        canvas.text(Component.translatable("gui.barelystorage.card." + name), getX() + 17, y, canvas.color(Color.TEXT_MUTED));
        Looks.right(canvas, Component.literal(value), getX() + WIDTH - 5, y, Looks.color(canvas, tone));
    }

    @Override
    protected boolean click(double x, double y, MouseKey key) {
        TerminalItems.Item item = view.picked();
        switch (button(x, y)) {
            case 0 -> {
                if (item.craftable) {
                    craft.accept(item);
                }
            }
            case 1 -> TerminalView.pin(item.stack);
            default -> {
            }
        }
        return true;
    }

    @Override
    public List<Component> tooltip(int mouseX, int mouseY) {
        return !isMouseOver(mouseX, mouseY) ? List.of() : switch (button(mouseX, mouseY)) {
            case 0 -> List.of(Component.translatable("gui.barelystorage.craft"));
            case 1 -> List.of(Component.translatable("gui.barelystorage.pin"));
            default -> List.of();
        };
    }
}
