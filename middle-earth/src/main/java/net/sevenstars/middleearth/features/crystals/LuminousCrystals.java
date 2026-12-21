package net.sevenstars.middleearth.features.crystals;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.feature.Feature;

/**
 * Luminous crystals: the glowing crystal of the Izheraban caves, grown as outcrops on cave floors and ceilings.
 * Its shards make the Crystal Mirror, Light Concentrator, Crystal Lamp and Crystal Brazier.
 */
public class LuminousCrystals implements Feature {
    public static final LuminousOutcropFeature OUTCROP = new LuminousOutcropFeature(DefaultFeatureConfig.CODEC);

    @Override
    public void register() {
        Feature.load(LuminousBlocks.class);
        Registry.register(Registries.FEATURE, MiddleEarth.id("luminous_outcrop"), OUTCROP);
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(RegistryKey.of(RegistryKeys.BIOME, MiddleEarth.id("izheraban_cave"))),
                GenerationStep.Feature.UNDERGROUND_DECORATION, RegistryKey.of(RegistryKeys.PLACED_FEATURE, MiddleEarth.id("luminous_outcrop")));
        // small crystal grottos in the deep dark
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(RegistryKey.of(RegistryKeys.BIOME, MiddleEarth.id("nameless_deeps")),
                        RegistryKey.of(RegistryKeys.BIOME, MiddleEarth.id("gnawed_tunnels")), RegistryKey.of(RegistryKeys.BIOME, MiddleEarth.id("glowworm_grotto"))),
                GenerationStep.Feature.UNDERGROUND_DECORATION, RegistryKey.of(RegistryKeys.PLACED_FEATURE, MiddleEarth.id("luminous_outcrop_deep")));
    }
}
