package com.itmecasey.barelystorage.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** What a terminal's screen is opened from. */
public interface TerminalHost {
    Level level();

    /** A block of the network it shows. */
    BlockPos pos();

    Container modules();

    /** Whether its modules cannot be changed. */
    default boolean fixed() {
        return false;
    }

    /** The page that was open last. */
    TerminalTab tab();

    void setTab(TerminalTab tab);

    boolean stillValid(Player player);
}
