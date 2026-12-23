package com.itmecasey.barelystorage.menu;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** What the client knows of the network of an open terminal. */
public final class TerminalItems {
    /** One kind of item, with the texts a search looks at. */
    public static final class Item {
        public final int serial;
        public final ItemStack stack;
        public final String id;
        public final String name;
        final String searched;
        public long count;
        public boolean craftable;

        Item(int serial, ItemStack stack) {
            this.serial = serial;
            this.stack = stack;
            this.id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            this.name = stack.getHoverName().getString();
            this.searched = name.toLowerCase(Locale.ROOT);
        }

        public String mod() {
            return id.substring(0, id.indexOf(':'));
        }

        /** {@code text} is in small letters; with an @ in front it is the name of a mod. */
        public boolean matches(String text) {
            return text.startsWith("@") ? mod().contains(text.substring(1)) : searched.contains(text) || id.contains(text);
        }
    }

    private final Map<Integer, Item> items = new HashMap<>();
    private int changes;
    @Nullable
    public TerminalPackets.Preview preview;
    @Nullable
    public TerminalPackets.Places places;
    @Nullable
    public TerminalPackets.Queue queue;

    void take(TerminalPackets.Items packet) {
        for (TerminalPackets.Line line : packet.lines()) {
            Item item = line.stack().isEmpty() ? items.get(line.serial()) : new Item(line.serial(), line.stack());
            if (item != null) {
                item.count = line.count();
                item.craftable = line.craftable();
                items.put(line.serial(), item);
            }
        }
        changes++;
    }

    /** A number that is different after every change. */
    public int changes() {
        return changes;
    }

    /** Everything it was told of, also what is gone by now. */
    public Collection<Item> all() {
        return items.values();
    }

    @Nullable
    public Item get(int serial) {
        return items.get(serial);
    }

    /** The items that are there or can be made, for whoever asks what the network has. */
    public List<Item> present() {
        List<Item> present = new ArrayList<>();
        for (Item item : items.values()) {
            if (item.count > 0 || item.craftable) {
                present.add(item);
            }
        }
        return present;
    }
}
