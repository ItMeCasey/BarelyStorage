package com.itmecasey.barelystorage.version;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.PushReaction;

/** What this Minecraft version calls differently. Every version folder has this class with the same names. */
public final class Game {
    public static final ResourceKey<BlockSoundSet> METAL = BlockSoundSets.METAL;
    public static final ResourceKey<BlockSoundSet> DEEPSLATE = BlockSoundSets.DEEPSLATE;
    public static final ResourceKey<BlockSoundSet> CRYSTAL = BlockSoundSets.AMETHYST_CLUSTER;
    /** A piston breaks the block and it drops. */
    public static final PushReaction POPPED = PushReaction.POPPED;

    private Game() {
    }

    /** A full block of still water. */
    public static FluidState water() {
        return Fluids.WATER.getSource();
    }
}
