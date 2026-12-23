package com.itmecasey.barelystorage.fabric;

import com.itmecasey.barelystorage.StorageMod;
import net.fabricmc.api.ModInitializer;

/** Fabric entry point for both sides. Everything goes through Barely Core in {@link StorageMod}. */
public final class FabricBarelyStorage implements ModInitializer {
    @Override
    public void onInitialize() {
        StorageMod.init();
    }
}
