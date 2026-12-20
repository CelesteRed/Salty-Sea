package com.celestered.saltysea.world;

import com.celestered.saltysea.SaltySeaConfig;
import com.mojang.serialization.Codec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Runs once per chunk at the very end of decoration ({@code top_layer_modification}), after kelp, coral,
 * structures and frozen-ocean ice are placed, and salts the chunk's sea and deep water.
 * Writes only inside its own chunk, with no ticks or neighbour updates, so it is safe with parallel worldgen.
 */
public class SalinateFeature extends Feature<NoneFeatureConfiguration> {

    public SalinateFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (!SaltySeaConfig.WORLDGEN_ENABLED.get()) {
            return false;
        }
        WorldGenLevel level = context.level();
        ResourceKey<Level> dimension = level.getLevel().dimension();
        boolean ocean = SaltySeaConfig.isOceanDimension(dimension);
        boolean deep = SaltySeaConfig.DEEP_ENABLED.get() && SaltySeaConfig.isDeepDimension(dimension);
        if (!ocean && !deep) {
            return false;
        }
        ChunkAccess chunk = level.getChunk(context.origin());
        Salinator.Settings settings = new Salinator.Settings(
                context.chunkGenerator().getSeaLevel(), ocean, deep, SaltySeaConfig.DEEP_SALT_Y.get(),
                1, SaltySeaConfig.FLOOD_FILL_COAST.get(), SaltySeaConfig.freshZones());
        boolean changed = Salinator.salt(chunk, settings, (pos, state) -> level.setBlock(pos, state, 2)).changed() > 0;
        // Done: the chunk carries this into the world, so it is never converted again when it loads.
        chunk.setData(com.celestered.saltysea.registry.SaltyContent.SALTED, Salinator.RULE_VERSION);
        return changed;
    }
}
