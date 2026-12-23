package com.itmecasey.barelystorage.menu;

import com.itmecasey.barelystorage.version.Packets;
import com.itmecasey.barelystorage.version.Packets.Kind;
import com.itmecasey.barelystorage.version.Packets.Payload;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** What a terminal and its server tell each other. {@code menu} is the open menu's number, so a late message for a closed one is dropped. */
public final class TerminalPackets {
    private static <T> void list(FriendlyByteBuf buf, List<T> list, BiConsumer<FriendlyByteBuf, T> write) {
        buf.writeVarInt(list.size());
        list.forEach(one -> write.accept(buf, one));
    }

    private static <T> List<T> list(FriendlyByteBuf buf, int most, Function<FriendlyByteBuf, T> read) {
        int size = buf.readVarInt();
        if (size < 0 || size > most) {
            throw new DecoderException(size + " entries, but at most " + most + " are allowed");
        }
        List<T> list = new ArrayList<>(Math.min(size, 1024));
        for (int i = 0; i < size; i++) {
            list.add(read.apply(buf));
        }
        return list;
    }

    /** One kind of item. It keeps its number while the terminal is open, and its stack comes only the first time. */
    public record Line(int serial, ItemStack stack, long count, boolean craftable) {
        private static void write(FriendlyByteBuf buf, Line line) {
            buf.writeVarInt(line.serial);
            Packets.stack(buf, line.stack);
            buf.writeVarLong(line.count);
            buf.writeBoolean(line.craftable);
        }

        private static Line read(FriendlyByteBuf buf) {
            return new Line(buf.readVarInt(), Packets.stack(buf), buf.readVarLong(), buf.readBoolean());
        }
    }

    /** What is stored and what can be made: everything at first, and then what changed. */
    public record Items(int menu, List<Line> lines) implements Payload {
        public static final Kind<Items> KIND = Packets.kind("terminal_items", (buf, p) -> {
            buf.writeVarInt(p.menu);
            list(buf, p.lines, Line::write);
        }, buf -> new Items(buf.readVarInt(), list(buf, Integer.MAX_VALUE, Line::read)));

        @Override
        public Kind<Items> kind() {
            return KIND;
        }
    }

    /** One line of a craft preview. */
    public record Need(int depth, ItemStack stack, long stored, long craft, long missing) {
        private static void write(FriendlyByteBuf buf, Need need) {
            buf.writeVarInt(need.depth);
            Packets.stack(buf, need.stack);
            buf.writeVarLong(need.stored);
            buf.writeVarLong(need.craft);
            buf.writeVarLong(need.missing);
        }

        private static Need read(FriendlyByteBuf buf) {
            return new Need(buf.readVarInt(), Packets.stack(buf), buf.readVarLong(), buf.readVarLong(), buf.readVarLong());
        }
    }

    /** What making {@code amount} of an item takes. {@code problem} is empty when it can start. */
    public record Preview(int menu, int serial, long amount, List<Need> needs, int ram, int maxRam, int steps, Component problem) implements Payload {
        public static final Kind<Preview> KIND = Packets.kind("terminal_preview", (buf, p) -> {
            buf.writeVarInt(p.menu);
            buf.writeVarInt(p.serial);
            buf.writeVarLong(p.amount);
            list(buf, p.needs, Need::write);
            buf.writeVarInt(p.ram);
            buf.writeVarInt(p.maxRam);
            buf.writeVarInt(p.steps);
            Packets.text(buf, p.problem);
        }, buf -> new Preview(buf.readVarInt(), buf.readVarInt(), buf.readVarLong(), list(buf, Integer.MAX_VALUE, Need::read), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), Packets.text(buf)));

        @Override
        public Kind<Preview> kind() {
            return KIND;
        }
    }

    /** In how many racks and behind how many Storage Buses an item is. */
    public record Places(int menu, int serial, int racks, int chests) implements Payload {
        public static final Kind<Places> KIND = Packets.kind("terminal_places", (buf, p) -> {
            buf.writeVarInt(p.menu);
            buf.writeVarInt(p.serial);
            buf.writeVarInt(p.racks);
            buf.writeVarInt(p.chests);
        }, buf -> new Places(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));

        @Override
        public Kind<Places> kind() {
            return KIND;
        }
    }

    /** How a status line is colored. */
    public enum Tone {
        QUIET, PLAIN, GOOD, WARNING, BAD
    }

    public record Status(Component text, Tone tone) {
        private static void write(FriendlyByteBuf buf, Status status) {
            Packets.text(buf, status.text);
            buf.writeVarInt(status.tone.ordinal());
        }

        private static Status read(FriendlyByteBuf buf) {
            return new Status(Packets.text(buf), Tone.values()[Math.floorMod(buf.readVarInt(), Tone.values().length)]);
        }
    }

    /** One job: {@code done} of {@code total} runs are finished and {@code made} of {@code amount} items. */
    public record Job(int id, ItemStack stack, long amount, long made, int done, int total, boolean paused, Status status) {
        private static void write(FriendlyByteBuf buf, Job job) {
            buf.writeVarInt(job.id);
            Packets.stack(buf, job.stack);
            buf.writeVarLong(job.amount);
            buf.writeVarLong(job.made);
            buf.writeVarInt(job.done);
            buf.writeVarInt(job.total);
            buf.writeBoolean(job.paused);
            Status.write(buf, job.status);
        }

        private static Job read(FriendlyByteBuf buf) {
            return new Job(buf.readVarInt(), Packets.stack(buf), buf.readVarLong(), buf.readVarLong(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean(),
                    Status.read(buf));
        }
    }

    /** One step of the job that is looked at. */
    public record Step(int depth, ItemStack stack, Status status) {
        private static void write(FriendlyByteBuf buf, Step step) {
            buf.writeVarInt(step.depth);
            Packets.stack(buf, step.stack);
            Status.write(buf, step.status);
        }

        private static Step read(FriendlyByteBuf buf) {
            return new Step(buf.readVarInt(), Packets.stack(buf), Status.read(buf));
        }
    }

    /** The crafting queue. */
    public record Queue(int menu, int threads, int maxThreads, int ram, int maxRam, List<Job> jobs, int watched, List<Step> steps) implements Payload {
        public static final Kind<Queue> KIND = Packets.kind("terminal_queue", (buf, q) -> {
            for (int n : new int[] {q.menu, q.threads, q.maxThreads, q.ram, q.maxRam}) {
                buf.writeVarInt(n);
            }
            list(buf, q.jobs, Job::write);
            buf.writeVarInt(q.watched);
            list(buf, q.steps, Step::write);
        }, buf -> new Queue(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), list(buf, Integer.MAX_VALUE, Job::read),
                buf.readVarInt(), list(buf, Integer.MAX_VALUE, Step::read)));

        @Override
        public Kind<Queue> kind() {
            return KIND;
        }
    }

    /** What a player does. {@code subject} is an item's number, or a job's. */
    public enum Act {
        /** Takes one item, or a stack straight to the inventory. */
        TAKE, MOVE,
        /** Stores what the pointer carries, or one of it. */
        PUT, PUT_ONE,
        PREVIEW, CRAFT, LOCATE,
        WATCH, CANCEL, PAUSE, RESUME, RAISE
    }

    public record Do(int menu, Act act, int subject, long amount) implements Payload {
        public static final Kind<Do> KIND = Packets.kind("terminal_do", (buf, d) -> {
            buf.writeVarInt(d.menu);
            buf.writeVarInt(d.act.ordinal());
            buf.writeVarInt(d.subject);
            buf.writeVarLong(d.amount);
        }, buf -> new Do(buf.readVarInt(), Act.values()[Math.floorMod(buf.readVarInt(), Act.values().length)], buf.readVarInt(), buf.readVarLong()));

        @Override
        public Kind<Do> kind() {
            return KIND;
        }
    }

    /** Changes a setting of a drive in a rack: its priority, whether its filter denies, or with {@code place} 0 to 8 an item of the filter. */
    public record Drive(int menu, int slot, int place, int value, ItemStack stack) implements Payload {
        public static final int PRIORITY = -1;
        public static final int DENIES = -2;
        public static final Kind<Drive> KIND = Packets.kind("rack_drive", (buf, d) -> {
            buf.writeVarInt(d.menu);
            buf.writeVarInt(d.slot);
            buf.writeVarInt(d.place);
            buf.writeVarInt(d.value);
            Packets.stack(buf, d.stack);
        }, buf -> new Drive(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), Packets.sent(buf)));

        @Override
        public Kind<Drive> kind() {
            return KIND;
        }
    }

    /** Changes an Interface: how much of its item a stock slot keeps, or what a side of an Interface Block does. */
    public record Set(int menu, boolean side, int index, int value) implements Payload {
        public static final Kind<Set> KIND = Packets.kind("interface_set", (buf, s) -> {
            buf.writeVarInt(s.menu);
            buf.writeBoolean(s.side);
            buf.writeVarInt(s.index);
            buf.writeVarInt(s.value);
        }, buf -> new Set(buf.readVarInt(), buf.readBoolean(), buf.readVarInt(), buf.readVarInt()));

        @Override
        public Kind<Set> kind() {
            return KIND;
        }
    }

    /** Sets the crafting or pattern grid. With {@code outputs} it is a processing pattern. */
    public record Fill(int menu, List<ItemStack> grid, List<ItemStack> outputs) implements Payload {
        private static final int MOST = 16;
        public static final Kind<Fill> KIND = Packets.kind("terminal_fill", (buf, f) -> {
            buf.writeVarInt(f.menu);
            list(buf, f.grid, Packets::stack);
            list(buf, f.outputs, Packets::stack);
        }, buf -> new Fill(buf.readVarInt(), list(buf, MOST, Packets::sent), list(buf, MOST, Packets::sent)));

        @Override
        public Kind<Fill> kind() {
            return KIND;
        }
    }

    private TerminalPackets() {
    }

    public static void register() {
        toClient(Items.KIND, Items::menu, (menu, p) -> menu.shown().take(p));
        toClient(Preview.KIND, Preview::menu, (menu, p) -> menu.shown().preview = p);
        toClient(Places.KIND, Places::menu, (menu, p) -> menu.shown().places = p);
        Packets.toClient(Queue.KIND, (p, player) -> {
            if (player.containerMenu.containerId == p.menu && player.containerMenu instanceof TerminalMenu menu) {
                menu.shown().queue = p;
            } else if (player.containerMenu.containerId == p.menu && player.containerMenu instanceof QueueShower menu) {
                menu.show(p);
            }
        });
        Packets.toServer(Drive.KIND, (p, player) -> {
            if (player.containerMenu instanceof RackMenu menu && menu.containerId == p.menu && menu.stillValid(player)) {
                menu.set(p);
            }
        });
        Packets.toServer(Set.KIND, (p, player) -> {
            if (player.containerMenu instanceof NodeMenu menu && menu.containerId == p.menu && menu.stillValid(player)) {
                menu.set(p);
            }
        });
        Packets.toServer(Do.KIND, (p, player) -> {
            if (player.containerMenu instanceof TerminalMenu menu && menu.containerId == p.menu && menu.stillValid(player)) {
                menu.act(p, player);
            }
        });
        Packets.toServer(Fill.KIND, (p, player) -> {
            if (player.containerMenu instanceof TerminalMenu menu && menu.containerId == p.menu && menu.stillValid(player)) {
                menu.fill(p.grid, p.outputs);
            }
        });
    }

    private static <T extends Payload> void toClient(Kind<T> kind, ToIntFunction<T> number, BiConsumer<TerminalMenu, T> handler) {
        Packets.toClient(kind, (payload, player) -> {
            if (player.containerMenu instanceof TerminalMenu menu && menu.containerId == number.applyAsInt(payload)) {
                handler.accept(menu, payload);
            }
        });
    }
}
