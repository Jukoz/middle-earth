package net.sevenstars.middleearth.features.wildlife;

import net.fabricmc.fabric.api.biome.v1.BiomeModificationContext;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.SpawnSettings;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.OceanPlacedFeatures;
import net.minecraft.world.gen.feature.PlacedFeature;
import net.minecraft.world.gen.feature.VegetationPlacedFeatures;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.entity.EntitiesME;
import net.sevenstars.middleearth.features.generation.worldfeatures.ores.OrePlacedFeatureRegistryME;
import net.sevenstars.middleearth.features.generation.worldfeatures.vegetation.VegetationPlacedFeatureRegistryME;
import net.sevenstars.of_beasts_and_wild_things.entity.EntitiesWT;

import java.util.List;
import java.util.Map;

import static net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME.*;

/**
 * East flora and fauna, layered on the datagen'd biomes at load so the shared biome files stay untouched.
 * Brown Lands plants use their own placed features (worldgen/placed_feature/east/): re-adding a placed feature that other
 * biomes already list would put it out of their order and trip the feature-order cycle check.
 */
public class EastWildlife {
    private record Spawn(EntityType<?> type, int weight, int min, int max) {}
    private record Fauna(float chance, List<Spawn> added) {}

    private static final Spawn RABBITS = new Spawn(EntityType.RABBIT, 6, 2, 3), FOXES = new Spawn(EntityType.FOX, 3, 1, 2),
        FEW_FOXES = new Spawn(EntityType.FOX, 2, 1, 2), DEER = new Spawn(EntitiesWT.DEER, 10, 1, 4),
        WOLVES = new Spawn(EntityType.WOLF, 2, 1, 3), PACKS = new Spawn(EntityType.WOLF, 3, 1, 3), LONE_WOLVES = new Spawn(EntityType.WOLF, 1, 1, 3);

    /*
     * Creature chance per biome (vanilla default 0.1) = 0.1 x new total weight / old total weight, so whatever already lived
     * there spawns as often as before and only the livestock's share disappears. Old totals: plains mobs 46, +cats 51,
     * +deer 56, farm animals with nordic mobs 46, Anduin vales 56, Dale forest 53, Brown Lands frogs and snails 18.
     */
    private static final Map<RegistryKey<Biome>, Fauna> FAUNA = Map.ofEntries(
        Map.entry(RHUN, new Fauna(0.035F, List.of(RABBITS, FOXES, LONE_WOLVES))),
        Map.entry(RHUN_FIELD, new Fauna(0.025F, List.of(FOXES))),                    // its rabbits were already there
        Map.entry(RHUN_FOREST, new Fauna(0.038F, List.of(PACKS, FEW_FOXES))),
        Map.entry(RHUN_HIDDEN_BLOSSOM, new Fauna(0.02F, List.of())),
        Map.entry(DORWINION, new Fauna(0.033F, List.of(RABBITS, FOXES))),
        Map.entry(DORWINION_LAVENDER_FIELD, new Fauna(0.033F, List.of(RABBITS, FOXES))),
        Map.entry(EASTERN_RHOVANION, new Fauna(0.033F, List.of(RABBITS, FOXES))),
        Map.entry(EASTERN_RHOVANION_FOREST, new Fauna(0.039F, List.of(DEER, FEW_FOXES))),
        Map.entry(EAST_BIGHT, new Fauna(0.033F, List.of(RABBITS, FOXES))),
        Map.entry(SOUTHEAST_RHOVANION, new Fauna(0.033F, List.of(RABBITS, FOXES))),
        Map.entry(SOUTHEAST_RHOVANION_FIELD, new Fauna(0.033F, List.of(RABBITS, FOXES))),
        Map.entry(ANDUIN_VALES, new Fauna(0.032F, List.of(FEW_FOXES))),
        Map.entry(DARK_ANDUIN_VALES, new Fauna(0.032F, List.of(FEW_FOXES))),
        Map.entry(DALE, new Fauna(0.039F, List.of(RABBITS, FOXES))),
        Map.entry(DALE_RIVERSIDE, new Fauna(0.039F, List.of(RABBITS, FOXES))),
        Map.entry(DALE_MEADOW, new Fauna(0.033F, List.of(RABBITS, FOXES))),
        Map.entry(DALE_CITY, new Fauna(0.022F, List.of())),
        Map.entry(DALE_FOREST, new Fauna(0.025F, List.of())),
        Map.entry(IRON_HILLS_PLAINS, new Fauna(0.017F, List.of(WOLVES))),
        Map.entry(NORTHERN_RHOVANION_FOREST, new Fauna(0.039F, List.of(DEER, WOLVES))),
        Map.entry(NORTHERN_RHOVANION_HILLS, new Fauna(0.017F, List.of(WOLVES))),
        Map.entry(IRON_FOOTHILLS, new Fauna(0.013F, List.of())),
        Map.entry(BROWN_LANDS, new Fauna(0.017F, List.of(new Spawn(EntityType.RABBIT, 2, 1, 2), new Spawn(EntitiesME.WARG, 1, 1, 3)))),
        // lakes and the Anduin had no land animals at all, so swans are all that spawn on their shores
        Map.entry(SEA_OF_RHUN, new Fauna(0.03F, List.of(new Spawn(EntitiesWT.SWAN, 5, 1, 3)))),
        Map.entry(LONG_LAKE, new Fauna(0.03F, List.of(new Spawn(EntitiesWT.SWAN, 5, 1, 3)))),
        Map.entry(LONG_LAKE_SHORES, new Fauna(0.03F, List.of(new Spawn(EntitiesWT.SWAN, 5, 1, 3)))),
        Map.entry(GREAT_RIVER, new Fauna(0.03F, List.of(new Spawn(EntitiesWT.SWAN, 5, 1, 3)))));

    @SuppressWarnings("unchecked")
    private static final RegistryKey<Biome>[] LIVESTOCK_FREE = new RegistryKey[]{
        RHUN, RHUN_FIELD, RHUN_FOREST, RHUN_HIDDEN_BLOSSOM, DORWINION, DORWINION_LAVENDER_FIELD,
        EASTERN_RHOVANION, EASTERN_RHOVANION_FOREST, EAST_BIGHT, SOUTHEAST_RHOVANION, SOUTHEAST_RHOVANION_FIELD,
        ANDUIN_VALES, DARK_ANDUIN_VALES, DALE, DALE_MEADOW, DALE_FOREST, DALE_RIVERSIDE, DALE_CITY,
        IRON_HILLS_PLAINS, NORTHERN_RHOVANION_FOREST, NORTHERN_RHOVANION_HILLS, IRON_FOOTHILLS};

    @SuppressWarnings("unchecked")
    private static final RegistryKey<Biome>[] NO_NEW_WORLD_CROPS = new RegistryKey[]{
        RHUN, RHUN_FIELD, RHUN_FOREST, RHUN_HIDDEN_BLOSSOM, SEA_OF_RHUN,
        EASTERN_RHOVANION, EASTERN_RHOVANION_FOREST, EAST_BIGHT, SOUTHEAST_RHOVANION, SOUTHEAST_RHOVANION_FIELD,
        ANDUIN_VALES, ANDUIN_VALES_FOREST, DARK_ANDUIN_VALES, DALE, DALE_MEADOW, DALE_FOREST, DALE_RIVERSIDE, DALE_CITY,
        LONG_LAKE, LONG_LAKE_SHORES, RIVER_RUNNING};

    @SuppressWarnings("unchecked")
    private static final RegistryKey<Biome>[] EASTERN_LAKES = new RegistryKey[]{SEA_OF_RHUN, LONG_LAKE, LONG_LAKE_SHORES};

    @SuppressWarnings("unchecked")
    private static final RegistryKey<PlacedFeature>[] MORDOR_LOOK = new RegistryKey[]{
        VegetationPlacedFeatureRegistryME.PATCH_GRIM_GRASS, VegetationPlacedFeatureRegistryME.PATCH_COMMON_SCORCHED_GRASS,
        VegetationPlacedFeatureRegistryME.PATCH_COMMON_SCORCHED_TUFT, VegetationPlacedFeatureRegistryME.PATCH_COMMON_SCORCHED_SHRUB,
        VegetationPlacedFeatureRegistryME.PATCH_COMMON_TOUGH_BERRY_BUSH, VegetationPlacedFeatureRegistryME.PATCH_MORDOR_BRAMBLES,
        VegetationPlacedFeatureRegistryME.WATER_DELTA, OrePlacedFeatureRegistryME.ASH_BLOCK_ORE,
        OrePlacedFeatureRegistryME.ASHEN_DIRT_ORE, OrePlacedFeatureRegistryME.MIRE_ORE, OrePlacedFeatureRegistryME.MUD_ORE};

    // added in this order, the only place they are used
    private static final String[] BROWN_LANDS_PLANTS = {"east/brown_lands_coarse_dirt", "east/brown_lands_dry_dirt",
        "east/brown_lands_dry_grass", "east/brown_lands_dead_heather", "east/brown_lands_shriveled_shrub", "east/brown_lands_small_dry_shrub"};

    public static void register() {
        var east = BiomeModifications.create(MiddleEarth.id("east_wildlife"));

        east.add(ModificationPhase.REMOVALS, BiomeSelectors.includeByKey(LIVESTOCK_FREE), ctx -> {
            BiomeModificationContext.SpawnSettingsContext spawns = ctx.getSpawnSettings();
            spawns.removeSpawnsOfEntityType(EntityType.SHEEP);
            spawns.removeSpawnsOfEntityType(EntityType.PIG);
            spawns.removeSpawnsOfEntityType(EntityType.CHICKEN);
            spawns.removeSpawnsOfEntityType(EntityType.COW);
        });
        east.add(ModificationPhase.REMOVALS, BiomeSelectors.includeByKey(NO_NEW_WORLD_CROPS), ctx -> {
            ctx.getGenerationSettings().removeFeature(VegetationPlacedFeatureRegistryME.PATCH_WILD_BELL_PEPPER);
            ctx.getGenerationSettings().removeFeature(VegetationPlacedFeatures.PATCH_PUMPKIN);
        });
        east.add(ModificationPhase.REMOVALS, BiomeSelectors.includeByKey(EASTERN_LAKES),
            ctx -> ctx.getGenerationSettings().removeFeature(OceanPlacedFeatures.KELP_COLD));
        east.add(ModificationPhase.REMOVALS, BiomeSelectors.includeByKey(BROWN_LANDS), ctx -> {
            for (RegistryKey<PlacedFeature> feature : MORDOR_LOOK) ctx.getGenerationSettings().removeFeature(feature);
            ctx.getSpawnSettings().removeSpawnsOfEntityType(EntityType.FROG);
            ctx.getSpawnSettings().removeSpawnsOfEntityType(EntitiesWT.SNAIL);
        });

        FAUNA.forEach((biome, fauna) -> east.add(ModificationPhase.ADDITIONS, BiomeSelectors.includeByKey(biome), ctx -> {
            ctx.getSpawnSettings().setCreatureSpawnProbability(fauna.chance());
            for (Spawn spawn : fauna.added())
                ctx.getSpawnSettings().addSpawn(SpawnGroup.CREATURE, new SpawnSettings.SpawnEntry(spawn.type(), spawn.min(), spawn.max()), spawn.weight());
        }));
        east.add(ModificationPhase.ADDITIONS, BiomeSelectors.includeByKey(BROWN_LANDS), ctx -> {
            for (String plant : BROWN_LANDS_PLANTS)
                ctx.getGenerationSettings().addFeature(GenerationStep.Feature.VEGETAL_DECORATION, RegistryKey.of(RegistryKeys.PLACED_FEATURE, MiddleEarth.id(plant)));
        });
    }
}
