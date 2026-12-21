package net.sevenstars.middleearth.features.generation.worldfeatures.ores;

import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.generation.worldfeatures.underground.CavesConfiguredFeatureRegistryME;
import net.minecraft.fluid.Fluids;
import net.minecraft.registry.Registerable;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import net.minecraft.world.gen.YOffset;
import net.minecraft.world.gen.blockpredicate.BlockPredicate;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.MiscConfiguredFeatures;
import net.minecraft.world.gen.feature.PlacedFeature;
import net.minecraft.world.gen.feature.PlacedFeatures;
import net.minecraft.world.gen.heightprovider.TrapezoidHeightProvider;
import net.minecraft.world.gen.placementmodifier.*;

public class OrePlacedFeatureRegistryME {
    public static final RegistryKey<PlacedFeature> ANDESITE_ORE = registerKey("andesite_ore");
    public static final RegistryKey<PlacedFeature> ASH_BLOCK_ORE = registerKey("ash_block_ore");
    public static final RegistryKey<PlacedFeature> ASHEN_DIRT_ORE = registerKey("ashen_dirt_ore");
    public static final RegistryKey<PlacedFeature> ASHEN_STONE_DIRT_ORE = registerKey("ashen_dirt_stone_ore");
    public static final RegistryKey<PlacedFeature> ASHEN_STONE_DIRT_COMMON_ORE = registerKey("ashen_dirt_stone_common_ore");
    public static final RegistryKey<PlacedFeature> ASHEN_GRAVEL = registerKey("ashen_gravel");
    public static final RegistryKey<PlacedFeature> ASHEN_SAND = registerKey("ashen_sand");
    public static final RegistryKey<PlacedFeature> ASHEN_GRAVEL_DIRT = registerKey("ashen_gravel_dirt");
    public static final RegistryKey<PlacedFeature> ASHEN_GRAVEL_SAND = registerKey("ashen_gravel_sand");
    public static final RegistryKey<PlacedFeature> ASHEN_STONE_GRAVEL = registerKey("ashen_stone_gravel");
    public static final RegistryKey<PlacedFeature> ASHEN_STONE_SAND = registerKey("ashen_stone_sand");
    public static final RegistryKey<PlacedFeature> BASALT_ORE = registerKey("basalt_ore");
    public static final RegistryKey<PlacedFeature> SMOOTH_BASALT_ORE = registerKey("smooth_basalt_ore");
    public static final RegistryKey<PlacedFeature> BLACK_SAND_ORE = registerKey("black_sand_ore");
    public static final RegistryKey<PlacedFeature> BLUE_TUFF_ORE = registerKey("blue_tuff_ore");
    public static final RegistryKey<PlacedFeature> CALCITE_ORE = registerKey("calcite_ore");
    public static final RegistryKey<PlacedFeature> RARE_CALCITE_ORE = registerKey("rare_calcite_ore");
    public static final RegistryKey<PlacedFeature> COARSE_DIRT_ORE = registerKey("coarse_dirt_ore");
    public static final RegistryKey<PlacedFeature> COARSE_LOAM_ORE = registerKey("coarse_loam_ore");
    public static final RegistryKey<PlacedFeature> FOREST_COARSE_LOAM_ORE = registerKey("forest_coarse_loam_ore");
    public static final RegistryKey<PlacedFeature> COARSE_CHALKSOIL_ORE = registerKey("coarse_chalksoil_ore");
    public static final RegistryKey<PlacedFeature> COARSE_PEAT_ORE = registerKey("coarse_peat_ore");
    public static final RegistryKey<PlacedFeature> COARSE_SILT_ORE = registerKey("coarse_silt_ore");
    public static final RegistryKey<PlacedFeature> CORRUPTED_MOSS_DISK = registerKey("corrupted_moss_disk");
    public static final RegistryKey<PlacedFeature> DIORITE_ORE = registerKey("diorite_ore");
    public static final RegistryKey<PlacedFeature> DIRT_TO_GRASS_ORE = registerKey("dirt_to_grass_ore");
    public static final RegistryKey<PlacedFeature> ROOTED_DIRT_ORE = registerKey("rooted_dirt_ore");
    public static final RegistryKey<PlacedFeature> GRASSY_DIRT_ORE = registerKey("grassy_dirt_ore");
    public static final RegistryKey<PlacedFeature> GRASSY_CHALKSOIL_ORE = registerKey("grassy_chalksoil_ore");
    public static final RegistryKey<PlacedFeature> GRASSY_LOAM_ORE = registerKey("grassy_loam_ore");
    public static final RegistryKey<PlacedFeature> GRASSY_PEAT_ORE = registerKey("grassy_peat_ore");
    public static final RegistryKey<PlacedFeature> GRASSY_SILT_ORE = registerKey("grassy_silt_ore");
    public static final RegistryKey<PlacedFeature> COARSE_LOAM_TO_GRASSY = registerKey("coarse_loam_to_grassy");
    public static final RegistryKey<PlacedFeature> GRASSY_LOAM_TO_GRASS = registerKey("grassy_loam_to_grass");
    public static final RegistryKey<PlacedFeature> COARSE_LOAM_TO_FOUL_DIRT = registerKey("coarse_loam_to_foul_dirt");
    public static final RegistryKey<PlacedFeature> FOUL_DIRT_TO_WASTE_PILE = registerKey("foul_dirt_to_waste_pile");
    public static final RegistryKey<PlacedFeature> GRAVEL_TO_SILT_ORE = registerKey("gravel_to_silt_ore");
    public static final RegistryKey<PlacedFeature> SILT_TO_GRASSY_ORE = registerKey("silt_to_grassy_ore");
    public static final RegistryKey<PlacedFeature> SILT_TO_COARSE_ORE = registerKey("silt_to_coarse_ore");
    public static final RegistryKey<PlacedFeature> DIRTY_ROOTS_ORE = registerKey("dirty_roots");
    public static final RegistryKey<PlacedFeature> DOLOMITE_ORE = registerKey("dolomite_ore");
    public static final RegistryKey<PlacedFeature> DRIPSTONE_ORE = registerKey("dripstone_ore");
    public static final RegistryKey<PlacedFeature> DRY_DIRT_ORE = registerKey("dry_dirt_ore");
    public static final RegistryKey<PlacedFeature> FOREST_MOSS_DISK = registerKey("forest_moss_disk");
    public static final RegistryKey<PlacedFeature> GRANITE_ORE = registerKey("granite_ore");
    public static final RegistryKey<PlacedFeature> GRAVEL_ORE = registerKey("gravel_ore");
    public static final RegistryKey<PlacedFeature> SNOWY_DIRT_ORE = registerKey("snowy_dirty_ore");
    public static final RegistryKey<PlacedFeature> SNOWY_GRASS_ORE = registerKey("snowy_grass_ore");
    public static final RegistryKey<PlacedFeature> STONE_GRASS_ORE = registerKey("stone_grass_ore");
    public static final RegistryKey<PlacedFeature> SAND_TO_GRASS_ORE = registerKey("sand_to_grass_ore");
    public static final RegistryKey<PlacedFeature> STONE_GRASS_ABUNDANT_ORE = registerKey("stone_grass_abundant_ore");
    public static final RegistryKey<PlacedFeature> OLD_PODZOL_ORE = registerKey("old_podzol_ore");
    public static final RegistryKey<PlacedFeature> ABUNDANT_OLD_PODZOL_ORE = registerKey("abundant_old_podzol_ore");
    public static final RegistryKey<PlacedFeature> STONE_OLD_PODZOL_ORE = registerKey("stone_old_podzol_ore");
    public static final RegistryKey<PlacedFeature> LIMESTONE_ORE = registerKey("limestone_ore");
    public static final RegistryKey<PlacedFeature> LORIEN_PODZOL_ORE = registerKey("lorien_podzol_ore");
    public static final RegistryKey<PlacedFeature> MIRE_ORE = registerKey("mire_ore");
    public static final RegistryKey<PlacedFeature> ABUNDANT_MUD_ORE = registerKey("abundant_mud_ore");
    public static final RegistryKey<PlacedFeature> MUD_ORE = registerKey("mud_ore");
    public static final RegistryKey<PlacedFeature> PACKED_MUD_ORE = registerKey("packed_mud_ore");
    public static final RegistryKey<PlacedFeature> PODZOL_ORE = registerKey("podzol_ore");
    public static final RegistryKey<PlacedFeature> ABUNDANT_PODZOL_ORE = registerKey("abundant_podzol_ore");
    public static final RegistryKey<PlacedFeature> POWDER_SNOW_ORE = registerKey("powder_snow_ore");
    public static final RegistryKey<PlacedFeature> RIVER_SAND = registerKey("river_sand");
    public static final RegistryKey<PlacedFeature> DISK_SAND = registerKey("disk_sand");
    public static final RegistryKey<PlacedFeature> SAND_ORE = registerKey("sand_ore");
    public static final RegistryKey<PlacedFeature> SNOW_ORE = registerKey("snow_ore");
    public static final RegistryKey<PlacedFeature> SOUL_SAND_ORE = registerKey("soul_sand_ore");
    public static final RegistryKey<PlacedFeature> CALCITE_STONE_ORE = registerKey("calcite_to_stone_ore");
    public static final RegistryKey<PlacedFeature> GRASS_TO_STONE_ORE = registerKey("grass_to_stone_ore");
    public static final RegistryKey<PlacedFeature> GRASS_TO_GRANITE_ORE = registerKey("grass_to_granite_ore");
    public static final RegistryKey<PlacedFeature> TERRACOTTA_ORE = registerKey("terracotta_ore");
    public static final RegistryKey<PlacedFeature> TUFF_ORE = registerKey("tuff_ore");
    public static final RegistryKey<PlacedFeature> ABUNDANT_TUFF_ORE = registerKey("abundant_tuff_ore");
    public static final RegistryKey<PlacedFeature> TURF_ORE = registerKey("turf_ore");
    public static final RegistryKey<PlacedFeature> COMMON_TURF_ORE = registerKey("common_turf_ore");
    public static final RegistryKey<PlacedFeature> WHITE_SAND_ORE = registerKey("white_sand_ore");

    public static void bootstrap(Registerable<PlacedFeature> featureRegisterable) {
        RegistryEntryLookup<ConfiguredFeature<?, ?>> registryEntryLookup = featureRegisterable.getRegistryLookup(RegistryKeys.CONFIGURED_FEATURE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> andesite = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.ANDESITE_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> ashBlock = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.ASH_BLOCK_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> ashenDirt = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.ASHEN_DIRT_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> ashenStoneDirt = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.ASHEN_STONE_DIRT_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> ashenGravel = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.ASHEN_GRAVEL);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> ashenSand = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.ASHEN_SAND);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> ashenGravelDirt = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.ASHEN_GRAVEL_DIRT);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> ashenGravelSand = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.ASHEN_GRAVEL_SAND);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> ashenStoneGravel = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.ASHEN_STONE_GRAVEL);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> ashenStoneSand = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.ASHEN_STONE_SAND);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> basalt = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.BASALT_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> smoothBasalt = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.SMOOTH_BASALT_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> blackSand = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.BLACK_SAND_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> blueTuff = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.BLUE_TUFF_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> calcite = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.CALCITE_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> coarseDirt = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.COARSE_DIRT_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> coarseChalksoil = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.COARSE_CHALKSOIL_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> coarseLoam = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.COARSE_LOAM_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> forestCoarseLoam = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.FOREST_COARSE_LOAM_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> coarsePeat = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.COARSE_PEAT_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> coarseSilt = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.COARSE_SILT_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> corruptedMoss = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.CORRUPTED_MOSS_DISK);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> diorite = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.DIORITE_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> dirtToGrass = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.DIRT_TO_GRASS_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> rootedDirt = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.ROOTED_DIRT_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> grassyDirt = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.GRASSY_DIRT_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> grassyChalksoil = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.GRASSY_CHALKSOIL_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> grassyLoam = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.GRASSY_LOAM_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> grassyPeat = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.GRASSY_PEAT_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> grassySilt = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.GRASSY_SILT_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> gravelToSilt = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.GRAVEL_TO_SILT_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> coarseLoamToGrassy = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.COARSE_LOAM_TO_GRASSY);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> grassyLoamToGrass = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.GRASSY_LOAM_TO_GRASS);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> coarseLoamToFoulDirt = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.COARSE_LOAM_TO_FOUL_DIRT);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> foulDirtToWastePile = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.FOUL_DIRT_TO_WASTE_PILE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> siltToGrassy = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.SILT_TO_GRASSY_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> siltToCoarse = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.SILT_TO_COARSE_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> dirtyRoots = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.DIRTY_ROOTS_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> dolomite = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.DOLOMITE_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> dripstone = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.DRIPSTONE_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> dryDirt = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.DRY_DIRT_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> forestMoss = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.FOREST_MOSS_DISK);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> snowBlock = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.SNOW_BLOCK_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> soulSand = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.SOUL_SAND_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> granite = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.GRANITE_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> gravel = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.GRAVEL_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> snowyDirt = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.SNOWY_DIRT_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> snowyGrass = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.SNOWY_GRASS_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> stoneGrass = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.STONE_GRASS_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> sandToGrass = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.SAND_TO_GRASS_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> oldPodzol = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.OLD_PODZOL_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> stoneOldPodzol = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.OLD_STONE_PODZOL_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> limestone = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.LIMESTONE_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> lorienPodzol = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.LORIEN_PODZOL_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> mire = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.MIRE_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> mud = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.MUD_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> packedMud = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.PACKED_MUD_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> podzol = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.PODZOL_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> powderSnow = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.POWDER_SNOW_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> riverSand = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.RIVER_SAND_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> diskSand = registryEntryLookup.getOrThrow(MiscConfiguredFeatures.DISK_SAND);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> sand = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.SAND_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> calciteStone = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.CALCITE_STONE_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> grassStone = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.GRASS_TO_STONE_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> grassGranite = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.GRASS_TO_GRANITE_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> terracotta = registryEntryLookup.getOrThrow(CavesConfiguredFeatureRegistryME.ORE_TERRACOTTA);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> stoneTuff = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.TUFF_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> turf = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.TURF_ORE);
        RegistryEntry.Reference<ConfiguredFeature<?, ?>> lightGrayConcretePowder = registryEntryLookup.getOrThrow(OreConfiguredFeatureRegistryME.WHITE_SAND_ORE);

        PlacementModifier abundant = PlacedFeatures.createCountExtraModifier(2, 0.5f, 1);
        PlacementModifier frequent = PlacedFeatures.createCountExtraModifier(1, 0.5f, 1);
        PlacementModifier veryCommon = RarityFilterPlacementModifier.of(1);
        PlacementModifier common = RarityFilterPlacementModifier.of(2);
        PlacementModifier uncommon = PlacedFeatures.createCountExtraModifier(0, 0.25f, 1);
        PlacementModifier rare = PlacedFeatures.createCountExtraModifier(0, 0.1f, 1);

        PlacedFeatures.register(featureRegisterable, ANDESITE_ORE, andesite, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, ASH_BLOCK_ORE, ashBlock, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, ASHEN_DIRT_ORE, ashenDirt, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, ASHEN_STONE_DIRT_ORE, ashenStoneDirt, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, ASHEN_STONE_DIRT_COMMON_ORE, ashenStoneDirt, veryCommon,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, ASHEN_GRAVEL, ashenGravel, veryCommon,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, ASHEN_SAND, ashenSand, veryCommon,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, ASHEN_GRAVEL_DIRT, ashenGravelDirt, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, ASHEN_GRAVEL_SAND, ashenGravelSand, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, ASHEN_STONE_GRAVEL, ashenStoneGravel, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, ASHEN_STONE_SAND, ashenStoneSand, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, BASALT_ORE, basalt, uncommon,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, SMOOTH_BASALT_ORE, smoothBasalt, frequent,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, BLACK_SAND_ORE, blackSand, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, BLUE_TUFF_ORE, blueTuff, veryCommon,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, CALCITE_ORE, calcite, veryCommon,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, RARE_CALCITE_ORE, calcite, uncommon,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, COARSE_DIRT_ORE, coarseDirt, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, COARSE_CHALKSOIL_ORE, coarseChalksoil, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, COARSE_LOAM_ORE, coarseLoam, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, FOREST_COARSE_LOAM_ORE, forestCoarseLoam, abundant,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, COARSE_PEAT_ORE, coarsePeat, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, COARSE_SILT_ORE, coarseSilt, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, CORRUPTED_MOSS_DISK, corruptedMoss, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, DIORITE_ORE, diorite, abundant,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, DIRT_TO_GRASS_ORE, dirtToGrass, abundant,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, ROOTED_DIRT_ORE, rootedDirt, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, GRASSY_DIRT_ORE, grassyDirt, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, GRASSY_CHALKSOIL_ORE, grassyChalksoil, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, GRASSY_LOAM_ORE, grassyLoam, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, GRASSY_PEAT_ORE, grassyPeat, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, GRASSY_SILT_ORE, grassySilt, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());

        PlacedFeatures.register(featureRegisterable, COARSE_LOAM_TO_GRASSY, coarseLoamToGrassy, frequent,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, GRASSY_LOAM_TO_GRASS, grassyLoamToGrass, frequent,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, COARSE_LOAM_TO_FOUL_DIRT, coarseLoamToFoulDirt, frequent,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, FOUL_DIRT_TO_WASTE_PILE, foulDirtToWastePile, frequent,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, GRAVEL_TO_SILT_ORE, gravelToSilt, frequent,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());

        PlacedFeatures.register(featureRegisterable, SILT_TO_GRASSY_ORE, siltToGrassy, frequent,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, SILT_TO_COARSE_ORE, siltToCoarse, frequent,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, DIRTY_ROOTS_ORE, dirtyRoots, frequent,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, DOLOMITE_ORE, dolomite, veryCommon,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, DRIPSTONE_ORE, dripstone, veryCommon,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, DRY_DIRT_ORE, dryDirt, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, FOREST_MOSS_DISK, forestMoss, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, GRANITE_ORE, granite, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, GRAVEL_ORE, gravel, rare,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, SNOWY_DIRT_ORE, snowyDirt, rare,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, SNOWY_GRASS_ORE, snowyGrass, rare,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, STONE_GRASS_ORE, stoneGrass, veryCommon,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, STONE_GRASS_ABUNDANT_ORE, stoneGrass, abundant,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, SAND_TO_GRASS_ORE, sandToGrass, veryCommon,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, OLD_PODZOL_ORE, oldPodzol, veryCommon,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, ABUNDANT_OLD_PODZOL_ORE, oldPodzol, abundant,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, STONE_OLD_PODZOL_ORE, stoneOldPodzol, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, LIMESTONE_ORE, limestone, veryCommon,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, LORIEN_PODZOL_ORE, lorienPodzol, frequent,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, MIRE_ORE, mire, veryCommon,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, ABUNDANT_MUD_ORE, mud, abundant,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, MUD_ORE, mud, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, PACKED_MUD_ORE, packedMud, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, PODZOL_ORE, podzol, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, ABUNDANT_PODZOL_ORE, podzol, abundant,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, POWDER_SNOW_ORE, powderSnow, veryCommon,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, RIVER_SAND, riverSand,
                CountPlacementModifier.of(2), SquarePlacementModifier.of(), PlacedFeatures.OCEAN_FLOOR_WG_HEIGHTMAP,
                BlockFilterPlacementModifier.of(BlockPredicate.matchingFluids(Fluids.WATER)), BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, DISK_SAND, diskSand,
                CountPlacementModifier.of(1), SquarePlacementModifier.of(), PlacedFeatures.OCEAN_FLOOR_WG_HEIGHTMAP,
                BlockFilterPlacementModifier.of(BlockPredicate.matchingFluids(Fluids.WATER)), BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, SAND_ORE, sand, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, SNOW_ORE, snowBlock, PlacedFeatures.createCountExtraModifier(3, 0.5f, 1),
                HeightRangePlacementModifier.of(TrapezoidHeightProvider.create(YOffset.fixed(180), YOffset.fixed(460))),
                PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, SOUL_SAND_ORE, soulSand, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, CALCITE_STONE_ORE, calciteStone, abundant,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, GRASS_TO_STONE_ORE, grassStone, veryCommon,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, GRASS_TO_GRANITE_ORE, grassGranite, veryCommon,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, TERRACOTTA_ORE, terracotta, veryCommon,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, TUFF_ORE, stoneTuff, veryCommon,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, TURF_ORE, turf, veryCommon,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, COMMON_TURF_ORE, turf, frequent,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, ABUNDANT_TUFF_ORE, stoneTuff, abundant,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
        PlacedFeatures.register(featureRegisterable, WHITE_SAND_ORE, lightGrayConcretePowder, common,
                SquarePlacementModifier.of(), PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of());
    }

    public static RegistryKey<PlacedFeature> registerKey(String name) {
        return RegistryKey.of(RegistryKeys.PLACED_FEATURE, Identifier.of(MiddleEarth.MOD_ID, name));
    }
}
