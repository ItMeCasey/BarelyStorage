package com.itmecasey.barelystorage;

import java.util.function.ObjLongConsumer;

/** Anything a network can store items in or take items from: a drive in a rack, or an inventory behind a Storage Bus. */
public interface StorageProvider {
    int priority();

    /** Hands over every kind held, with its amount. */
    void collect(ObjLongConsumer<ItemKey> out);

    /** How many it held when it was last looked at. */
    long count(ItemKey key);

    /** @return how many of {@code amount} were taken in */
    long insert(ItemKey key, long amount, boolean simulate);

    /** @return how many were handed out */
    long extract(ItemKey key, long amount, boolean simulate);

    /** Whether what it holds never changes, whatever is put in or taken out. */
    default boolean endless() {
        return false;
    }

    /**
     * Looks again at contents that others can change too, and hands over by how much each kind differs from before.
     *
     * @param now the game time; a provider may wait before it looks again
     * @param force look now
     */
    default void refresh(long now, boolean force, ObjLongConsumer<ItemKey> difference) {
    }
}
