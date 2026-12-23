package com.itmecasey.barelystorage.world;

import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.barelystorage.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** The {@link Monolith} as world generation of this Minecraft version. */
public final class MonolithFeature extends Feature<NoneFeatureConfiguration> {
    private MonolithFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    public static void register() {
        BarelyCoreRegistrations.register(ModContent.MODID, Registries.FEATURE, "monolith", id -> new MonolithFeature());
    }

    /** Places the feature from the data files at one position. */
    public static boolean place(ServerLevel level, RandomSource random, BlockPos at) {
        return level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE).getOrThrow(ResourceKey.create(Registries.CONFIGURED_FEATURE, ModContent.id("monolith"))).value()
                .place(level, level.getChunkSource().getGenerator(), random, at);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        return Monolith.build(context.level(), context.random(), context.origin());
    }
}
