package com.itmecasey.barelystorage;

import com.itmecasey.barelystorage.machine.BusMachine;
import com.itmecasey.barelystorage.version.StackData;
import java.util.HashMap;
import java.util.Map;
import java.util.function.ObjLongConsumer;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;

/**
 * An inventory behind a Storage Bus, mapped into the network in place. It remembers what was there and looks again now and then:
 * often while it finds changes, rarely while it finds none.
 */
final class BusProvider implements StorageProvider {
    private static final int SOONEST = 2;
    private static final int LATEST = 20;

    private final BusMachine bus;
    private final HolderLookup.Provider registries;
    private Map<ItemKey, Long> seen = new HashMap<>();
    private ItemStack[] stacks = new ItemStack[0];
    private ItemKey[] keys = new ItemKey[0];
    private int wait = SOONEST;
    private long next;

    BusProvider(BusMachine bus, HolderLookup.Provider registries, long now) {
        this.bus = bus;
        this.registries = registries;
        this.seen = look();
        this.next = now + SOONEST;
    }

    private boolean allows(ItemKey key) {
        return bus.passes(key, registries);
    }

    /** What is there and can be taken out. */
    private Map<ItemKey, Long> look() {
        Map<ItemKey, Long> found = new HashMap<>();
        ExternalInventory inventory = bus.running() && bus.flow() != BusMachine.IN_ONLY ? bus.inventory() : null;
        int slots = inventory == null ? 0 : inventory.slots();
        if (slots != stacks.length) {
            stacks = new ItemStack[slots];
            keys = new ItemKey[slots];
        }
        for (int i = 0; i < slots; i++) {
            ItemStack stack = inventory.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stacks[i] == null || !StackData.same(stacks[i], stack)) {
                stacks[i] = stack.copyWithCount(1);
                keys[i] = Keys.of(stack, registries);
            }
            if (allows(keys[i]) && !inventory.extract(i, 1, true).isEmpty()) {
                found.merge(keys[i], (long) stack.getCount(), Long::sum);
            }
        }
        return found;
    }

    @Override
    public void refresh(long now, boolean force, ObjLongConsumer<ItemKey> difference) {
        if (!force && now < next && next != 0 && next - now <= LATEST) {
            return;
        }
        Map<ItemKey, Long> before = seen;
        seen = look();
        boolean changed = !seen.equals(before);
        if (changed) {
            seen.forEach((key, count) -> difference.accept(key, count - before.getOrDefault(key, 0L)));
            before.forEach((key, count) -> {
                if (!seen.containsKey(key)) {
                    difference.accept(key, -count);
                }
            });
        }
        wait = changed ? SOONEST : Math.min(LATEST, wait + 2);
        next = now + wait;
    }

    @Override
    public int priority() {
        return bus.priority();
    }

    @Override
    public void collect(ObjLongConsumer<ItemKey> out) {
        seen.forEach(out::accept);
    }

    @Override
    public long count(ItemKey key) {
        return seen.getOrDefault(key, 0L);
    }

    private void moved(ItemKey key, long by) {
        long now = count(key) + by;
        if (now > 0) {
            seen.put(key, now);
        } else {
            seen.remove(key);
        }
    }

    @Override
    public long insert(ItemKey key, long amount, boolean simulate) {
        ExternalInventory inventory = bus.running() && bus.flow() != BusMachine.OUT_ONLY && allows(key) && Keys.exists(key, registries) ? bus.inventory() : null;
        if (inventory == null) {
            return 0;
        }
        long done = 0;
        int max = Keys.maxStack(key, registries);
        while (done < amount) {
            int chunk = (int) Math.min(max, amount - done);
            ItemStack rest = inventory.insert(Keys.stack(key, chunk, registries), simulate);
            int took = chunk - rest.getCount();
            done += took;
            if (took < chunk || simulate) {
                // A simulated insert does not change the inventory, so asking again would count the same room twice.
                break;
            }
        }
        if (!simulate && done > 0) {
            moved(key, done);
            if (bus.flow() == BusMachine.IN_ONLY) {
                // Nothing comes out again, so the network must not count it.
                next = 0;
            }
        }
        return done;
    }

    @Override
    public long extract(ItemKey key, long amount, boolean simulate) {
        ExternalInventory inventory = bus.running() && bus.flow() != BusMachine.IN_ONLY && allows(key) ? bus.inventory() : null;
        if (inventory == null) {
            return 0;
        }
        long got = 0;
        for (int i = 0; i < inventory.slots() && got < amount; i++) {
            ItemStack stack = inventory.get(i);
            if (!stack.isEmpty() && Keys.of(stack, registries).equals(key)) {
                got += inventory.extract(i, (int) Math.min(stack.getCount(), amount - got), simulate).getCount();
            }
        }
        if (!simulate && got > 0) {
            moved(key, -got);
        }
        return got;
    }
}
