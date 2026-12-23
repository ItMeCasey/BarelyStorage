package com.itmecasey.barelystorage.menu;

import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.barelystorage.ModContent;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/** What a terminal and its server tell each other. {@code menu} is the open menu's number, so a late message for a closed one is dropped. */
public final class TerminalPackets {
    /** A stack a player sends, which is checked. */
    private static final StreamCodec<RegistryFriendlyByteBuf, ItemStack> SENT = ItemStack.validatedStreamCodec(ItemStack.OPTIONAL_STREAM_CODEC);

    /** One kind of item. It keeps its number while the terminal is open, and its stack comes only the first time. */
    public record Line(int serial, ItemStack stack, long count, boolean craftable) {
        static final StreamCodec<RegistryFriendlyByteBuf, Line> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Line::serial,
                ItemStack.OPTIONAL_STREAM_CODEC, Line::stack, ByteBufCodecs.VAR_LONG, Line::count, ByteBufCodecs.BOOL, Line::craftable, Line::new);
    }

    /** What is stored and what can be made: everything at first, and then what changed. */
    public record Items(int menu, List<Line> lines) implements CustomPacketPayload {
        public static final Type<Items> TYPE = new Type<>(ModContent.id("terminal_items"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Items> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Items::menu,
                Line.CODEC.apply(ByteBufCodecs.list()), Items::lines, Items::new);

        @Override
        public Type<Items> type() {
            return TYPE;
        }
    }

    /** One line of a craft preview. */
    public record Need(int depth, ItemStack stack, long stored, long craft, long missing) {
        static final StreamCodec<RegistryFriendlyByteBuf, Need> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Need::depth,
                ItemStack.OPTIONAL_STREAM_CODEC, Need::stack, ByteBufCodecs.VAR_LONG, Need::stored, ByteBufCodecs.VAR_LONG, Need::craft,
                ByteBufCodecs.VAR_LONG, Need::missing, Need::new);
    }

    /** What making {@code amount} of an item takes. {@code problem} is empty when it can start. */
    public record Preview(int menu, int serial, long amount, List<Need> needs, int ram, int maxRam, int steps, Component problem) implements CustomPacketPayload {
        public static final Type<Preview> TYPE = new Type<>(ModContent.id("terminal_preview"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Preview> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeVarInt(p.menu);
            buf.writeVarInt(p.serial);
            buf.writeVarLong(p.amount);
            NEEDS.encode(buf, p.needs);
            buf.writeVarInt(p.ram);
            buf.writeVarInt(p.maxRam);
            buf.writeVarInt(p.steps);
            ComponentSerialization.STREAM_CODEC.encode(buf, p.problem);
        }, buf -> new Preview(buf.readVarInt(), buf.readVarInt(), buf.readVarLong(), NEEDS.decode(buf), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), ComponentSerialization.STREAM_CODEC.decode(buf)));

        @Override
        public Type<Preview> type() {
            return TYPE;
        }
    }

    private static final StreamCodec<RegistryFriendlyByteBuf, List<Need>> NEEDS = Need.CODEC.apply(ByteBufCodecs.list());

    /** In how many racks and behind how many Storage Buses an item is. */
    public record Places(int menu, int serial, int racks, int chests) implements CustomPacketPayload {
        public static final Type<Places> TYPE = new Type<>(ModContent.id("terminal_places"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Places> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Places::menu,
                ByteBufCodecs.VAR_INT, Places::serial, ByteBufCodecs.VAR_INT, Places::racks, ByteBufCodecs.VAR_INT, Places::chests, Places::new);

        @Override
        public Type<Places> type() {
            return TYPE;
        }
    }

    /** How a status line is colored. */
    public enum Tone {
        QUIET, PLAIN, GOOD, WARNING, BAD
    }

    public record Status(Component text, Tone tone) {
        static final StreamCodec<RegistryFriendlyByteBuf, Status> CODEC = StreamCodec.composite(ComponentSerialization.STREAM_CODEC, Status::text,
                ByteBufCodecs.VAR_INT, s -> s.tone.ordinal(), (text, tone) -> new Status(text, Tone.values()[Math.floorMod(tone, Tone.values().length)]));
    }

    /** One job: {@code done} of {@code total} runs are finished and {@code made} of {@code amount} items. */
    public record Job(int id, ItemStack stack, long amount, long made, int done, int total, boolean paused, Status status) {
        static final StreamCodec<RegistryFriendlyByteBuf, Job> CODEC = StreamCodec.of((buf, j) -> {
            buf.writeVarInt(j.id);
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, j.stack);
            buf.writeVarLong(j.amount);
            buf.writeVarLong(j.made);
            buf.writeVarInt(j.done);
            buf.writeVarInt(j.total);
            buf.writeBoolean(j.paused);
            Status.CODEC.encode(buf, j.status);
        }, buf -> new Job(buf.readVarInt(), ItemStack.OPTIONAL_STREAM_CODEC.decode(buf), buf.readVarLong(), buf.readVarLong(), buf.readVarInt(),
                buf.readVarInt(), buf.readBoolean(), Status.CODEC.decode(buf)));
    }

    /** One step of the job that is looked at. */
    public record Step(int depth, ItemStack stack, Status status) {
        static final StreamCodec<RegistryFriendlyByteBuf, Step> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Step::depth,
                ItemStack.OPTIONAL_STREAM_CODEC, Step::stack, Status.CODEC, Step::status, Step::new);
    }

    /** The crafting queue. */
    public record Queue(int menu, int threads, int maxThreads, int ram, int maxRam, List<Job> jobs, int watched, List<Step> steps) implements CustomPacketPayload {
        public static final Type<Queue> TYPE = new Type<>(ModContent.id("terminal_queue"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Queue> CODEC = StreamCodec.of((buf, q) -> {
            for (int n : new int[] {q.menu, q.threads, q.maxThreads, q.ram, q.maxRam}) {
                buf.writeVarInt(n);
            }
            JOBS.encode(buf, q.jobs);
            buf.writeVarInt(q.watched);
            STEPS.encode(buf, q.steps);
        }, buf -> new Queue(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), JOBS.decode(buf),
                buf.readVarInt(), STEPS.decode(buf)));

        @Override
        public Type<Queue> type() {
            return TYPE;
        }
    }

    private static final StreamCodec<RegistryFriendlyByteBuf, List<Job>> JOBS = Job.CODEC.apply(ByteBufCodecs.list());
    private static final StreamCodec<RegistryFriendlyByteBuf, List<Step>> STEPS = Step.CODEC.apply(ByteBufCodecs.list());

    /** What a player does. {@code subject} is an item's number, or a job's. */
    public enum Act {
        /** Takes one item, or a stack straight to the inventory. */
        TAKE, MOVE,
        /** Stores what the pointer carries, or one of it. */
        PUT, PUT_ONE,
        PREVIEW, CRAFT, LOCATE,
        WATCH, CANCEL, PAUSE, RESUME, RAISE
    }

    public record Do(int menu, Act act, int subject, long amount) implements CustomPacketPayload {
        public static final Type<Do> TYPE = new Type<>(ModContent.id("terminal_do"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Do> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Do::menu,
                ByteBufCodecs.VAR_INT, d -> d.act.ordinal(), ByteBufCodecs.VAR_INT, Do::subject, ByteBufCodecs.VAR_LONG, Do::amount,
                (menu, act, subject, amount) -> new Do(menu, Act.values()[Math.floorMod(act, Act.values().length)], subject, amount));

        @Override
        public Type<Do> type() {
            return TYPE;
        }
    }

    /** Changes a setting of a drive in a rack: its priority, whether its filter denies, or with {@code place} 0 to 8 an item of the filter. */
    public record Drive(int menu, int slot, int place, int value, ItemStack stack) implements CustomPacketPayload {
        public static final int PRIORITY = -1;
        public static final int DENIES = -2;
        public static final Type<Drive> TYPE = new Type<>(ModContent.id("rack_drive"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Drive> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Drive::menu,
                ByteBufCodecs.VAR_INT, Drive::slot, ByteBufCodecs.VAR_INT, Drive::place, ByteBufCodecs.VAR_INT, Drive::value,
                SENT, Drive::stack, Drive::new);

        @Override
        public Type<Drive> type() {
            return TYPE;
        }
    }

    /** Changes an Interface: how much of its item a stock slot keeps, or what a side of an Interface Block does. */
    public record Set(int menu, boolean side, int index, int value) implements CustomPacketPayload {
        public static final Type<Set> TYPE = new Type<>(ModContent.id("interface_set"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Set> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Set::menu,
                ByteBufCodecs.BOOL, Set::side, ByteBufCodecs.VAR_INT, Set::index, ByteBufCodecs.VAR_INT, Set::value, Set::new);

        @Override
        public Type<Set> type() {
            return TYPE;
        }
    }

    /** Sets the crafting or pattern grid. With {@code outputs} it is a processing pattern. */
    public record Fill(int menu, List<ItemStack> grid, List<ItemStack> outputs) implements CustomPacketPayload {
        private static final StreamCodec<RegistryFriendlyByteBuf, List<ItemStack>> STACKS = SENT.apply(ByteBufCodecs.list(16));
        public static final Type<Fill> TYPE = new Type<>(ModContent.id("terminal_fill"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Fill> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Fill::menu,
                STACKS, Fill::grid, STACKS, Fill::outputs, Fill::new);

        @Override
        public Type<Fill> type() {
            return TYPE;
        }
    }

    private TerminalPackets() {
    }

    public static void register() {
        toClient(Items.TYPE, Items.CODEC, Items::menu, (menu, p) -> menu.shown().take(p));
        toClient(Preview.TYPE, Preview.CODEC, Preview::menu, (menu, p) -> menu.shown().preview = p);
        toClient(Places.TYPE, Places.CODEC, Places::menu, (menu, p) -> menu.shown().places = p);
        BarelyCorePayloads.playToClient(Queue.TYPE, Queue.CODEC, (p, player) -> {
            if (player.containerMenu.containerId == p.menu && player.containerMenu instanceof TerminalMenu menu) {
                menu.shown().queue = p;
            } else if (player.containerMenu.containerId == p.menu && player.containerMenu instanceof QueueShower menu) {
                menu.show(p);
            }
        });
        BarelyCorePayloads.playToServer(Drive.TYPE, Drive.CODEC, (p, player) -> {
            if (player.containerMenu instanceof RackMenu menu && menu.containerId == p.menu && menu.stillValid(player)) {
                menu.set(p);
            }
        });
        BarelyCorePayloads.playToServer(Set.TYPE, Set.CODEC, (p, player) -> {
            if (player.containerMenu instanceof NodeMenu menu && menu.containerId == p.menu && menu.stillValid(player)) {
                menu.set(p);
            }
        });
        BarelyCorePayloads.playToServer(Do.TYPE, Do.CODEC, (p, player) -> {
            if (player.containerMenu instanceof TerminalMenu menu && menu.containerId == p.menu && menu.stillValid(player)) {
                menu.act(p, player);
            }
        });
        BarelyCorePayloads.playToServer(Fill.TYPE, Fill.CODEC, (p, player) -> {
            if (player.containerMenu instanceof TerminalMenu menu && menu.containerId == p.menu && menu.stillValid(player)) {
                menu.fill(p.grid, p.outputs);
            }
        });
    }

    private static <T extends CustomPacketPayload> void toClient(CustomPacketPayload.Type<T> type, StreamCodec<RegistryFriendlyByteBuf, T> codec,
            java.util.function.ToIntFunction<T> number, BiConsumer<TerminalMenu, T> handler) {
        BarelyCorePayloads.playToClient(type, codec, (payload, player) -> {
            if (player.containerMenu instanceof TerminalMenu menu && menu.containerId == number.applyAsInt(payload)) {
                handler.accept(menu, payload);
            }
        });
    }
}
