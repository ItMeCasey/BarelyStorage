package com.itmecasey.barelystorage.neoforge;

import com.itmecasey.barelystorage.BarelyStorage;
import com.itmecasey.barelystorage.StorageMod;
import com.itmecasey.barelystorage.client.StorageClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

/** NeoForge entry point. Everything goes through Barely Core in {@link StorageMod} and {@link StorageClient}. */
@Mod(BarelyStorage.MODID)
public final class NeoForgeBarelyStorage {
    public NeoForgeBarelyStorage() {
        StorageMod.init();
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            StorageClient.init();
        }
    }
}
