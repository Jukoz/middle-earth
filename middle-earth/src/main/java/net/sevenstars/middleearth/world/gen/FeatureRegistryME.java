package net.sevenstars.middleearth.world.gen;

import com.google.common.collect.Sets;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;
import net.sevenstars.middleearth.features.building.WoodBlockSetRegistryME;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.world.features.boulder.BigBoulderFeature;
import net.sevenstars.middleearth.world.features.boulder.BigBoulderFeatureConfig;
import net.sevenstars.middleearth.world.features.chain.ChainFeature;
import net.sevenstars.middleearth.world.features.chain.ChainFeatureConfig;
import net.sevenstars.middleearth.world.features.columns.*;
import net.sevenstars.middleearth.world.features.deltas.DeltaFeature;
import net.sevenstars.middleearth.world.features.growth.MultifaceStateFeature;
import net.sevenstars.middleearth.world.features.growth.MultifaceStateFeatureConfig;
import net.sevenstars.middleearth.world.features.ores.OreFeature;
import net.sevenstars.middleearth.world.features.ores.OreFeatureConfigME;
import net.sevenstars.middleearth.world.features.ores.SurfaceOreFeature;
import net.sevenstars.middleearth.world.features.pillar.PillarFeature;
import net.sevenstars.middleearth.world.features.pillar.PillarFeatureConfig;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.world.gen.feature.*;
import net.sevenstars.middleearth.world.features.platedfood.PlatedFoodFeature;
import net.sevenstars.middleearth.world.features.platedfood.PlatedFoodFeatureConfig;

import java.util.Set;

public class FeatureRegistryME {
    private static final Set<Block> COLUMNS_CANNOT_REPLACE = Set.of(Blocks.LAVA, Blocks.BEDROCK, Blocks.MAGMA_BLOCK, Blocks.SOUL_SAND, Blocks.CHEST, Blocks.SPAWNER);
    private static final Set<Block> CAVE_COLUMNS_CANNOT_REPLACE = Sets.union(COLUMNS_CANNOT_REPLACE,
            Set.of(Blocks.NETHER_BRICKS, Blocks.NETHER_BRICK_FENCE, Blocks.NETHER_BRICK_STAIRS, Blocks.NETHER_WART));

    public static Feature<DeltaFeatureConfig> DELTA_FEATURE = register("delta_feature", new DeltaFeature(DeltaFeatureConfig.CODEC));

    public static Feature<net.minecraft.world.gen.feature.OreFeatureConfig> SURFACE_ORE = register("surface_ore", new SurfaceOreFeature(net.minecraft.world.gen.feature.OreFeatureConfig.CODEC));
    public static Feature<ClusterFeatureConfig> CLUSTER = register("cluster", new ClusterFeature(ClusterFeatureConfig.CODEC));
    public static Feature<SmallPointedStoneFeatureConfig> SMALL_POINTED_STONE = register("small_pointed_stone", new SmallPointedStoneFeature(SmallPointedStoneFeatureConfig.CODEC));
    public static Feature<PillarFeatureConfig> PILLAR = register("pillar", new PillarFeature(PillarFeatureConfig.CODEC));
    public static Feature<ColumnsFeatureConfig> CAVE_COLUMN = register("cave_columns", new ColumnsFeature(ColumnsFeatureConfig.CODEC, CAVE_COLUMNS_CANNOT_REPLACE));
    public static Feature<MultifaceStateFeatureConfig> MULTIFACE_PERSISTENT = register("multiface_persistent", new MultifaceStateFeature(MultifaceStateFeatureConfig.CODEC));
    public static Feature<ColumnsFeatureConfig> COLUMNS = register("columns", new ColumnsFeature(ColumnsFeatureConfig.CODEC, COLUMNS_CANNOT_REPLACE));
    public static Feature<BigBoulderFeatureConfig> BIG_BOULDER = register("big_boulder", new BigBoulderFeature(BigBoulderFeatureConfig.CODEC));
    public static Feature<OreFeatureConfigME> ORE = register("ore", new OreFeature(OreFeatureConfigME.CODEC));
    public static Feature<ChainFeatureConfig> CHAIN = register("chain", new ChainFeature(ChainFeatureConfig.CODEC));
    public static Feature<PlatedFoodFeatureConfig> PLATED_FOOD = register("plated_food", new PlatedFoodFeature(PlatedFoodFeatureConfig.CODEC));
    public static final Feature<DefaultFeatureConfig> MIRKWOOD_VINE = register("mirkwood_vine", new HangingVinesFeature(DefaultFeatureConfig.CODEC, NatureBlockRegistryME.MIRKWOOD_VINES, WoodBlockSetRegistryME.MIRKWOOD_SET));
    public static final Feature<DefaultFeatureConfig> WILLOW_VINE = register("willow_vine", new HangingVinesFeature(DefaultFeatureConfig.CODEC, NatureBlockRegistryME.WILLOW_VINES, WoodBlockSetRegistryME.WILLOW_SET));

    public static void init() {
        MiddleEarth.LOGGER.logInfoMsg("Registering new features");
    }

    private static <C extends FeatureConfig, F extends Feature<C>> F register(String name, F feature) {
        return (F) Registry.register(Registries.FEATURE, Identifier.of(MiddleEarth.MOD_ID, name), feature);
    }
}
