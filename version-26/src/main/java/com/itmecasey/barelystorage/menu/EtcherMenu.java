package com.itmecasey.barelystorage.menu;

import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.api.layout.UpgradeStripLayout;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.block.EtcherBlockEntity;
import com.itmecasey.barelystorage.block.EtcherSlots;
import com.itmecasey.barelystorage.version.MenuSlot;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** The menu of an Etcher: its cards, up to three ingredients, and the result. */
public class EtcherMenu extends StorageMenu {
    public static final int UPGRADES = NodeMenu.UPGRADES;
    public static final int WIDTH = NodeMenu.WIDTH;
    public static final int HEIGHT = 174;
    public static final UpgradeStripLayout STRIP = NodeMenu.STRIP;
    private static final int PLAYER = UPGRADES + EtcherSlots.OUT + 1;

    public static final int GIVES = 0;
    public static final int REDSTONE = 1;

    private static final int V_ENERGY = 0;
    private static final int V_MOST = 1;
    private static final int V_DONE = 2;
    private static final int V_TIME = 3;
    private static final int V_GIVES = 4;
    private static final int V_REDSTONE = 5;
    private static final int COUNT = 6;

    @Nullable
    private final EtcherBlockEntity etcher;
    private final Values values;

    private EtcherMenu(int id, Inventory inventory, @Nullable EtcherBlockEntity etcher, Container upgrades, Container slots) {
        super(ModContent.ETCHER_MENU.get(), id);
        this.etcher = etcher;
        this.values = etcher == null ? Values.client(COUNT) : Values.server(COUNT, index -> read(etcher, index));
        for (int i = 0; i < UPGRADES; i++) {
            Rect frame = STRIP.slot(i);
            addSlot(new MenuSlot(upgrades, i, frame.x() + 1, frame.y() + 1) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return EtcherBlockEntity.takes(stack);
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        for (int i = 0; i <= EtcherSlots.OUT; i++) {
            boolean out = i == EtcherSlots.OUT;
            addSlot(new MenuSlot(slots, i, out ? 117 : 31, out ? 37 : 19 + i * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return container.canPlaceItem(getContainerSlot(), stack);
                }
            });
        }
        playerSlots(inventory, 13, HEIGHT - 83);
        addDataSlots(values.data());
    }

    public static void open(Player player, EtcherBlockEntity etcher, Component title) {
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> server(id, inventory, etcher), title));
    }

    public static EtcherMenu server(int id, Inventory inventory, EtcherBlockEntity etcher) {
        return new EtcherMenu(id, inventory, etcher, etcher.upgrades, etcher.slots);
    }

    public static EtcherMenu client(int id, Inventory inventory) {
        return new EtcherMenu(id, inventory, null, new SimpleContainer(UPGRADES), new EtcherSlots());
    }

    private static int read(EtcherBlockEntity etcher, int index) {
        return switch (index) {
            case V_ENERGY -> etcher.battery.amount();
            case V_MOST -> etcher.battery.capacity();
            case V_DONE -> etcher.done();
            case V_TIME -> etcher.time();
            case V_GIVES -> etcher.gives() ? 1 : 0;
            default -> etcher.redstone();
        };
    }

    public int energy() {
        return values.get(V_ENERGY);
    }

    public int most() {
        return Math.max(1, values.get(V_MOST));
    }

    public int done() {
        return values.get(V_DONE);
    }

    public int time() {
        return values.get(V_TIME);
    }

    /** Whether it gives results to the blocks around it. */
    public boolean gives() {
        return values.get(V_GIVES) != 0;
    }

    public int redstone() {
        return values.get(V_REDSTONE);
    }

    /** The cards it takes. */
    public static List<ItemStack> cards() {
        return List.of(new ItemStack(ModContent.item("upgrade_speed")), new ItemStack(ModContent.item("upgrade_efficiency")));
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != GIVES && id != REDSTONE) {
            return false;
        }
        if (etcher != null) {
            if (id == GIVES) {
                etcher.setGives(!etcher.gives());
            } else {
                etcher.setRedstone(etcher.redstone() + 1);
            }
        }
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        boolean card = EtcherBlockEntity.takes(slots.get(index).getItem());
        return move(index, PLAYER, card ? 0 : UPGRADES, card ? UPGRADES : UPGRADES + EtcherSlots.OUT);
    }

    @Override
    public boolean stillValid(Player player) {
        return etcher == null || !etcher.isRemoved() && player.distanceToSqr(etcher.getBlockPos().getX() + 0.5, etcher.getBlockPos().getY() + 0.5,
                etcher.getBlockPos().getZ() + 0.5) <= 64.0;
    }
}
