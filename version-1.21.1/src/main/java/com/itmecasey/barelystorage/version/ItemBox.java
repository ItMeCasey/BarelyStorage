package com.itmecasey.barelystorage.version;

import net.minecraft.world.SimpleContainer;

/** Places for items, whose list can be read and written without anyone being told. Both 1.x versions have this class with the same names. */
public class ItemBox extends SimpleContainer {
    public ItemBox(int size) {
        super(size);
    }
}
