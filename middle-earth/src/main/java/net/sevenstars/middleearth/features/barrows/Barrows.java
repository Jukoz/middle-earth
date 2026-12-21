package net.sevenstars.middleearth.features.barrows;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.feature.Feature;

/** Standing stones on the crowns of the Barrow-downs. */
public class Barrows implements Feature {
    public static final BarrowStonesFeature STONES = new BarrowStonesFeature(DefaultFeatureConfig.CODEC);

    @Override
    public void register() {
        Registry.register(Registries.FEATURE, MiddleEarth.id("barrow_stones"), STONES);
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(RegistryKey.of(RegistryKeys.BIOME, MiddleEarth.id("barrow_downs"))),
                GenerationStep.Feature.SURFACE_STRUCTURES, RegistryKey.of(RegistryKeys.PLACED_FEATURE, MiddleEarth.id("barrow_stones")));
    }
}
