package com.itmecasey.barelystorage.menu;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;

/** Opens terminals. */
public final class TerminalMenus {
    private TerminalMenus() {
    }

    public static void open(ServerPlayer player, TerminalHost host) {
        TerminalTab tab = host.tab().in(host.modules()) ? host.tab() : TerminalTab.ITEMS;
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new TerminalMenu(id, inventory, host), tab.title()));
    }
}
