package com.itmecasey.barelystorage.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.client.TextField;
import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.client.widget.GlyphButton;
import com.itmecasey.barelycore.api.client.widget.NumberStepper;
import com.itmecasey.barelycore.api.client.widget.RedstoneButton;
import com.itmecasey.barelycore.api.client.widget.SideConfig;
import com.itmecasey.barelycore.api.client.widget.SidePanel;
import com.itmecasey.barelycore.api.client.widget.TextButton;
import com.itmecasey.barelycore.api.client.widget.UpgradeStrip;
import com.itmecasey.barelycore.api.gui.FaceState;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.gui.GuiMath;
import com.itmecasey.barelycore.api.layout.Dock;
import com.itmecasey.barelycore.api.layout.FaceLabel;
import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelystorage.Priority;
import com.itmecasey.barelystorage.machine.SensorMachine;
import com.itmecasey.barelystorage.machine.Stock;
import com.itmecasey.barelystorage.menu.NodeMenu.Layout;
import com.itmecasey.barelystorage.menu.NodeMenu;
import com.itmecasey.barelystorage.menu.TerminalPackets.Tone;
import com.itmecasey.barelystorage.menu.TerminalPackets;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Direction;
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
    /** The amount of a Stock Sensor. */
    private TextField limit;
    /** The picked stock slot; -1 for none. */
    private int picked = -1;
    /** The way the player looked when it opened, which says what is left and right. */
    private final Direction looking;

    public NodeScreen(NodeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, NodeMenu.WIDTH, menu.height(menu.rows()));
        this.inventory = inventory;
        this.rows = menu.rows();
        this.looking = inventory.player.getDirection();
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
        if (layout != Layout.SENSOR) {
            addRenderableWidget(new RedstoneButton(leftPos + redstone.x(), topPos + redstone.y(), redstone.width(), menu::redstone, () -> sendButton(NodeMenu.REDSTONE)));
        }
        mode = menu.mode();
        Glyph[] glyphs = switch (layout) {
            case EXPORT -> ORDERS;
            case BUS -> FLOWS;
            case INTERFACE, INTERFACE_BLOCK -> JOBS;
            default -> null;
        };
        if (glyphs != null) {
            String name = layout == Layout.EXPORT ? "order_" : layout == Layout.BUS ? "flow_" : "jobs_";
            addRenderableWidget(GlyphButton.plain(leftPos - Dock.GAP - GlyphButton.SIZE, topPos, GlyphButton.SIZE, glyphs[Math.floorMod(mode, glyphs.length)],
                    () -> layout.stocks() && menu.mode() == 1, () -> sendButton(NodeMenu.MODE), Component.translatable("gui.barelystorage." + name + mode)));
            addExtraArea(() -> new Rect(leftPos - Dock.GAP - GlyphButton.SIZE, topPos, GlyphButton.SIZE, GlyphButton.SIZE));
        }
        if (layout.stocks() && picked >= 0) {
            addRenderableWidget(new NumberStepper(leftPos + 100, topPos + menu.stockTop(rows) + 23, 74, 0, Stock.LIMIT, () -> menu.target(picked), wanted -> {
                int now = menu.target(picked);
                send(false, picked, (int) Math.max(0, Math.min(Stock.LIMIT, now + (wanted - now) * (Screen.hasShiftDown() ? 10L : 1L))));
            }, Component.translatable("gui.barelystorage.stock")));
        }
        if (layout == Layout.BUS) {
            addRenderableWidget(new NumberStepper(leftPos + 100, topPos + 40, 74, -Priority.LIMIT, Priority.LIMIT, menu::priority, wanted -> {
                boolean up = wanted > menu.priority();
                sendButton(Screen.hasShiftDown() ? up ? NodeMenu.MUCH_HIGHER : NodeMenu.MUCH_LOWER : up ? NodeMenu.HIGHER : NodeMenu.LOWER);
            }, Component.translatable("gui.barelystorage.priority")));
        }
        if (layout == Layout.SENSOR) {
            addRenderableWidget(new TextButton(leftPos + LEFT, topPos + 42, 60, Component.translatable("gui.barelystorage.sensor_" + mode), () -> sendButton(NodeMenu.MODE)));
            limit = new TextField(leftPos + 78, topPos + 42, 96, Component.translatable("gui.barelystorage.amount"), text -> {
                String digits = text.replaceAll("[^0-9]", "");
                if (!digits.isEmpty() && limit != null && limit.isFocused()) {
                    send(false, 0, (int) Math.max(1, Math.min(SensorMachine.MOST, Long.parseLong(digits))));
                }
            });
            limit.setMaxLength(10);
            limit.setValue(Integer.toString(menu.target(0)));
            addRenderableWidget(limit);
        } else if (layout.filters()) {
            addRenderableWidget(Looks.filterButton(leftPos + 162, topPos + menu.areaTop() - 14, menu::denies, () -> sendButton(NodeMenu.DENIES)));
        }
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        if (menu.layout() == Layout.SENSOR) {
            canvas.outline(leftPos + LEFT, topPos + 18, 18, 18, canvas.color(Color.ACCENT));
            boolean on = menu.signal() > 0;
            canvas.glyph(Glyph.REDSTONE, leftPos + 164, topPos + 23, canvas.color(on ? Color.ACCENT : Color.TEXT_MUTED));
            Looks.bar(canvas, leftPos + LEFT, topPos + 60, RIGHT - LEFT, 3, Math.min(menu.amount(0), menu.target(0)), Math.max(1, menu.target(0)), canvas.color(Color.ACCENT));
        } else if (!menu.layout().stocks()) {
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
    protected void drawOver(Canvas canvas, int mouseX, int mouseY) {
        if (menu.layout().stocks()) {
            drawStock(canvas);
        }
    }

    /** The stock: how much there is of each item, dimmed when there is none, and a bar that is green when it is all there. */
    private void drawStock(Canvas canvas) {
        int y = menu.stockTop(rows);
        for (int i = 0; i < Stock.SLOTS; i++) {
            int x = 12 + i * 18;
            int target = menu.target(i);
            int amount = menu.amount(i);
            if (target > 0 && amount == 0) {
                canvas.fill(x + 1, y + 1, x + 17, y + 17, 0xA0000000 | canvas.color(Color.SLOT) & 0xFFFFFF);
            }
            if (amount > 0) {
                canvas.smallText(Component.literal(GuiMath.compact(amount)), x + 17, y + 17, 0xFFFFFFFF);
            }
            if (target > 0) {
                Looks.bar(canvas, x + 1, y + 18, 16, 2, Math.min(amount, target), target, amount >= target ? Looks.color(canvas, Tone.GOOD) : canvas.color(Color.ACCENT));
            }
            if (i == picked) {
                canvas.outline(x, y, 18, 18, canvas.color(Color.ACCENT));
            }
        }
    }

    /** A click on a stock slot picks it, for its amount; the slot itself gets the click too. */
    @Override
    protected boolean onClick(double x, double y, MouseKey key) {
        if (menu.layout().stocks()) {
            Rect row = new Rect(leftPos + 12, topPos + menu.stockTop(rows), Stock.SLOTS * 18, 18);
            if (row.contains(x, y)) {
                picked = (int) (x - row.x()) / 18;
                rebuildWidgets();
            }
        }
        return super.onClick(x, y, key);
    }

    private void send(boolean side, int index, int value) {
        BarelyCorePayloads.sendToServer(new TerminalPackets.Set(menu.containerId, side, index, value));
    }

    /** The six sides of an Interface Block, as seen by the player who opened it. */
    @Override
    protected SidePanel.Content settings() {
        if (menu.layout() != Layout.INTERFACE_BLOCK) {
            return null;
        }
        return new SideConfig(new SideConfig.Sides() {
            @Override
            public FaceState state(FaceLabel face) {
                return switch (menu.side(direction(face))) {
                    case BOTH -> FaceState.BOTH;
                    case IN -> FaceState.IMPORT;
                    case OUT -> FaceState.EXPORT;
                    case BLOCKED -> FaceState.BLOCKED;
                };
            }

            @Override
            public ItemStack neighbor(FaceLabel face) {
                return new ItemStack(menu.neighbor(direction(face)).getBlock());
            }

            @Override
            public void cycle(FaceLabel face, boolean backwards) {
                Direction side = direction(face);
                send(true, side.get3DDataValue(), menu.side(side).ordinal() + (backwards ? 3 : 1));
            }
        });
    }

    private Direction direction(FaceLabel face) {
        return switch (face) {
            case TOP -> Direction.UP;
            case BOTTOM -> Direction.DOWN;
            case FRONT -> looking.getOpposite();
            case BACK -> looking;
            case LEFT -> looking.getCounterClockWise();
            case RIGHT -> looking.getClockWise();
        };
    }

    @Override
    protected void drawLabels(Canvas canvas, int mouseX, int mouseY) {
        super.drawLabels(canvas, mouseX, mouseY);
        int muted = canvas.color(Color.TEXT_MUTED);
        boolean alone = menu.layout() == Layout.ASSEMBLER && menu.faced().isAir();
        canvas.fill(146, 7, 152, 13, Looks.color(canvas, alone ? Tone.WARNING : menu.online() ? Tone.GOOD : Tone.BAD));
        switch (menu.layout()) {
            case INTERFACE, INTERFACE_BLOCK -> {
                int used = 0;
                for (int i = 0; i < rows * 9; i++) {
                    used += menu.slots.get(menu.areaStart() + i).hasItem() ? 1 : 0;
                }
                Looks.head(canvas, "patterns", 18, Component.literal(used + "/" + rows * 9));
                int y = menu.stockTop(rows);
                Looks.head(canvas, "stock", y - 10, null);
                Looks.head(canvas, "waiting", y + 40, null);
                if (picked >= 0 && menu.target(picked) > 0) {
                    canvas.text(Looks.cut(canvas, menu.slots.get(menu.stockStart() + picked).getItem().getHoverName(), 84), 12, y + 25, canvas.color(Color.TEXT));
                }
            }
            case SENSOR -> {
                ItemStack item = menu.slots.get(menu.areaStart()).getItem();
                Component name = item.isEmpty() ? Component.translatable("gui.barelystorage.nothing") : item.getHoverName();
                canvas.text(Looks.cut(canvas, name, 106), 34, 19, canvas.color(Color.TEXT));
                canvas.text(Component.literal(String.format("%,d", menu.amount(0))), 34, 28, canvas.color(Color.ACCENT));
                Looks.right(canvas, Component.literal(Integer.toString(menu.signal())), 160, 23, canvas.color(Color.TEXT));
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
            NodeScreen next = new NodeScreen(menu, inventory, title);
            next.picked = picked;
            minecraft.setScreen(next);
        } else if (menu.mode() != mode) {
            rebuildWidgets();
        } else if (limit != null && !limit.isFocused() && !limit.getValue().equals(Integer.toString(menu.target(0)))) {
            limit.setValue(Integer.toString(menu.target(0)));
        }
    }

    /** Only for the development tour. */
    public void devOpen(int stockSlot) {
        picked = stockSlot;
        rebuildWidgets();
        children().stream().filter(SidePanel.class::isInstance).map(SidePanel.class::cast).findFirst().ifPresent(panel -> panel.setOpen(true));
    }

    /** Only for the development tour. */
    public void devClick(double x, double y) {
        onClick(leftPos + x, topPos + y, MouseKey.LEFT);
    }
}
