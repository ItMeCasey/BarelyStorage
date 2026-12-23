package com.itmecasey.barelystorage.client;

import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.barelystorage.menu.TerminalItems;
import com.itmecasey.barelystorage.menu.TerminalMenu;
import com.itmecasey.barelystorage.menu.TerminalPackets;
import com.itmecasey.barelystorage.menu.TerminalTab;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** What the recipe viewers' plus buttons do in a terminal: set the grid to the recipe's ingredients. */
public final class ViewerFill {
    private ViewerFill() {
    }

    /** Whether the terminal has a grid a recipe can be sent to. */
    public static boolean accepts(TerminalMenu menu) {
        return menu.has(TerminalTab.CRAFTING) || menu.has(TerminalTab.PATTERN);
    }

    private static boolean carries(Player player, ItemStack stack) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (ItemStack.isSameItem(player.getInventory().getItem(i), stack)) {
                return true;
            }
        }
        return false;
    }

    /** Picks which of the acceptable items to put in a slot: one you carry, else one the network has or can make, else the first. */
    public static ItemStack pick(List<ItemStack> candidates, TerminalMenu menu, Player player) {
        List<ItemStack> fits = candidates.stream().filter(stack -> !stack.isEmpty()).toList();
        for (ItemStack stack : fits) {
            if (carries(player, stack)) {
                return stack;
            }
        }
        ItemStack made = ItemStack.EMPTY;
        for (TerminalItems.Item item : menu.shown().present()) {
            for (ItemStack stack : fits) {
                if (ItemStack.isSameItem(item.stack, stack)) {
                    if (item.count > 0) {
                        return stack;
                    }
                    made = stack;
                }
            }
        }
        return !made.isEmpty() ? made : fits.isEmpty() ? ItemStack.EMPTY : fits.get(0);
    }

    /** Sends the nine grid choices to the server; an empty or missing one clears its slot. */
    public static void send(TerminalMenu menu, ItemStack[] grid) {
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < TerminalMenu.GRID; i++) {
            stacks.add(i < grid.length && grid[i] != null ? grid[i].copyWithCount(Math.min(1, grid[i].getCount())) : ItemStack.EMPTY);
        }
        BarelyCorePayloads.sendToServer(new TerminalPackets.Fill(menu.containerId, stacks, List.of()));
    }
}
