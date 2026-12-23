package com.itmecasey.barelystorage.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.client.widget.HoverInfo;
import com.itmecasey.barelycore.api.client.widget.Scroller;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelystorage.menu.TerminalPackets.Act;
import com.itmecasey.barelystorage.menu.TerminalPackets.Tone;
import com.itmecasey.barelystorage.menu.TerminalPackets;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** The crafting queue: what the racks have free, the jobs, and the steps of the one that is picked. */
final class QueuePanel extends CoreWidget implements HoverInfo {
    private static final int WIDTH = 162;
    private static final int ROW = 27;
    private static final int LIST_TOP = 19;
    private static final int STEP = 15;

    private final TerminalView view;
    private final int listHeight;
    private final Scroller jobs;
    private final Scroller steps;
    @Nullable
    private Scroller held;

    /** @param bench where the workbench of the other pages starts, from {@code y} */
    QueuePanel(int x, int y, int bench, TerminalView view) {
        super(x, y, WIDTH + 2 + Scroller.WIDTH, bench + 58, Component.translatable("gui.barelystorage.tab.queue"));
        this.view = view;
        this.listHeight = bench - 7 - LIST_TOP;
        this.jobs = new Scroller(() -> shown().size() * ROW, listHeight - 2, ROW);
        this.steps = new Scroller(() -> queue() == null ? 0 : queue().steps().size() * STEP, 3 * STEP, STEP);
    }

    @Nullable
    private TerminalPackets.Queue queue() {
        return view.menu.shown().queue;
    }

    private List<TerminalPackets.Job> shown() {
        TerminalPackets.Queue queue = queue();
        String text = view.search.toLowerCase(Locale.ROOT).trim();
        return queue == null ? List.of() : text.isEmpty() ? queue.jobs()
                : queue.jobs().stream().filter(job -> job.stack().getHoverName().getString().toLowerCase(Locale.ROOT).contains(text)).toList();
    }

    /** The job whose steps are shown, or null. */
    @Nullable
    TerminalPackets.Job watched() {
        TerminalPackets.Queue queue = queue();
        return queue == null ? null : queue.jobs().stream().filter(job -> job.id() == queue.watched()).findFirst().orElse(null);
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        int muted = canvas.color(Color.TEXT_MUTED);
        int plain = canvas.color(Color.TEXT);
        TerminalPackets.Queue queue = queue();
        if (queue != null) {
            Component threads = Component.translatable("gui.barelystorage.threads");
            int bar = x + canvas.textWidth(threads) + 4;
            canvas.text(threads, x, y + 5, muted);
            Looks.bar(canvas, bar, y + 7, 22, 3, queue.threads(), Math.max(1, queue.maxThreads()), canvas.color(Color.ACCENT));
            canvas.text(Component.literal(queue.threads() + "/" + queue.maxThreads()), bar + 25, y + 5, plain);
            Component ram = Component.literal(queue.ram() + "/" + queue.maxRam());
            int left = x + WIDTH - canvas.textWidth(ram);
            canvas.text(ram, left, y + 5, plain);
            Looks.bar(canvas, left - 25, y + 7, 22, 3, queue.ram(), Math.max(1, queue.maxRam()), canvas.color(Color.ACCENT));
            Looks.right(canvas, Component.literal("RAM"), left - 28, y + 5, muted);
        }
        int top = y + LIST_TOP;
        Panels.field(canvas, x, top, WIDTH, listHeight);
        canvas.enableScissor(x + 1, top + 1, x + WIDTH - 1, top + listHeight - 1);
        int row = top + 1 - jobs.value();
        TerminalPackets.Job watched = watched();
        for (TerminalPackets.Job job : shown()) {
            if (row > top - ROW && row < top + listHeight) {
                boolean over = mouseX >= x && mouseX < x + WIDTH && mouseY >= row && mouseY < row + ROW && isMouseOver(mouseX, mouseY);
                job(canvas, job, x, row, job == watched, over, over && mouseX >= x + 146);
            }
            row += ROW;
        }
        canvas.disableScissor();
        jobs.draw(canvas, x + WIDTH + 2, top, listHeight);
        if (watched != null && queue != null) {
            int at = top + listHeight + 6;
            canvas.text(Looks.cut(canvas, watched.stack().getHoverName(), 100), x, at, plain);
            Looks.right(canvas, Component.literal(String.format("%,d/%,d", watched.made(), watched.amount())), x + WIDTH - 4, at, canvas.color(Color.ACCENT));
            canvas.enableScissor(x, at + 9, x + 146, at + 9 + 3 * STEP);
            int line = at + 9 - steps.value();
            for (TerminalPackets.Step step : queue.steps()) {
                int indent = Math.min(4, step.depth()) * 9;
                canvas.itemIn(step.stack(), x + indent, line + 1, 13);
                int room = 143 - canvas.textWidth(step.status().text());
                canvas.text(Looks.cut(canvas, step.stack().getHoverName(), Math.max(20, room - indent - 20)), x + indent + 17, line + 4, plain);
                Looks.right(canvas, step.status().text(), x + 143, line + 4, Looks.color(canvas, step.status().tone()));
                line += STEP;
            }
            canvas.disableScissor();
        }
    }

    private static void job(Canvas canvas, TerminalPackets.Job job, int x, int y, boolean watched, boolean over, boolean onCross) {
        if (watched || over) {
            canvas.fill(x + 1, y, x + WIDTH - 1, y + ROW, canvas.color(watched ? Color.BUTTON : Color.HOVER));
        }
        if (watched) {
            canvas.fill(x + 1, y, x + 3, y + ROW, canvas.color(Color.ACCENT));
        }
        canvas.fakeItem(job.stack(), x + 6, y + 5);
        Component amount = Component.literal("x" + com.itmecasey.barelycore.api.gui.GuiMath.compact(job.amount()));
        Component name = Looks.cut(canvas, job.stack().getHoverName(), 112 - canvas.textWidth(amount));
        canvas.text(name, x + 26, y + 4, canvas.color(Color.TEXT));
        canvas.text(amount, x + 31 + canvas.textWidth(name), y + 4, canvas.color(Color.TEXT_MUTED));
        canvas.text(Looks.cut(canvas, job.status().text(), 118), x + 26, y + 13, Looks.color(canvas, job.status().tone()));
        boolean stuck = job.status().tone() == Tone.WARNING || job.status().tone() == Tone.BAD;
        Looks.bar(canvas, x + 26, y + 23, 118, 2, job.done(), Math.max(1, job.total()), stuck ? Looks.color(canvas, job.status().tone()) : canvas.color(Color.ACCENT));
        canvas.glyph(Glyph.CROSS, x + 149, y + 9, canvas.color(onCross ? Color.TEXT : Color.TEXT_MUTED));
    }

    @Nullable
    private TerminalPackets.Job at(double x, double y) {
        int top = getY() + LIST_TOP;
        if (x < getX() || x >= getX() + WIDTH || y < top + 1 || y >= top + listHeight - 1) {
            return null;
        }
        int index = (int) (y - top - 1 + jobs.value()) / ROW;
        List<TerminalPackets.Job> shown = shown();
        return index < shown.size() ? shown.get(index) : null;
    }

    @Override
    protected boolean click(double x, double y, MouseKey key) {
        int top = getY() + LIST_TOP;
        if (x >= getX() + WIDTH && y >= top && y < top + listHeight) {
            held = jobs;
            jobs.grab(y, top, listHeight);
            return true;
        }
        TerminalPackets.Job job = at(x, y);
        if (job != null) {
            view.send(x >= getX() + 146 ? Act.CANCEL : Act.WATCH, job.id(), 0);
        }
        return true;
    }

    @Override
    protected void drag(double x, double y) {
        if (held != null) {
            held.drag(y, getY() + LIST_TOP, listHeight);
        }
    }

    @Override
    protected void release() {
        held = null;
        jobs.release();
    }

    @Override
    protected boolean scroll(double amount) {
        jobs.wheel(amount);
        return true;
    }

    /** The wheel over the steps moves those. */
    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (isMouseOver(x, y) && y >= getY() + LIST_TOP + listHeight) {
            steps.wheel(scrollY);
            return true;
        }
        return super.mouseScrolled(x, y, scrollX, scrollY);
    }

    @Override
    public List<Component> tooltip(int mouseX, int mouseY) {
        TerminalPackets.Job job = at(mouseX, mouseY);
        return job == null ? List.of() : mouseX >= getX() + 146 ? List.of(Component.translatable("gui.cancel"))
                : List.of(job.stack().getHoverName(), job.status().text());
    }
}
