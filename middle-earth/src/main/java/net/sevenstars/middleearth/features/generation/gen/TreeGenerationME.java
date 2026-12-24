package net.sevenstars.middleearth.features.generation.gen;

import net.sevenstars.middleearth.utils.RegistryUtils;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.foliages.OvalFoliagePlacer;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.foliages.PalmFoliagePlacer;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.foliages.ClusterFoliagePlacer;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.trunks.*;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.foliage.FoliagePlacerType;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.ForestFloorFeature;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.ForestFloors;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.CinnamonBark;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.UnderstoryFeature;
import net.minecraft.world.gen.trunk.TrunkPlacerType;
import net.minecraft.world.gen.treedecorator.TreeDecoratorType;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.decorators.BlossomAccentsTreeDecorator;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.decorators.HangingLanternsTreeDecorator;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.decorators.HangingVinesTreeDecorator;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.decorators.RootTangleTreeDecorator;

public class TreeGenerationME {
    public static final Registry<TrunkPlacerType<?>> trunkRegistry = Registries.TRUNK_PLACER_TYPE;
    public static final Registry<FoliagePlacerType<?>> foliageRegistry = Registries.FOLIAGE_PLACER_TYPE;

    public static final TrunkPlacerType<ArcTrunkPlacer> ARC_TRUNK_PLACER = RegistryUtils.register(
            trunkRegistry, "arc_trunk", new TrunkPlacerType<>(ArcTrunkPlacer.CODEC)
    );
    public static final TrunkPlacerType<LargeTrunkPlacer> LARGE_TRUNK_PLACER = RegistryUtils.register(
            trunkRegistry, "large_trunk", new TrunkPlacerType<>(LargeTrunkPlacer.CODEC)
    );
    public static final TrunkPlacerType<CanopyTrunkPlacer> CANOPY_TRUNK_PLACER = RegistryUtils.register(
            trunkRegistry, "canopy_trunk", new TrunkPlacerType<>(CanopyTrunkPlacer.CODEC)
    );
    public static final TrunkPlacerType<CanopyTrunkStructurePlacer> CANOPY_TRUNK_STRUCTURE_PLACER = RegistryUtils.register(
            trunkRegistry, "canopy_trunk_structure", new TrunkPlacerType<>(CanopyTrunkStructurePlacer.CODEC)
    );
    public static final TrunkPlacerType<SpruceTrunkPlacer> SPRUCE_TRUNK_PLACER = RegistryUtils.register(
            trunkRegistry, "spruce_trunk", new TrunkPlacerType<>(SpruceTrunkPlacer.CODEC)
    );

    public static final net.minecraft.world.gen.placementmodifier.PlacementModifierType<net.sevenstars.middleearth.features.generation.worldfeatures.tree.HardinessPlacementModifier> HARDINESS =
        net.minecraft.registry.Registry.register(net.minecraft.registry.Registries.PLACEMENT_MODIFIER_TYPE, net.sevenstars.middleearth.MiddleEarth.id("hardiness"),
            net.sevenstars.middleearth.features.generation.worldfeatures.tree.HardinessPlacementModifier.TYPE);

    public static final TrunkPlacerType<BroadleafTrunkPlacer> BROADLEAF_TRUNK_PLACER = RegistryUtils.register(
            trunkRegistry, "broadleaf_trunk", new TrunkPlacerType<>(BroadleafTrunkPlacer.CODEC)
    );
    public static final TrunkPlacerType<AcaciaTrunkPlacer> ACACIA_TRUNK_PLACER = RegistryUtils.register(
            trunkRegistry, "acacia_trunk", new TrunkPlacerType<>(AcaciaTrunkPlacer.CODEC)
    );
    public static final TrunkPlacerType<SlenderTrunkPlacer> SLENDER_TRUNK_PLACER = RegistryUtils.register(
            trunkRegistry, "slender_trunk", new TrunkPlacerType<>(SlenderTrunkPlacer.CODEC)
    );
    public static final TrunkPlacerType<ConiferTrunkPlacer> CONIFER_TRUNK_PLACER = RegistryUtils.register(
            trunkRegistry, "conifer_trunk", new TrunkPlacerType<>(ConiferTrunkPlacer.CODEC)
    );
    public static final TrunkPlacerType<PineTrunkPlacer> PINE_TRUNK_PLACER = RegistryUtils.register(
            trunkRegistry, "pine_trunk", new TrunkPlacerType<>(PineTrunkPlacer.CODEC)
    );

    public static final TrunkPlacerType<WillowTrunkPlacer> WILLOW_TRUNK_PLACER = RegistryUtils.register(
            trunkRegistry, "willow_trunk", new TrunkPlacerType<>(WillowTrunkPlacer.CODEC)
    );
    public static final TrunkPlacerType<MallornTrunkPlacer> MALLORN_TRUNK_PLACER = RegistryUtils.register(
            trunkRegistry, "mallorn_trunk", new TrunkPlacerType<>(MallornTrunkPlacer.CODEC)
    );

    public static final TreeDecoratorType<HangingVinesTreeDecorator> HANGING_VINES_DECORATOR = RegistryUtils.register(
            Registries.TREE_DECORATOR_TYPE, "hanging_vines", new TreeDecoratorType<>(HangingVinesTreeDecorator.CODEC)
    );

    public static final TreeDecoratorType<HangingLanternsTreeDecorator> HANGING_LANTERNS_DECORATOR = RegistryUtils.register(
            Registries.TREE_DECORATOR_TYPE, "hanging_lanterns", new TreeDecoratorType<>(HangingLanternsTreeDecorator.CODEC)
    );

    public static final TreeDecoratorType<BlossomAccentsTreeDecorator> BLOSSOM_ACCENTS_DECORATOR = RegistryUtils.register(
            Registries.TREE_DECORATOR_TYPE, "blossom_accents", new TreeDecoratorType<>(BlossomAccentsTreeDecorator.CODEC)
    );

    public static final TreeDecoratorType<RootTangleTreeDecorator> ROOT_TANGLE_DECORATOR = RegistryUtils.register(
            Registries.TREE_DECORATOR_TYPE, "root_tangle", new TreeDecoratorType<>(RootTangleTreeDecorator.CODEC)
    );

    public static final FoliagePlacerType<ClusterFoliagePlacer> CLUSTER_FOLIAGE = RegistryUtils.register(
            foliageRegistry, "cluster_foliage", new FoliagePlacerType<>(ClusterFoliagePlacer.CODEC)
    );
    public static final FoliagePlacerType<OvalFoliagePlacer> OVAL_FOLIAGE = RegistryUtils.register(
            foliageRegistry, "oval_foliage", new FoliagePlacerType<>(OvalFoliagePlacer.CODEC)
    );
    public static final FoliagePlacerType<PalmFoliagePlacer> PALM_FOLIAGE = RegistryUtils.register(
            foliageRegistry, "palm_foliage", new FoliagePlacerType<>(PalmFoliagePlacer.CODEC)
    );

    // forest understory (young growth) and forest floor, both run after a forest's big trees
    public static final Feature<DefaultFeatureConfig> UNDERSTORY = RegistryUtils.register(
            Registries.FEATURE, "understory", new UnderstoryFeature(DefaultFeatureConfig.CODEC)
    );
    public static final Feature<ForestFloorFeature.Config> FOREST_FLOOR = RegistryUtils.register(
            Registries.FEATURE, "forest_floor", new ForestFloorFeature(ForestFloorFeature.Config.CODEC)
    );

    public static void generateTrees() {
        ForestFloors.addToBiomes();
        CinnamonBark.register();
    }
}
