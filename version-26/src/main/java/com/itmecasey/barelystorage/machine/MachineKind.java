package com.itmecasey.barelystorage.machine;

import com.itmecasey.barelystorage.menu.NodeMenu;
import java.util.function.Supplier;

/** The machines that sit on a side of a pipe. The id names the item, the part, and the block it was in older versions, if it was one. */
public enum MachineKind {
    BUS("storage_bus", "storage_bus", 6.8, NodeMenu.Layout.BUS, BusMachine::new),
    INTERFACE("interface_node", "interface", 6.8, NodeMenu.Layout.INTERFACE, InterfaceMachine::new),
    IMPORT("import_node", "import_bus", 5.5, NodeMenu.Layout.IMPORT, ImportMachine::new),
    EXPORT("export_node", "export_bus", 5.5, NodeMenu.Layout.EXPORT, ExportMachine::new),
    SENSOR("stock_sensor", "stock_sensor", 5.5, NodeMenu.Layout.SENSOR, SensorMachine::new);

    private final String id;
    private final String model;
    private final double radius;
    private final NodeMenu.Layout layout;
    private final Supplier<Machine> factory;

    MachineKind(String id, String model, double radius, NodeMenu.Layout layout, Supplier<Machine> factory) {
        this.id = id;
        this.model = model;
        this.radius = radius;
        this.layout = layout;
        this.factory = factory;
    }

    public String id() {
        return id;
    }

    /** Whether older versions had it as a block. */
    public boolean wasBlock() {
        return this != SENSOR;
    }

    /** The name of its model under {@code block/part}. */
    public String model() {
        return model;
    }

    /** Half the width of its plate, in pixels. */
    public double radius() {
        return radius;
    }

    public NodeMenu.Layout layout() {
        return layout;
    }

    public Machine create() {
        return factory.get();
    }
}
