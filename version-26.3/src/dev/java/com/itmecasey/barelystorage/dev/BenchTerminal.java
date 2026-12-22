package com.itmecasey.barelystorage.dev;

import com.itmecasey.barelystorage.menu.TerminalMenu;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** The terminal part of {@link Benchmark}. */
final class BenchTerminal {
    private BenchTerminal() {
    }

    static void run(ServerLevel level, BlockPos at) {
        ServerPlayer player = new ServerPlayer(level.getServer(), level, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "bench"), ClientInformation.createDefault());
        TerminalMenu menu = new TerminalMenu(TerminalMenu.Kind.STORAGE, 9, 1, player.getInventory(), level, at);
        Benchmark.time("one tick of an open terminal", 100, i -> {
            Benchmark.tickWorld(level);
            menu.broadcastChanges();
        });
    }
}
