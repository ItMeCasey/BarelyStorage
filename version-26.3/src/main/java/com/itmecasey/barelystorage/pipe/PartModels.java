package com.itmecasey.barelystorage.pipe;

import com.itmecasey.barelycore.api.pipe.PipeBox;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.block.TerminalBlock;
import com.itmecasey.barelystorage.machine.MachineKind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.Identifier;

/** The block models of the pipe parts. */
public final class PartModels {
    /** The post between a pipe and any part. */
    public static final Identifier MOUNT = of("mount");
    static final PipeBox MOUNT_BOX = new PipeBox(5.6, 1.3, 5.6, 10.4, 5.4, 10.4);

    private PartModels() {
    }

    static Identifier of(String name) {
        return ModContent.id("block/part/" + name);
    }

    public static List<Identifier> all() {
        List<Identifier> all = new ArrayList<>(List.of(MOUNT));
        for (MachineKind kind : MachineKind.values()) {
            all.add(of(kind.model()));
        }
        for (TerminalBlock.Kind kind : TerminalBlock.Kind.values()) {
            all.add(of(kind.model()));
        }
        return all;
    }
}
