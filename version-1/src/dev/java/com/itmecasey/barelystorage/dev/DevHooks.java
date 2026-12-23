package com.itmecasey.barelystorage.dev;

import com.itmecasey.barelycore.api.event.BarelyCoreEvents;

/** Development hooks for every loader: the server self test and the benchmark. Only built with -PdevTools. */
public final class DevHooks {
    private DevHooks() {
    }

    public static void install() {
        if (Benchmark.requested()) {
            BarelyCoreEvents.serverStarted(Benchmark::run);
        }
        if (SelfTest.requested()) {
            BarelyCoreEvents.serverStarted(SelfTest::run);
        }
    }
}
