package com.itmecasey.barelystorage.pipe;

import com.itmecasey.barelycore.api.look.BlockLook;
import com.itmecasey.barelycore.api.pipe.PipeBox;
import com.itmecasey.barelycore.api.pipe.SidePart;
import com.itmecasey.barelystorage.block.TerminalBlock;
import com.itmecasey.barelystorage.menu.TerminalMenus;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;

/** A terminal on one side of a pipe. */
public class TerminalPart extends SidePart {
    private final TerminalBlock.Kind kind;

    public TerminalPart(TerminalBlock.Kind kind) {
        this.kind = kind;
    }

    public TerminalBlock.Kind kind() {
        return kind;
    }

    @Override
    public List<BlockLook.Piece> look() {
        return List.of(BlockLook.Model.fromBottom(PartModels.MOUNT, side()), BlockLook.Model.fromNorth(PartModels.of(kind.model()), side()));
    }

    @Override
    public List<PipeBox> boxes() {
        return List.of(new PipeBox(1, 0.1, 1, 15, 5, 15));
    }

    @Override
    public boolean open(ServerPlayer player) {
        TerminalMenus.open(player, level(), pos(), kind);
        return true;
    }
}
