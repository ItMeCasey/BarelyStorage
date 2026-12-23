package com.itmecasey.barelystorage.menu;

import com.itmecasey.barelystorage.block.TerminalBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/** Opens terminals. */
public final class TerminalMenus {
    private TerminalMenus() {
    }

    public static void open(ServerPlayer player, TerminalHost host) {
        TerminalTab tab = host.tab().in(host.modules()) ? host.tab() : TerminalTab.ITEMS;
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new TerminalMenu(id, inventory, host), tab.title()));
    }

    /** A terminal of an older version that is still a block. */
    public static void open(ServerPlayer player, Level level, BlockPos pos, TerminalTab tab) {
        SimpleContainer modules = new SimpleContainer(TerminalTab.MODULES);
        if (tab != TerminalTab.ITEMS) {
            modules.setItem(0, tab.moduleStack());
        }
        open(player, new Old(level, pos, modules, tab, level.getBlockState(pos).getBlock()));
    }

    private static final class Old implements TerminalHost {
        private final Level level;
        private final BlockPos pos;
        private final Container modules;
        private final Block block;
        private TerminalTab tab;

        Old(Level level, BlockPos pos, Container modules, TerminalTab tab, Block block) {
            this.level = level;
            this.pos = pos;
            this.modules = modules;
            this.tab = tab;
            this.block = block;
        }

        @Override
        public Level level() {
            return level;
        }

        @Override
        public BlockPos pos() {
            return pos;
        }

        @Override
        public Container modules() {
            return modules;
        }

        @Override
        public boolean fixed() {
            return true;
        }

        @Override
        public TerminalTab tab() {
            return tab;
        }

        @Override
        public void setTab(TerminalTab tab) {
            this.tab = tab;
        }

        @Override
        public boolean stillValid(Player player) {
            return block instanceof TerminalBlock && level.getBlockState(pos).is(block) && player.distanceToSqr(Vec3.atCenterOf(pos)) <= 64.0;
        }
    }
}
