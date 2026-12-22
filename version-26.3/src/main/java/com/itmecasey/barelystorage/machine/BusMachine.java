package com.itmecasey.barelystorage.machine;

import com.itmecasey.barelystorage.menu.NodeMenu;
import com.itmecasey.barelystorage.Priority;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A Storage Bus: maps the inventory it faces into the network without moving anything. A filter can narrow what it maps. */
public class BusMachine extends Machine {
    private Priority priority = Priority.NORMAL;

    public Priority priority() {
        return priority;
    }

    public Priority cyclePriority() {
        priority = priority.next();
        configured();
        return priority;
    }

    @Override
    protected int priorityOrdinal() {
        return priority.ordinal();
    }

    @Override
    public void save(ValueOutput output) {
        super.save(output);
        output.putInt("priority", priority.ordinal());
    }

    @Override
    public void load(ValueInput input) {
        super.load(input);
        priority = Priority.byOrdinal(input.getIntOr("priority", 1));
    }

    @Override
    public NodeMenu.Layout layout() {
        return NodeMenu.Layout.BUS;
    }
}
