package com.itmecasey.barelystorage.menu;

import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.barelystorage.Hardware;
import com.itmecasey.barelystorage.Keys;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.Priority;
import com.itmecasey.barelystorage.StorageNetwork;
import com.itmecasey.barelystorage.block.RackBlockEntity;
import com.itmecasey.barelystorage.item.BladeItem;
import com.itmecasey.barelystorage.item.CartridgeItem;
import com.itmecasey.barelystorage.item.DriveSettings;
import com.itmecasey.barelystorage.item.InfinityDriveItem;
import com.itmecasey.barelystorage.version.MenuSlot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** The Server Rack: drives with their settings, blades, power, and the crafting queue of its network. */
public class RackMenu extends StorageMenu implements QueueShower {
    public static final int WIDTH = 186;
    public static final int HEIGHT = 242;
    public static final int BLADES_Y = 117;

    public static final int ONLINE = 0;
    public static final int ENERGY = 1;
    public static final int MAX_ENERGY = 2;
    public static final int UPKEEP = 3;
    public static final int FILLED = 4;
    public static final int BAYS = 5;
    public static final int BLADE_SLOTS = 6;
    public static final int DEPTH = 7;
    private static final int COUNT = 8;
    private static final int MACHINE_SLOTS = RackBlockEntity.DRIVES + RackBlockEntity.BLADES;

    private final int[] now = new int[COUNT];
    private final Values values;
    @Nullable
    private final RackBlockEntity rack;
    private final Player owner;
    private int age;
    @Nullable
    private TerminalPackets.Queue queue;

    /** Client side. */
    public RackMenu(int id, Inventory inventory) {
        this(id, inventory, null);
    }

    public RackMenu(int id, Inventory inventory, @Nullable RackBlockEntity rack) {
        super(ModContent.RACK_MENU.get(), id);
        this.rack = rack;
        this.owner = inventory.player;
        this.values = rack == null ? Values.client(COUNT) : Values.server(COUNT, index -> now[index]);
        Container drives = rack == null ? new SimpleContainer(RackBlockEntity.DRIVES) : rack.drives;
        Container blades = rack == null ? new SimpleContainer(RackBlockEntity.BLADES) : rack.blades;
        for (int i = 0; i < RackBlockEntity.DRIVES; i++) {
            addSlot(new Bay(drives, i, driveX(i) + 1, driveY(i) + 1, BAYS));
        }
        for (int i = 0; i < RackBlockEntity.BLADES; i++) {
            addSlot(new Bay(blades, i, 13 + i * 18, BLADES_Y + 1, BLADE_SLOTS));
        }
        playerSlots(inventory, 13, HEIGHT - 83);
        read();
        addDataSlots(values.data());
    }

    public static int driveX(int slot) {
        return 12 + slot / 5 * 82;
    }

    public static int driveY(int slot) {
        return 18 + slot % 5 * 19;
    }

    /** A drive bay or blade slot. The settings say how many of them a rack has. */
    private final class Bay extends MenuSlot {
        private final int limit;

        Bay(Container container, int slot, int x, int y, int limit) {
            super(container, slot, x, y);
            this.limit = limit;
        }

        @Override
        public boolean isActive() {
            return getContainerSlot() < values.get(limit) || hasItem();
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return getContainerSlot() < values.get(limit) && (limit == BAYS ? stack.getItem() instanceof CartridgeItem || stack.getItem() instanceof InfinityDriveItem : stack.getItem() instanceof BladeItem);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

    @Nullable
    @Override
    public TerminalPackets.Queue queue() {
        return queue;
    }

    @Override
    public void show(TerminalPackets.Queue queue) {
        this.queue = queue;
    }

    public int value(int index) {
        return values.get(index);
    }

    private void read() {
        if (rack == null || rack.getLevel() == null) {
            return;
        }
        StorageNetwork net = StorageNetwork.find(rack.getLevel(), rack.getBlockPos());
        Hardware hardware = net.hardware();
        long capacity = net.totalCapacity();
        now[ONLINE] = rack.online() ? 1 : 0;
        now[ENERGY] = rack.energy();
        now[MAX_ENERGY] = rack.maxEnergy();
        now[UPKEEP] = rack.upkeep();
        now[FILLED] = capacity <= 0 ? 0 : (int) Math.min(100, Math.round(net.totalUsed() * 100.0 / capacity));
        now[BAYS] = RackBlockEntity.driveBays();
        now[BLADE_SLOTS] = RackBlockEntity.bladeSlots();
        now[DEPTH] = hardware.maxDepth();
    }

    @Override
    public void broadcastChanges() {
        if (rack != null && age++ % 10 == 0) {
            read();
            if (owner instanceof ServerPlayer player && player.connection != null) {
                BarelyCorePayloads.sendToPlayer(player, QueueView.of(containerId, StorageNetwork.find(rack.getLevel(), rack.getBlockPos()), -1));
            }
        }
        super.broadcastChanges();
    }

    /** Changes a drive's settings, as the player asked. */
    public void set(TerminalPackets.Drive ask) {
        if (rack == null || ask.slot() < 0 || ask.slot() >= RackBlockEntity.DRIVES) {
            return;
        }
        DriveSettings settings = rack.driveSettings(ask.slot());
        if (ask.place() == TerminalPackets.Drive.PRIORITY) {
            settings = new DriveSettings(Priority.clamp(ask.value()), settings.filter(), settings.denies());
        } else if (ask.place() == TerminalPackets.Drive.DENIES) {
            settings = new DriveSettings(settings.priority(), settings.filter(), ask.value() != 0);
        } else if (ask.place() >= 0 && ask.place() < DriveSettings.SLOTS) {
            settings = settings.with(ask.place(), ask.stack().isEmpty() ? null : Keys.of(ask.stack(), rack.getLevel().registryAccess()));
        }
        rack.setDriveSettings(ask.slot(), settings);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return move(index, MACHINE_SLOTS, 0, MACHINE_SLOTS);
    }

    @Override
    public boolean stillValid(Player player) {
        return rack == null || !rack.isRemoved() && player.distanceToSqr(rack.getBlockPos().getX() + 0.5, rack.getBlockPos().getY() + 0.5, rack.getBlockPos().getZ() + 0.5) <= 64.0;
    }
}
