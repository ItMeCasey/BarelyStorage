package com.itmecasey.barelystorage.world;

import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.barelystorage.ModContent;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** The {@link Monolith} as world generation of this Minecraft version. */
public record MonolithFeature() implements Feature {
    private static final MapCodec<MonolithFeature> CODEC = MapCodec.unit(MonolithFeature::new);

    public static void register() {
        BarelyCoreRegistrations.register(ModContent.MODID, Registries.FEATURE_TYPE, "monolith", id -> CODEC);
    }

    /** Places the feature from the data files at one position. */
    public static boolean place(ServerLevel level, RandomSource random, BlockPos at) {
        return level.registryAccess().lookupOrThrow(Registries.FEATURE).getOrThrow(ResourceKey.create(Registries.FEATURE, ModContent.id("monolith"))).value()
                .place(level, level.getChunkSource().getGenerator(), random, at);
    }

    @Override
    public MapCodec<MonolithFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        return Monolith.build(level, random, origin);
    }
}
