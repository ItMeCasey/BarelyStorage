package com.itmecasey.barelystorage.pipe;

import com.itmecasey.barelycore.api.pipe.PipeBox;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.machine.MachineKind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;

/** The block models of the pipe parts. */
public final class PartModels {
    /** The post between a pipe and any part. */
    public static final ResourceLocation MOUNT = of("mount");
    public static final ResourceLocation TERMINAL = of("terminal_items");
    static final PipeBox MOUNT_BOX = new PipeBox(5.6, 1.3, 5.6, 10.4, 5.4, 10.4);

    private PartModels() {
    }

    static ResourceLocation of(String name) {
        return ModContent.id("block/part/" + name);
    }

    public static List<ResourceLocation> all() {
        List<ResourceLocation> all = new ArrayList<>(List.of(MOUNT, TERMINAL));
        for (MachineKind kind : MachineKind.values()) {
            all.add(of(kind.model()));
        }
        return all;
    }
}
