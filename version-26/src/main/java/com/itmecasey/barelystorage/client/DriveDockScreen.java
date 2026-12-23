package com.itmecasey.barelystorage.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.client.widget.GlyphButton;
import com.itmecasey.barelycore.api.client.widget.ItemGrid;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.gui.GuiMath;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelystorage.Keys;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.item.CartridgeItem;
import com.itmecasey.barelystorage.menu.DriveDockMenu;
import com.itmecasey.barelystorage.menu.TerminalPackets.Tone;
import java.util.List;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** The Drive Dock's screen: how full the drive is, what is on it, and the buttons to fill it, stop, or empty it. */
public class DriveDockScreen extends CoreContainerScreen<DriveDockMenu> {
    private static final Glyph[] MODES = {Glyph.MODE_IMPORT, Glyph.PAUSE, Glyph.MODE_EXPORT};

    private ItemStack read = ItemStack.EMPTY;
    private List<ItemGrid.Entry> items = List.of();

    public DriveDockScreen(DriveDockMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, DriveDockMenu.WIDTH, DriveDockMenu.HEIGHT);
        titleLabelX = 12;
        titleLabelY = 6;
    }

    private ItemStack drive() {
        return menu.slots.getFirst().getItem();
    }

    /** What is on the drive, most first. Read again when the drive changed. */
    private List<ItemGrid.Entry> items() {
        ItemStack drive = drive();
        if (drive != read) {
            read = drive;
            HolderLookup.Provider registries = minecraft.level.registryAccess();
            items = drive.getItem() instanceof CartridgeItem item ? CartridgeItem.read(drive, item.tier()).view().entrySet().stream()
                    .filter(entry -> Keys.exists(entry.getKey(), registries)).sorted(Map.Entry.comparingByValue(java.util.Comparator.reverseOrder()))
                    .map(entry -> new ItemGrid.Entry(Keys.stack(entry.getKey(), 1, registries), entry.getValue())).toList() : List.of();
        }
        return items;
    }

    @Override
    protected void initWidgets() {
        for (int i = 0; i < MODES.length; i++) {
            int mode = i;
            addRenderableWidget(GlyphButton.plain(leftPos + 126 + i * 16, topPos + 19, 16, MODES[i], () -> menu.value(DriveDockMenu.MODE) == mode, () -> sendButton(mode),
                    Component.translatable("gui.barelystorage.dock_" + i)));
        }
        addRenderableWidget(new ItemGrid(leftPos + 12, topPos + 55, 9, 3, this::items, (index, key) -> {
        }));
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        Looks.empty(canvas, menu, 0, 1, new ItemStack(ModContent.item("cartridge_iron")), leftPos, topPos);
        canvas.outline(leftPos + 12, topPos + 18, 18, 18, canvas.color(Color.ACCENT));
    }

    @Override
    protected void drawLabels(Canvas canvas, int mouseX, int mouseY) {
        super.drawLabels(canvas, mouseX, mouseY);
        canvas.fill(146, 7, 152, 13, Looks.color(canvas, menu.value(DriveDockMenu.ONLINE) != 0 ? Tone.GOOD : Tone.BAD));
        ItemStack drive = drive();
        long[] load = {0, 0};
        long capacity = 1;
        int types = 0;
        if (drive.getItem() instanceof CartridgeItem item) {
            load = CartridgeItem.load(drive);
            capacity = item.tier().capacity();
            types = item.tier().maxTypes();
            canvas.text(Looks.cut(canvas, drive.getHoverName(), 90), 34, 19, canvas.color(Color.TEXT));
            canvas.text(Component.literal(GuiMath.compact(load[0]) + " / " + GuiMath.compact(capacity)), 34, 28, canvas.color(Color.TEXT_MUTED));
        }
        Looks.bar(canvas, 12, 39, 162, 3, load[0], capacity, load[0] >= capacity ? Looks.color(canvas, Tone.BAD) : canvas.color(Color.ACCENT));
        Looks.head(canvas, "items", 45, Component.literal(load[1] + "/" + types));
    }
}
