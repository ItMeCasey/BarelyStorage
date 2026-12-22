package com.itmecasey.barelystorage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StorageTest {
    static final ItemKey IRON = ItemKey.of("minecraft:iron_ingot");
    static final ItemKey GOLD = ItemKey.of("minecraft:gold_ingot");
    static final ItemKey COAL = ItemKey.of("minecraft:coal");

    @BeforeEach
    void reset() {
        Settings.reset();
    }

    /** A cartridge-backed provider with a priority, like a rack drive or a Storage Bus. */
    static final class Prov implements StorageProvider {
        final Cartridge c;
        final Priority p;

        Prov(Tier t, Priority p) {
            this.c = new Cartridge(t);
            this.p = p;
        }

        public Priority priority() {
            return p;
        }

        public void collect(java.util.function.ObjLongConsumer<ItemKey> out) {
            c.view().forEach(out::accept);
        }

        public long count(ItemKey key) {
            return c.count(key);
        }

        public long insert(ItemKey key, long amount, boolean simulate) {
            return c.insert(key, amount, simulate);
        }

        public long extract(ItemKey key, long amount, boolean simulate) {
            return c.extract(key, amount, simulate);
        }
    }

    @Test
    void cartridgeStopsAtCapacity() {
        Settings.set("tier.iron.capacity", 100);
        Cartridge c = new Cartridge(Tier.IRON);
        assertEquals(60, c.insert(IRON, 60, false));
        assertEquals(40, c.insert(GOLD, 70, false));
        assertEquals(100, c.used());
        assertEquals(0, c.insert(IRON, 1, false));
        assertEquals(2, c.types());
    }

    @Test
    void cartridgeLimitsDistinctTypes() {
        Settings.set("tier.iron.types", 2);
        Cartridge c = new Cartridge(Tier.IRON);
        c.insert(IRON, 1, false);
        c.insert(GOLD, 1, false);
        assertEquals(0, c.insert(COAL, 5, false), "a third type does not fit");
        assertEquals(5, c.insert(IRON, 5, false), "an existing type still fits");
    }

    @Test
    void simulateChangesNothingAndExtractFreesTypes() {
        Cartridge c = new Cartridge(Tier.STEEL);
        assertEquals(10, c.insert(IRON, 10, true));
        assertEquals(0, c.used());
        c.insert(IRON, 10, false);
        assertEquals(4, c.extract(IRON, 4, false));
        assertEquals(6, c.extract(IRON, 99, false));
        assertEquals(0, c.types());
        assertEquals(0, c.used());
    }

    @Test
    void tiersGrowWithCapacity() {
        long last = 0;
        for (Tier t : Tier.values()) {
            assertTrue(t.capacity() > last);
            last = t.capacity();
        }
    }

    @Test
    void poolInsertsByPriority() {
        StoragePool pool = new StoragePool();
        Prov low = new Prov(Tier.IRON, Priority.LOW);
        Prov high = new Prov(Tier.IRON, Priority.HIGH);
        Prov normal = new Prov(Tier.IRON, Priority.NORMAL);
        pool.add(low);
        pool.add(normal);
        pool.add(high);
        assertEquals(50, pool.insert(IRON, 50, false));
        assertEquals(50, high.c.count(IRON));
        assertEquals(0, normal.c.count(IRON));
        assertEquals(0, low.c.count(IRON));
    }

    @Test
    void poolOverflowsToNextPriorityAndExtractsLowFirst() {
        Settings.set("tier.iron.capacity", 10);
        StoragePool pool = new StoragePool();
        Prov high = new Prov(Tier.IRON, Priority.HIGH);
        Prov low = new Prov(Tier.IRON, Priority.LOW);
        pool.add(high);
        pool.add(low);
        assertEquals(15, pool.insert(IRON, 15, false));
        assertEquals(10, high.c.count(IRON));
        assertEquals(5, low.c.count(IRON));
        assertEquals(7, pool.extract(IRON, 7, false));
        assertEquals(0, low.c.count(IRON));
        assertEquals(8, high.c.count(IRON));
        assertEquals(8, pool.count(IRON));
    }

    @Test
    void poolPrefersProviderThatAlreadyHoldsTheItem() {
        StoragePool pool = new StoragePool();
        Prov a = new Prov(Tier.IRON, Priority.NORMAL);
        Prov b = new Prov(Tier.IRON, Priority.NORMAL);
        b.c.insert(IRON, 1, false);
        pool.add(a);
        pool.add(b);
        pool.insert(IRON, 5, false);
        assertEquals(6, b.c.count(IRON));
        assertEquals(0, a.c.count(IRON));
    }

    @Test
    void viewMergesProviders() {
        StoragePool pool = new StoragePool();
        Prov a = new Prov(Tier.IRON, Priority.NORMAL);
        Prov b = new Prov(Tier.IRON, Priority.LOW);
        a.c.insert(IRON, 3, false);
        b.c.insert(IRON, 4, false);
        b.c.insert(GOLD, 1, false);
        pool.add(a);
        pool.add(b);
        Map<ItemKey, Long> view = pool.view();
        assertEquals(7L, view.get(IRON));
        assertEquals(1L, view.get(GOLD));
    }

    @Test
    void cartridgeReloadKeepsEverythingEvenPastLoweredLimits() {
        Cartridge c = new Cartridge(Tier.IRON);
        c.insert(IRON, 500, false);
        c.insert(GOLD, 20, false);
        Map<ItemKey, Long> saved = new LinkedHashMap<>(c.view());
        Cartridge d = new Cartridge(Tier.IRON);
        d.load(saved);
        assertEquals(500, d.count(IRON));
        assertEquals(520, d.used());
        Settings.set("tier.iron.capacity", 100);
        Cartridge e = new Cartridge(Tier.IRON);
        e.load(saved);
        assertEquals(520, e.used());
        assertEquals(0, e.insert(IRON, 1, false), "nothing more goes in");
        assertEquals(500, e.extract(IRON, 999, false));
    }

    @Test
    void poolKeepsRunningTotalsAndTellsWatchers() {
        StoragePool pool = new StoragePool();
        Prov a = new Prov(Tier.QUANTUM, Priority.NORMAL);
        a.c.insert(IRON, 3, false);
        pool.add(a);
        Set<ItemKey> changed = new java.util.HashSet<>();
        pool.watch(changed);
        assertEquals(5, pool.insert(GOLD, 5, true));
        assertTrue(changed.isEmpty(), "asking changes nothing");
        pool.insert(GOLD, 5, false);
        assertEquals(3, pool.extract(IRON, 9, false));
        assertEquals(Set.of(IRON, GOLD), changed);
        assertEquals(Map.of(GOLD, 5L), pool.view());
        pool.unwatch(changed);
        changed.clear();
        pool.insert(COAL, 1, false);
        assertTrue(changed.isEmpty());
    }

    /** Storage others can change: the pool learns of it when it looks, and never hands out what is not there. */
    @Test
    void poolFollowsStorageThatOthersChange() {
        long[] real = {10};
        long[] seen = {10};
        StoragePool pool = new StoragePool();
        pool.add(new StorageProvider() {
            public Priority priority() {
                return Priority.NORMAL;
            }

            public void collect(java.util.function.ObjLongConsumer<ItemKey> out) {
                out.accept(IRON, seen[0]);
            }

            public long count(ItemKey key) {
                return key.equals(IRON) ? seen[0] : 0;
            }

            public long insert(ItemKey key, long amount, boolean simulate) {
                return 0;
            }

            public long extract(ItemKey key, long amount, boolean simulate) {
                long n = Math.min(real[0], amount);
                if (!simulate) {
                    real[0] -= n;
                    seen[0] -= n;
                }
                return n;
            }

            public void refresh(long now, boolean force, java.util.function.ObjLongConsumer<ItemKey> difference) {
                difference.accept(IRON, real[0] - seen[0]);
                seen[0] = real[0];
            }
        });
        real[0] = 4;
        assertEquals(10, pool.count(IRON));
        assertEquals(4, pool.extract(IRON, 8, false));
        assertEquals(6, pool.count(IRON));
        pool.refresh(0, true);
        assertEquals(0, pool.count(IRON));
        assertTrue(pool.view().isEmpty());
    }

    @Test
    void totalsPassTheIntLimit() {
        Settings.set("tier.quantum.capacity", 9_000_000_000L);
        StoragePool pool = new StoragePool();
        pool.add(new Prov(Tier.QUANTUM, Priority.NORMAL));
        pool.add(new Prov(Tier.QUANTUM, Priority.NORMAL));
        assertEquals(12_000_000_000L, pool.insert(IRON, 12_000_000_000L, false));
        assertEquals(12_000_000_000L, pool.count(IRON));
    }

    @Test
    void fluidsAreNotItems() {
        ItemKey water = ItemKey.fluid("minecraft:water", "");
        assertEquals(water, ItemKey.decode(water.encode()));
        assertTrue(!water.equals(ItemKey.of("minecraft:water")));
        ItemKey potion = ItemKey.fluid("mod:potion", "{a:1}");
        assertEquals(potion, ItemKey.decode(potion.encode()));
    }

    @Test
    void itemKeyRoundTrips() {
        ItemKey k = new ItemKey("minecraft:diamond_pickaxe", "{Damage:3}");
        assertEquals(k, ItemKey.decode(k.encode()));
        assertEquals(IRON, ItemKey.decode(IRON.encode()));
    }

    @Test
    void graphFindsConnectedComponent() {
        // 1-2-3 and 10-11 are separate networks.
        java.util.function.LongFunction<long[]> n = id -> switch ((int) id) {
            case 1 -> new long[] {2};
            case 2 -> new long[] {1, 3};
            case 3 -> new long[] {2};
            case 10 -> new long[] {11};
            case 11 -> new long[] {10};
            default -> new long[0];
        };
        assertEquals(Set.of(1L, 2L, 3L), NetGraph.component(1, n, 100));
        assertEquals(Set.of(10L, 11L), NetGraph.component(11, n, 100));
        assertEquals(2, NetGraph.component(1, n, 2).size());
    }

    @Test
    void powerModelPaysOrGoesOffline() {
        int cost = PowerModel.perTick(2, 1, 0, 0);
        assertEquals(8 + 4 + 4, cost);
        assertEquals(100 - cost, PowerModel.pay(100, cost));
        assertEquals(-1, PowerModel.pay(cost - 1, cost));
        assertEquals(8 + 12, PowerModel.perTick(0, 0, 0, 1));
        assertEquals(20, PowerModel.withEfficiency(20, 0));
        assertEquals(16, PowerModel.withEfficiency(20, 2));
        assertEquals(10, PowerModel.withEfficiency(20, 5));
        assertEquals(10, PowerModel.withEfficiency(20, 12), "the cap is 50 percent");
        assertEquals(1, PowerModel.withEfficiency(1, 5), "a rack always pays at least 1");
    }

    @Test
    void scriptEventsReachListenersAndAFailingListenerIsSkipped() {
        ScriptEvents.clear();
        java.util.List<String> seen = new java.util.ArrayList<>();
        ScriptEvents.on("rack_online", e -> {
            throw new IllegalStateException("script bug");
        });
        ScriptEvents.on("rack_online", e -> seen.add(e.string("dimension") + " " + (int) e.number("x")));
        ScriptEvents.fire("rack_online", "dimension", "minecraft:overworld", "x", 5);
        assertEquals(java.util.List.of("minecraft:overworld 5"), seen);
        assertThrows(IllegalArgumentException.class, () -> ScriptEvents.on("nope", e -> { }));
        ScriptEvents.fire("craft_failed", "item", "x");
        ScriptEvents.clear();
    }

    @Test
    void scriptInsertFiltersRefuseItemsAndBrokenFiltersAreIgnored() {
        ScriptEvents.clear();
        assertTrue(ScriptEvents.allowInsert("minecraft:dirt"));
        ScriptEvents.addInsertFilter(id -> {
            throw new IllegalStateException("script bug");
        });
        ScriptEvents.addInsertFilter(id -> !id.equals("minecraft:dirt"));
        assertTrue(!ScriptEvents.allowInsert("minecraft:dirt"));
        assertTrue(ScriptEvents.allowInsert("minecraft:stone"));
        ScriptEvents.clear();
    }

    @Test
    void settingsCanBeListedReadAndOverriddenByScripts() {
        Settings.reset();
        assertTrue(Settings.keys().contains("power.buffer"));
        assertEquals("400000", Settings.value("power.buffer"));
        Settings.set("power.buffer", "1000");
        assertEquals("1000", Settings.value("power.buffer"));
        assertThrows(IllegalArgumentException.class, () -> Settings.value("nope.nope"));
        Settings.reset();
    }
}
