package com.itmecasey.barelystorage.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.client.widget.GhostSlot;
import com.itmecasey.barelycore.api.client.widget.GlyphButton;
import com.itmecasey.barelycore.api.client.widget.NumberStepper;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.gui.GuiMath;
import com.itmecasey.barelycore.api.layout.Dock;
import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelystorage.Keys;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.Priority;
import com.itmecasey.barelystorage.block.RackBlockEntity;
import com.itmecasey.barelystorage.item.CartridgeItem;
import com.itmecasey.barelystorage.item.DriveSettings;
import com.itmecasey.barelystorage.menu.RackMenu;
import com.itmecasey.barelystorage.menu.TerminalPackets;
import com.itmecasey.barelystorage.menu.TerminalPackets.Tone;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The Server Rack: its drives and blades, power, and beside it the settings of a picked drive or the crafting queue. */
public class RackScreen extends CoreContainerScreen<RackMenu> {
    private static final int SIDE = RackMenu.WIDTH + Dock.GAP;
    private static final int SIDE_WIDTH = 92;
    private static final int DRIVE_HEIGHT = 157;
    private static final int JOB = 19;
    private static final int JOBS = 8;

    /** The picked drive's slot; -1 for none. */
    private int picked = -1;
    private boolean queue;

    public RackScreen(RackMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, RackMenu.WIDTH, RackMenu.HEIGHT);
        this.titleLabelX = 12;
        this.titleLabelY = 6;
    }

    @Override
    protected int rightExtra() {
        return Dock.GAP + SIDE_WIDTH;
    }

    private ItemStack drive(int slot) {
        return slot < 0 ? ItemStack.EMPTY : menu.slots.get(slot).getItem();
    }

    @Override
    protected void initWidgets() {
        addRenderableWidget(GlyphButton.plain(leftPos - Dock.GAP - GlyphButton.SIZE, topPos, GlyphButton.SIZE, Glyph.LIST, () -> queue, () -> {
            queue = !queue;
            picked = -1;
            rebuildWidgets();
        }, Component.translatable("gui.barelystorage.crafting")));
        addExtraArea(() -> new Rect(leftPos - Dock.GAP - GlyphButton.SIZE, topPos, GlyphButton.SIZE, GlyphButton.SIZE));
        if (!queue && picked < 0) {
            return;
        }
        addExtraArea(() -> new Rect(leftPos + SIDE, topPos, SIDE_WIDTH, sideHeight()));
        if (queue) {
            return;
        }
        int x = leftPos + SIDE + 5;
        addRenderableWidget(new NumberStepper(x, topPos + 52, 82, -Priority.LIMIT, Priority.LIMIT, () -> driveSettings().priority(), wanted -> {
            int now = driveSettings().priority();
            set(TerminalPackets.Drive.PRIORITY, now + (wanted - now) * (minecraft.hasShiftDown() ? 10 : 1), ItemStack.EMPTY);
        }, Component.translatable("gui.barelystorage.priority")));
        addRenderableWidget(Looks.filterButton(x + 70, topPos + 67, () -> driveSettings().denies(),
                () -> set(TerminalPackets.Drive.DENIES, driveSettings().denies() ? 0 : 1, ItemStack.EMPTY)));
        for (int i = 0; i < DriveSettings.SLOTS; i++) {
            int place = i;
            addRenderableWidget(new GhostSlot(x + i % 3 * 18, topPos + 81 + i / 3 * 18, () -> filter(place), ItemStack.EMPTY,
                    () -> set(place, 0, menu.getCarried().copyWithCount(1)), Component.translatable("gui.barelystorage.filter"))
                    .onDrop(stack -> set(place, 0, stack)));
        }
    }

    private int sideHeight() {
        return queue ? 22 + JOBS * JOB : DRIVE_HEIGHT;
    }

    private DriveSettings driveSettings() {
        return DriveSettings.of(drive(picked));
    }

    private ItemStack filter(int place) {
        var key = driveSettings().filter().get(place);
        return key == null ? ItemStack.EMPTY : Keys.stack(key, 1, minecraft.level.registryAccess());
    }

    private void set(int place, int value, ItemStack stack) {
        BarelyCorePayloads.sendToServer(new TerminalPackets.Drive(menu.containerId, picked, place, value, stack.isEmpty() ? ItemStack.EMPTY : stack));
    }

    private void pick(int slot) {
        picked = slot == picked ? -1 : slot;
        queue = false;
        rebuildWidgets();
    }

    /** A click beside a drive picks it, and so does a right click on it with nothing on the pointer. */
    @Override
    protected boolean onClick(double x, double y, MouseKey key) {
        for (int i = 0; i < RackBlockEntity.DRIVES; i++) {
            int left = leftPos + RackMenu.driveX(i);
            int top = topPos + RackMenu.driveY(i);
            boolean onSlot = new Rect(left, top, 18, 18).contains(x, y);
            boolean beside = new Rect(left + 18, top, 63, 18).contains(x, y);
            if (!drive(i).isEmpty() && (beside && key == MouseKey.LEFT || (onSlot || beside) && key == MouseKey.RIGHT && menu.getCarried().isEmpty())) {
                pick(i);
                return true;
            }
        }
        return false;
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        for (Slot slot : menu.slots) {
            if (slot.index < RackBlockEntity.DRIVES + RackBlockEntity.BLADES && slot.isActive() && !slot.hasItem()) {
                canvas.fakeItem(new ItemStack(ModContent.item(slot.index < RackBlockEntity.DRIVES ? "cartridge_iron" : "basic_core")), leftPos + slot.x, topPos + slot.y);
            }
        }
        canvas.nextLayer();
        for (Slot slot : menu.slots) {
            if (slot.index < RackBlockEntity.DRIVES + RackBlockEntity.BLADES && slot.isActive() && !slot.hasItem()) {
                canvas.fill(leftPos + slot.x, topPos + slot.y, leftPos + slot.x + 16, topPos + slot.y + 16, 0xC8000000 | canvas.color(Color.SLOT) & 0xFFFFFF);
            }
        }
        if (picked >= 0) {
            canvas.outline(leftPos + RackMenu.driveX(picked), topPos + RackMenu.driveY(picked), 18, 18, canvas.color(Color.ACCENT));
        }
        if (queue || picked >= 0) {
            Panels.panel(canvas, leftPos + SIDE, topPos, SIDE_WIDTH, sideHeight());
        }
    }

    /** A bar and its color: red when full. */
    private static int fill(Canvas canvas, long used, long capacity) {
        return used >= capacity ? Looks.color(canvas, Tone.BAD) : canvas.color(Color.ACCENT);
    }

    @Override
    protected void drawLabels(Canvas canvas, int mouseX, int mouseY) {
        super.drawLabels(canvas, mouseX, mouseY);
        int muted = canvas.color(Color.TEXT_MUTED);
        int plain = canvas.color(Color.TEXT);
        Looks.right(canvas, Component.literal(menu.value(RackMenu.FILLED) + "%"), 143, 6, muted);
        canvas.fill(146, 7, 152, 13, Looks.color(canvas, menu.value(RackMenu.ONLINE) != 0 ? Tone.GOOD : Tone.BAD));
        for (int i = 0; i < Math.min(RackBlockEntity.DRIVES, menu.value(RackMenu.BAYS)); i++) {
            int x = RackMenu.driveX(i) + 21;
            int y = RackMenu.driveY(i);
            if (drive(i).getItem() instanceof CartridgeItem item) {
                long used = CartridgeItem.load(drive(i))[0];
                long capacity = item.tier().capacity();
                long percent = Math.round(used * 100.0 / capacity);
                canvas.text(Component.literal(CartridgeItem.size(item.tier())), x, y + 2, plain);
                Looks.right(canvas, Component.literal((used > 0 && percent == 0 ? "<1" : Long.toString(percent)) + "%"), x + 59, y + 2, used >= capacity ? Looks.color(canvas, Tone.BAD) : muted);
                Looks.bar(canvas, x, y + 12, 59, 3, used, capacity, fill(canvas, used, capacity));
            } else {
                canvas.fill(x - 1, y + 8, x + 57, y + 9, canvas.color(Color.SLOT_BORDER));
            }
        }
        TerminalPackets.Queue jobs = menu.queue;
        load(canvas, "threads", 117, jobs == null ? 0 : jobs.threads(), jobs == null ? 0 : jobs.maxThreads());
        load(canvas, "ram", 127, jobs == null ? 0 : jobs.ram(), jobs == null ? 0 : jobs.maxRam());
        int energy = menu.value(RackMenu.ENERGY);
        int most = Math.max(1, menu.value(RackMenu.MAX_ENERGY));
        canvas.glyph(Glyph.ENERGY, 12, 141, canvas.color(Color.ACCENT));
        Looks.bar(canvas, 23, 143, 52, 3, energy, most, canvas.color(Color.ACCENT));
        canvas.text(Component.literal(GuiMath.compact(energy) + " / " + GuiMath.compact(most)), 80, 141, plain);
        Looks.right(canvas, Component.literal("-" + menu.value(RackMenu.UPKEEP) + "/t"), 174, 141, muted);
        if (queue) {
            jobs(canvas, jobs);
        } else if (drive(picked).getItem() instanceof CartridgeItem item) {
            drawSettings(canvas, item);
        }
    }

    private static void load(Canvas canvas, String name, int y, int used, int most) {
        canvas.text(Component.translatable("gui.barelystorage." + name), 94, y, canvas.color(Color.TEXT_MUTED));
        Looks.right(canvas, Component.literal(used + "/" + most), 174, y, canvas.color(used > most ? Color.ACCENT : Color.TEXT));
    }

    private void drawSettings(Canvas canvas, CartridgeItem item) {
        int x = SIDE + 5;
        int muted = canvas.color(Color.TEXT_MUTED);
        int plain = canvas.color(Color.TEXT);
        long[] load = CartridgeItem.load(drive(picked));
        long capacity = item.tier().capacity();
        Panels.slot(canvas, x, 7);
        canvas.fakeItem(drive(picked), x + 1, 8);
        canvas.text(Looks.cut(canvas, drive(picked).getHoverName(), 62), x + 21, 8, plain);
        canvas.text(Component.literal(GuiMath.compact(load[0]) + " / " + GuiMath.compact(capacity)), x + 21, 17, muted);
        canvas.text(Component.translatable("gui.barelystorage.kinds"), x, 30, muted);
        Looks.right(canvas, Component.literal(load[1] + "/" + item.tier().maxTypes()), x + 82, 30, plain);
        canvas.text(Component.translatable("gui.barelystorage.priority"), x, 42, muted);
        canvas.text(Component.translatable("gui.barelystorage.filter"), x, 69, muted);
        Looks.bar(canvas, x, 142, 82, 3, load[0], capacity, fill(canvas, load[0], capacity));
        canvas.text(Component.translatable("gui.barelystorage.free", GuiMath.compact(Math.max(0, capacity - load[0]))), x, 147, muted);
    }

    private static void jobs(Canvas canvas, TerminalPackets.Queue queue) {
        int x = SIDE + 5;
        canvas.text(Component.translatable("gui.barelystorage.crafting"), x, 8, canvas.color(Color.TEXT_MUTED));
        if (queue == null) {
            return;
        }
        Looks.right(canvas, Component.literal(Integer.toString(queue.jobs().size())), x + 82, 8, canvas.color(Color.TEXT));
        for (int i = 0; i < Math.min(JOBS, queue.jobs().size()); i++) {
            TerminalPackets.Job job = queue.jobs().get(i);
            int y = 20 + i * JOB;
            canvas.itemIn(job.stack(), x, y, 14);
            canvas.text(Looks.cut(canvas, job.stack().getHoverName(), 66), x + 17, y, canvas.color(Color.TEXT));
            boolean stuck = job.status().tone().ordinal() >= Tone.WARNING.ordinal();
            Looks.bar(canvas, x + 17, y + 11, 65, 2, stuck ? 1 : job.done(), stuck ? 1 : Math.max(1, job.total()), stuck ? Looks.color(canvas, job.status().tone()) : canvas.color(Color.ACCENT));
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (picked >= 0 && drive(picked).isEmpty()) {
            pick(picked);
        }
    }

    // ---- Only for the development tour ----

    public void devPick(int slot) {
        pick(slot);
    }

    public void devQueue() {
        queue = true;
        picked = -1;
        rebuildWidgets();
    }
}
