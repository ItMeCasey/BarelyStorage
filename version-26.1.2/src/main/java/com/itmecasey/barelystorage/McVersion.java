package com.itmecasey.barelystorage;

import net.minecraft.world.level.material.PushReaction;

/** Names that differ between Minecraft versions. */
public final class McVersion {
    /** A piston breaks the block and it drops. */
    public static final PushReaction POPPED = PushReaction.DESTROY;

    private McVersion() {
    }
}
