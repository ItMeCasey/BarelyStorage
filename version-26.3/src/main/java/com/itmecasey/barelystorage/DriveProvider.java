package com.itmecasey.barelystorage;

import com.itmecasey.barelystorage.block.RackBlockEntity;
import java.util.function.ObjLongConsumer;

/** One drive of a rack in its network. A network makes new ones when the drives of a rack change. */
record DriveProvider(RackBlockEntity rack, int slot, Cartridge drive) implements StorageProvider {
    @Override
    public Priority priority() {
        return Priority.NORMAL;
    }

    @Override
    public void collect(ObjLongConsumer<ItemKey> out) {
        drive.view().forEach(out::accept);
    }

    @Override
    public long count(ItemKey key) {
        return drive.count(key);
    }

    @Override
    public long insert(ItemKey key, long amount, boolean simulate) {
        return saved(drive.insert(key, amount, simulate), simulate);
    }

    @Override
    public long extract(ItemKey key, long amount, boolean simulate) {
        return saved(drive.extract(key, amount, simulate), simulate);
    }

    private long saved(long moved, boolean simulate) {
        if (moved > 0 && !simulate) {
            rack.markDirty(slot);
        }
        return moved;
    }
}
