package com.itmecasey.barelystorage.machine;

import com.itmecasey.barelystorage.menu.NodeMenu;
import com.itmecasey.barelystorage.Priority;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A Storage Bus: maps the inventory it faces into the network without moving anything. A filter can narrow what it maps. */
public class BusMachine extends Machine {
    /** What {@link #flow()} can be: both ways, only into the inventory, or only out of it. */
    public static final int BOTH = 0;
    public static final int IN_ONLY = 1;
    public static final int OUT_ONLY = 2;

    private int priority = Priority.NORMAL;

    public int flow() {
        return mode();
    }

    @Override
    protected int modes() {
        return 3;
    }

    @Override
    public int priority() {
        return priority;
    }

    @Override
    public void setPriority(int wanted) {
        priority = Priority.clamp(wanted);
        configured();
    }

    @Override
    public void save(ValueOutput output) {
        super.save(output);
        output.putInt("rank", priority);
    }

    @Override
    public void load(ValueInput input) {
        super.load(input);
        priority = Priority.clamp(input.getIntOr("rank", Priority.fromOld(input.getIntOr("priority", 1))));
    }

    @Override
    public NodeMenu.Layout layout() {
        return NodeMenu.Layout.BUS;
    }
}
