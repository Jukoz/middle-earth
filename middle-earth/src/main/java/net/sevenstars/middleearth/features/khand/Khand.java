package net.sevenstars.middleearth.features.khand;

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
import net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME;

/** Khand's ruin props: old war-road dead (KhandRemains) and scattered arenite and stone rock piles (data only). */
public class Khand implements Feature {
    public static final KhandRemains KHAND_REMAINS = new KhandRemains(DefaultFeatureConfig.CODEC);

    @Override
    public void register() {
        Registry.register(Registries.FEATURE, MiddleEarth.id("khand_remains"), KHAND_REMAINS);
        var khand = BiomeSelectors.includeByKey(BiomeKeyRegistryME.KHAND, BiomeKeyRegistryME.KHAND_SCRUB, BiomeKeyRegistryME.KHAND_UPLANDS);
        BiomeModifications.addFeature(khand, GenerationStep.Feature.TOP_LAYER_MODIFICATION, placed("khand_remains"));
        BiomeModifications.addFeature(khand, GenerationStep.Feature.VEGETAL_DECORATION, placed("khand_rocks"));
    }

    private static RegistryKey<net.minecraft.world.gen.feature.PlacedFeature> placed(String name) {
        return RegistryKey.of(RegistryKeys.PLACED_FEATURE, MiddleEarth.id(name));
    }
}
