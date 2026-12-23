package com.itmecasey.barelystorage.neoforge;

import com.itmecasey.barelystorage.BarelyStorage;
import com.itmecasey.barelystorage.StorageMod;
import com.itmecasey.barelystorage.client.StorageClient;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** NeoForge entry point (this version still has the packages of Forge). Everything goes through Barely Core in {@link StorageMod} and {@link StorageClient}. */
@Mod(BarelyStorage.MODID)
public final class NeoForgeBarelyStorage {
    public NeoForgeBarelyStorage() {
        StorageMod.init();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            StorageClient.init();
        }
    }
}
