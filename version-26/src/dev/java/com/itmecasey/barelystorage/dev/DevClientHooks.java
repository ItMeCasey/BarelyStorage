package com.itmecasey.barelystorage.dev;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;

/** Development hooks on the client: the screenshot tour. Only built with -PdevTools. */
public final class DevClientHooks {
    private DevClientHooks() {
    }

    public static void install() {
        if (System.getenv("BARELYSTORAGE_SHOTS") != null) {
            BarelyCoreClient.tick(minecraft -> ShotTour.tick());
        }
    }
}
