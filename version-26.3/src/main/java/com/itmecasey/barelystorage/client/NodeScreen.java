package com.itmecasey.barelystorage.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.client.widget.GlyphButton;
import com.itmecasey.barelycore.api.client.widget.NumberStepper;
import com.itmecasey.barelycore.api.client.widget.RedstoneButton;
import com.itmecasey.barelycore.api.client.widget.UpgradeStrip;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.layout.Dock;
import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelystorage.Priority;
import com.itmecasey.barelystorage.menu.NodeMenu;
import com.itmecasey.barelystorage.menu.NodeMenu.Layout;
import com.itmecasey.barelystorage.menu.TerminalPackets.Tone;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** The screen of a bus, an Interface or an Assembler. Its height belongs to the rows it has, so another row makes it again. */
public class NodeScreen extends CoreContainerScreen<NodeMenu> {
    private static final int LEFT = 12;
    private static final int RIGHT = 174;
    /** What the one button on the left shows, by layout and mode. */
    private static final Glyph[] ORDERS = {Glyph.DIST_FIRST_TO_LAST, Glyph.DIST_ROUND_ROBIN, Glyph.DIST_RANDOM};
    private static final Glyph[] FLOWS = {Glyph.MODE_OPEN, Glyph.MODE_IMPORT, Glyph.MODE_EXPORT};
    private static final Glyph[] JOBS = {Glyph.UNLOCK, Glyph.LOCK};

    private final Inventory inventory;
    private final int rows;
    private int mode = -1;

    public NodeScreen(NodeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, NodeMenu.WIDTH, menu.height(menu.rows()));
        this.inventory = inventory;
        this.rows = menu.rows();
        this.titleLabelX = LEFT;
        this.titleLabelY = 6;
        menu.layout(rows);
    }

    @Override
    protected int rightExtra() {
        return NodeMenu.STRIP.right() - NodeMenu.WIDTH;
    }

    @Override
    protected void initWidgets() {
        Layout layout = menu.layout();
        addRenderableWidget(new UpgradeStrip(leftPos, topPos, NodeMenu.STRIP, slot -> menu.slots.get(slot).getItem(), slot -> layout.cards()));
        Rect redstone = NodeMenu.STRIP.button();
        addRenderableWidget(new RedstoneButton(leftPos + redstone.x(), topPos + redstone.y(), redstone.width(), menu::redstone, () -> sendButton(NodeMenu.REDSTONE)));
        mode = menu.mode();
        Glyph[] glyphs = switch (layout) {
            case EXPORT -> ORDERS;
            case BUS -> FLOWS;
            case INTERFACE -> JOBS;
            default -> null;
        };
        if (glyphs != null) {
            String name = layout == Layout.EXPORT ? "order_" : layout == Layout.BUS ? "flow_" : "jobs_";
            addRenderableWidget(GlyphButton.plain(leftPos - Dock.GAP - GlyphButton.SIZE, topPos, GlyphButton.SIZE, glyphs[Math.floorMod(mode, glyphs.length)],
                    () -> layout == Layout.INTERFACE && menu.mode() == 1, () -> sendButton(NodeMenu.MODE), Component.translatable("gui.barelystorage." + name + mode)));
            addExtraArea(() -> new Rect(leftPos - Dock.GAP - GlyphButton.SIZE, topPos, GlyphButton.SIZE, GlyphButton.SIZE));
        }
        if (layout == Layout.BUS) {
            addRenderableWidget(new NumberStepper(leftPos + 100, topPos + 40, 74, -Priority.LIMIT, Priority.LIMIT, menu::priority, wanted -> {
                boolean up = wanted > menu.priority();
                sendButton(minecraft.hasShiftDown() ? up ? NodeMenu.MUCH_HIGHER : NodeMenu.MUCH_LOWER : up ? NodeMenu.HIGHER : NodeMenu.LOWER);
            }, Component.translatable("gui.barelystorage.priority")));
        }
        if (layout.filters()) {
            addRenderableWidget(Looks.filterButton(leftPos + 162, topPos + menu.areaTop() - 14, menu::denies, () -> sendButton(NodeMenu.DENIES)));
        }
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        if (menu.layout() != Layout.INTERFACE) {
            Panels.button(canvas, leftPos + LEFT, topPos + 18, 18, 18, false, false);
            ItemStack faced = new ItemStack(menu.faced().getBlock());
            if (!faced.isEmpty()) {
                canvas.itemIn(faced, leftPos + LEFT + 2, topPos + 20, 14);
            }
        }
        if (menu.layout() == Layout.ASSEMBLER) {
            canvas.glyph(Glyph.ARROW_RIGHT, leftPos + 91, topPos + 63, canvas.color(menu.total() > 0 ? Color.ACCENT : Color.TEXT_MUTED));
            Looks.bar(canvas, leftPos + LEFT, topPos + 99, RIGHT - LEFT, 3, menu.done(), Math.max(1, menu.total()), canvas.color(Color.ACCENT));
        }
    }

    @Override
    protected void drawLabels(Canvas canvas, int mouseX, int mouseY) {
        super.drawLabels(canvas, mouseX, mouseY);
        int muted = canvas.color(Color.TEXT_MUTED);
        boolean alone = menu.layout() == Layout.ASSEMBLER && menu.faced().isAir();
        canvas.fill(146, 7, 152, 13, Looks.color(canvas, alone ? Tone.WARNING : menu.online() ? Tone.GOOD : Tone.BAD));
        switch (menu.layout()) {
            case INTERFACE -> {
                int used = 0;
                for (int i = 0; i < rows * 9; i++) {
                    used += menu.slots.get(menu.areaStart() + i).hasItem() ? 1 : 0;
                }
                Looks.head(canvas, "patterns", 18, Component.literal(used + "/" + rows * 9));
                Looks.head(canvas, "waiting", menu.areaTop() + rows * 18 + 4, null);
            }
            case ASSEMBLER -> canvas.text(alone ? Component.translatable("gui.barelystorage.job.no_interface") : menu.faced().getBlock().getName(), 34, 23, canvas.color(Color.TEXT));
            default -> {
                Component rate = menu.layout() == Layout.BUS ? Component.translatable("gui.barelystorage.types", menu.rate())
                        : Component.translatable("gui.barelystorage.per_second", menu.rate());
                Looks.right(canvas, rate, RIGHT, 23, muted);
                Component faced = menu.faced().isAir() ? Component.translatable("gui.barelystorage.nothing") : menu.faced().getBlock().getName();
                canvas.text(Looks.cut(canvas, faced, 134 - canvas.textWidth(rate)), 34, 23, canvas.color(Color.TEXT));
                if (menu.layout() == Layout.BUS) {
                    canvas.text(Component.translatable("gui.barelystorage.priority"), LEFT, 42, muted);
                }
                Component filter = Component.translatable("gui.barelystorage.filter");
                int y = menu.areaTop() - 14;
                canvas.text(filter, LEFT, y + 2, muted);
                canvas.fill(LEFT + canvas.textWidth(filter) + 4, y + 6, 158, y + 7, canvas.color(Color.BORDER));
            }
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (menu.rows() != rows) {
            minecraft.gui.setScreen(new NodeScreen(menu, inventory, title));
        } else if (menu.mode() != mode) {
            rebuildWidgets();
        }
    }

    /** Only for the development tour. */
    public void devClick(double x, double y) {
        onClick(leftPos + x, topPos + y, MouseKey.LEFT);
    }
}
