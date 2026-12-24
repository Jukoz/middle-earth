package net.sevenstars.middleearth.features.wildlife;

import net.fabricmc.fabric.api.biome.v1.BiomeModification;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.GenerationStep;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.List;

import static net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME.*;

/**
 * Where the East's wild plants grow. One modification adds them in this fixed order, so any
 * two of them keep the same order in every biome and the feature-order check stays happy. Riverside and shore plants
 * only take spots next to water (their configured features in worldgen/configured_feature/east/).
 */
public class EastFlora {
    private record Patch(String feature, List<RegistryKey<Biome>> biomes) {}

    private static final List<Patch> PATCHES = List.of(
        new Patch("feather_grass", List.of(RHUN, RHUN_FIELD, EASTERN_RHOVANION, SOUTHEAST_RHOVANION, KHAND, KHAND_UPLANDS)),
        new Patch("wormwood", List.of(RHUN, SOUTHEAST_RHOVANION, SOUTHEAST_RHOVANION_FIELD, BROWN_LANDS, DORWINION_HILLS, KHAND, KHAND_SCRUB,
                KHAND_UPLANDS)),
        new Patch("red_steppe_tulip", List.of(RHUN, RHUN_FIELD, SOUTHEAST_RHOVANION_FIELD, KHAND)),
        new Patch("yellow_steppe_tulip", List.of(RHUN, RHUN_FIELD, SOUTHEAST_RHOVANION_FIELD, KHAND)),
        new Patch("steppe_peony", List.of(RHUN, DORWINION_HILLS, KHAND)),
        new Patch("pasque_flower", List.of(DORWINION_HILLS, EASTERN_RHOVANION, SOUTHEAST_RHOVANION)),
        new Patch("gladden", List.of(ANDUIN_VALES, LONG_LAKE_SHORES, DALE_RIVERSIDE, RIVER_RUNNING)),
        new Patch("meadowsweet", List.of(ANDUIN_VALES, DALE_MEADOW)),
        new Patch("purple_loosestrife", List.of(ANDUIN_VALES, DALE_RIVERSIDE, LONG_LAKE_SHORES, RIVER_RUNNING, EASTERN_RHOVANION,
                SOUTHEAST_RHOVANION, EAST_BIGHT)),
        new Patch("fireweed", List.of(EAST_BIGHT, LONELY_MOUNTAIN_FOOTHILLS)),
        new Patch("dog_rose_bush", List.of(DORWINION, DALE, DALE_MEADOW, ANDUIN_VALES)),
        new Patch("samphire", List.of(SEA_OF_RHUN, RHUN)),
        new Patch("sea_buckthorn_bush", List.of(SEA_OF_RHUN, RIVER_RUNNING, RHUN, KHAND_GROVES)),
        new Patch("salt_pan_samphire", List.of(KHAND_SALT_FLATS)),
        new Patch("shore_lavender", List.of(SEA_OF_RHUN))
    );

    @SuppressWarnings("unchecked")
    static void register() {
        BiomeModification flora = BiomeModifications.create(MiddleEarth.id("east_flora"));
        for (Patch patch : PATCHES) {
            var key = RegistryKey.of(RegistryKeys.PLACED_FEATURE, MiddleEarth.id("east/" + patch.feature()));
            flora.add(ModificationPhase.ADDITIONS, BiomeSelectors.includeByKey(patch.biomes().toArray(RegistryKey[]::new)),
                    ctx -> ctx.getGenerationSettings().addFeature(GenerationStep.Feature.VEGETAL_DECORATION, key));
        }
    }
}
