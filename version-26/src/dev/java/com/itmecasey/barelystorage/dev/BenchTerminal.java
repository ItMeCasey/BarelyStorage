package com.itmecasey.barelystorage.dev;

import com.itmecasey.barelystorage.menu.TerminalHost;
import com.itmecasey.barelystorage.menu.TerminalMenu;
import com.itmecasey.barelystorage.menu.TerminalTab;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** The terminal part of {@link Benchmark}. */
final class BenchTerminal {
    private BenchTerminal() {
    }

    static void run(ServerLevel level, BlockPos at) {
        ServerPlayer player = new ServerPlayer(level.getServer(), level, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "bench"), ClientInformation.createDefault());
        SimpleContainer modules = new SimpleContainer(TerminalTab.MODULES);
        TerminalMenu menu = new TerminalMenu(1, player.getInventory(), new TerminalHost() {
            @Override
            public Level level() {
                return level;
            }

            @Override
            public BlockPos pos() {
                return at;
            }

            @Override
            public Container modules() {
                return modules;
            }

            @Override
            public TerminalTab tab() {
                return TerminalTab.ITEMS;
            }

            @Override
            public void setTab(TerminalTab tab) {
            }

            @Override
            public boolean stillValid(Player who) {
                return true;
            }
        });
        menu.sendTo(payload -> {
        });
        Benchmark.time("one tick of an open terminal", 100, i -> {
            Benchmark.tickWorld(level);
            menu.broadcastChanges();
        });
        menu.removed(player);
    }
}
