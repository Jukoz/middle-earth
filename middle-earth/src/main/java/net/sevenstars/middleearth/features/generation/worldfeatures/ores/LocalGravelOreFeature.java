package net.sevenstars.middleearth.features.generation.worldfeatures.ores;

import com.mojang.serialization.Codec;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.gen.feature.OreFeatureConfig;
import net.minecraft.world.gen.feature.util.FeatureContext;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedBiomePool;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedCustomBiome;
import net.sevenstars.middleearth.features.generation.chunkgen.LocalGravel;
import net.sevenstars.middleearth.features.generation.chunkgen.map.MiddleEarthHeightMap;

import java.util.Optional;

/** A gravel patch that is all one gravel: the one of the rock under its centre. */
public class LocalGravelOreFeature extends FastOreFeature {
    public LocalGravelOreFeature(Codec<OreFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean generate(FeatureContext<OreFeatureConfig> context) {
        OreFeatureConfig config = context.getConfig();
        if (config.targets.isEmpty() || !config.targets.getFirst().state.isOf(Blocks.GRAVEL)) return super.generate(context);
        BlockPos origin = context.getOrigin();
        MapBasedCustomBiome biome = MapBasedBiomePool.getBiome(context.getWorld().getBiome(origin), origin.getX(), origin.getZ());
        if (biome == null || biome.getBiome() == null) return super.generate(context);
        Block gravel = LocalGravel.at(origin.getX(), origin.getZ(), context.getWorld().getSeed(),
                biome.getBiome().getBlocksLayering(), MiddleEarthHeightMap.getHeight(origin.getX(), origin.getZ()));
        if (gravel == Blocks.GRAVEL) return super.generate(context);
        OreFeatureConfig local = new OreFeatureConfig(config.targets.getFirst().target, gravel.getDefaultState(), config.size, config.discardOnAirChance);
        return super.generate(new FeatureContext<>(Optional.empty(), context.getWorld(), context.getGenerator(), context.getRandom(), origin, local));
    }
}
