package net.sevenstars.middleearth.features.dunes;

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

/** The Harad desert's dune sand and layered dune rock (DuneSurface), the rare rock spire of its stone badlands, and its lost travellers (DesertRemains). */
public class Dunes implements Feature {
    public static final DuneRockFeature DUNE_SPIRE = new DuneRockFeature(DefaultFeatureConfig.CODEC);
    public static final DesertRemains DESERT_REMAINS = new DesertRemains(DefaultFeatureConfig.CODEC);

    @Override
    public void register() {
        Feature.load(DuneBlocks.class);
        Registry.register(Registries.FEATURE, MiddleEarth.id("dune_spire"), DUNE_SPIRE);
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(RegistryKey.of(RegistryKeys.BIOME, MiddleEarth.id("harad_stone_badlands"))),
                GenerationStep.Feature.LOCAL_MODIFICATIONS, RegistryKey.of(RegistryKeys.PLACED_FEATURE, MiddleEarth.id("dune_spire")));
        Registry.register(Registries.FEATURE, MiddleEarth.id("desert_remains"), DESERT_REMAINS);
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(RegistryKey.of(RegistryKeys.BIOME, MiddleEarth.id("harad_desert")),
                        RegistryKey.of(RegistryKeys.BIOME, MiddleEarth.id("harad_great_dunes"))),
                GenerationStep.Feature.TOP_LAYER_MODIFICATION, RegistryKey.of(RegistryKeys.PLACED_FEATURE, MiddleEarth.id("desert_remains")));
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(RegistryKey.of(RegistryKeys.BIOME, MiddleEarth.id("harad_stone_badlands"))),
                GenerationStep.Feature.TOP_LAYER_MODIFICATION, RegistryKey.of(RegistryKeys.PLACED_FEATURE, MiddleEarth.id("desert_remains_badlands")));
    }
}
