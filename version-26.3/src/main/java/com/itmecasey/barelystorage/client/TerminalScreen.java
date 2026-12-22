package com.itmecasey.barelystorage.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.SearchBox;
import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.client.widget.GlyphButton;
import com.itmecasey.barelycore.api.client.widget.ItemGrid;
import com.itmecasey.barelycore.api.client.widget.TabBar;
import com.itmecasey.barelycore.api.client.widget.ToggleGlyphButton;
import com.itmecasey.barelycore.api.client.widget.UpgradeStrip;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.layout.Dock;
import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelystorage.menu.TerminalItems;
import com.itmecasey.barelystorage.menu.TerminalMenu;
import com.itmecasey.barelystorage.menu.TerminalPackets;
import com.itmecasey.barelystorage.menu.TerminalPackets.Act;
import com.itmecasey.barelystorage.menu.TerminalPackets.Tone;
import com.itmecasey.barelystorage.menu.TerminalTab;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/** A terminal. Its height and title belong to the open page, so changing either makes the screen again around the same menu. */
public class TerminalScreen extends CoreContainerScreen<TerminalMenu> {
    /** Rows of items next to a crafting grid: small, medium, large. */
    private static final int[] ROWS = {5, 7, 9};
    private static final int LEFT = 12;
    private static final int LIST_WIDTH = 162;

    @Nullable
    private static TerminalScreen open;

    private final Inventory inventory;
    private final TerminalView view;
    private final TerminalTab tab;
    private final int rows;
    private final List<TerminalTab> tabs = new ArrayList<>();
    private SearchBox search;
    @Nullable
    private Grid grid;
    @Nullable
    private PinRow pins;
    private CraftWindow craft;
    private static boolean syncSearch;
    private String lastViewer = "";
    private String lastTerminal = "";
    private int age;
    @Nullable
    private Slot fake;

    public TerminalScreen(TerminalMenu menu, Inventory inventory, Component title) {
        this(menu, inventory, title, new TerminalView(menu), rows());
    }

    private TerminalScreen(TerminalMenu menu, Inventory inventory, Component title, TerminalView view, int rows) {
        super(menu, inventory, title, TerminalMenu.WIDTH, TerminalMenu.height(rows));
        this.inventory = inventory;
        this.view = view;
        this.rows = rows;
        this.tab = menu.tab();
        this.titleLabelX = LEFT;
        this.titleLabelY = 6;
        menu.layout(rows);
    }

    /** The rows of items that were chosen, or as many as the window has room for. */
    private static int rows() {
        int fit = Math.max(1, (Minecraft.getInstance().getWindow().getGuiScaledHeight() - 16 - TerminalMenu.FIXED_HEIGHT) / 18);
        return ClientSettings.height >= ROWS.length ? fit : Math.min(fit, ROWS[ClientSettings.height]);
    }

    /** The terminal that is open, or null. */
    @Nullable
    public static TerminalScreen current() {
        return open;
    }

    public TerminalItems network() {
        return menu.shown();
    }

    private void again() {
        view.scrolled = grid == null ? 0 : grid.scrolled();
        minecraft.gui.setScreen(new TerminalScreen(menu, inventory, menu.tab().title(), view, rows()));
    }

    @Override
    public void removed() {
        super.removed();
        if (open == this) {
            open = null;
        }
    }

    @Override
    protected int rightExtra() {
        return TerminalMenu.STRIP.right() - TerminalMenu.WIDTH;
    }

    // ---- Widgets ----

    @Override
    protected void initWidgets() {
        open = this;
        int x = leftPos;
        int y = topPos;
        int bench = imageHeight - 146;
        tabs.clear();
        for (TerminalTab page : TerminalTab.values()) {
            if (menu.has(page)) {
                tabs.add(page);
            }
        }
        addRenderableWidget(new TabBar(x + LEFT, y + 19, tabs.size() * TabBar.TAB_WIDTH, tabs.stream().map(page -> new TabBar.Tab(glyph(page), page.title())).toList(),
                () -> tabs.indexOf(menu.tab()), index -> show(tabs.get(index))));
        search = addRenderableWidget(new SearchBox(x + 88, y + 18, 86, text -> view.search = text));
        search.setMaxLength(60);
        search.setValue(view.search);
        columnButtons(x - Dock.GAP - GlyphButton.SIZE, y);
        addRenderableWidget(new UpgradeStrip(x, y, TerminalMenu.STRIP, slot -> menu.modules().getItem(slot),
                slot -> Arrays.stream(TerminalTab.values()).filter(page -> page != TerminalTab.ITEMS).map(TerminalTab::moduleStack).toList()));
        grid = null;
        pins = null;
        if (tab == TerminalTab.QUEUE) {
            QueuePanel queue = addRenderableWidget(new QueuePanel(x + LEFT, y + 36, bench - 36, view));
            int at = x + 162;
            addRenderableWidget(new ToggleGlyphButton(at, y + bench + 10, GlyphButton.SIZE, () -> queue.watched() != null && queue.watched().paused(), Glyph.PLAY, Glyph.PAUSE,
                    Component.translatable("gui.barelystorage.resume"), Component.translatable("gui.barelystorage.pause"), () -> {
                        if (queue.watched() != null) {
                            view.send(queue.watched().paused() ? Act.RESUME : Act.PAUSE, queue.watched().id(), 0);
                        }
                    }));
            addRenderableWidget(GlyphButton.plain(at, y + bench + 24, GlyphButton.SIZE, Glyph.PRIORITY_UP, () -> false, () -> {
                if (queue.watched() != null) {
                    view.send(Act.RAISE, queue.watched().id(), 0);
                }
            }, Component.translatable("gui.barelystorage.sooner")));
        } else {
            pins = addRenderableWidget(new PinRow(x + LEFT, y + 36, view, this::press));
            grid = addRenderableWidget(new Grid(x + LEFT, y + TerminalMenu.LIST_TOP, tab == TerminalTab.ITEMS ? rows + 3 : rows));
            view.update(false);
            grid.scrollTo(view.scrolled);
            addRenderableWidget(new ItemCard(x + TerminalMenu.STRIP.right() + Dock.GAP, y, view, item -> craft.open(item)));
        }
        if (tab == TerminalTab.CRAFTING) {
            button(x + 144, y + bench + 20, Glyph.CLEAR, TerminalMenu.CLEAR, "clear");
        } else if (tab == TerminalTab.PATTERN) {
            kind(x + 125, y + bench, new ItemStack(Items.CRAFTING_TABLE), false, "mode_crafting");
            kind(x + 139, y + bench, new ItemStack(Items.FURNACE), true, "mode_processing");
            addRenderableWidget(GlyphButton.plain(x + 125, y + bench + 42, GlyphButton.SIZE, Glyph.TAG, menu::substitutes,
                    () -> sendButton(TerminalMenu.SUBSTITUTES), Component.translatable("gui.barelystorage.substitutes")));
            button(x + 139, y + bench + 42, Glyph.CLEAR, TerminalMenu.CLEAR, "clear");
            button(x + 159, y + bench + 21, Glyph.SAVE, TerminalMenu.SAVE, "encode");
        }
        craft = addRenderableWidget(new CraftWindow(view));
        setInitialFocus(search);
    }

    private static Glyph glyph(TerminalTab tab) {
        return switch (tab) {
            case ITEMS -> Glyph.ITEMS;
            case CRAFTING -> Glyph.GRID;
            case PATTERN -> Glyph.ENCODE;
            case QUEUE -> Glyph.LIST;
        };
    }

    private void button(int x, int y, Glyph glyph, int id, String name) {
        addRenderableWidget(GlyphButton.plain(x, y, GlyphButton.SIZE, glyph, () -> false, () -> sendButton(id), Component.translatable("gui.barelystorage." + name)));
    }

    private void kind(int x, int y, ItemStack picture, boolean processing, String name) {
        addRenderableWidget(new Looks.ItemButton(x, y, picture, () -> menu.processing() == processing,
                () -> sendButton(processing ? TerminalMenu.MAKES_PROCESSING : TerminalMenu.MAKES_CRAFTING), Component.translatable("gui.barelystorage." + name)));
    }

    /** Height, sort, order, view and the search of the recipe viewer. Each click goes to the next choice. */
    private void columnButtons(int x, int y) {
        column(x, y, Glyph.HEIGHT, "tip_height", "size_" + ClientSettings.height, () -> {
            ClientSettings.height = (ClientSettings.height + 1) % (ROWS.length + 1);
            ClientSettings.save();
            again();
        });
        column(x, y + 14, Glyph.SORT, "tip_sort", "sort_full_" + ClientSettings.sort, () -> {
            ClientSettings.sort = (ClientSettings.sort + 1) % 3;
            settingsChanged();
        });
        column(x, y + 28, ClientSettings.order == 0 ? Glyph.ARROW_DOWN : Glyph.ARROW_UP, "tip_order", ClientSettings.order == 0 ? "order_asc" : "order_desc", () -> {
            ClientSettings.order = 1 - ClientSettings.order;
            settingsChanged();
        });
        column(x, y + 42, new Glyph[] {Glyph.EYE, Glyph.CHEST, Glyph.CRAFT_ALL}[ClientSettings.view], "tip_view",
                new String[] {"view_both", "view_available", "view_craftable"}[ClientSettings.view], () -> {
                    ClientSettings.view = (ClientSettings.view + 1) % 3;
                    settingsChanged();
                });
        if (SearchSync.available()) {
            addRenderableWidget(GlyphButton.plain(x, y + 56, GlyphButton.SIZE, Glyph.SYNC, () -> syncSearch, this::toggleSync, Component.translatable("gui.barelystorage.tip_sync")));
        }
    }

    private void column(int x, int y, Glyph glyph, String name, String value, Runnable press) {
        addRenderableWidget(GlyphButton.plain(x, y, GlyphButton.SIZE, glyph, () -> false, press,
                Component.translatable("gui.barelystorage." + name, Component.translatable("gui.barelystorage." + value))));
        int dx = x - leftPos;
        int dy = y - topPos;
        addExtraArea(() -> new Rect(leftPos + dx, topPos + dy, GlyphButton.SIZE, GlyphButton.SIZE));
    }

    private void settingsChanged() {
        ClientSettings.save();
        view.scrolled = grid == null ? 0 : grid.scrolled();
        rebuildWidgets();
    }

    private void show(TerminalTab page) {
        menu.clickMenuButton(minecraft.player, TerminalMenu.SHOW + page.ordinal());
        sendButton(TerminalMenu.SHOW + page.ordinal());
        if (page != tab) {
            again();
        }
    }

    // ---- The list ----

    private final class Grid extends ItemGrid {
        Grid(int x, int y, int rows) {
            super(x, y, 9, rows, view::entries, (index, key) -> press(view.item(index), key));
        }

        @Override
        protected void drawOver(Canvas canvas, Entry entry, int x, int y) {
            TerminalItems.Item item = view.item(entry);
            if (item == null) {
                return;
            }
            boolean makes = TerminalView.makes(item);
            if (makes || item == view.picked()) {
                canvas.outline(x, y, 18, 18, canvas.color(Color.ACCENT));
            }
            if (makes && item.count == 0) {
                canvas.glyph(Glyph.PLUS, x + 9, y + 9, canvas.color(Color.ACCENT));
            } else {
                super.drawOver(canvas, entry, x, y);
            }
        }

        @Override
        protected List<Component> tooltip(Entry entry) {
            if (!menu.getCarried().isEmpty()) {
                return List.of();
            }
            List<Component> lines = new ArrayList<>(getTooltipFromContainerItem(entry.stack()));
            lines.add(Component.translatable("gui.barelystorage.stored", String.format("%,d", entry.count())));
            return lines;
        }
    }

    /** A click on an item of the network, or on an empty place when it is null. */
    private void press(@Nullable TerminalItems.Item item, MouseKey key) {
        if (!menu.getCarried().isEmpty()) {
            view.send(key == MouseKey.RIGHT ? Act.PUT_ONE : Act.PUT, 0, 0);
        } else if (item != null) {
            if (key == MouseKey.RIGHT) {
                view.pick(item);
            } else if (TerminalView.makes(item)) {
                craft.open(item);
            } else {
                view.send(minecraft.hasShiftDown() ? Act.MOVE : Act.TAKE, item.serial, 0);
            }
        }
    }

    /** A slot that stands for an item in the list, so recipe viewers know what the pointer is on. */
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        fake = null;
        ItemStack stack = ItemStack.EMPTY;
        if (!craft.isOpen() && grid != null && pins != null) {
            ItemGrid.Entry entry = grid.hovered(mouseX, mouseY);
            stack = entry == null ? pins.hovered(mouseX, mouseY) : entry.stack();
        }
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

    // ---- Every frame ----

    @Override
    protected void updateWidgets() {
        view.update(minecraft.hasShiftDown());
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        int y = topPos + imageHeight - 146;
        int accent = canvas.color(Color.ACCENT);
        if (tab == TerminalTab.CRAFTING) {
            canvas.glyph(Glyph.ARROW_RIGHT, leftPos + 91, y + 23, menu.ready() ? accent : canvas.color(Color.TEXT_MUTED));
            for (int i = 0; i < TerminalMenu.GRID; i++) {
                if (menu.lacks(i)) {
                    Slot slot = menu.slots.get(TerminalMenu.CRAFT + i);
                    int bad = Looks.color(canvas, Tone.BAD);
                    canvas.fill(leftPos + slot.x, topPos + slot.y, leftPos + slot.x + 16, topPos + slot.y + 16, 0x60000000 | bad & 0xFFFFFF);
                    canvas.outline(leftPos + slot.x - 1, topPos + slot.y - 1, 18, 18, bad);
                }
            }
        } else if (tab == TerminalTab.PATTERN) {
            canvas.glyph(Glyph.ARROW_RIGHT, leftPos + 71, y + 23, accent);
        }
    }

    @Override
    protected void drawLabels(Canvas canvas, int mouseX, int mouseY) {
        super.drawLabels(canvas, mouseX, mouseY);
        int status = Looks.color(canvas, menu.online() ? Tone.GOOD : Tone.BAD);
        Looks.right(canvas, Component.literal(menu.filled() + "%"), 143, 6, canvas.color(Color.TEXT_MUTED));
        canvas.fill(146, 7, 152, 13, status);
        if (!menu.online() && tab != TerminalTab.QUEUE) {
            Component text = Component.translatable("gui.barelystorage.offline");
            canvas.text(text, LEFT + (LIST_WIDTH - canvas.textWidth(text)) / 2, TerminalMenu.LIST_TOP + 24, status);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (menu.tab() != tab) {
            again();
            return;
        }
        if (tabs.size() != Arrays.stream(TerminalTab.values()).filter(menu::has).count()) {
            settingsChanged();
        }
        if (age++ % 20 == 0) {
            view.sample();
            view.locate();
        }
        sync();
    }

    @Override
    public void resize(int width, int height) {
        super.resize(width, height);
        if (rows() != rows) {
            again();
        }
    }

    // ---- The recipe viewer's search ----

    private void toggleSync() {
        syncSearch = !syncSearch;
        lastViewer = SearchSync.get();
        lastTerminal = search.getValue();
        if (syncSearch) {
            SearchSync.set(lastTerminal);
        }
    }

    private void sync() {
        if (!syncSearch || !SearchSync.available()) {
            return;
        }
        String viewer = SearchSync.get();
        String mine = search.getValue();
        if (!viewer.equals(lastViewer) && !viewer.equals(mine)) {
            search.setValue(viewer);
        } else if (!mine.equals(lastTerminal) && !mine.equals(viewer)) {
            SearchSync.set(mine);
        }
        lastViewer = SearchSync.get();
        lastTerminal = search.getValue();
    }

    // ---- Only for the development tour ----

    public boolean devToggleSync() {
        if (SearchSync.available()) {
            toggleSync();
        }
        return syncSearch;
    }

    public void devSetSearch(String text) {
        search.setValue(text);
    }

    public String devSearchText() {
        return search.getValue();
    }

    /** Clicks the first item with this name in the list, as the pointer would. */
    public boolean devPress(String id, MouseKey key) {
        for (TerminalItems.Item item : menu.shown().present()) {
            if (item.id.equals(id)) {
                press(item, key);
                return true;
            }
        }
        return false;
    }

    public void devShow(TerminalTab page) {
        show(page);
    }

    public void devPin(String id) {
        menu.shown().present().stream().filter(item -> item.id.equals(id) && !TerminalView.isPinned(item.stack)).forEach(item -> TerminalView.pin(item.stack));
    }

    public void devKeyEscape() {
        craft.close();
    }

    public void devHeight(int height) {
        ClientSettings.height = height;
        again();
    }
}
