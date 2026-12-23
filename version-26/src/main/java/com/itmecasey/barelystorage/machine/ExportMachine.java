package com.itmecasey.barelystorage.machine;

import com.itmecasey.barelystorage.menu.NodeMenu;
import com.itmecasey.barelystorage.ExternalInventory;
import com.itmecasey.barelystorage.ItemKey;
import com.itmecasey.barelystorage.Settings;
import com.itmecasey.barelystorage.StorageNetwork;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** An Export Bus: pushes the items in its filter out of the network into the inventory it faces. An empty filter pushes nothing. */
public class ExportMachine extends Machine {
    /** The orders it can work in, besides that of the filter. */
    public static final int IN_TURN = 1;
    public static final int RANDOM = 2;

    private int age;
    private int turn;

    @Override
    protected int modes() {
        return 3;
    }

    @Override
    public void tick() {
        Level level = level();
        int speed = speed();
        if (++age % Math.max(1, Settings.getInt("nodes.interval_ticks") / speed) != 0) {
            return;
        }
        if (!running() || !denies() && filterKeys(level.registryAccess()).isEmpty()) {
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
        List<ItemKey> wanted = new ArrayList<>();
        if (denies() || fuzzy()) {
            net.pool().view().keySet().stream().filter(key -> passes(key, level.registryAccess())).forEach(wanted::add);
        } else {
            wanted.addAll(filterKeys(level.registryAccess()));
        }
        if (wanted.isEmpty()) {
            return;
        }
        // Where it starts in the list; it goes on from there while it has room.
        int start = mode() == IN_TURN ? turn++ : mode() == RANDOM ? level.getRandom().nextInt(wanted.size()) : 0;
        java.util.Collections.rotate(wanted, -(Math.floorMod(start, wanted.size())));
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
