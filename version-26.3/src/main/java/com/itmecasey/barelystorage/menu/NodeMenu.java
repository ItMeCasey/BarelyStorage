package com.itmecasey.barelystorage.menu;

import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.item.UpgradeItem;
import com.itmecasey.barelystorage.machine.AssemblerMachine;
import com.itmecasey.barelystorage.machine.BusMachine;
import com.itmecasey.barelystorage.machine.InterfaceMachine;
import com.itmecasey.barelystorage.machine.Machine;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * One menu for every machine with upgrade cards: Assembler (crafting patterns), Interface Node (processing patterns and the 1x9
 * buffer), Storage Bus (filter and priority), Import and Export Node (filter). Rows of pattern or filter slots beyond the first
 * are locked until Capacity or Filter cards open them.
 */
public class NodeMenu extends StorageMenu {
    public enum Layout {
        INTERFACE(UpgradeItem.Kind.SPEED, UpgradeItem.Kind.CAPACITY, UpgradeItem.Kind.EFFICIENCY),
        ASSEMBLER(UpgradeItem.Kind.SPEED, UpgradeItem.Kind.EFFICIENCY),
        BUS(UpgradeItem.Kind.FILTER, UpgradeItem.Kind.EFFICIENCY),
        IMPORT(UpgradeItem.Kind.SPEED, UpgradeItem.Kind.FILTER, UpgradeItem.Kind.EFFICIENCY),
        EXPORT(UpgradeItem.Kind.SPEED, UpgradeItem.Kind.FILTER, UpgradeItem.Kind.EFFICIENCY);

        private final Set<UpgradeItem.Kind> cards;

        Layout(UpgradeItem.Kind... cards) {
            this.cards = Set.of(cards);
        }

        /** Whether its card slots take a kind of card. */
        public boolean takes(UpgradeItem.Kind card) {
            return cards.contains(card);
        }
    }

    public static final int UPGRADES = 4;
    public static final int BTN_PRIORITY = 0;

    private final Layout layout;
    private final ContainerData data;
    @Nullable
    private final Machine machine;
    private final Container upgrades;
    private final Container area;
    private final boolean ghost;
    public final int areaX;
    public final int areaY;
    public final int upgradeX;
    public final int upgradeY;
    public final int bufferX;
    public final int bufferY;
    public final int firstPlayerSlot;

    private NodeMenu(MenuType<?> type, Layout layout, int id, Inventory inventory, @Nullable Machine machine, Container upgrades,
                     Container area, @Nullable Container buffer, ContainerData data) {
        super(type, id);
        this.layout = layout;
        this.machine = machine;
        this.upgrades = upgrades;
        this.area = area;
        this.data = data;
        this.ghost = layout == Layout.BUS || layout == Layout.IMPORT || layout == Layout.EXPORT;
        boolean tall = layout == Layout.INTERFACE;
        this.upgradeX = 176 + 8;
        this.upgradeY = 30;
        this.areaX = 8;
        this.areaY = tall ? 62 : 30;
        this.bufferX = 8;
        this.bufferY = 30;
        for (int i = 0; i < UPGRADES; i++) {
            addSlot(new Slot(upgrades, i, upgradeX, upgradeY + i * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof UpgradeItem card && layout.takes(card.kind());
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        if (buffer != null) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(buffer, col, bufferX + col * 18, bufferY));
            }
        }
        for (int row = 0; row < Machine.MAX_ROWS; row++) {
            for (int col = 0; col < 9; col++) {
                int index = col + row * 9;
                final int rowIndex = row;
                addSlot(new Slot(area, index, areaX + col * 18, areaY + row * 18) {
                    @Override
                    public boolean isActive() {
                        return rowIndex <= data.get(ghostOrPattern());
                    }

                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return !ghost && isActive() && container.canPlaceItem(getContainerSlot(), stack);
                    }

                    @Override
                    public boolean mayPickup(Player player) {
                        return !ghost;
                    }

                    @Override
                    public int getMaxStackSize() {
                        return 1;
                    }
                });
            }
        }
        this.firstPlayerSlot = slots.size();
        int playerY = areaY + 5 * 18 + 14;
        playerSlots(inventory, 8, playerY);
        this.playerY = playerY;
        addDataSlots(data);
    }

    public final int playerY;

    private int ghostOrPattern() {
        return ghost ? ContainerDataIndex.FILTER : ContainerDataIndex.CAPACITY;
    }

    private static final class ContainerDataIndex {
        static final int CAPACITY = Machine.D_CAPACITY;
        static final int FILTER = Machine.D_FILTER;
    }

    public Layout layout() {
        return layout;
    }

    public boolean ghostArea() {
        return ghost;
    }

    public int priority() {
        return data.get(Machine.D_PRIORITY);
    }

    /** Rows of the pattern or filter area that are open. */
    public int openRows() {
        return 1 + data.get(ghostOrPattern());
    }

    public int areaStart() {
        return UPGRADES + (layout == Layout.INTERFACE ? 9 : 0);
    }

    /** Opens a machine's screen, on the server. */
    public static void open(Player player, Layout layout, Machine machine, Component title) {
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> server(layout, id, inv, machine), title));
    }

    public static NodeMenu server(Layout layout, int id, Inventory inv, Machine be) {
        return switch (layout) {
            case ASSEMBLER -> new NodeMenu(ModContent.ASSEMBLER_MENU.get(), layout, id, inv, be, be.upgrades, ((AssemblerMachine) be).patterns, null, be.menuData());
            case INTERFACE -> new NodeMenu(ModContent.INTERFACE_MENU.get(), layout, id, inv, be, be.upgrades, ((InterfaceMachine) be).patterns,
                    ((InterfaceMachine) be).buffer, be.menuData());
            case BUS -> new NodeMenu(ModContent.BUS_MENU.get(), layout, id, inv, be, be.upgrades, be.filter, null, be.menuData());
            case IMPORT -> new NodeMenu(ModContent.IMPORT_MENU.get(), layout, id, inv, be, be.upgrades, be.filter, null, be.menuData());
            case EXPORT -> new NodeMenu(ModContent.EXPORT_MENU.get(), layout, id, inv, be, be.upgrades, be.filter, null, be.menuData());
        };
    }

    public static NodeMenu client(Layout layout, int id, Inventory inv) {
        MenuType<?> type = switch (layout) {
            case ASSEMBLER -> ModContent.ASSEMBLER_MENU.get();
            case INTERFACE -> ModContent.INTERFACE_MENU.get();
            case BUS -> ModContent.BUS_MENU.get();
            case IMPORT -> ModContent.IMPORT_MENU.get();
            case EXPORT -> ModContent.EXPORT_MENU.get();
        };
        return new NodeMenu(type, layout, id, inv, null, new SimpleContainer(UPGRADES), new SimpleContainer(Machine.MAX_ROWS * 9),
                layout == Layout.INTERFACE ? new SimpleContainer(9) : null, new SimpleContainerData(3));
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == BTN_PRIORITY && machine instanceof BusMachine bus) {
            if (!player.level().isClientSide()) {
                bus.cyclePriority();
            }
            return true;
        }
        return false;
    }

    /** Ghost filter slots copy the held item (one of it) instead of taking it; clicking with an empty hand clears the slot. */
    @Override
    public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
        if (ghost && slotIndex >= areaStart() && slotIndex < areaStart() + Machine.MAX_ROWS * 9) {
            Slot slot = slots.get(slotIndex);
            if (slot.isActive()) {
                ItemStack carried = getCarried();
                area.setItem(slot.getContainerSlot(), carried.isEmpty() ? ItemStack.EMPTY : carried.copyWithCount(1));
            }
            return;
        }
        super.clicked(slotIndex, button, input, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < firstPlayerSlot) {
            if (!moveItemStackTo(stack, firstPlayerSlot, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.getItem() instanceof UpgradeItem) {
            if (!moveItemStackTo(stack, 0, UPGRADES, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!ghost && !moveItemStackTo(stack, UPGRADES, firstPlayerSlot, false)) {
            return ItemStack.EMPTY;
        } else if (ghost) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        if (machine == null) {
            return true;
        }
        Machine.Site site = machine.site();
        return !site.removed() && player.distanceToSqr(site.pos().getX() + 0.5, site.pos().getY() + 0.5, site.pos().getZ() + 0.5) <= 64.0;
    }
}
