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

/** Khand's world features: old war-road dead (KhandRemains), arenite and stone rock piles, and sandstone buttes on the uplands (KhandButte). */
public class Khand implements Feature {
    public static final KhandRemains KHAND_REMAINS = new KhandRemains(DefaultFeatureConfig.CODEC);
    public static final KhandButte KHAND_BUTTE = new KhandButte(DefaultFeatureConfig.CODEC);

    @Override
    public void register() {
        Registry.register(Registries.FEATURE, MiddleEarth.id("khand_remains"), KHAND_REMAINS);
        var khand = BiomeSelectors.includeByKey(BiomeKeyRegistryME.KHAND, BiomeKeyRegistryME.KHAND_SCRUB, BiomeKeyRegistryME.KHAND_UPLANDS,
                BiomeKeyRegistryME.KHAND_SALT_FLATS);
        BiomeModifications.addFeature(khand, GenerationStep.Feature.TOP_LAYER_MODIFICATION, placed("khand_remains"));
        BiomeModifications.addFeature(khand, GenerationStep.Feature.VEGETAL_DECORATION, placed("khand_rocks"));
        Registry.register(Registries.FEATURE, MiddleEarth.id("khand_butte"), KHAND_BUTTE);
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(BiomeKeyRegistryME.KHAND_UPLANDS),
                GenerationStep.Feature.LOCAL_MODIFICATIONS, placed("khand_butte"));
    }

    private static RegistryKey<net.minecraft.world.gen.feature.PlacedFeature> placed(String name) {
        return RegistryKey.of(RegistryKeys.PLACED_FEATURE, MiddleEarth.id(name));
    }
}
