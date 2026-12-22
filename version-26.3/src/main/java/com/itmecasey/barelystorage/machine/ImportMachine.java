package com.itmecasey.barelystorage.machine;

import com.itmecasey.barelystorage.menu.NodeMenu;
import com.itmecasey.barelystorage.ExternalInventory;
import com.itmecasey.barelystorage.ItemKey;
import com.itmecasey.barelystorage.Keys;
import com.itmecasey.barelystorage.Settings;
import com.itmecasey.barelystorage.StorageNetwork;
import java.util.Set;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** An Import Bus: pulls items out of the machine it faces into the network. An empty filter imports everything. */
public class ImportMachine extends Machine {
    private int age;

    @Override
    public void tick() {
        Level level = level();
        int speed = speed();
        if (++age % Math.max(1, Settings.getInt("nodes.interval_ticks") / speed) != 0) {
            return;
        }
        ExternalInventory inv = inventory();
        if (inv == null) {
            return;
        }
        StorageNetwork net = StorageNetwork.find(level, site().pos());
        if (!net.online()) {
            return;
        }
        Set<ItemKey> allowed = filterKeys(level.registryAccess());
        int budget = Settings.getInt("nodes.items_per_move") * speed;
        for (int i = 0; i < inv.slots() && budget > 0; i++) {
            ItemStack here = inv.get(i);
            if (here.isEmpty() || (!allowed.isEmpty() && !allowed.contains(Keys.of(here, level.registryAccess())))) {
                continue;
            }
            ItemStack taken = inv.extract(i, budget, true);
            if (taken.isEmpty()) {
                continue;
            }
            ItemStack rest = net.importStack(taken.copy());
            int moved = taken.getCount() - rest.getCount();
            if (moved > 0) {
                inv.extract(i, moved, false);
                budget -= moved;
            }
        }
    }

    @Override
    public NodeMenu.Layout layout() {
        return NodeMenu.Layout.IMPORT;
    }
}
