package com.itmecasey.barelystorage.version;

import net.minecraft.resources.ResourceLocation;

/** Makes ids. Both 1.x versions have this class with the same names. */
public final class Ids {
    private Ids() {
    }

    public static ResourceLocation of(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }

    public static ResourceLocation parse(String id) {
        return ResourceLocation.parse(id);
    }
}
