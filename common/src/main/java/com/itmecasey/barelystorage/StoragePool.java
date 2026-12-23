package com.itmecasey.barelystorage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The merged storage of a network: routes inserts by priority and keeps a running total of everything held, so nothing has to be
 * counted when somebody asks. Amounts are 64 bits.
 */
public final class StoragePool {
    /** Highest priority first; inside one priority in the order they were added. */
    private final List<StorageProvider> providers = new ArrayList<>();
    private final Map<ItemKey, Long> totals = new HashMap<>();
    private final Map<ItemKey, Long> view = Collections.unmodifiableMap(totals);
    private final List<Set<ItemKey>> watchers = new ArrayList<>();

    public void add(StorageProvider p) {
        int at = providers.size();
        while (at > 0 && providers.get(at - 1).priority() < p.priority()) {
            at--;
        }
        providers.add(at, p);
        p.collect(this::bump);
    }

    private void bump(ItemKey key, long by) {
        if (by == 0) {
            return;
        }
        totals.compute(key, (k, had) -> {
            long now = (had == null ? 0 : had) + by;
            return now <= 0 ? null : now;
        });
        for (Set<ItemKey> watcher : watchers) {
            watcher.add(key);
        }
    }

    /** From now on every kind whose total changes is added to {@code changed}. */
    public void watch(Set<ItemKey> changed) {
        watchers.add(changed);
    }

    public void unwatch(Set<ItemKey> changed) {
        watchers.removeIf(watcher -> watcher == changed);
    }

    public int size() {
        return providers.size();
    }

    /** Everything held. It follows later changes, so do not change the storage while going through it. */
    public Map<ItemKey, Long> view() {
        return view;
    }

    public long count(ItemKey key) {
        return totals.getOrDefault(key, 0L);
    }

    /** The storage that holds some of it. */
    public List<StorageProvider> holders(ItemKey key) {
        return providers.stream().filter(p -> p.count(key) > 0).toList();
    }

    /** Looks again at the storage that others can change too. */
    public void refresh(long now, boolean force) {
        for (StorageProvider p : providers) {
            p.refresh(now, force, this::bump);
        }
    }

    /** Inserts as much as fits: the highest priority first, and inside one priority the providers that already hold the item first. */
    public long insert(ItemKey key, long amount, boolean simulate) {
        long left = amount;
        long endless = 0;
        for (int from = 0; from < providers.size() && left > 0; ) {
            int priority = providers.get(from).priority();
            int to = from;
            while (to < providers.size() && providers.get(to).priority() == priority) {
                to++;
            }
            // Asked before anything goes in, so the second pass does not meet a provider again that just took its first item.
            boolean[] holds = new boolean[to - from];
            for (int i = from; i < to; i++) {
                holds[i - from] = providers.get(i).count(key) > 0;
            }
            for (int pass = 0; pass < 2; pass++) {
                for (int i = from; i < to && left > 0; i++) {
                    if (holds[i - from] == (pass == 0)) {
                        long moved = providers.get(i).insert(key, left, simulate);
                        left -= moved;
                        endless += providers.get(i).endless() ? moved : 0;
                    }
                }
            }
            from = to;
        }
        if (!simulate) {
            bump(key, amount - left - endless);
        }
        return amount - left;
    }

    /** Extracts from the lowest priority first, so the high priority storage keeps its stock longest. */
    public long extract(ItemKey key, long amount, boolean simulate) {
        if (count(key) <= 0) {
            return 0;
        }
        long left = amount;
        long endless = 0;
        for (int to = providers.size(); to > 0 && left > 0; ) {
            int from = to;
            while (from > 0 && providers.get(from - 1).priority() == providers.get(to - 1).priority()) {
                from--;
            }
            for (int i = from; i < to && left > 0; i++) {
                if (providers.get(i).count(key) > 0) {
                    long moved = providers.get(i).extract(key, left, simulate);
                    left -= moved;
                    endless += providers.get(i).endless() ? moved : 0;
                }
            }
            to = from;
        }
        if (!simulate) {
            bump(key, left - amount + endless);
        }
        return amount - left;
    }
}
