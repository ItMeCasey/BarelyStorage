package com.itmecasey.barelystorage.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.client.widget.GlyphButton;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.gui.GuiMath;
import com.itmecasey.barelycore.api.layout.Dock;
import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.block.CraftingCoreBlockEntity;
import com.itmecasey.barelystorage.menu.CraftingCoreMenu;
import com.itmecasey.barelystorage.menu.TerminalPackets;
import com.itmecasey.barelystorage.menu.TerminalPackets.Tone;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The Crafting Core's screen: blades, how much of the network's threads and RAM is in use, and what it is crafting. */
public class CraftingCoreScreen extends CoreContainerScreen<CraftingCoreMenu> {
    private static final int SIDE = CraftingCoreMenu.WIDTH + Dock.GAP;
    private static final int SIDE_WIDTH = 92;
    private static final int JOBS = 10;
    private static final int ROWS = 3;

    private boolean list;

    public CraftingCoreScreen(CraftingCoreMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, CraftingCoreMenu.WIDTH, CraftingCoreMenu.HEIGHT);
        titleLabelX = 12;
        titleLabelY = 6;
    }

    @Override
    protected int rightExtra() {
        return Dock.GAP + SIDE_WIDTH;
    }

    @Override
    protected void initWidgets() {
        addRenderableWidget(GlyphButton.plain(leftPos - Dock.GAP - GlyphButton.SIZE, topPos, GlyphButton.SIZE, Glyph.LIST, () -> list, () -> {
            list = !list;
            rebuildWidgets();
        }, Component.translatable("gui.barelystorage.crafting")));
        addExtraArea(() -> new Rect(leftPos - Dock.GAP - GlyphButton.SIZE, topPos, GlyphButton.SIZE, GlyphButton.SIZE));
        if (list) {
            addExtraArea(() -> new Rect(leftPos + SIDE, topPos, SIDE_WIDTH, 22 + JOBS * Looks.JOB));
        }
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        Looks.empty(canvas, menu, 0, CraftingCoreBlockEntity.BLADES, new ItemStack(ModContent.item("basic_core")), leftPos, topPos);
        if (list) {
            Panels.panel(canvas, leftPos + SIDE, topPos, SIDE_WIDTH, 22 + JOBS * Looks.JOB);
        }
    }

    @Override
    protected void drawLabels(Canvas canvas, int mouseX, int mouseY) {
        super.drawLabels(canvas, mouseX, mouseY);
        int muted = canvas.color(Color.TEXT_MUTED);
        int plain = canvas.color(Color.TEXT);
        canvas.fill(146, 7, 152, 13, Looks.color(canvas, menu.value(CraftingCoreMenu.ONLINE) != 0 ? Tone.GOOD : Tone.BAD));
        int depth = menu.value(CraftingCoreMenu.DEPTH);
        canvas.text(Component.translatable("gui.barelystorage.depth"), 126, 20, muted);
        Looks.right(canvas, depth == Integer.MAX_VALUE ? Component.translatable("gui.barelystorage.any") : Component.literal(Integer.toString(depth)), 174, 20, plain);
        canvas.glyph(Glyph.ENERGY, 126, 38, canvas.color(Color.ACCENT));
        Looks.right(canvas, Component.literal("-" + menu.value(CraftingCoreMenu.UPKEEP) + "/t"), 174, 38, plain);
        TerminalPackets.Queue queue = menu.queue();
        load(canvas, "threads", 60, queue == null ? 0 : queue.threads(), queue == null ? 0 : queue.maxThreads());
        load(canvas, "ram", 72, queue == null ? 0 : queue.ram(), queue == null ? 0 : queue.maxRam());
        Looks.head(canvas, "crafting", 86, Component.literal(Integer.toString(queue == null ? 0 : queue.jobs().size())));
        for (int i = 0; queue != null && i < Math.min(ROWS, queue.jobs().size()); i++) {
            TerminalPackets.Job job = queue.jobs().get(i);
            int y = 97 + i * 16;
            canvas.itemIn(job.stack(), 12, y, 13);
            Component amount = Component.literal("x" + GuiMath.compact(job.amount()));
            Component name = Looks.cut(canvas, job.stack().getHoverName(), 86 - canvas.textWidth(amount));
            canvas.text(name, 29, y + 3, plain);
            canvas.text(amount, 34 + canvas.textWidth(name), y + 3, muted);
            boolean stuck = job.status().tone().ordinal() >= Tone.WARNING.ordinal();
            Looks.bar(canvas, 124, y + 5, 50, 3, stuck ? 1 : job.done(), stuck ? 1 : Math.max(1, job.total()),
                    stuck ? Looks.color(canvas, job.status().tone()) : canvas.color(Color.ACCENT));
        }
        if (list) {
            Looks.jobs(canvas, queue, SIDE + 5, JOBS);
        }
    }

    private static void load(Canvas canvas, String name, int y, int used, int most) {
        canvas.text(Component.translatable("gui.barelystorage." + name), 12, y, canvas.color(Color.TEXT_MUTED));
        Looks.bar(canvas, 56, y + 2, 74, 3, used, Math.max(1, most), canvas.color(Color.ACCENT));
        Looks.right(canvas, Component.literal(used + "/" + most), 174, y, canvas.color(Color.TEXT));
    }
}
