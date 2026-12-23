package com.itmecasey.barelystorage;

import com.itmecasey.barelystorage.item.InfinityDriveItem;
import java.util.function.ObjLongConsumer;

/** An Infinity Drive in its network: always the same amount of one item. */
record InfinityProvider(ItemKey item) implements StorageProvider {
    @Override
    public int priority() {
        return Priority.NORMAL;
    }

    @Override
    public boolean endless() {
        return true;
    }

    @Override
    public void collect(ObjLongConsumer<ItemKey> out) {
        out.accept(item, InfinityDriveItem.AMOUNT);
    }

    @Override
    public long count(ItemKey key) {
        return item.equals(key) ? InfinityDriveItem.AMOUNT : 0;
    }

    @Override
    public long insert(ItemKey key, long amount, boolean simulate) {
        return item.equals(key) ? amount : 0;
    }

    @Override
    public long extract(ItemKey key, long amount, boolean simulate) {
        return item.equals(key) ? amount : 0;
    }
}
