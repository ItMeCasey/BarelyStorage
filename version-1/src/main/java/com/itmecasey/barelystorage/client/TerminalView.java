package com.itmecasey.barelystorage.client;

import com.itmecasey.barelycore.api.client.widget.ItemGrid;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.barelystorage.ItemKey;
import com.itmecasey.barelystorage.Keys;
import com.itmecasey.barelystorage.menu.TerminalItems;
import com.itmecasey.barelystorage.menu.TerminalMenu;
import com.itmecasey.barelystorage.menu.TerminalPackets.Act;
import com.itmecasey.barelystorage.menu.TerminalPackets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** What a terminal's screen shows of the network: searched, sorted, and with one item picked. It outlives the screen when that is made again. */
final class TerminalView {
    static final int PINS = 8;
    /** How long a picked item is watched for its change per minute, in milliseconds. */
    private static final long WINDOW = 60_000;

    private record Sample(long time, long count) {
    }

    final TerminalMenu menu;
    String search = "";
    int scrolled;
    private int picked = -1;
    private final Deque<Sample> samples = new ArrayDeque<>();
    private List<TerminalItems.Item> items = List.of();
    private List<ItemGrid.Entry> entries = List.of();
    private Map<ItemGrid.Entry, TerminalItems.Item> of = new IdentityHashMap<>();
    private int changes = -1;
    private String shownFor = "";
    private final TerminalItems.Item[] pins = new TerminalItems.Item[PINS];
    private int pinsFrom = -1;

    TerminalView(TerminalMenu menu) {
        this.menu = menu;
    }

    void send(Act act, int subject, long amount) {
        BarelyCorePayloads.sendToServer(new TerminalPackets.Do(menu.containerId, act, subject, amount));
    }

    List<ItemGrid.Entry> entries() {
        return entries;
    }

    @Nullable
    TerminalItems.Item item(int index) {
        return index >= 0 && index < items.size() ? items.get(index) : null;
    }

    @Nullable
    TerminalItems.Item item(ItemGrid.Entry entry) {
        return of.get(entry);
    }

    /** Whether clicking an item asks to make it instead of taking it. */
    static boolean makes(TerminalItems.Item item) {
        return item.craftable && (item.count == 0 || ClientSettings.view == 2);
    }

    /** Looks at the network again when it, the search or the order changed. {@code hold} keeps every item where it is. */
    void update(boolean hold) {
        TerminalItems shown = menu.shown();
        String now = search + '\n' + ClientSettings.sort + ClientSettings.order + ClientSettings.view;
        boolean same = now.equals(shownFor);
        if (same && changes == shown.changes()) {
            return;
        }
        changes = shown.changes();
        shownFor = now;
        if (!hold || !same) {
            String text = search.toLowerCase(Locale.ROOT).trim();
            List<TerminalItems.Item> found = new ArrayList<>();
            for (TerminalItems.Item item : shown.all()) {
                boolean there = ClientSettings.view == 1 ? item.count > 0 : ClientSettings.view == 2 ? item.craftable : item.count > 0 || item.craftable;
                if (there && item.matches(text)) {
                    found.add(item);
                }
            }
            found.sort(order());
            items = found;
        }
        List<ItemGrid.Entry> list = new ArrayList<>(items.size());
        Map<ItemGrid.Entry, TerminalItems.Item> back = new IdentityHashMap<>();
        for (TerminalItems.Item item : items) {
            ItemGrid.Entry entry = new ItemGrid.Entry(item.stack, item.count);
            list.add(entry);
            back.put(entry, item);
        }
        entries = list;
        of = back;
    }

    private static Comparator<TerminalItems.Item> order() {
        Comparator<TerminalItems.Item> byName = Comparator.<TerminalItems.Item, String>comparing(item -> item.name, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(item -> item.id).thenComparingInt(item -> item.serial);
        Comparator<TerminalItems.Item> order = switch (ClientSettings.sort) {
            case 0 -> Comparator.<TerminalItems.Item>comparingLong(item -> item.count).thenComparing(byName);
            case 1 -> Comparator.comparing(TerminalItems.Item::mod).thenComparing(byName);
            default -> byName;
        };
        return ClientSettings.order == 1 ? order.reversed() : order;
    }

    // ---- The picked item ----

    @Nullable
    TerminalItems.Item picked() {
        return menu.shown().get(picked);
    }

    /** Picks an item, or lets go of it when it is picked already. */
    void pick(@Nullable TerminalItems.Item item) {
        picked = item == null || item.serial == picked ? -1 : item.serial;
        samples.clear();
        menu.shown().places = null;
        locate();
    }

    void locate() {
        if (picked >= 0) {
            send(Act.LOCATE, picked, 0);
        }
    }

    /** Once a second. */
    void sample() {
        TerminalItems.Item item = picked();
        if (item != null) {
            long now = System.currentTimeMillis();
            samples.addLast(new Sample(now, item.count));
            while (samples.getFirst().time < now - WINDOW) {
                samples.removeFirst();
            }
        }
    }

    /** How much of the picked item is gained per minute, or null when it was not watched for long enough. */
    @Nullable
    Long perMinute() {
        if (samples.size() < 5) {
            return null;
        }
        Sample first = samples.getFirst();
        Sample last = samples.getLast();
        return last.time == first.time ? null : Math.round((last.count - first.count) * 60_000.0 / (last.time - first.time));
    }

    // ---- Pins ----

    @Nullable
    private static ItemKey key(ItemStack stack) {
        var level = Minecraft.getInstance().level;
        return level == null ? null : Keys.of(stack, level.registryAccess());
    }

    @Nullable
    private static ItemKey pinned(int index) {
        List<String> pins = ClientSettings.pins;
        return index < pins.size() && !pins.get(index).isEmpty() ? ItemKey.decode(pins.get(index)) : null;
    }

    static boolean isPinned(ItemStack stack) {
        ItemKey key = key(stack);
        return key != null && ClientSettings.pins.contains(key.encode());
    }

    /** Pins an item in the first free place, or takes its pin away. */
    static void pin(ItemStack stack) {
        ItemKey key = key(stack);
        if (key == null) {
            return;
        }
        List<String> pins = new ArrayList<>(ClientSettings.pins);
        if (!pins.remove(key.encode()) && pins.size() < PINS) {
            pins.add(key.encode());
        }
        ClientSettings.pins = List.copyOf(pins);
        ClientSettings.save();
    }

    /** What the network has of a pinned item; null when it was never there. */
    @Nullable
    TerminalItems.Item pin(int index) {
        int from = menu.shown().all().size() * 31 + ClientSettings.pins.hashCode();
        if (from != pinsFrom) {
            pinsFrom = from;
            for (int i = 0; i < PINS; i++) {
                ItemKey key = pinned(i);
                pins[i] = null;
                for (TerminalItems.Item item : menu.shown().all()) {
                    if (key != null && item.id.equals(key.id()) && key.equals(key(item.stack))) {
                        pins[i] = item;
                    }
                }
            }
        }
        return pins[index];
    }

    static ItemStack pinStack(int index) {
        ItemKey key = pinned(index);
        var level = Minecraft.getInstance().level;
        return key == null || level == null ? ItemStack.EMPTY : Keys.stack(key, 1, level.registryAccess());
    }
}
