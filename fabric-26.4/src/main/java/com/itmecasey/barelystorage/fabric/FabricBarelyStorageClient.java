package com.itmecasey.barelystorage.fabric;

import com.itmecasey.barelystorage.client.StorageClient;
import net.fabricmc.api.ClientModInitializer;

/** Fabric entry point for the client, which runs after {@link FabricBarelyStorage}. */
public final class FabricBarelyStorageClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        StorageClient.init();
    }
}
