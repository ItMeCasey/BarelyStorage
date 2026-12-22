package com.itmecasey.barelystorage.machine;

import com.itmecasey.barelystorage.menu.NodeMenu;
import com.itmecasey.barelystorage.ExternalInventory;
import com.itmecasey.barelystorage.ItemKey;
import com.itmecasey.barelystorage.Settings;
import com.itmecasey.barelystorage.StorageNetwork;
import java.util.Set;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** An Export Bus: pushes the items in its filter out of the network into the inventory it faces. An empty filter pushes nothing. */
public class ExportMachine extends Machine {
    private int age;

    @Override
    public void tick() {
        Level level = level();
        int speed = speed();
        if (++age % Math.max(1, Settings.getInt("nodes.interval_ticks") / speed) != 0) {
            return;
        }
        Set<ItemKey> wanted = filterKeys(level.registryAccess());
        if (wanted.isEmpty()) {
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
        int budget = Settings.getInt("nodes.items_per_move") * speed;
        for (ItemKey key : wanted) {
            if (budget <= 0) {
                break;
            }
            ItemStack out = net.extract(key, budget);
            if (out.isEmpty()) {
                continue;
            }
            ItemStack rest = inv.insert(out, false);
            int moved = out.getCount() - rest.getCount();
            budget -= moved;
            if (!rest.isEmpty()) {
                net.insert(rest);
            }
        }
    }

    @Override
    public NodeMenu.Layout layout() {
        return NodeMenu.Layout.EXPORT;
    }
}
