package com.itmecasey.barelystorage.client;

import com.itmecasey.barelycore.api.client.overlay.BlockOverlays;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.block.AssemblerBlockEntity;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

/** The item an Assembler is making, floating in its middle. */
final class AssemblerItem {
    private static final double RANGE = 32;

    private AssemblerItem() {
    }

    /** Called on the client when an Assembler shows something else, or is gone. */
    static void changed(AssemblerBlockEntity assembler) {
        if (!(assembler.getLevel() instanceof ClientLevel level)) {
            return;
        }
        BlockPos pos = assembler.getBlockPos();
        ResourceLocation id = ModContent.id("assembler/" + pos.asLong());
        ResourceLocation item = assembler.shownItem();
        if (item == null || assembler.isRemoved()) {
            BlockOverlays.remove(level, id);
            return;
        }
        List<BlockOverlays.Element> elements = List.of(new BlockOverlays.Item(item, .36, ItemDisplayContext.FIXED));
        BlockOverlays.put(level, id, new BlockOverlays.Definition(pos, null, Vec3.ZERO, RANGE, state -> state.is(ModContent.blocks().get("assembler")), (at, where) -> elements));
    }
}
