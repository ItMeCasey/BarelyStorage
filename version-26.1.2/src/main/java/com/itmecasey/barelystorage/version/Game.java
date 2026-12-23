package com.itmecasey.barelystorage.version;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.PushReaction;

/** What this Minecraft version calls differently. Every version folder has this class with the same names. */
public final class Game {
    public static final SoundType METAL = SoundType.METAL;
    public static final SoundType DEEPSLATE = SoundType.DEEPSLATE;
    public static final SoundType CRYSTAL = SoundType.AMETHYST_CLUSTER;
    /** A piston breaks the block and it drops. */
    public static final PushReaction POPPED = PushReaction.DESTROY;

    private Game() {
    }

    /** A full block of still water. */
    public static FluidState water() {
        return Fluids.WATER.getSource(false);
    }
}
