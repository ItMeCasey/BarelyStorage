package com.itmecasey.barelystorage.menu;

import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.barelystorage.Hardware;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.PowerModel;
import com.itmecasey.barelystorage.StorageNetwork;
import com.itmecasey.barelystorage.block.CraftingCoreBlockEntity;
import com.itmecasey.barelystorage.item.BladeItem;
import com.itmecasey.barelystorage.version.MenuSlot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** The Crafting Core: its blades, and what its network is crafting. */
public class CraftingCoreMenu extends StorageMenu implements QueueShower {
    public static final int WIDTH = 186;
    public static final int HEIGHT = 236;
    public static final int ONLINE = 0;
    public static final int DEPTH = 1;
    public static final int UPKEEP = 2;
    private static final int COUNT = 3;

    private final int[] now = new int[COUNT];
    private final Values values;
    @Nullable
    private final CraftingCoreBlockEntity core;
    private final Player owner;
    private int age;
    @Nullable
    private TerminalPackets.Queue queue;

    /** Client side. */
    public CraftingCoreMenu(int id, Inventory inventory) {
        this(id, inventory, null);
    }

    public CraftingCoreMenu(int id, Inventory inventory, @Nullable CraftingCoreBlockEntity core) {
        super(ModContent.CRAFTING_CORE_MENU.get(), id);
        this.core = core;
        this.owner = inventory.player;
        this.values = core == null ? Values.client(COUNT) : Values.server(COUNT, index -> now[index]);
        Container blades = core == null ? new SimpleContainer(CraftingCoreBlockEntity.BLADES) : core.blades;
        for (int i = 0; i < CraftingCoreBlockEntity.BLADES; i++) {
            addSlot(new MenuSlot(blades, i, 13 + i % 6 * 18, 19 + i / 6 * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof BladeItem;
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        playerSlots(inventory, 13, HEIGHT - 83);
        read();
        addDataSlots(values.data());
    }

    public int value(int index) {
        return values.get(index);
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

    private void read() {
        if (core == null || core.getLevel() == null) {
            return;
        }
        StorageNetwork net = StorageNetwork.find(core.getLevel(), core.getBlockPos());
        Hardware blades = core.hardware();
        now[ONLINE] = net.online() ? 1 : 0;
        now[DEPTH] = net.hardware().maxDepth();
        now[UPKEEP] = PowerModel.blades(blades.basicCores(), blades.ramBlades(), blades.quantumCores());
    }

    @Override
    public void broadcastChanges() {
        if (core != null && age++ % 10 == 0) {
            read();
            if (owner instanceof ServerPlayer player && player.connection != null) {
                BarelyCorePayloads.sendToPlayer(player, QueueView.of(containerId, StorageNetwork.find(core.getLevel(), core.getBlockPos()), -1));
            }
        }
        super.broadcastChanges();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return move(index, CraftingCoreBlockEntity.BLADES, 0, CraftingCoreBlockEntity.BLADES);
    }

    @Override
    public boolean stillValid(Player player) {
        return core == null || !core.isRemoved() && player.distanceToSqr(core.getBlockPos().getX() + 0.5, core.getBlockPos().getY() + 0.5, core.getBlockPos().getZ() + 0.5) <= 64.0;
    }
}
