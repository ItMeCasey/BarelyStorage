package com.itmecasey.barelystorage.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.BaseEntityBlock;

/** A block of ours with a block entity. */
public abstract class MachineBlock extends BaseEntityBlock {
    protected MachineBlock(Properties properties) {
        super(properties);
    }

    /** Asked for by Minecraft before 26.3, so it cannot be marked as an override. */
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return MapCodec.unit(this);
    }
}
