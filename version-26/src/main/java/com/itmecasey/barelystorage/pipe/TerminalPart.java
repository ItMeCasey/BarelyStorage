package com.itmecasey.barelystorage.pipe;

import com.itmecasey.barelycore.api.look.BlockLook;
import com.itmecasey.barelycore.api.pipe.PipeBox;
import com.itmecasey.barelycore.api.pipe.SidePart;
import com.itmecasey.barelystorage.menu.TerminalHost;
import com.itmecasey.barelystorage.menu.TerminalMenus;
import com.itmecasey.barelystorage.menu.TerminalTab;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** A terminal on one side of a pipe. Its modules give it more pages. */
public class TerminalPart extends SidePart implements TerminalHost {
    private final SimpleContainer modules = new SimpleContainer(TerminalTab.MODULES) {
        @Override
        public void setChanged() {
            super.setChanged();
            changed();
        }
    };
    private TerminalTab tab = TerminalTab.ITEMS;

    /** Puts a module in and opens its page first. */
    public TerminalPart with(TerminalTab page) {
        if (!page.in(modules)) {
            modules.addItem(page.moduleStack());
        }
        tab = page;
        return this;
    }

    @Override
    public SimpleContainer modules() {
        return modules;
    }

    @Override
    public TerminalTab tab() {
        return tab;
    }

    @Override
    public void setTab(TerminalTab tab) {
        if (this.tab != tab) {
            this.tab = tab;
            changed();
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return !removed() && player.distanceToSqr(Vec3.atCenterOf(pos())) <= 64.0;
    }

    @Override
    public List<BlockLook.Piece> look() {
        return List.of(BlockLook.Model.fromBottom(PartModels.MOUNT, side()), BlockLook.Model.fromNorth(PartModels.TERMINAL, side()));
    }

    @Override
    public List<PipeBox> boxes() {
        return List.of(new PipeBox(1, 0.1, 1, 15, 5, 15));
    }

    @Override
    public boolean open(ServerPlayer player) {
        TerminalMenus.open(player, this);
        return true;
    }

    @Override
    public void contents(Consumer<ItemStack> into) {
        for (int i = 0; i < modules.getContainerSize(); i++) {
            ItemStack module = modules.removeItemNoUpdate(i);
            if (!module.isEmpty()) {
                into.accept(module);
            }
        }
    }

    @Override
    public void save(ValueOutput output) {
        ContainerHelper.saveAllItems(output.child("modules"), modules.getItems());
        output.putInt("tab", tab.ordinal());
    }

    @Override
    public void load(ValueInput input) {
        modules.getItems().clear();
        ContainerHelper.loadAllItems(input.childOrEmpty("modules"), modules.getItems());
        tab = TerminalTab.at(input.getIntOr("tab", 0));
    }
}
