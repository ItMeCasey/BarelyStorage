package com.itmecasey.barelystorage.machine;

import com.itmecasey.barelystorage.ItemKey;
import com.itmecasey.barelystorage.StorageNetwork;
import com.itmecasey.barelystorage.menu.NodeMenu;
import com.itmecasey.barelystorage.version.Nbt;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/** A Stock Sensor: gives redstone while the network has less, or no less, than an amount of one item. */
public class SensorMachine extends Machine {
    /** The modes: less than the amount, or at least that much. */
    public static final int BELOW = 0;
    public static final int AT_LEAST = 1;
    public static final int MOST = 2_000_000_000;
    private static final int INTERVAL = 5;

    private int limit = 64;
    private int signal;
    private int age;

    @Override
    protected int modes() {
        return 2;
    }

    public int limit() {
        return limit;
    }

    public void setLimit(int wanted) {
        limit = Mth.clamp(wanted, 1, MOST);
        configured();
    }

    /** What the network has of its item. */
    public long amount(StorageNetwork net) {
        Set<ItemKey> keys = filterKeys(level().registryAccess());
        if (keys.isEmpty()) {
            return 0;
        }
        ItemKey key = keys.iterator().next();
        if (!fuzzy()) {
            return net.pool().count(key);
        }
        return net.pool().view().entrySet().stream().filter(entry -> entry.getKey().isItem() && entry.getKey().id().equals(key.id())).mapToLong(Map.Entry::getValue).sum();
    }

    public int signal() {
        return signal;
    }

    @Override
    public void tick() {
        if (age++ % INTERVAL != 0) {
            return;
        }
        Level level = level();
        StorageNetwork net = StorageNetwork.find(level, site().pos());
        boolean on = net.online() && !filterKeys(level.registryAccess()).isEmpty() && amount(net) < limit == (mode() == BELOW);
        if (on != signal > 0) {
            signal = on ? 15 : 0;
            changed();
            level.updateNeighborsAt(site().pos(), level.getBlockState(site().pos()).getBlock());
        }
    }

    @Override
    public void save(CompoundTag output, HolderLookup.Provider registries) {
        super.save(output, registries);
        output.putInt("limit", limit);
        output.putInt("signal", signal);
    }

    @Override
    public void load(CompoundTag input, HolderLookup.Provider registries) {
        super.load(input, registries);
        limit = Mth.clamp(Nbt.getInt(input, "limit", 64), 1, MOST);
        signal = Nbt.getInt(input, "signal", 0);
    }

    @Override
    public NodeMenu.Layout layout() {
        return NodeMenu.Layout.SENSOR;
    }
}
