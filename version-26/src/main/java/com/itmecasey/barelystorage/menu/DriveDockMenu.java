package com.itmecasey.barelystorage.menu;

import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.StorageNetwork;
import com.itmecasey.barelystorage.block.DriveDockBlockEntity;
import com.itmecasey.barelystorage.item.CartridgeItem;
import com.itmecasey.barelystorage.version.MenuSlot;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** The Drive Dock: its drive, and whether it fills or empties. What is on the drive comes with the drive itself. */
public class DriveDockMenu extends StorageMenu {
    public static final int WIDTH = 186;
    public static final int HEIGHT = 199;
    public static final int ONLINE = 0;
    public static final int MODE = 1;

    private final Values values;
    @Nullable
    private final DriveDockBlockEntity dock;

    /** Client side. */
    public DriveDockMenu(int id, Inventory inventory) {
        this(id, inventory, null);
    }

    public DriveDockMenu(int id, Inventory inventory, @Nullable DriveDockBlockEntity dock) {
        super(ModContent.DRIVE_DOCK_MENU.get(), id);
        this.dock = dock;
        this.values = dock == null ? Values.client(2) : Values.server(2, index -> index == MODE ? dock.mode()
                : dock.getLevel() != null && StorageNetwork.find(dock.getLevel(), dock.getBlockPos()).online() ? 1 : 0);
        Container drive = dock == null ? new SimpleContainer(1) : dock.drive;
        addSlot(new MenuSlot(drive, 0, 13, 19) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof CartridgeItem;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        playerSlots(inventory, 13, HEIGHT - 83);
        addDataSlots(values.data());
    }

    public int value(int index) {
        return values.get(index);
    }

    /** The button is the mode it asks for. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < DriveDockBlockEntity.FILL || id > DriveDockBlockEntity.EMPTY) {
            return false;
        }
        if (dock != null) {
            dock.setMode(id);
        }
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return move(index, 1, 0, 1);
    }

    @Override
    public boolean stillValid(Player player) {
        return dock == null || !dock.isRemoved() && player.distanceToSqr(dock.getBlockPos().getX() + 0.5, dock.getBlockPos().getY() + 0.5, dock.getBlockPos().getZ() + 0.5) <= 64.0;
    }
}
