package net.sevenstars.middleearth.world.features.underground;

import net.minecraft.util.collection.WeightedPool;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.registration.BlockRegistryME;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;
import net.sevenstars.middleearth.block.registration.OreStoneSetRegistryME;
import net.sevenstars.middleearth.features.building.StoneBlockSetRegistryME;
import net.sevenstars.middleearth.block.special.DroopingIciclesBlock;
import net.sevenstars.middleearth.world.features.columns.ClusterFeatureConfig;
import net.sevenstars.middleearth.world.features.columns.SmallPointedStoneFeatureConfig;
import net.sevenstars.middleearth.world.features.ores.OreFeatureConfigME;
import net.sevenstars.middleearth.world.features.ores.SurfaceOreFeatureConfig;
import net.sevenstars.middleearth.world.features.pillar.PillarFeatureConfig;
import net.sevenstars.middleearth.world.gen.FeatureRegistryME;
import net.minecraft.block.*;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.fluid.Fluids;
import net.minecraft.registry.Registerable;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.structure.rule.BlockMatchRuleTest;
import net.minecraft.structure.rule.TagMatchRuleTest;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.VerticalSurfaceType;
import net.minecraft.util.math.floatprovider.ClampedNormalFloatProvider;
import net.minecraft.util.math.floatprovider.UniformFloatProvider;
import net.minecraft.util.math.intprovider.ConstantIntProvider;
import net.minecraft.util.math.intprovider.UniformIntProvider;
import net.minecraft.world.gen.blockpredicate.BlockPredicate;
import net.minecraft.world.gen.feature.*;
import net.minecraft.world.gen.placementmodifier.EnvironmentScanPlacementModifier;
import net.minecraft.world.gen.placementmodifier.PlacementModifier;
import net.minecraft.world.gen.placementmodifier.RandomOffsetPlacementModifier;
import net.minecraft.world.gen.stateprovider.BlockStateProvider;
import net.minecraft.world.gen.stateprovider.WeightedBlockStateProvider;

import java.util.List;

public class CavesConfiguredFeatureRegistryME {
    public static final RegistryKey<ConfiguredFeature<?, ?>> AMETHYST_GEODE = registerKey("amethyst_geode");
    public static final RegistryKey<ConfiguredFeature<?, ?>> CITRINE_GEODE = registerKey("citrine_geode");
    public static final RegistryKey<ConfiguredFeature<?, ?>> GLOWSTONE_GEODE = registerKey("glowstone_geode");
    public static final RegistryKey<ConfiguredFeature<?, ?>> RED_AGATE_GEODE = registerKey("red_agate_geode");
    public static final RegistryKey<ConfiguredFeature<?, ?>> QUARTZ_GEODE = registerKey("quartz_geode");

    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_DOLOMITE = registerKey("ore_dolomite");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_OLD_DOLOMITE = registerKey("ore_old_dolomite");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_MUD = registerKey("ore_mud");
    public static final RegistryKey<ConfiguredFeature<?, ?>> POOL_MUD = registerKey("pool_mud");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_MAGMA = registerKey("ore_magma");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_OBSIDIAN = registerKey("ore_obsidian");
    public static final RegistryKey<ConfiguredFeature<?, ?>> DISK_MYCELIUM = registerKey("disk_mycelium");
    public static final RegistryKey<ConfiguredFeature<?, ?>> POOL_MAGMA = registerKey("pool_magma");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_ASH = registerKey("ore_ash");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_ASHEN_DIRT = registerKey("ore_ashen_dirt");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_DRY_DIRT = registerKey("ore_dry_dirt");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_PACKED_ICE = registerKey("ore_packed_ice");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_BLUE_ICE = registerKey("ore_blue_ice");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_GABBRO = registerKey("ore_gabbro");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_GALONN = registerKey("ore_galonn");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_OLD_GALONN = registerKey("ore_old_galonn");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_GNEISS = registerKey("ore_gneiss");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_GREEN_TUFF = registerKey("ore_green_tuff");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_GILDED_GREEN_TUFF = registerKey("ore_gilded_green_tuff");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_GOLD_GREEN_TUFF = registerKey("ore_gold_green_tuff");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_GOLDEN_GREEN_TUFF = registerKey("ore_golden_green_tuff");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_IZHER_ABAN = registerKey("ore_izher_aban");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_ZIGIL_ABAN = registerKey("ore_zigil_aban");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_OLD_IZHER_ABAN = registerKey("ore_old_izher_aban");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_LIMESTONE = registerKey("ore_limestone");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_OLD_LIMESTONE = registerKey("ore_old_limestone");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_SAND = registerKey("ore_sand");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_SANDSTONE = registerKey("ore_sandstone");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_SCHIST = registerKey("ore_schist");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_SNOW = registerKey("ore_snow");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_TERRACOTTA = registerKey("ore_terracotta");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_TUFF = registerKey("ore_tuff");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_BASALT = registerKey("ore_basalt");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_BLACKSTONE = registerKey("ore_blackstone");

    public static final RegistryKey<ConfiguredFeature<?, ?>> DOLOMITE_CLUSTER = registerKey("dolomite_cluster");
    public static final RegistryKey<ConfiguredFeature<?, ?>> LARGE_DOLOMITE = registerKey("large_dolomite");
    public static final RegistryKey<ConfiguredFeature<?, ?>> POINTED_DOLOMITE = registerKey("pointed_dolomite");

    public static final RegistryKey<ConfiguredFeature<?, ?>> GALONN_CLUSTER = registerKey("galonn_cluster");
    public static final RegistryKey<ConfiguredFeature<?, ?>> LARGE_GALONN = registerKey("large_galonn");
    public static final RegistryKey<ConfiguredFeature<?, ?>> POINTED_GALONN = registerKey("pointed_galonn");

    public static final RegistryKey<ConfiguredFeature<?, ?>> IZHER_ABAN_CLUSTER = registerKey("izher_aban_cluster");
    public static final RegistryKey<ConfiguredFeature<?, ?>> LARGE_IZHER_ABAN = registerKey("large_izher_aban");
    public static final RegistryKey<ConfiguredFeature<?, ?>> POINTED_IZHER_ABAN = registerKey("pointed_izher_aban");

    public static final RegistryKey<ConfiguredFeature<?, ?>> LIMESTONE_CLUSTER = registerKey("limestone_cluster");
    public static final RegistryKey<ConfiguredFeature<?, ?>> LARGE_LIMESTONE = registerKey("large_limestone");
    public static final RegistryKey<ConfiguredFeature<?, ?>> POINTED_LIMESTONE = registerKey("pointed_limestone");

    public static final RegistryKey<ConfiguredFeature<?, ?>> PILLAR_BASALT = registerKey("pillar_basalt");
    public static final RegistryKey<ConfiguredFeature<?, ?>> PILLAR_BLACKSTONE = registerKey("pillar_blackstone");
    public static final RegistryKey<ConfiguredFeature<?, ?>> PILLAR_PACKED_ICE = registerKey("pillar_packed_ice");
    public static final RegistryKey<ConfiguredFeature<?, ?>> PILLAR_SMOOTH_SANDSTONE = registerKey("pillar_smooth_sandstone");

    // region Material Ores
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_COAL = registerKey("ore_coal");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_COPPER = registerKey("ore_copper");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_TIN = registerKey("ore_tin");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_ZINC = registerKey("ore_zinc");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_LAPIS = registerKey("ore_lapis");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_LEAD = registerKey("ore_lead");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_QUARTZITE = registerKey("ore_quartzite");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_IRON = registerKey("ore_iron");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_SILVER = registerKey("ore_silver");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_JADE = registerKey("ore_jade");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_GOLD = registerKey("ore_gold");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_MITHRIL = registerKey("ore_mithril");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_ADAMANT = registerKey("ore_adamant");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_EMERALD = registerKey("ore_emerald");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_RUBY = registerKey("ore_ruby");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORE_SAPPHIRE = registerKey("ore_sapphire");
    // endregion

    // region MUSHROOMS
    public static final RegistryKey<ConfiguredFeature<?, ?>> PATCH_CAVE_AMANITA = registerKey("patch_cave_amanita");
    public static final RegistryKey<ConfiguredFeature<?, ?>> PATCH_CAVE_AMANITA_TILLER = registerKey("patch_cave_amanita_tiller");
    public static final RegistryKey<ConfiguredFeature<?, ?>> PATCH_DEEP_FIRECAP = registerKey("patch_deep_firecap");
    public static final RegistryKey<ConfiguredFeature<?, ?>> PATCH_DEEP_FIRECAP_TILLER = registerKey("patch_deep_firecap_tiller");
    public static final RegistryKey<ConfiguredFeature<?, ?>> PATCH_GHOSTSHROOM = registerKey("patch_ghostshroom");
    public static final RegistryKey<ConfiguredFeature<?, ?>> PATCH_GHOSTSHROOM_TILLER = registerKey("patch_ghostshroom_tiller");
    public static final RegistryKey<ConfiguredFeature<?, ?>> PATCH_SKY_FIRECAP = registerKey("patch_sky_firecap");
    public static final RegistryKey<ConfiguredFeature<?, ?>> PATCH_SKY_FIRECAP_TILLER = registerKey("patch_sky_firecap_tiller");
    public static final RegistryKey<ConfiguredFeature<?, ?>> PATCH_TUBESHROOMS = registerKey("patch_tubeshrooms");
    public static final RegistryKey<ConfiguredFeature<?, ?>> PATCH_TALL_TUBESHROOMS = registerKey("patch_tall_tubeshrooms");
    public static final RegistryKey<ConfiguredFeature<?, ?>> PATCH_TRUMPET_SHROOM = registerKey("patch_trumpet_shroom");
    public static final RegistryKey<ConfiguredFeature<?, ?>> PATCH_TALL_TRUMPET_SHROOM = registerKey("patch_tall_trumpet_shroom");
    public static final RegistryKey<ConfiguredFeature<?, ?>> PATCH_VIOLET_CAPS = registerKey("patch_violet_caps");
    public static final RegistryKey<ConfiguredFeature<?, ?>> PATCH_VIOLET_CAPS_TILLER = registerKey("patch_violet_caps_tiller");
    public static final RegistryKey<ConfiguredFeature<?, ?>> PATCH_YELLOW_AMANITA = registerKey("patch_yellow_amanita");
    public static final RegistryKey<ConfiguredFeature<?, ?>> PATCH_YELLOW_AMANITA_TILLER = registerKey("patch_yellow_amanita_tiller");
    public static final RegistryKey<ConfiguredFeature<?, ?>> GLOWWORM_WEBBING = registerKey("glowworm_webbing");
    // endregion

    public static final RegistryKey<ConfiguredFeature<?, ?>> DROOPING_ICICLES = registerKey("drooping_icicles");
    public static final RegistryKey<ConfiguredFeature<?, ?>> SHORT_ICICLES = registerKey("short_icicles");
    public static final RegistryKey<ConfiguredFeature<?, ?>> STICKY_ICE = registerKey("sticky_ice");
    public static final RegistryKey<ConfiguredFeature<?, ?>> STICKY_SNOW = registerKey("sticky_snow");

    public static final RegistryKey<ConfiguredFeature<?, ?>> SPRING_LAVA = registerKey("spring_lava");

    // region TESTS
    static TagMatchRuleTest baseStone = new TagMatchRuleTest(BlockTags.BASE_STONE_OVERWORLD);
    static TagMatchRuleTest stoneTest = new TagMatchRuleTest(BlockTags.STONE_ORE_REPLACEABLES);
    static BlockMatchRuleTest ashenStoneTest = new BlockMatchRuleTest(StoneBlockSetRegistryME.ASHENSTONE_SET.baseBlocks.base());
    static BlockMatchRuleTest blueTuffTest = new BlockMatchRuleTest(StoneBlockSetRegistryME.KHAGALABAN_SET.baseBlocks.base());
    static BlockMatchRuleTest dolomiteTest = new BlockMatchRuleTest(StoneBlockSetRegistryME.DOLOMITE_SET.baseBlocks.base());
    static BlockMatchRuleTest hematiteTest = new BlockMatchRuleTest(StoneBlockSetRegistryME.HEMATITE_SET.baseBlocks.base());
    static BlockMatchRuleTest greenTuffTest = new BlockMatchRuleTest(StoneBlockSetRegistryME.GREEN_TUFF_SET.baseBlocks.base());
    static BlockMatchRuleTest galonnTest = new BlockMatchRuleTest(StoneBlockSetRegistryME.GALONN_SET.baseBlocks.base());
    static BlockMatchRuleTest izherAbanTest = new BlockMatchRuleTest(StoneBlockSetRegistryME.IZHERABAN_SET.baseBlocks.base());
    static BlockMatchRuleTest calciteTest = new BlockMatchRuleTest(Blocks.CALCITE);
    static BlockMatchRuleTest dioriteTest = new BlockMatchRuleTest(Blocks.DIORITE);
    static BlockMatchRuleTest ironStoneTest = new BlockMatchRuleTest(StoneBlockSetRegistryME.IRONSTONE_SET.baseBlocks.base());
    static BlockMatchRuleTest gonluinTest = new BlockMatchRuleTest(StoneBlockSetRegistryME.KHAGALABAN_SET.baseBlocks.base());
    static BlockMatchRuleTest limestoneTest = new BlockMatchRuleTest(StoneBlockSetRegistryME.LIMESTONE_SET.baseBlocks.base());
    static BlockMatchRuleTest slateTest = new BlockMatchRuleTest(StoneBlockSetRegistryME.SLATE_SET.baseBlocks.base());
    static TagMatchRuleTest deepslateTest = new TagMatchRuleTest(BlockTags.DEEPSLATE_ORE_REPLACEABLES);
    static BlockMatchRuleTest nurgonTest = new BlockMatchRuleTest(StoneBlockSetRegistryME.NURGON_SET.baseBlocks.base());
    static BlockMatchRuleTest medgonTest = new BlockMatchRuleTest(StoneBlockSetRegistryME.MEDGON_SET.baseBlocks.base());
    // endregion

    // region LISTS
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> dolomiteReplaceTest = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(baseStone, StoneBlockSetRegistryME.DOLOMITE_SET.baseBlocks.base().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, StoneBlockSetRegistryME.DOLOMITE_SET.baseBlocks.base().getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> oldDolomiteReplaceTest = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(baseStone, StoneBlockSetRegistryME.DOLOMITE_SET.oldBlocks.base().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, StoneBlockSetRegistryME.DOLOMITE_SET.oldBlocks.base().getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> mudList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(gonluinTest, Blocks.MUD.getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(baseStone, Blocks.MUD.getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, Blocks.MUD.getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> ashList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(ashenStoneTest, BlockRegistryME.ASH_BLOCK.getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, BlockRegistryME.ASH_BLOCK.getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(nurgonTest, BlockRegistryME.ASH_BLOCK.getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(medgonTest, BlockRegistryME.ASH_BLOCK.getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> ashenDirtList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(ashenStoneTest, BlockRegistryME.ASHEN_DIRT.getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, BlockRegistryME.ASHEN_DIRT.getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(nurgonTest, BlockRegistryME.ASHEN_DIRT.getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> dryDirtList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(stoneTest, BlockRegistryME.DRY_DIRT.getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, BlockRegistryME.DRY_DIRT.getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> gabbroList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(stoneTest, StoneBlockSetRegistryME.GABBRO_SET.baseBlocks.base().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, StoneBlockSetRegistryME.GABBRO_SET.baseBlocks.base().getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> galonnList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(stoneTest, StoneBlockSetRegistryME.GALONN_SET.baseBlocks.base().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(limestoneTest, StoneBlockSetRegistryME.GALONN_SET.baseBlocks.base().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, StoneBlockSetRegistryME.GALONN_SET.baseBlocks.base().getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> oldGalonnList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(stoneTest, StoneBlockSetRegistryME.GALONN_SET.oldBlocks.base().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(limestoneTest, StoneBlockSetRegistryME.GALONN_SET.oldBlocks.base().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, StoneBlockSetRegistryME.GALONN_SET.oldBlocks.base().getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> gneissList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(stoneTest, StoneBlockSetRegistryME.GNEISS_SET.baseBlocks.base().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, StoneBlockSetRegistryME.GNEISS_SET.baseBlocks.base().getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> greenTuffList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(stoneTest, StoneBlockSetRegistryME.GREEN_TUFF_SET.baseBlocks.base().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, StoneBlockSetRegistryME.GREEN_TUFF_SET.baseBlocks.base().getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> gildedGreenTuffList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(stoneTest, StoneBlockSetRegistryME.GILDED_GREEN_TUFF_SET.baseBlocks.base().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, StoneBlockSetRegistryME.GILDED_GREEN_TUFF_SET.baseBlocks.base().getDefaultState()));
    static List<OreFeatureConfigME.Target> goldenGreenTuffList = List.of(
            OreFeatureConfigME.createTarget(stoneTest, StoneBlockSetRegistryME.GILDED_GREEN_TUFF_SET.baseBlocks.base().getDefaultState()),
            OreFeatureConfigME.createTarget(deepslateTest, StoneBlockSetRegistryME.GILDED_GREEN_TUFF_SET.baseBlocks.base().getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> izherAbanList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(stoneTest, StoneBlockSetRegistryME.IZHERABAN_SET.baseBlocks.base().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, StoneBlockSetRegistryME.IZHERABAN_SET.baseBlocks.base().getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> zigilAbanList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(stoneTest, StoneBlockSetRegistryME.ZIGILABAN_SET.baseBlocks.base().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, StoneBlockSetRegistryME.ZIGILABAN_SET.baseBlocks.base().getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> oldIzherAbanList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(stoneTest, StoneBlockSetRegistryME.IZHERABAN_SET.oldBlocks.base().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, StoneBlockSetRegistryME.IZHERABAN_SET.oldBlocks.base().getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> limestoneList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(stoneTest, StoneBlockSetRegistryME.LIMESTONE_SET.baseBlocks.base().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, StoneBlockSetRegistryME.LIMESTONE_SET.baseBlocks.base().getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> oldLimestoneList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(stoneTest, StoneBlockSetRegistryME.LIMESTONE_SET.oldBlocks.base().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, StoneBlockSetRegistryME.LIMESTONE_SET.oldBlocks.base().getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> schistList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(stoneTest, StoneBlockSetRegistryME.SCHIST_SET.baseBlocks.base().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, StoneBlockSetRegistryME.SCHIST_SET.baseBlocks.base().getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> sandList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(stoneTest, Blocks.SAND.getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, Blocks.SAND.getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> sandStoneList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(stoneTest, Blocks.SMOOTH_SANDSTONE.getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, Blocks.SMOOTH_SANDSTONE.getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> snowList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(stoneTest, Blocks.SNOW_BLOCK.getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, Blocks.SNOW_BLOCK.getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> packedIceList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(stoneTest, Blocks.PACKED_ICE.getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, Blocks.PACKED_ICE.getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> blueIceList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(stoneTest, Blocks.BLUE_ICE.getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, Blocks.BLUE_ICE.getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> terracottaList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(stoneTest, Blocks.TERRACOTTA.getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, Blocks.TERRACOTTA.getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> tuffList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(nurgonTest, Blocks.TUFF.getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> basaltList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(nurgonTest, Blocks.SMOOTH_BASALT.getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> blackstoneList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(medgonTest, Blocks.BLACKSTONE.getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> magmaList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(nurgonTest, Blocks.MAGMA_BLOCK.getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(medgonTest, Blocks.MAGMA_BLOCK.getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> coalList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(stoneTest, Blocks.COAL_ORE.getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(blueTuffTest, OreStoneSetRegistryME.KHAGALABAN.coal_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(dolomiteTest, Blocks.COAL_ORE.getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(hematiteTest, OreStoneSetRegistryME.IRONSTONE.coal_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(galonnTest, OreStoneSetRegistryME.LIMESTONE.coal_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(greenTuffTest, Blocks.COAL_ORE.getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(izherAbanTest, OreStoneSetRegistryME.LIMESTONE.coal_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(ashenStoneTest, OreStoneSetRegistryME.ASHEN.coal_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(calciteTest, OreStoneSetRegistryME.CALCITE.coal_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(dioriteTest, OreStoneSetRegistryME.CALCITE.coal_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(ironStoneTest, OreStoneSetRegistryME.IRONSTONE.coal_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(gonluinTest, OreStoneSetRegistryME.KHAGALABAN.coal_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(limestoneTest, OreStoneSetRegistryME.LIMESTONE.coal_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(slateTest, OreStoneSetRegistryME.SLATE.coal_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, Blocks.DEEPSLATE_COAL_ORE.getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> copperList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(stoneTest, Blocks.COPPER_ORE.getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(blueTuffTest, OreStoneSetRegistryME.KHAGALABAN.copper_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(dolomiteTest, Blocks.COPPER_ORE.getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(hematiteTest, OreStoneSetRegistryME.IRONSTONE.copper_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(galonnTest, OreStoneSetRegistryME.LIMESTONE.copper_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(greenTuffTest, Blocks.COPPER_ORE.getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(izherAbanTest, OreStoneSetRegistryME.LIMESTONE.copper_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(ashenStoneTest, OreStoneSetRegistryME.ASHEN.copper_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(calciteTest, OreStoneSetRegistryME.CALCITE.copper_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(dioriteTest, OreStoneSetRegistryME.CALCITE.copper_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(ironStoneTest, OreStoneSetRegistryME.IRONSTONE.copper_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(gonluinTest, OreStoneSetRegistryME.KHAGALABAN.copper_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(limestoneTest, OreStoneSetRegistryME.LIMESTONE.copper_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(slateTest, OreStoneSetRegistryME.SLATE.copper_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, Blocks.DEEPSLATE_COPPER_ORE.getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> tinList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(stoneTest, OreStoneSetRegistryME.STONE.tin_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(blueTuffTest, OreStoneSetRegistryME.KHAGALABAN.tin_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(dolomiteTest, OreStoneSetRegistryME.STONE.tin_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(hematiteTest, OreStoneSetRegistryME.IRONSTONE.tin_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(galonnTest, OreStoneSetRegistryME.LIMESTONE.tin_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(greenTuffTest, OreStoneSetRegistryME.STONE.tin_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(izherAbanTest, OreStoneSetRegistryME.LIMESTONE.tin_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(ashenStoneTest, OreStoneSetRegistryME.ASHEN.tin_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(calciteTest, OreStoneSetRegistryME.CALCITE.tin_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(dioriteTest, OreStoneSetRegistryME.CALCITE.tin_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(ironStoneTest, OreStoneSetRegistryME.IRONSTONE.tin_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(gonluinTest, OreStoneSetRegistryME.KHAGALABAN.tin_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(limestoneTest, OreStoneSetRegistryME.LIMESTONE.tin_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, OreStoneSetRegistryME.DEEPSLATE.tin_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(slateTest, OreStoneSetRegistryME.SLATE.tin_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(nurgonTest, OreStoneSetRegistryME.NURGON.tin_ore().getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> zincList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(stoneTest, OreStoneSetRegistryME.STONE.zinc_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(blueTuffTest, OreStoneSetRegistryME.KHAGALABAN.zinc_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(dolomiteTest, OreStoneSetRegistryME.STONE.zinc_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(hematiteTest, OreStoneSetRegistryME.IRONSTONE.zinc_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(galonnTest, OreStoneSetRegistryME.LIMESTONE.zinc_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(greenTuffTest, OreStoneSetRegistryME.STONE.zinc_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(izherAbanTest, OreStoneSetRegistryME.LIMESTONE.zinc_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(ashenStoneTest, OreStoneSetRegistryME.ASHEN.zinc_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(calciteTest, OreStoneSetRegistryME.CALCITE.zinc_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(dioriteTest, OreStoneSetRegistryME.CALCITE.zinc_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(ironStoneTest, OreStoneSetRegistryME.IRONSTONE.zinc_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(gonluinTest, OreStoneSetRegistryME.KHAGALABAN.zinc_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(limestoneTest, OreStoneSetRegistryME.LIMESTONE.zinc_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, OreStoneSetRegistryME.DEEPSLATE.zinc_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(slateTest, OreStoneSetRegistryME.SLATE.zinc_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(nurgonTest, OreStoneSetRegistryME.NURGON.zinc_ore().getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> lapisList = List.of(net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, Blocks.DEEPSLATE_LAPIS_ORE.getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> leadList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, OreStoneSetRegistryME.DEEPSLATE.lead_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(nurgonTest, OreStoneSetRegistryME.NURGON.lead_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(medgonTest, OreStoneSetRegistryME.MEDGON.lead_ore().getDefaultState()));

    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> quartziteList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(stoneTest, StoneBlockSetRegistryME.QUARTZITE_SET.baseBlocks.base().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(ashenStoneTest, StoneBlockSetRegistryME.QUARTZITE_SET.baseBlocks.base().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(gonluinTest, StoneBlockSetRegistryME.QUARTZITE_SET.baseBlocks.base().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(limestoneTest, StoneBlockSetRegistryME.QUARTZITE_SET.baseBlocks.base().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(deepslateTest, StoneBlockSetRegistryME.QUARTZITE_SET.baseBlocks.base().getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> ironList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(nurgonTest, OreStoneSetRegistryME.NURGON.iron_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(medgonTest, OreStoneSetRegistryME.MEDGON.iron_ore().getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> silverList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(nurgonTest, OreStoneSetRegistryME.NURGON.silver_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(medgonTest, OreStoneSetRegistryME.MEDGON.silver_ore().getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> jadeList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(nurgonTest, StoneBlockSetRegistryME.JADEITE_SET.baseBlocks.base().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(medgonTest, StoneBlockSetRegistryME.JADEITE_SET.baseBlocks.base().getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> goldList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(nurgonTest, OreStoneSetRegistryME.NURGON.gold_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(medgonTest, OreStoneSetRegistryME.MEDGON.gold_ore().getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> emeraldList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(nurgonTest, OreStoneSetRegistryME.NURGON.emerald_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(medgonTest, OreStoneSetRegistryME.MEDGON.emerald_ore().getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> rubyList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(nurgonTest, OreStoneSetRegistryME.NURGON.ruby_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(medgonTest, OreStoneSetRegistryME.MEDGON.ruby_ore().getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> sapphireList = List.of(
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(nurgonTest, OreStoneSetRegistryME.NURGON.sapphire_ore().getDefaultState()),
            net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(medgonTest, OreStoneSetRegistryME.MEDGON.sapphire_ore().getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> adamentList = List.of(net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(medgonTest, OreStoneSetRegistryME.MEDGON.adamant_ore().getDefaultState()));
    static List<net.minecraft.world.gen.feature.OreFeatureConfig.Target> mithrilList = List.of(net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(medgonTest, OreStoneSetRegistryME.MEDGON.mithril_ore().getDefaultState()));
    // endregion

    public static void bootstrap(Registerable<ConfiguredFeature<?, ?>> featureRegisterable) {
        RegistryEntryLookup<ConfiguredFeature<?, ?>> registryEntryLookup = featureRegisterable.getRegistryLookup(RegistryKeys.CONFIGURED_FEATURE);

        registerGeode(AMETHYST_GEODE, featureRegisterable, Blocks.AMETHYST_BLOCK, Blocks.BUDDING_AMETHYST, Blocks.SMALL_AMETHYST_BUD,
                Blocks.MEDIUM_AMETHYST_BUD, Blocks.LARGE_AMETHYST_BUD, Blocks.AMETHYST_CLUSTER, Blocks.CALCITE);
        registerGeode(CITRINE_GEODE, featureRegisterable, BlockRegistryME.CITRINE_BLOCK, BlockRegistryME.BUDDING_CITRINE, BlockRegistryME.SMALL_CITRINE_BUD,
                BlockRegistryME.MEDIUM_CITRINE_BUD, BlockRegistryME.LARGE_CITRINE_BUD, BlockRegistryME.CITRINE_CLUSTER, Blocks.CALCITE);
        registerGeode(GLOWSTONE_GEODE, featureRegisterable, BlockRegistryME.GLOWSTONE_BLOCK, BlockRegistryME.BUDDING_GLOWSTONE, BlockRegistryME.SMALL_GLOWSTONE_BUD,
                BlockRegistryME.MEDIUM_GLOWSTONE_BUD, BlockRegistryME.LARGE_GLOWSTONE_BUD, BlockRegistryME.GLOWSTONE_CLUSTER, Blocks.CALCITE);
        registerGeode(QUARTZ_GEODE, featureRegisterable, BlockRegistryME.QUARTZ_BLOCK, BlockRegistryME.BUDDING_QUARTZ, BlockRegistryME.SMALL_QUARTZ_BUD,
                BlockRegistryME.MEDIUM_QUARTZ_BUD, BlockRegistryME.LARGE_QUARTZ_BUD, BlockRegistryME.QUARTZ_CLUSTER, StoneBlockSetRegistryME.QUARTZITE_SET.baseBlocks.base());
        registerGeode(RED_AGATE_GEODE, featureRegisterable, BlockRegistryME.RED_AGATE_BLOCK, BlockRegistryME.BUDDING_RED_AGATE, BlockRegistryME.SMALL_RED_AGATE_BUD,
                BlockRegistryME.MEDIUM_RED_AGATE_BUD, BlockRegistryME.LARGE_RED_AGATE_BUD, BlockRegistryME.RED_AGATE_CLUSTER, Blocks.CALCITE);

        ConfiguredFeatures.register(featureRegisterable, ORE_DOLOMITE, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(dolomiteReplaceTest, 64));
        ConfiguredFeatures.register(featureRegisterable, ORE_OLD_DOLOMITE, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(oldDolomiteReplaceTest, 42));
        ConfiguredFeatures.register(featureRegisterable, ORE_MUD, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(mudList, 41));
        ConfiguredFeatures.register(featureRegisterable, POOL_MUD, Feature.WATERLOGGED_VEGETATION_PATCH, new VegetationPatchFeatureConfig(BlockTags.LUSH_GROUND_REPLACEABLE,
                BlockStateProvider.of(Blocks.MUD), PlacedFeatures.createEntry(registryEntryLookup.getOrThrow(UndergroundConfiguredFeatures.DRIPLEAF), new PlacementModifier[0]), VerticalSurfaceType.FLOOR,
                ConstantIntProvider.create(3), 0.8f, 5, 0.1f, UniformIntProvider.create(4, 7), 0.7f));
        ConfiguredFeatures.register(featureRegisterable, ORE_MAGMA, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(magmaList, 31, 0.4f));
        ConfiguredFeatures.register(featureRegisterable, ORE_OBSIDIAN, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(medgonTest, Blocks.OBSIDIAN.getDefaultState(), 27));
        ConfiguredFeatures.register(featureRegisterable, DISK_MYCELIUM, FeatureRegistryME.SURFACE_ORE, new SurfaceOreFeatureConfig(baseStone, BlockRegistryME.STONE_MYCELIUM.getDefaultState(), 56));
        ConfiguredFeatures.register(featureRegisterable, POOL_MAGMA, Feature.WATERLOGGED_VEGETATION_PATCH, new VegetationPatchFeatureConfig(BlockTags.BASE_STONE_OVERWORLD,
                BlockStateProvider.of(Blocks.MAGMA_BLOCK), PlacedFeatures.createEntry(registryEntryLookup.getOrThrow(UndergroundConfiguredFeatures.DRIPLEAF), new PlacementModifier[0]), VerticalSurfaceType.FLOOR,
                ConstantIntProvider.create(3), 0.8f, 5, 0.1f, UniformIntProvider.create(4, 7), 0.7f));
        ConfiguredFeatures.register(featureRegisterable, ORE_ASH, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(ashList, 48, 0.2f));
        ConfiguredFeatures.register(featureRegisterable, ORE_ASHEN_DIRT, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(ashenDirtList, 33));
        ConfiguredFeatures.register(featureRegisterable, ORE_DRY_DIRT, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(dryDirtList, 37));
        ConfiguredFeatures.register(featureRegisterable, ORE_PACKED_ICE, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(packedIceList, 33));
        ConfiguredFeatures.register(featureRegisterable, ORE_BLUE_ICE, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(blueIceList, 33));
        ConfiguredFeatures.register(featureRegisterable, ORE_GABBRO, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(gabbroList, 64));
        ConfiguredFeatures.register(featureRegisterable, ORE_GALONN, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(galonnList, 64));
        ConfiguredFeatures.register(featureRegisterable, ORE_OLD_GALONN, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(oldGalonnList, 42));
        ConfiguredFeatures.register(featureRegisterable, ORE_GNEISS, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(gneissList, 64));
        ConfiguredFeatures.register(featureRegisterable, ORE_GREEN_TUFF, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(greenTuffList, 64));
        ConfiguredFeatures.register(featureRegisterable, ORE_GILDED_GREEN_TUFF, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(gildedGreenTuffList, 40));
        ConfiguredFeatures.register(featureRegisterable, ORE_GOLDEN_GREEN_TUFF, FeatureRegistryME.ORE, new OreFeatureConfigME(goldenGreenTuffList, Blocks.RAW_GOLD_BLOCK.getDefaultState(), 42, 0.0f));
        ConfiguredFeatures.register(featureRegisterable, ORE_IZHER_ABAN, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(izherAbanList, 64));
        ConfiguredFeatures.register(featureRegisterable, ORE_ZIGIL_ABAN, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(zigilAbanList, 64));
        ConfiguredFeatures.register(featureRegisterable, ORE_OLD_IZHER_ABAN, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(oldIzherAbanList, 42));
        ConfiguredFeatures.register(featureRegisterable, ORE_LIMESTONE, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(limestoneList, 64));
        ConfiguredFeatures.register(featureRegisterable, ORE_OLD_LIMESTONE, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(oldLimestoneList, 42));
        ConfiguredFeatures.register(featureRegisterable, ORE_SAND, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(sandList, 48));
        ConfiguredFeatures.register(featureRegisterable, ORE_SANDSTONE, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(sandStoneList, 37));
        ConfiguredFeatures.register(featureRegisterable, ORE_SCHIST, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(schistList, 48));
        ConfiguredFeatures.register(featureRegisterable, ORE_SNOW, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(snowList, 48));
        ConfiguredFeatures.register(featureRegisterable, ORE_TERRACOTTA, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(terracottaList, 42));
        ConfiguredFeatures.register(featureRegisterable, ORE_TUFF, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(tuffList, 42));
        ConfiguredFeatures.register(featureRegisterable, ORE_BASALT, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(basaltList, 42));
        ConfiguredFeatures.register(featureRegisterable, ORE_BLACKSTONE, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(blackstoneList, 42));

        ConfiguredFeatures.register(featureRegisterable, DOLOMITE_CLUSTER, FeatureRegistryME.CLUSTER, new ClusterFeatureConfig(12,
                StoneBlockSetRegistryME.DOLOMITE_SET.baseBlocks.base().getDefaultState(), BlockRegistryME.POINTED_DOLOMITE.getDefaultState(), UniformIntProvider.create(3, 6),
                UniformIntProvider.create(2, 8), 1, 3, UniformIntProvider.create(2, 4), UniformFloatProvider.create(0.3F, 0.7F),
                ClampedNormalFloatProvider.create(0.1F, 0.3F, 0.1F, 0.9F), 0.1F, 3, 8));
        ConfiguredFeatures.register(featureRegisterable, LARGE_DOLOMITE, FeatureRegistryME.PILLAR, new PillarFeatureConfig(30, UniformIntProvider.create(3, 19),
                UniformFloatProvider.create(0.4f, 2.0f), 0.33f, UniformFloatProvider.create(0.3f, 0.9f), UniformFloatProvider.create(0.4f, 1.0f),
                UniformFloatProvider.create(0.0f, 0.3f), 4, 0.6f, StoneBlockSetRegistryME.DOLOMITE_SET.baseBlocks.base().getDefaultState()));
        ConfiguredFeatures.register(featureRegisterable, POINTED_DOLOMITE, Feature.SIMPLE_RANDOM_SELECTOR, new SimpleRandomFeatureConfig(RegistryEntryList.of(
                PlacedFeatures.createEntry(FeatureRegistryME.SMALL_POINTED_STONE,
                        new SmallPointedStoneFeatureConfig(0.2F, StoneBlockSetRegistryME.DOLOMITE_SET.baseBlocks.base().getDefaultState(), BlockRegistryME.POINTED_DOLOMITE.getDefaultState(), 0.7F, 0.5F, 0.5F),
                        EnvironmentScanPlacementModifier.of(Direction.DOWN, BlockPredicate.solid(), BlockPredicate.IS_AIR_OR_WATER, 12),
                        RandomOffsetPlacementModifier.vertically(ConstantIntProvider.create(1))), PlacedFeatures.createEntry(
                                FeatureRegistryME.SMALL_POINTED_STONE,
                        new SmallPointedStoneFeatureConfig(0.2F, StoneBlockSetRegistryME.DOLOMITE_SET.baseBlocks.base().getDefaultState(), BlockRegistryME.POINTED_DOLOMITE.getDefaultState(), 0.7F, 0.5F, 0.5F),
                        EnvironmentScanPlacementModifier.of(Direction.UP, BlockPredicate.solid(), BlockPredicate.IS_AIR_OR_WATER, 12),
                        RandomOffsetPlacementModifier.vertically(ConstantIntProvider.create(-1))))));

        ConfiguredFeatures.register(featureRegisterable, GALONN_CLUSTER, FeatureRegistryME.CLUSTER, new ClusterFeatureConfig(12,
                StoneBlockSetRegistryME.GALONN_SET.baseBlocks.base().getDefaultState(), BlockRegistryME.POINTED_GALONN.getDefaultState(), UniformIntProvider.create(3, 6),
                UniformIntProvider.create(2, 8), 1, 3, UniformIntProvider.create(2, 4), UniformFloatProvider.create(0.3F, 0.7F),
                ClampedNormalFloatProvider.create(0.1F, 0.3F, 0.1F, 0.9F), 0.1F, 3, 8));
        ConfiguredFeatures.register(featureRegisterable, LARGE_GALONN, FeatureRegistryME.PILLAR, new PillarFeatureConfig(30, UniformIntProvider.create(3, 19),
                UniformFloatProvider.create(0.4f, 2.0f), 0.33f, UniformFloatProvider.create(0.3f, 0.9f), UniformFloatProvider.create(0.4f, 1.0f),
                UniformFloatProvider.create(0.0f, 0.3f), 4, 0.6f, StoneBlockSetRegistryME.GALONN_SET.baseBlocks.base().getDefaultState()));
        ConfiguredFeatures.register(featureRegisterable, POINTED_GALONN, Feature.SIMPLE_RANDOM_SELECTOR, new SimpleRandomFeatureConfig(RegistryEntryList.of(
                PlacedFeatures.createEntry(FeatureRegistryME.SMALL_POINTED_STONE,
                        new SmallPointedStoneFeatureConfig(0.2F, StoneBlockSetRegistryME.GALONN_SET.baseBlocks.base().getDefaultState(), BlockRegistryME.POINTED_GALONN.getDefaultState(), 0.7F, 0.5F, 0.5F),
                        EnvironmentScanPlacementModifier.of(Direction.DOWN, BlockPredicate.solid(), BlockPredicate.IS_AIR_OR_WATER, 12),
                        RandomOffsetPlacementModifier.vertically(ConstantIntProvider.create(1))), PlacedFeatures.createEntry(
                                FeatureRegistryME.SMALL_POINTED_STONE,
                        new SmallPointedStoneFeatureConfig(0.2F, StoneBlockSetRegistryME.GALONN_SET.baseBlocks.base().getDefaultState(), BlockRegistryME.POINTED_GALONN.getDefaultState(), 0.7F, 0.5F, 0.5F),
                        EnvironmentScanPlacementModifier.of(Direction.UP, BlockPredicate.solid(), BlockPredicate.IS_AIR_OR_WATER, 12),
                        RandomOffsetPlacementModifier.vertically(ConstantIntProvider.create(-1))))));

        ConfiguredFeatures.register(featureRegisterable, IZHER_ABAN_CLUSTER, FeatureRegistryME.CLUSTER, new ClusterFeatureConfig(12,
                StoneBlockSetRegistryME.IZHERABAN_SET.baseBlocks.base().getDefaultState(), BlockRegistryME.POINTED_IZHERABAN.getDefaultState(), UniformIntProvider.create(3, 6),
                UniformIntProvider.create(2, 8), 1, 3, UniformIntProvider.create(2, 4), UniformFloatProvider.create(0.3F, 0.7F),
                ClampedNormalFloatProvider.create(0.1F, 0.3F, 0.1F, 0.9F), 0.1F, 3, 8));
        ConfiguredFeatures.register(featureRegisterable, LARGE_IZHER_ABAN, FeatureRegistryME.PILLAR, new PillarFeatureConfig(30, UniformIntProvider.create(3, 19),
                UniformFloatProvider.create(0.4f, 2.0f), 0.33f, UniformFloatProvider.create(0.3f, 0.9f), UniformFloatProvider.create(0.4f, 1.0f),
                UniformFloatProvider.create(0.0f, 0.3f), 4, 0.6f, StoneBlockSetRegistryME.IZHERABAN_SET.baseBlocks.base().getDefaultState()));
        ConfiguredFeatures.register(featureRegisterable, POINTED_IZHER_ABAN, Feature.SIMPLE_RANDOM_SELECTOR, new SimpleRandomFeatureConfig(RegistryEntryList.of(
                PlacedFeatures.createEntry(FeatureRegistryME.SMALL_POINTED_STONE,
                        new SmallPointedStoneFeatureConfig(0.2F, StoneBlockSetRegistryME.IZHERABAN_SET.baseBlocks.base().getDefaultState(), BlockRegistryME.POINTED_IZHERABAN.getDefaultState(), 0.7F, 0.5F, 0.5F),
                        EnvironmentScanPlacementModifier.of(Direction.DOWN, BlockPredicate.solid(), BlockPredicate.IS_AIR_OR_WATER, 12),
                        RandomOffsetPlacementModifier.vertically(ConstantIntProvider.create(1))), PlacedFeatures.createEntry(
                        FeatureRegistryME.SMALL_POINTED_STONE,
                        new SmallPointedStoneFeatureConfig(0.2F, StoneBlockSetRegistryME.IZHERABAN_SET.baseBlocks.base().getDefaultState(), BlockRegistryME.POINTED_IZHERABAN.getDefaultState(), 0.7F, 0.5F, 0.5F),
                        EnvironmentScanPlacementModifier.of(Direction.UP, BlockPredicate.solid(), BlockPredicate.IS_AIR_OR_WATER, 12),
                        RandomOffsetPlacementModifier.vertically(ConstantIntProvider.create(-1))))));

        ConfiguredFeatures.register(featureRegisterable, LIMESTONE_CLUSTER, FeatureRegistryME.CLUSTER, new ClusterFeatureConfig(12,
                StoneBlockSetRegistryME.LIMESTONE_SET.baseBlocks.base().getDefaultState(), BlockRegistryME.POINTED_LIMESTONE.getDefaultState(), UniformIntProvider.create(3, 6),
                UniformIntProvider.create(2, 8), 1, 3, UniformIntProvider.create(2, 4), UniformFloatProvider.create(0.3F, 0.7F),
                ClampedNormalFloatProvider.create(0.1F, 0.3F, 0.1F, 0.9F), 0.1F, 3, 8));
        ConfiguredFeatures.register(featureRegisterable, LARGE_LIMESTONE, FeatureRegistryME.PILLAR, new PillarFeatureConfig(30, UniformIntProvider.create(3, 19),
                UniformFloatProvider.create(0.4f, 2.0f), 0.33f, UniformFloatProvider.create(0.3f, 0.9f), UniformFloatProvider.create(0.4f, 1.0f),
                UniformFloatProvider.create(0.0f, 0.3f), 4, 0.6f, StoneBlockSetRegistryME.LIMESTONE_SET.baseBlocks.base().getDefaultState()));
        ConfiguredFeatures.register(featureRegisterable, POINTED_LIMESTONE, Feature.SIMPLE_RANDOM_SELECTOR, new SimpleRandomFeatureConfig(RegistryEntryList.of(
                PlacedFeatures.createEntry(FeatureRegistryME.SMALL_POINTED_STONE,
                        new SmallPointedStoneFeatureConfig(0.2F, StoneBlockSetRegistryME.LIMESTONE_SET.baseBlocks.base().getDefaultState(), BlockRegistryME.POINTED_LIMESTONE.getDefaultState(), 0.7F, 0.5F, 0.5F),
                        EnvironmentScanPlacementModifier.of(Direction.DOWN, BlockPredicate.solid(), BlockPredicate.IS_AIR_OR_WATER, 12),
                        RandomOffsetPlacementModifier.vertically(ConstantIntProvider.create(1))), PlacedFeatures.createEntry(
                                FeatureRegistryME.SMALL_POINTED_STONE,
                        new SmallPointedStoneFeatureConfig(0.2F, StoneBlockSetRegistryME.LIMESTONE_SET.baseBlocks.base().getDefaultState(), BlockRegistryME.POINTED_LIMESTONE.getDefaultState(), 0.7F, 0.5F, 0.5F),
                        EnvironmentScanPlacementModifier.of(Direction.UP, BlockPredicate.solid(), BlockPredicate.IS_AIR_OR_WATER, 12),
                        RandomOffsetPlacementModifier.vertically(ConstantIntProvider.create(-1))))));

        ConfiguredFeatures.register(featureRegisterable, PILLAR_BASALT, FeatureRegistryME.PILLAR, new PillarFeatureConfig(30, UniformIntProvider.create(3, 19),
                UniformFloatProvider.create(0.4f, 2.0f), 0.33f, UniformFloatProvider.create(0.3f, 0.9f), UniformFloatProvider.create(0.4f, 1.0f),
                UniformFloatProvider.create(0.0f, 0.3f), 4, 0.6f, Blocks.BASALT.getDefaultState()));
        ConfiguredFeatures.register(featureRegisterable, PILLAR_BLACKSTONE, FeatureRegistryME.PILLAR, new PillarFeatureConfig(30, UniformIntProvider.create(3, 19),
                UniformFloatProvider.create(0.4f, 2.0f), 0.33f, UniformFloatProvider.create(0.3f, 0.9f), UniformFloatProvider.create(0.4f, 1.0f),
                UniformFloatProvider.create(0.0f, 0.3f), 4, 0.6f, Blocks.BLACKSTONE.getDefaultState()));
        ConfiguredFeatures.register(featureRegisterable, PILLAR_PACKED_ICE, FeatureRegistryME.PILLAR, new PillarFeatureConfig(30, UniformIntProvider.create(3, 19),
                UniformFloatProvider.create(0.4f, 2.0f), 0.33f, UniformFloatProvider.create(0.3f, 0.9f), UniformFloatProvider.create(0.4f, 1.0f),
                UniformFloatProvider.create(0.0f, 0.3f), 4, 0.6f, Blocks.PACKED_ICE.getDefaultState()));
        ConfiguredFeatures.register(featureRegisterable, PILLAR_SMOOTH_SANDSTONE, FeatureRegistryME.PILLAR, new PillarFeatureConfig(30, UniformIntProvider.create(3, 19),
                UniformFloatProvider.create(0.4f, 2.0f), 0.33f, UniformFloatProvider.create(0.3f, 0.9f), UniformFloatProvider.create(0.4f, 1.0f),
                UniformFloatProvider.create(0.0f, 0.3f), 4, 0.6f, Blocks.SMOOTH_SANDSTONE.getDefaultState()));

        ConfiguredFeatures.register(featureRegisterable, ORE_COAL, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(coalList, 17, 0.25f));
        ConfiguredFeatures.register(featureRegisterable, ORE_COPPER, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(copperList, 15, 0.25f));
        ConfiguredFeatures.register(featureRegisterable, ORE_TIN, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(tinList, 12, 0.25f));
        ConfiguredFeatures.register(featureRegisterable, ORE_ZINC, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(zincList, 12, 0.25f));
        ConfiguredFeatures.register(featureRegisterable, ORE_LAPIS, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(lapisList, 6, 0.3f));
        ConfiguredFeatures.register(featureRegisterable, ORE_LEAD, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(leadList, 12, 0.3f));
        ConfiguredFeatures.register(featureRegisterable, ORE_QUARTZITE, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(quartziteList, 21, 0.4f));
        ConfiguredFeatures.register(featureRegisterable, ORE_IRON, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(ironList, 10, 0.3f));
        ConfiguredFeatures.register(featureRegisterable, ORE_SILVER, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(silverList, 7, 0.5f));
        ConfiguredFeatures.register(featureRegisterable, ORE_JADE, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(jadeList, 16, 0.5f));
        ConfiguredFeatures.register(featureRegisterable, ORE_GOLD, Feature.ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(goldList, 7, 0.42f));
        ConfiguredFeatures.register(featureRegisterable, ORE_GOLD_GREEN_TUFF, Feature.SCATTERED_ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(greenTuffTest, Blocks.RAW_GOLD_BLOCK.getDefaultState(), 1, 1.0f));
        ConfiguredFeatures.register(featureRegisterable, ORE_EMERALD, Feature.SCATTERED_ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(emeraldList, 5, 0.68f));
        ConfiguredFeatures.register(featureRegisterable, ORE_RUBY, Feature.SCATTERED_ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(rubyList, 5, 0.68f));
        ConfiguredFeatures.register(featureRegisterable, ORE_SAPPHIRE, Feature.SCATTERED_ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(sapphireList, 5, 0.68f));
        ConfiguredFeatures.register(featureRegisterable, ORE_ADAMANT, Feature.SCATTERED_ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(adamentList, 3, 0.72f));
        ConfiguredFeatures.register(featureRegisterable, ORE_MITHRIL, Feature.SCATTERED_ORE, new net.minecraft.world.gen.feature.OreFeatureConfig(mithrilList, 1, 1.0f));

        ConfiguredFeatures.register(featureRegisterable, PATCH_CAVE_AMANITA, Feature.RANDOM_PATCH,
                ConfiguredFeatures.createRandomPatchFeatureConfig(Feature.SIMPLE_BLOCK,
                        new SimpleBlockFeatureConfig(BlockStateProvider.of(NatureBlockRegistryME.CAVE_AMANITA))));
        ConfiguredFeatures.register(featureRegisterable, PATCH_CAVE_AMANITA_TILLER, Feature.FLOWER, new RandomPatchFeatureConfig(48, 6, 2,
                PlacedFeatures.createEntry(Feature.SIMPLE_BLOCK, new SimpleBlockFeatureConfig(new WeightedBlockStateProvider(get4StagesBlockBuilder(NatureBlockRegistryME.CAVE_AMANITA_TILLER))))));

        ConfiguredFeatures.register(featureRegisterable, PATCH_DEEP_FIRECAP, Feature.RANDOM_PATCH,
                ConfiguredFeatures.createRandomPatchFeatureConfig(Feature.SIMPLE_BLOCK,
                        new SimpleBlockFeatureConfig(BlockStateProvider.of(NatureBlockRegistryME.DEEP_FIRECAP))));
        ConfiguredFeatures.register(featureRegisterable, PATCH_DEEP_FIRECAP_TILLER, Feature.FLOWER, new RandomPatchFeatureConfig(48, 6, 2,
                PlacedFeatures.createEntry(Feature.SIMPLE_BLOCK, new SimpleBlockFeatureConfig(new WeightedBlockStateProvider(get4StagesBlockBuilder(NatureBlockRegistryME.DEEP_FIRECAP_TILLER))))));

        ConfiguredFeatures.register(featureRegisterable, PATCH_GHOSTSHROOM, Feature.RANDOM_PATCH,
                ConfiguredFeatures.createRandomPatchFeatureConfig(Feature.SIMPLE_BLOCK,
                        new SimpleBlockFeatureConfig(BlockStateProvider.of(NatureBlockRegistryME.GHOSTSHROOM))));
        ConfiguredFeatures.register(featureRegisterable, PATCH_GHOSTSHROOM_TILLER, Feature.FLOWER, new RandomPatchFeatureConfig(48, 6, 2,
                PlacedFeatures.createEntry(Feature.SIMPLE_BLOCK, new SimpleBlockFeatureConfig(new WeightedBlockStateProvider(get4StagesBlockBuilder(NatureBlockRegistryME.GHOSTSHROOM_TILLER))))));

        ConfiguredFeatures.register(featureRegisterable, PATCH_SKY_FIRECAP, Feature.RANDOM_PATCH,
                ConfiguredFeatures.createRandomPatchFeatureConfig(Feature.SIMPLE_BLOCK,
                        new SimpleBlockFeatureConfig(BlockStateProvider.of(NatureBlockRegistryME.SKY_FIRECAP))));
        ConfiguredFeatures.register(featureRegisterable, PATCH_SKY_FIRECAP_TILLER, Feature.FLOWER, new RandomPatchFeatureConfig(48, 6, 2,
                PlacedFeatures.createEntry(Feature.SIMPLE_BLOCK, new SimpleBlockFeatureConfig(new WeightedBlockStateProvider(get4StagesBlockBuilder(NatureBlockRegistryME.SKY_FIRECAP_TILLER))))));

        ConfiguredFeatures.register(featureRegisterable, PATCH_TUBESHROOMS, Feature.RANDOM_PATCH,
                ConfiguredFeatures.createRandomPatchFeatureConfig(Feature.SIMPLE_BLOCK,
                        new SimpleBlockFeatureConfig(BlockStateProvider.of(NatureBlockRegistryME.TUBESHRROM))));
        ConfiguredFeatures.register(featureRegisterable, PATCH_TALL_TUBESHROOMS, Feature.RANDOM_PATCH,
                ConfiguredFeatures.createRandomPatchFeatureConfig(Feature.SIMPLE_BLOCK,
                        new SimpleBlockFeatureConfig(BlockStateProvider.of(NatureBlockRegistryME.TALL_TUBESHROOM))));

        ConfiguredFeatures.register(featureRegisterable, PATCH_TRUMPET_SHROOM, Feature.RANDOM_PATCH,
                ConfiguredFeatures.createRandomPatchFeatureConfig(Feature.SIMPLE_BLOCK,
                        new SimpleBlockFeatureConfig(BlockStateProvider.of(NatureBlockRegistryME.TRUMPET_SHROOM))));
        ConfiguredFeatures.register(featureRegisterable, PATCH_TALL_TRUMPET_SHROOM, Feature.RANDOM_PATCH,
                ConfiguredFeatures.createRandomPatchFeatureConfig(Feature.SIMPLE_BLOCK,
                        new SimpleBlockFeatureConfig(BlockStateProvider.of(NatureBlockRegistryME.TALL_TRUMPET_SHROOM))));

        ConfiguredFeatures.register(featureRegisterable, PATCH_VIOLET_CAPS, Feature.RANDOM_PATCH,
                ConfiguredFeatures.createRandomPatchFeatureConfig(Feature.SIMPLE_BLOCK,
                        new SimpleBlockFeatureConfig(BlockStateProvider.of(NatureBlockRegistryME.VIOLET_CAPS))));
        ConfiguredFeatures.register(featureRegisterable, PATCH_VIOLET_CAPS_TILLER, Feature.FLOWER, new RandomPatchFeatureConfig(48, 6, 2,
                PlacedFeatures.createEntry(Feature.SIMPLE_BLOCK, new SimpleBlockFeatureConfig(new WeightedBlockStateProvider(get4StagesBlockBuilder(NatureBlockRegistryME.VIOLET_CAPS_TILLER))))));

        ConfiguredFeatures.register(featureRegisterable, PATCH_YELLOW_AMANITA, Feature.RANDOM_PATCH,
                ConfiguredFeatures.createRandomPatchFeatureConfig(Feature.SIMPLE_BLOCK,
                        new SimpleBlockFeatureConfig(BlockStateProvider.of(NatureBlockRegistryME.YELLOW_AMANITA))));
        ConfiguredFeatures.register(featureRegisterable, PATCH_YELLOW_AMANITA_TILLER, Feature.FLOWER, new RandomPatchFeatureConfig(48, 6, 2,
                PlacedFeatures.createEntry(Feature.SIMPLE_BLOCK, new SimpleBlockFeatureConfig(new WeightedBlockStateProvider(get4StagesBlockBuilder(NatureBlockRegistryME.YELLOW_AMANITA_TILLER))))));

        ConfiguredFeatures.register(featureRegisterable, GLOWWORM_WEBBING, Feature.BLOCK_COLUMN,
                new BlockColumnFeatureConfig(List.of(
                        BlockColumnFeatureConfig.createLayer(UniformIntProvider.create(2, 8), BlockStateProvider.of(NatureBlockRegistryME.GLOWWORM_MAIN)),
                        BlockColumnFeatureConfig.createLayer(ConstantIntProvider.create(1), BlockStateProvider.of(NatureBlockRegistryME.GLOWWORM_WEBBING))),
                        Direction.DOWN, BlockPredicate.IS_AIR, true));

        ConfiguredFeatures.register(featureRegisterable, DROOPING_ICICLES, Feature.BLOCK_COLUMN,
                new BlockColumnFeatureConfig(List.of(
                        BlockColumnFeatureConfig.createLayer(UniformIntProvider.create(1, 5), BlockStateProvider.of(NatureBlockRegistryME.DROOPING_ICICLES.getDefaultState().with(DroopingIciclesBlock.HALF, DoubleBlockHalf.UPPER))),
                        BlockColumnFeatureConfig.createLayer(ConstantIntProvider.create(1), BlockStateProvider.of(NatureBlockRegistryME.DROOPING_ICICLES.getDefaultState().with(DroopingIciclesBlock.HALF, DoubleBlockHalf.LOWER)))),
                        Direction.DOWN, BlockPredicate.IS_AIR, true));
        ConfiguredFeatures.register(featureRegisterable, SHORT_ICICLES, Feature.BLOCK_COLUMN,
                new BlockColumnFeatureConfig(List.of(
                        BlockColumnFeatureConfig.createLayer(ConstantIntProvider.create(1), BlockStateProvider.of(NatureBlockRegistryME.SHORT_ICICLES))),
                        Direction.DOWN, BlockPredicate.IS_AIR, true));

        RegistryEntryList<Block> stickyBlocks = RegistryEntryList.of(Block::getRegistryEntry, Blocks.STONE, Blocks.SNOW, Blocks.ANDESITE, Blocks.DIORITE, Blocks.GRANITE, Blocks.DRIPSTONE_BLOCK, Blocks.CALCITE,
                Blocks.TUFF, Blocks.DEEPSLATE, Blocks.ICE, Blocks.BLUE_ICE);
        ConfiguredFeatures.register(featureRegisterable, STICKY_ICE, Feature.MULTIFACE_GROWTH,
                new MultifaceGrowthFeatureConfig((MultifaceGrowthBlock) NatureBlockRegistryME.STICKY_ICE, 20, false, true, true, 0.5F, stickyBlocks));
        ConfiguredFeatures.register(featureRegisterable, STICKY_SNOW, Feature.MULTIFACE_GROWTH,
                new MultifaceGrowthFeatureConfig((MultifaceGrowthBlock) NatureBlockRegistryME.STICKY_SNOW, 20, false, true, true, 0.5F, stickyBlocks));


        ConfiguredFeatures.register(featureRegisterable, SPRING_LAVA, Feature.SPRING_FEATURE, new SpringFeatureConfig(Fluids.LAVA.getDefaultState(),
                true, 4, 1, RegistryEntryList.of(Block::getRegistryEntry, StoneBlockSetRegistryME.NURGON_SET.baseBlocks.base(), StoneBlockSetRegistryME.MEDGON_SET.baseBlocks.base())));
    }

    public static RegistryKey<ConfiguredFeature<?, ?>> registerKey(String name) {
        return RegistryKey.of(RegistryKeys.CONFIGURED_FEATURE, Identifier.of(MiddleEarth.MOD_ID, name));
    }

    private static void registerGeode(RegistryKey<ConfiguredFeature<?, ?>> registryKey, Registerable<ConfiguredFeature<?, ?>> featureRegisterable, Block geodeBlock, Block budding, Block smallBud, Block mediumBud, Block largeBud, Block cluster, Block inner) {
        ConfiguredFeatures.register(featureRegisterable, registryKey, Feature.GEODE, new GeodeFeatureConfig(
                new GeodeLayerConfig(BlockStateProvider.of(Blocks.AIR), BlockStateProvider.of(geodeBlock), BlockStateProvider.of(budding),
                        BlockStateProvider.of(inner), BlockStateProvider.of(Blocks.SMOOTH_BASALT), List.of(smallBud.getDefaultState(),
                        mediumBud.getDefaultState(), largeBud.getDefaultState(), cluster.getDefaultState()),
                        BlockTags.FEATURES_CANNOT_REPLACE, BlockTags.GEODE_INVALID_BLOCKS),
                new GeodeLayerThicknessConfig(1.7, 2.2, 3.2, 4.2),
                new GeodeCrackConfig(0.95, 2.0, 2), 0.35, 0.083,
                true, UniformIntProvider.create(3, 4), UniformIntProvider.create(2, 3), UniformIntProvider.create(1, 2),
                -16, 16, 0.05, 1));
    }

    public static WeightedPool.Builder<net.minecraft.block.BlockState> get4StagesBlockBuilder(Block tiller) {
        var builder = WeightedPool.<BlockState>builder();
        for (int i = 1; i <= 4; ++i) {
            for (Direction direction : Direction.Type.HORIZONTAL) {
                builder.add((tiller.getDefaultState()
                        .with(FlowerbedBlock.FLOWER_AMOUNT, i)).with(FlowerbedBlock.HORIZONTAL_FACING, direction), 1);
            }
        }
        return builder;
    }
}
