package com.itmecasey.barelystorage.menu;

import com.itmecasey.barelystorage.ItemKey;
import com.itmecasey.barelystorage.Keys;
import com.itmecasey.barelystorage.Pattern;
import com.itmecasey.barelystorage.StorageNetwork;
import com.itmecasey.barelystorage.StoragePool;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Tells one open terminal what is stored and what can be made, and from then on only what changed. */
final class ItemSync {
    /** Roughly the most one packet holds; Minecraft allows a megabyte. */
    private static final int BYTES = 200_000;

    private record Sent(int serial, long count, boolean craftable) {
    }

    private final Map<ItemKey, Sent> sent = new HashMap<>();
    /** Every kind that was told, at the place of its number. */
    private final List<ItemKey> keys = new ArrayList<>();
    private final Set<ItemKey> changed = new HashSet<>();
    @Nullable
    private StoragePool pool;
    @Nullable
    private List<Pattern> patterns;
    private Set<ItemKey> craftable = Set.of();

    /** The item with a number, or null. */
    @Nullable
    ItemKey key(int serial) {
        return serial >= 0 && serial < keys.size() ? keys.get(serial) : null;
    }

    void stop() {
        if (pool != null) {
            pool.unwatch(changed);
            pool = null;
        }
    }

    void tick(StorageNetwork net, Consumer<List<TerminalPackets.Line>> out) {
        StoragePool now = net.pool();
        if (now != pool) {
            // Another network, or other drives in it: everything is compared.
            stop();
            pool = now;
            pool.watch(changed);
            changed.addAll(sent.keySet());
            changed.addAll(pool.view().keySet());
        }
        List<Pattern> current = net.patterns();
        if (current != patterns) {
            patterns = current;
            Set<ItemKey> makes = new HashSet<>();
            for (Pattern pattern : current) {
                pattern.outputs().forEach(made -> makes.add(made.key()));
            }
            changed.addAll(craftable);
            changed.addAll(makes);
            craftable = makes;
        }
        if (changed.isEmpty()) {
            return;
        }
        List<TerminalPackets.Line> lines = new ArrayList<>();
        int bytes = 0;
        for (ItemKey key : changed) {
            long count = pool.count(key);
            boolean makes = craftable.contains(key);
            Sent before = sent.get(key);
            if (before == null ? count == 0 && !makes || !Keys.exists(key, net.registries()) : before.count == count && before.craftable == makes) {
                continue;
            }
            int serial = before == null ? keys.size() : before.serial;
            if (before == null) {
                keys.add(key);
            }
            sent.put(key, new Sent(serial, count, makes));
            lines.add(new TerminalPackets.Line(serial, before == null ? Keys.stack(key, 1, net.registries()) : ItemStack.EMPTY, count, makes));
            bytes += 24 + (before == null ? key.data().length() * 2 : 0);
            if (bytes >= BYTES) {
                out.accept(lines);
                lines = new ArrayList<>();
                bytes = 0;
            }
        }
        changed.clear();
        if (!lines.isEmpty()) {
            out.accept(lines);
        }
    }
}
