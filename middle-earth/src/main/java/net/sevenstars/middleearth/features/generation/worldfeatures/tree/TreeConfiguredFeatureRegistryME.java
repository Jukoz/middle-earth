package net.sevenstars.middleearth.features.generation.worldfeatures.tree;

import com.google.common.collect.ImmutableList;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.registration.BlockRegistryME;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;
import net.sevenstars.middleearth.features.building.WoodBlockSetRegistryME;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.foliages.OvalFoliagePlacer;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.foliages.ClusterFoliagePlacer;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.foliages.PalmFoliagePlacer;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.trunks.*;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.decorators.HangingVinesTreeDecorator;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.decorators.BlossomAccentsTreeDecorator;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.decorators.HangingLanternsTreeDecorator;
import net.sevenstars.middleearth.block.registration.DecorativeBlockRegistryME;
import net.sevenstars.middleearth.block.special.toggeable_lights.AbstractToggeableLightBlock;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.decorators.RootTangleTreeDecorator;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.Growth;
import net.minecraft.world.gen.foliage.FoliagePlacer;
import net.minecraft.world.gen.trunk.TrunkPlacer;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registerable;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.intprovider.ConstantIntProvider;
import net.minecraft.util.math.intprovider.UniformIntProvider;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.PlacedFeature;
import net.minecraft.world.gen.feature.PlacedFeatures;
import net.minecraft.world.gen.feature.RandomFeatureConfig;
import net.minecraft.world.gen.feature.RandomFeatureEntry;
import net.minecraft.world.gen.feature.FeatureConfig;
import net.minecraft.world.gen.feature.TreeFeatureConfig;
import net.minecraft.world.gen.feature.size.TwoLayersFeatureSize;
import net.minecraft.world.gen.foliage.BlobFoliagePlacer;
import net.minecraft.world.gen.foliage.BushFoliagePlacer;
import net.minecraft.world.gen.foliage.PineFoliagePlacer;
import net.minecraft.world.gen.foliage.SpruceFoliagePlacer;
import net.minecraft.world.gen.stateprovider.BlockStateProvider;
import net.minecraft.world.gen.treedecorator.BeehiveTreeDecorator;
import net.minecraft.world.gen.treedecorator.LeavesVineTreeDecorator;
import net.minecraft.world.gen.trunk.StraightTrunkPlacer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public class TreeConfiguredFeatureRegistryME {
    public static final RegistryKey<ConfiguredFeature<?, ?>> ASPEN_TREE_KEY = registerKey("aspen_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> BEECH_TREE_KEY = registerKey("beech_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> BIRCH_TREE_KEY = registerKey("birch_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> CHESTNUT_TREE_KEY = registerKey("chestnut_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> DARK_OAK_TREE_KEY = registerKey("dark_oak_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> MEGA_DARK_OAK_TREE_KEY = registerKey("mega_dark_oak_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> MEGA_BIRCH_TREE_KEY = registerKey("mega_birch_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> DEADWOOD_TREE_KEY = registerKey("deadwood_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> FIR_TREE_KEY = registerKey("fir_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ASH_TREE_KEY = registerKey("ash_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> LINDEN_TREE_KEY = registerKey("linden_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ROWAN_TREE_KEY = registerKey("rowan_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> MEGA_BEECH_TREE_KEY = registerKey("mega_beech_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> MEGA_CHESTNUT_TREE_KEY = registerKey("mega_chestnut_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> MEGA_FIR_TREE_KEY = registerKey("mega_fir_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> HOLLY_TREE_KEY = registerKey("holy_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> CINNAMON_TREE_KEY = registerKey("cinnamon_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> CLOVE_TREE_KEY = registerKey("clove_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> NUTMEG_TREE_KEY = registerKey("nutmeg_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> LARCH_TREE_KEY = registerKey("larch_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> BLACK_LEBETHRON_TREE_KEY = registerKey("black_lebethron_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> WHITE_LEBETHRON_TREE_KEY = registerKey("white_lebethron_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> SMALL_MIRKWOOD_TREE_KEY = registerKey("small_mirkwood_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> MIRKWOOD_TREE_KEY = registerKey("mirkwood_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> DEAD_MIRKWOOD_TREE_KEY = registerKey("dead_mirkwood_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> MEGA_MIRKWOOD_TREE_KEY = registerKey("mega_mirkwood_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> DEAD_MEGA_MIRKWOOD_TREE_KEY = registerKey("dead_mega_mirkwood_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> MALLORN_TREE_KEY = registerKey("mallorn_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> SMALL_MALLORN_TREE_KEY = registerKey("small_mallorn_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> MALLORN_BUSH_KEY = registerKey("mallorn_bush");
    public static final RegistryKey<ConfiguredFeature<?, ?>> MALLORN_FLOWERING_BUSH_KEY = registerKey("mallorn_flowering_bush");
    public static final RegistryKey<ConfiguredFeature<?, ?>> MEGA_MALLORN_TREE_KEY = registerKey("mega_mallorn_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> MEGA_MALLORN_STRUCTURE_TREE_KEY = registerKey("mega_mallorn_structure_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> MAPLE_TREE_KEY = registerKey("maple_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> YELLOW_MAPLE_TREE_KEY = registerKey("yellow_maple_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ORANGE_MAPLE_TREE_KEY = registerKey("orange_maple_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> RED_MAPLE_TREE_KEY = registerKey("red_maple_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> SILVER_MAPLE_TREE_KEY = registerKey("silver_maple_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> SILVER_YELLOW_MAPLE_TREE_KEY = registerKey("silver_yellow_maple_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> SILVER_ORANGE_MAPLE_TREE_KEY = registerKey("silver_orange_maple_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> SILVER_RED_MAPLE_TREE_KEY = registerKey("silver_red_maple_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> OAK_BUSH_TREE_KEY = registerKey("silver_oak_bush_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> OAK_TREE_KEY = registerKey("oak_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> BEES_OAK_TREE_KEY = registerKey("bees_oak_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> CHERRY_TREE_KEY = registerKey("cherry_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> BEES_CHERRY_TREE_KEY = registerKey("bees_cherry_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ANCIENT_CHERRY_TREE_KEY = registerKey("ancient_cherry_tree");
    // ME stand-ins for vanilla's plains and birch-and-oak tree mixes, so ME biomes never place vanilla oaks
    public static final RegistryKey<ConfiguredFeature<?, ?>> PLAINS_TREES_KEY = registerKey("plains_trees");
    public static final RegistryKey<ConfiguredFeature<?, ?>> BIRCH_AND_OAK_TREES_KEY = registerKey("birch_and_oak_trees");
    public static final RegistryKey<ConfiguredFeature<?, ?>> OAK_TREE_VINES_KEY = registerKey("oak_vines_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> OAK_SMALL_TREE_VINES_KEY = registerKey("oak_small_vines_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> MEGA_OAK_TREE_KEY = registerKey("mega_oak_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> PALM_TREE_KEY = registerKey("palm_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> WHITE_PALM_TREE_KEY = registerKey("white_palm_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> PINE_TREE_KEY = registerKey("pine_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> DEAD_PINE_TREE_KEY = registerKey("dead_pine_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> DRY_PINE_TREE_KEY = registerKey("dry_pine_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> DRY_PINE_BUSH_TREE_KEY = registerKey("dry_pine_bush_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> BLACK_PINE_TREE_KEY = registerKey("black_pine_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> DEAD_BLACK_PINE_TREE_KEY = registerKey("dead_black_pine_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> DELDUWATH_PINE_TREE_KEY = registerKey("delduwath_pine_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> DEAD_DELDUWATH_PINE_TREE_KEY = registerKey("dead_delduwath_pine_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> THON_VELEG_TREE_KEY = registerKey("thon_veleg_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> MEGA_THON_VELEG_TREE_KEY = registerKey("mega_thon_veleg_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ROTTEN_TREE_KEY = registerKey("rotten_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> SCORCHED_TREE_KEY = registerKey("scorched_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> SPRUCE_TREE_KEY = registerKey("spruce_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> SPRUCE_BUSH_TREE_KEY = registerKey("spruce_bush_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> WHITE_SPRUCE_TREE_KEY = registerKey("white_spruce_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> WHITE_SPRUCE_BUSH_TREE_KEY = registerKey("white_spruce_bush_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> WILLOW_TREE_KEY = registerKey("willow_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> UMBRELLA_THORN_TREE_KEY = registerKey("umbrella_thorn_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> SCRUB_THORN_TREE_KEY = registerKey("scrub_thorn_tree");

    public static void bootstrap(Registerable<ConfiguredFeature<?, ?>> context) {
        ForestFloors.bootstrapConfigured(context);
        FruitTrees.bootstrapConfigured(context);
        RegistryEntryLookup<Block> registryEntryLookup = context.getRegistryLookup(RegistryKeys.BLOCK);
        final ArrayList<BlockState> emptyList = new ArrayList<>();
        final List<BlockState> mallornLeaves = List.of(WoodBlockSetRegistryME.MALLORN_SET.leaves.getDefaultState());
        // a few blossoms, one or two leaves at a time, on about a third of mallorns
        final BlossomAccentsTreeDecorator mallornBlossoms = new BlossomAccentsTreeDecorator(NatureBlockRegistryME.FLOWERING_MALLORN_LEAVES.getDefaultState(), 0.35f, 2, 5, 0.4f);
        // now and then a few lit elven lanterns hung on ropes under the limbs
        final HangingLanternsTreeDecorator mallornLanterns = new HangingLanternsTreeDecorator(DecorativeBlockRegistryME.ROPE.getDefaultState(),
            DecorativeBlockRegistryME.ELVEN_LANTERN.getDefaultState().with(AbstractToggeableLightBlock.LIT, true), 0.15f, 3);
        final ArrayList<BlockState> hollyLeaves = new ArrayList<>(Arrays.asList(WoodBlockSetRegistryME.HOLLY_SET.leaves.getDefaultState(), WoodBlockSetRegistryME.HOLLY_SET.leaves.getDefaultState(), NatureBlockRegistryME.BERRY_HOLLY_LEAVES.getDefaultState()));

        register(context, ASPEN_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.ASPEN_SET.logBlocks.log(),
            new SlenderTrunkPlacer(11, 3, 0, growth(0.18f, 0.7f, 4.5f, 22f), 0.4f, 2.8f, 35f, 0.95f, 0.4f, 0.5f),
            WoodBlockSetRegistryME.ASPEN_SET.leaves, slenderPads(leaves(WoodBlockSetRegistryME.ASPEN_SET.leaves))).build());
        
        // umbrella thorn: a leaning trunk forked into spreading limbs under flat, wide crowns; the scrub form stays low and bushy
        register(context, UMBRELLA_THORN_TREE_KEY, Feature.TREE, procedural(Blocks.ACACIA_LOG,
            new AcaciaTrunkPlacer(9, 2, 0, growth(0.18f, 1.1f, 3f, 13f), 0.45f, 0.5f, 0.75f, 5.5f, 0.5f),
            NatureBlockRegistryME.UMBRELLA_THORN_LEAVES, thornCanopy(leaves(NatureBlockRegistryME.UMBRELLA_THORN_LEAVES))).build());
        register(context, SCRUB_THORN_TREE_KEY, Feature.TREE, procedural(Blocks.ACACIA_LOG,
            new AcaciaTrunkPlacer(5, 1, 0, growth(0.18f, 0.7f, 2f, 6f), 0.6f, 0.35f, 0.9f, 3.5f, 0.2f),
            NatureBlockRegistryME.UMBRELLA_THORN_LEAVES, thornCanopy(leaves(NatureBlockRegistryME.UMBRELLA_THORN_LEAVES))).build());

        register(context, BEECH_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.BEECH_SET.logBlocks.log(),
            new BroadleafTrunkPlacer(13, 3, 0, growth(0.2f, 1.3f, 5f, 35f), 0.75f, 0.15f, 0.25f, 5f, 6f, 100, 0.1f, 0.2f, 0.05f, 0.45f),
            WoodBlockSetRegistryME.BEECH_SET.leaves, broadleafPads(leaves(WoodBlockSetRegistryME.BEECH_SET.leaves))).build());

        register(context, BIRCH_TREE_KEY, Feature.TREE, procedural(Blocks.BIRCH_LOG,
            new SlenderTrunkPlacer(13, 3, 0, growth(0.18f, 0.75f, 4.5f, 24f), 0.4f, 3.2f, 45f, 0.7f, 0.6f, 0.4f),
            Blocks.BIRCH_LEAVES, slenderPads(leaves(Blocks.BIRCH_LEAVES))).build());
        register(context, MEGA_BIRCH_TREE_KEY, Feature.TREE, procedural(Blocks.BIRCH_LOG,
            new SlenderTrunkPlacer(18, 3, 0, growth(0.5f, 1f, 0.2f, 1.6f, 8f, 36f).withRoots(4, 0f), 0.4f, 4f, 45f, 0.75f, 0.5f, 0.5f),
            Blocks.BIRCH_LEAVES, slenderPads(leaves(Blocks.BIRCH_LEAVES))).build());

        register(context, CHESTNUT_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.CHESTNUT_SET.logBlocks.log(),
            new BroadleafTrunkPlacer(8, 2, 0, growth(0.2f, 1.4f, 5f, 30f), 0.4f, 0.3f, 0.5f, 6.5f, 5.5f, 90, 0.3f, 0.5f, 0.2f, 0f),
            WoodBlockSetRegistryME.CHESTNUT_SET.leaves, broadleafPads(leaves(WoodBlockSetRegistryME.CHESTNUT_SET.leaves))).build());

        register(context, DARK_OAK_TREE_KEY, Feature.TREE, procedural(Blocks.DARK_OAK_LOG,
            new BroadleafTrunkPlacer(9, 2, 0, growth(0.2f, 1.6f, 5f, 28f), 0.4f, 0.25f, 0.5f, 6f, 5f, 95, 0.2f, 0.4f, 0.35f, 0f),
            Blocks.DARK_OAK_LEAVES, broadleafPads(leaves(Blocks.DARK_OAK_LEAVES))).build());
        register(context, MEGA_DARK_OAK_TREE_KEY, Feature.TREE, procedural(Blocks.DARK_OAK_LOG,
            new BroadleafTrunkPlacer(14, 3, 0, growth(0.5f, 1f, 0.25f, 2.6f, 10f, 34f).withRoots(6, 0.1f), 0.4f, 0.2f, 0.35f, 9f, 7f, 150, 0.25f, 0.5f, 0.3f, 0f),
            Blocks.DARK_OAK_LEAVES, broadleafPads(leaves(Blocks.DARK_OAK_LEAVES))).build());

        register(context, DEADWOOD_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.DEADWOOD_SET.logBlocks.log(),
            new BroadleafTrunkPlacer(10, 2, 0, growth(0.4f, 1f, 0.2f, 1.3f, 5f, 18f).withSnag().withRoots(3, 0f), 0.5f, 0.35f, 0.8f, 4.5f, 4f, 50, 0.3f, 0.3f, 0.3f, 0f),
            Blocks.AIR, broadleafPads(List.of())).dirtProvider(BlockStateProvider.of(BlockRegistryME.FOUL_DIRT)).build());

        register(context, FIR_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.FIR_SET.logBlocks.log(),
            new ConiferTrunkPlacer(20, 5, 1, growth(0.2f, 1.3f, 5.4f, 45f), 0.1f, 1.3f, 5, 4f, 0.05f, 0.06f, 2, 0.4f),
            WoodBlockSetRegistryME.FIR_SET.leaves, coniferPads(leaves(WoodBlockSetRegistryME.FIR_SET.leaves), 0.15f)).build());

        // ash: tall and straight under a high, open crown; linden: a tall rounded dome; rowan: a small, light tree,
        // often several-stemmed
        register(context, ASH_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.ASH_SET.logBlocks.log(),
            new BroadleafTrunkPlacer(14, 3, 0, growth(0.2f, 1.3f, 5f, 32f), 0.6f, 0.08f, 0.1f, 5.5f, 6f, 100, 0.15f, 0.2f, 0.05f, 0.3f),
            WoodBlockSetRegistryME.ASH_SET.leaves, broadleafPads(leaves(WoodBlockSetRegistryME.ASH_SET.leaves))).build());
        register(context, LINDEN_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.LINDEN_SET.logBlocks.log(),
            new BroadleafTrunkPlacer(12, 3, 0, growth(0.2f, 1.4f, 5f, 32f), 0.5f, 0.08f, 0.1f, 6.5f, 8f, 120, 0.25f, 0.4f, 0.1f, 0.2f),
            WoodBlockSetRegistryME.LINDEN_SET.leaves, broadleafPads(leaves(WoodBlockSetRegistryME.LINDEN_SET.leaves))).build());
        register(context, ROWAN_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.ROWAN_SET.logBlocks.log(),
            new BroadleafTrunkPlacer(7, 2, 0, growth(0.2f, 0.8f, 3.5f, 15f), 0.35f, 0.15f, 0.25f, 3.5f, 4f, 60, 0.15f, 0.1f, 0.4f, 0f),
            WoodBlockSetRegistryME.ROWAN_SET.leaves, broadleafPads(leaves(WoodBlockSetRegistryME.ROWAN_SET.leaves))).build());

        // the old giants of Fangorn and the Old Forest
        register(context, MEGA_BEECH_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.BEECH_SET.logBlocks.log(),
            new BroadleafTrunkPlacer(18, 3, 0, growth(0.5f, 1f, 0.25f, 2.4f, 10f, 40f).withRoots(6, 0f), 0.75f, 0.08f, 0.15f, 8f, 8f, 150, 0.1f, 0.2f, 0.05f, 0.45f),
            WoodBlockSetRegistryME.BEECH_SET.leaves, broadleafPads(leaves(WoodBlockSetRegistryME.BEECH_SET.leaves))).build());
        register(context, MEGA_CHESTNUT_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.CHESTNUT_SET.logBlocks.log(),
            new BroadleafTrunkPlacer(12, 3, 0, growth(0.5f, 1f, 0.25f, 2.6f, 10f, 34f).withRoots(6, 0.1f), 0.4f, 0.15f, 0.3f, 9.5f, 7f, 160, 0.3f, 0.5f, 0.2f, 0f),
            WoodBlockSetRegistryME.CHESTNUT_SET.leaves, broadleafPads(leaves(WoodBlockSetRegistryME.CHESTNUT_SET.leaves))).build());
        register(context, MEGA_FIR_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.FIR_SET.logBlocks.log(),
            new ConiferTrunkPlacer(28, 6, 1, growth(0.5f, 1f, 0.25f, 2.2f, 10f, 60f).withRoots(5, 0f), 0.1f, 1.3f, 5, 5f, 0.05f, 0.06f, 2, 0.4f),
            WoodBlockSetRegistryME.FIR_SET.leaves, coniferPads(leaves(WoodBlockSetRegistryME.FIR_SET.leaves), 0.15f)).build());

        register(context, HOLLY_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.HOLLY_SET.logBlocks.log(),
            new BroadleafTrunkPlacer(6, 2, 0, growth(0.2f, 0.8f, 3.2f, 14f), 0.3f, 0.15f, 0.3f, 3.5f, 5f, 60, 0.1f, 0f, 0.45f, 0f),
            WoodBlockSetRegistryME.HOLLY_SET.leaves, new ClusterFoliagePlacer(ConstantIntProvider.create(2), ConstantIntProvider.create(0), 0.8f, 0.12f, 3f, hollyLeaves, 2)).build());

        // Harad spice trees. Cinnamon: coppiced, several stems from the foot, loose rounded crown. Clove: narrow upright
        // column, buds through the leaves. Nutmeg: dense upright laurel crown, fruit through the leaves.
        register(context, CINNAMON_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.CINNAMON_SET.logBlocks.log(),
            new BroadleafTrunkPlacer(6, 2, 0, growth(0.2f, 0.7f, 4f, 13f), 0.3f, 0.15f, 0.3f, 3.5f, 5f, 60, 0.05f, 0.3f, 0.5f, 0f),
            WoodBlockSetRegistryME.CINNAMON_SET.leaves, broadleafPads(leaves(WoodBlockSetRegistryME.CINNAMON_SET.leaves))).build());
        register(context, CLOVE_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.CLOVE_SET.logBlocks.log(),
            new BroadleafTrunkPlacer(6, 2, 0, growth(0.2f, 0.6f, 4f, 11f), 0.25f, 0.05f, 0.15f, 2.2f, 7f, 55, 0f, 0.4f, 0.1f, 0.7f),
            WoodBlockSetRegistryME.CLOVE_SET.leaves, broadleafPads(leaves(WoodBlockSetRegistryME.CLOVE_SET.leaves, WoodBlockSetRegistryME.CLOVE_SET.leaves,
                WoodBlockSetRegistryME.CLOVE_SET.leaves, NatureBlockRegistryME.CLOVE_BUD_LEAVES))).build());
        register(context, NUTMEG_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.NUTMEG_SET.logBlocks.log(),
            new BroadleafTrunkPlacer(7, 2, 0, growth(0.2f, 0.8f, 4.5f, 14f), 0.3f, 0.05f, 0.2f, 3.8f, 7f, 75, 0.1f, 0.5f, 0.15f, 0.4f),
            WoodBlockSetRegistryME.NUTMEG_SET.leaves, broadleafPads(leaves(WoodBlockSetRegistryME.NUTMEG_SET.leaves, WoodBlockSetRegistryME.NUTMEG_SET.leaves,
                WoodBlockSetRegistryME.NUTMEG_SET.leaves, WoodBlockSetRegistryME.NUTMEG_SET.leaves, WoodBlockSetRegistryME.NUTMEG_SET.leaves, NatureBlockRegistryME.NUTMEG_FRUIT_LEAVES))).build());

        register(context, LARCH_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.LARCH_SET.logBlocks.log(),
            new ConiferTrunkPlacer(18, 4, 1, growth(0.18f, 1.1f, 5f, 35f), 0.25f, 2f, 3, 4f, 0.25f, 0.1f, 1, 0.8f),
            WoodBlockSetRegistryME.LARCH_SET.leaves, coniferPads(leaves(WoodBlockSetRegistryME.LARCH_SET.leaves), 0.35f)).build());

        register(context, BLACK_LEBETHRON_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.BLACK_LEBETHRON_SET.logBlocks.log(),
            new BroadleafTrunkPlacer(9, 3, 0, growth(0.2f, 1.3f, 4.5f, 20f), 0.5f, 0.3f, 0.4f, 5.5f, 6f, 85, 0.15f, 0.4f, 0.1f, 0f),
            NatureBlockRegistryME.LEBETHRON_LEAVES, broadleafPads(leaves(NatureBlockRegistryME.LEBETHRON_LEAVES))).build());
        register(context, WHITE_LEBETHRON_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.WHITE_LEBETHRON_SET.logBlocks.log(),
            new BroadleafTrunkPlacer(9, 3, 0, growth(0.2f, 1.3f, 4.5f, 20f), 0.5f, 0.3f, 0.4f, 5.5f, 6f, 85, 0.15f, 0.4f, 0.1f, 0f),
            NatureBlockRegistryME.LEBETHRON_LEAVES, broadleafPads(leaves(NatureBlockRegistryME.LEBETHRON_LEAVES))).build());

        // mallorn: base, rand a, rand b, growth, tiered, crown start, limbs (per ring / from the fork), limb angle, forks, reach
        // growth heights are metres: large ~66-78 blocks tall, mega ~80-100 blocks, small 13-22 blocks and 1-2 wide; full-grown crowns start
        // 30-40 up on large ones and 40-60 up on mega ones (and the talan's)
        register(context, MALLORN_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.MALLORN_SET.logBlocks.log(),
            new MallornTrunkPlacer(40, 4, 0, growth(0.3f, 1f, 0.2f, 2.2f, 10f, 65f).withRoots(4, 0f).withoutStubs(), true, 0.49f, 5, 60f, 17f, 0.07f),
            WoodBlockSetRegistryME.MALLORN_SET.leaves, mallornShelves(mallornLeaves)).decorators(List.of(mallornLanterns, mallornBlossoms)).build());
        register(context, SMALL_MALLORN_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.MALLORN_SET.logBlocks.log(),
            new MallornTrunkPlacer(18, 3, 0, growth(0f, 1f, 0.18f, 0.9f, 12f, 20f).withoutStubs(), false, 0.45f, 3, 62f, 6f),
            WoodBlockSetRegistryME.MALLORN_SET.leaves, mallornClouds(mallornLeaves)).decorators(List.of(mallornBlossoms)).build());
        register(context, MEGA_MALLORN_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.MALLORN_SET.logBlocks.log(),
            new MallornTrunkPlacer(40, 4, 0, growth(0.35f, 1f, 0.25f, 2.8f, 18f, 81f).withRoots(6, 0.2f).withoutStubs(), true, 0.555f, 6, 60f, 21f, 0.11f),
            WoodBlockSetRegistryME.MALLORN_SET.leaves, mallornShelves(mallornLeaves)).decorators(List.of(mallornLanterns, mallornBlossoms)).build());
        // the talan mallorn: the talan structure hangs a 9x9 platform 14-23 blocks up around a plus-shaped trunk core
        register(context, MEGA_MALLORN_STRUCTURE_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.MALLORN_SET.logBlocks.log(),
            new MallornTrunkPlacer(40, 4, 0, growth(0.8f, 1f, 0.25f, 2.8f, 30f, 81f).withRoots(6, 0.2f).withoutStubs(), true, 0.555f, 6, 60f, 10.5f, 16, 22, 0.11f),
            WoodBlockSetRegistryME.MALLORN_SET.leaves, mallornShelves(mallornLeaves)).decorators(List.of(mallornBlossoms)).build());
        register(context, MALLORN_BUSH_KEY, Feature.TREE, new TreeFeatureConfig.Builder(
            BlockStateProvider.of(WoodBlockSetRegistryME.MALLORN_SET.logBlocks.log()),
            new StraightTrunkPlacer(1, 0, 0), BlockStateProvider.of(WoodBlockSetRegistryME.MALLORN_SET.leaves),
            new BushFoliagePlacer(ConstantIntProvider.create(2), ConstantIntProvider.create(1), 2),
            new TwoLayersFeatureSize(0, 0, 0)).build());
        register(context, MALLORN_FLOWERING_BUSH_KEY, Feature.TREE, new TreeFeatureConfig.Builder(
            BlockStateProvider.of(WoodBlockSetRegistryME.MALLORN_SET.logBlocks.log()),
            new StraightTrunkPlacer(1, 0, 0), BlockStateProvider.of(NatureBlockRegistryME.FLOWERING_MALLORN_LEAVES),
            new BushFoliagePlacer(ConstantIntProvider.create(2), ConstantIntProvider.create(1), 1),
            new TwoLayersFeatureSize(0, 0, 0)).build());

        // broadleaf: base, rand a, rand b, growth, trunk ratio, lean, kink, crown radius, crown height, attractors, droop, low branch, split, column
        BroadleafTrunkPlacer mapleTrunk = new BroadleafTrunkPlacer(9, 3, 0, growth(0.2f, 0.9f, 4.5f, 24f), 0.5f, 0.45f, 0.5f,
                5.5f, 6.5f, 70, 0.2f, 0.6f, 0.1f, 0f);
        BroadleafTrunkPlacer bigMapleTrunk = new BroadleafTrunkPlacer(12, 3, 0, growth(0.2f, 1.6f, 4.5f, 24f), 0.45f, 0.35f, 0.4f,
                7f, 8f, 110, 0.25f, 0.5f, 0.1f, 0f);

        register(context, MAPLE_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.MAPLE_SET.logBlocks.log(),
            bigMapleTrunk,
            WoodBlockSetRegistryME.MAPLE_SET.leaves, broadleafPads(leaves(WoodBlockSetRegistryME.MAPLE_SET.leaves))).build());
        register(context, YELLOW_MAPLE_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.MAPLE_SET.logBlocks.log(),
            mapleTrunk,
            NatureBlockRegistryME.YELLOW_MAPLE_LEAVES, broadleafPads(leaves(NatureBlockRegistryME.YELLOW_MAPLE_LEAVES, NatureBlockRegistryME.YELLOW_MAPLE_LEAVES, NatureBlockRegistryME.ORANGE_MAPLE_LEAVES))).build());
        register(context, ORANGE_MAPLE_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.MAPLE_SET.logBlocks.log(),
            mapleTrunk,
            NatureBlockRegistryME.ORANGE_MAPLE_LEAVES, broadleafPads(leaves(NatureBlockRegistryME.ORANGE_MAPLE_LEAVES, NatureBlockRegistryME.ORANGE_MAPLE_LEAVES, NatureBlockRegistryME.YELLOW_MAPLE_LEAVES))).build());
        register(context, RED_MAPLE_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.MAPLE_SET.logBlocks.log(),
            mapleTrunk,
            NatureBlockRegistryME.RED_MAPLE_LEAVES, broadleafPads(leaves(NatureBlockRegistryME.RED_MAPLE_LEAVES, NatureBlockRegistryME.RED_MAPLE_LEAVES, NatureBlockRegistryME.ORANGE_MAPLE_LEAVES))).build());
        register(context, SILVER_MAPLE_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.SILVER_MAPLE_SET.logBlocks.log(),
            mapleTrunk,
            WoodBlockSetRegistryME.MAPLE_SET.leaves, broadleafPads(leaves(WoodBlockSetRegistryME.MAPLE_SET.leaves))).build());
        register(context, SILVER_YELLOW_MAPLE_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.SILVER_MAPLE_SET.logBlocks.log(),
            mapleTrunk,
            NatureBlockRegistryME.YELLOW_MAPLE_LEAVES, broadleafPads(leaves(NatureBlockRegistryME.YELLOW_MAPLE_LEAVES, NatureBlockRegistryME.YELLOW_MAPLE_LEAVES, NatureBlockRegistryME.ORANGE_MAPLE_LEAVES))).build());
        register(context, SILVER_ORANGE_MAPLE_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.SILVER_MAPLE_SET.logBlocks.log(),
            mapleTrunk,
            NatureBlockRegistryME.ORANGE_MAPLE_LEAVES, broadleafPads(leaves(NatureBlockRegistryME.ORANGE_MAPLE_LEAVES, NatureBlockRegistryME.ORANGE_MAPLE_LEAVES, NatureBlockRegistryME.YELLOW_MAPLE_LEAVES))).build());
        register(context, SILVER_RED_MAPLE_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.SILVER_MAPLE_SET.logBlocks.log(),
            mapleTrunk,
            NatureBlockRegistryME.RED_MAPLE_LEAVES, broadleafPads(leaves(NatureBlockRegistryME.RED_MAPLE_LEAVES, NatureBlockRegistryME.RED_MAPLE_LEAVES, NatureBlockRegistryME.ORANGE_MAPLE_LEAVES))).build());

        RootTangleTreeDecorator mirkwoodRoots = new RootTangleTreeDecorator(NatureBlockRegistryME.MIRKWOOD_ROOTS.getDefaultState(),
                NatureBlockRegistryME.MIRKWOOD_HANGING_ROOTS.getDefaultState(), 0.55f, 0.3f);
        // dead trees keep the root tangle but no hanging roots
        RootTangleTreeDecorator deadMirkwoodRoots = new RootTangleTreeDecorator(NatureBlockRegistryME.MIRKWOOD_ROOTS.getDefaultState(),
                NatureBlockRegistryME.MIRKWOOD_HANGING_ROOTS.getDefaultState(), 0.55f, 0f);
        BroadleafTrunkPlacer mirkwoodTrunk = mirkwood(10, 3, growth(0.2f, 1.6f, 5f, 28f).withRoots(4, 0.25f), 10f, 5f, 200);
        BroadleafTrunkPlacer megaMirkwoodTrunk = mirkwood(14, 3, growth(0.5f, 1f, 0.25f, 2.6f, 10f, 40f).withRoots(6, 0.35f), 12f, 7f, 200);
        // mirkwood: gnarled broadleaf, closed low dome, arched roots, vines
        register(context, SMALL_MIRKWOOD_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.MIRKWOOD_SET.logBlocks.log(),
            new BroadleafTrunkPlacer(6, 2, 0, growth(0f, 0.4f, 0.2f, 1f, 3f, 14f).withRoots(3, 0.2f), 0.4f, 0.35f, 0.7f, 6f, 4f, 110, 0.3f, 0.4f, 0.2f, 0f),
            WoodBlockSetRegistryME.MIRKWOOD_SET.leaves, broadleafPads(leaves(WoodBlockSetRegistryME.MIRKWOOD_SET.leaves)))
            .decorators(ImmutableList.of(new LeavesVineTreeDecorator(0.1F), mirkwoodRoots))
            .dirtProvider(BlockStateProvider.of(BlockRegistryME.LOAM)).build());
        register(context, MIRKWOOD_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.MIRKWOOD_SET.logBlocks.log(),
            mirkwoodTrunk, WoodBlockSetRegistryME.MIRKWOOD_SET.leaves, broadleafPads(leaves(WoodBlockSetRegistryME.MIRKWOOD_SET.leaves)))
            .decorators(ImmutableList.of(new LeavesVineTreeDecorator(0.25F), mirkwoodRoots))
            .dirtProvider(BlockStateProvider.of(BlockRegistryME.LOAM)).build());
        register(context, MEGA_MIRKWOOD_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.MIRKWOOD_SET.logBlocks.log(),
            megaMirkwoodTrunk, WoodBlockSetRegistryME.MIRKWOOD_SET.leaves, broadleafPads(leaves(WoodBlockSetRegistryME.MIRKWOOD_SET.leaves)))
            .decorators(ImmutableList.of(new LeavesVineTreeDecorator(0.25F), mirkwoodRoots))
            .dirtProvider(BlockStateProvider.of(BlockRegistryME.LOAM)).build());

        register(context, DEAD_MIRKWOOD_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.MIRKWOOD_SET.logBlocks.log(),
            mirkwood(10, 3, growth(0.4f, 1f, 0.2f, 1.6f, 5f, 28f).withSnag().withRoots(4, 0.25f), 10f, 5f, 200),
            Blocks.AIR, broadleafPads(List.of())).decorators(List.of(deadMirkwoodRoots)).dirtProvider(BlockStateProvider.of(BlockRegistryME.LOAM)).build());
        register(context, DEAD_MEGA_MIRKWOOD_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.MIRKWOOD_SET.logBlocks.log(),
            mirkwood(14, 3, growth(0.6f, 1f, 0.25f, 2.6f, 10f, 40f).withSnag().withRoots(6, 0.35f), 12f, 7f, 200),
            Blocks.AIR, broadleafPads(List.of())).decorators(List.of(deadMirkwoodRoots)).dirtProvider(BlockStateProvider.of(BlockRegistryME.LOAM)).build());

        register(context, OAK_BUSH_TREE_KEY, Feature.TREE, new TreeFeatureConfig.Builder(
            BlockStateProvider.of(Blocks.OAK_LOG),
            new StraightTrunkPlacer(1, 0, 0), BlockStateProvider.of(Blocks.OAK_LEAVES),
            new BushFoliagePlacer(ConstantIntProvider.create(2), ConstantIntProvider.create(1), 2),
            new TwoLayersFeatureSize(0, 0, 0)).build());


        // oaks: mid-aged and older ones carry their crown low, the bare trunk shrinking to about a fifth of the height
        register(context, OAK_TREE_KEY, Feature.TREE, procedural(Blocks.OAK_LOG,
            new BroadleafTrunkPlacer(10, 3, 0, growth(0.24f, 1.7f, 5f, 30f), 0.45f, 0.08f, 0.1f, 6.5f, 6.5f, 95, 0.25f, 0.5f, 0.15f, 0f, 0.55f),
            Blocks.OAK_LEAVES, broadleafPads(leaves(Blocks.OAK_LEAVES))).build());
        register(context, BEES_OAK_TREE_KEY, Feature.TREE, procedural(Blocks.OAK_LOG, new BroadleafTrunkPlacer(10, 3, 0, growth(0.24f, 1.7f, 5f, 30f), 0.45f, 0.08f, 0.1f, 6.5f, 6.5f, 95, 0.25f, 0.5f, 0.15f, 0f, 0.55f), Blocks.OAK_LEAVES, broadleafPads(leaves(Blocks.OAK_LEAVES))).decorators(List.of(new BeehiveTreeDecorator(0.25F))).build());
        // cherry: a short trunk splitting low into spreading, drooping limbs under a crown wider than it is tall;
        // 8-14 tall and 12-18 across, the rare ancient ones (Lossarnach) about 18 tall and 24 across
        register(context, CHERRY_TREE_KEY, Feature.TREE, procedural(Blocks.CHERRY_LOG, cherry(), NatureBlockRegistryME.CHERRY_LEAVES, broadleafPads(cherryCrown())).build());
        register(context, BEES_CHERRY_TREE_KEY, Feature.TREE, procedural(Blocks.CHERRY_LOG, cherry(), NatureBlockRegistryME.CHERRY_LEAVES, broadleafPads(cherryCrown()))
            .decorators(List.of(new BeehiveTreeDecorator(0.05F))).build());
        register(context, ANCIENT_CHERRY_TREE_KEY, Feature.TREE, procedural(Blocks.CHERRY_LOG,
            new BroadleafTrunkPlacer(18, 2, 0, growth(0.6f, 1f, 0.25f, 1.9f, 8f, 16f).withRoots(4, 0f), 0.25f, 0.12f, 0.2f, 10f, 6.5f, 150, 0.45f, 0.6f, 0.5f, 0f),
            NatureBlockRegistryME.CHERRY_LEAVES, broadleafPads(cherryCrown())).decorators(List.of(new BeehiveTreeDecorator(0.05F))).build());
        var trees = context.getRegistryLookup(RegistryKeys.CONFIGURED_FEATURE);
        RegistryEntry<PlacedFeature> oak = PlacedFeatures.createEntry(trees.getOrThrow(OAK_TREE_KEY), PlacedFeatures.wouldSurvive(Blocks.OAK_SAPLING));
        RegistryEntry<PlacedFeature> beesOak = PlacedFeatures.createEntry(trees.getOrThrow(BEES_OAK_TREE_KEY), PlacedFeatures.wouldSurvive(Blocks.OAK_SAPLING));
        RegistryEntry<PlacedFeature> birch = PlacedFeatures.createEntry(trees.getOrThrow(BIRCH_TREE_KEY), PlacedFeatures.wouldSurvive(Blocks.BIRCH_SAPLING));
        register(context, PLAINS_TREES_KEY, Feature.RANDOM_SELECTOR, new RandomFeatureConfig(List.of(new RandomFeatureEntry(beesOak, 0.05f)), oak));
        register(context, BIRCH_AND_OAK_TREES_KEY, Feature.RANDOM_SELECTOR, new RandomFeatureConfig(List.of(
                new RandomFeatureEntry(birch, 0.2f), new RandomFeatureEntry(beesOak, 0.05f)), oak));
        register(context, OAK_TREE_VINES_KEY, Feature.TREE, procedural(Blocks.OAK_LOG,
            new BroadleafTrunkPlacer(9, 3, 0, growth(0.24f, 1.7f, 5f, 30f), 0.45f, 0.08f, 0.1f, 6f, 6f, 90, 0.35f, 0.5f, 0.2f, 0f, 0.55f),
            Blocks.OAK_LEAVES, broadleafPads(leaves(Blocks.OAK_LEAVES)))
            .decorators(ImmutableList.of(new LeavesVineTreeDecorator(0.25F))).build());
        register(context, OAK_SMALL_TREE_VINES_KEY, Feature.TREE, procedural(Blocks.OAK_LOG,
            new BroadleafTrunkPlacer(6, 2, 0, growth(0f, 0.35f, 0.2f, 0.9f, 5f, 30f), 0.45f, 0.08f, 0.1f, 4.5f, 4.5f, 60, 0.3f, 0.3f, 0.1f, 0f),
            Blocks.OAK_LEAVES, broadleafPads(leaves(Blocks.OAK_LEAVES)))
            .decorators(ImmutableList.of(new LeavesVineTreeDecorator(0.25F))).build());
        register(context, MEGA_OAK_TREE_KEY, Feature.TREE, procedural(Blocks.OAK_LOG,
            new BroadleafTrunkPlacer(14, 3, 0, growth(0.5f, 1f, 0.25f, 2.4f, 10f, 36f).withRoots(6, 0f), 0.45f, 0.08f, 0.1f, 9.5f, 8f, 160, 0.3f, 0.6f, 0.15f, 0f, 0.55f),
            Blocks.OAK_LEAVES, broadleafPads(leaves(Blocks.OAK_LEAVES))).build());

        register(context, PALM_TREE_KEY, Feature.TREE, new TreeFeatureConfig.Builder(
            BlockStateProvider.of(WoodBlockSetRegistryME.PALM_SET.logBlocks.log()),
            new ArcTrunkPlacer(10, 2, 0.02f, 0.07f, 0),
            palmCrown(),
            new PalmFoliagePlacer(4, ConstantIntProvider.create(0), ConstantIntProvider.create(1), -0.3f, 0.3f),
            new TwoLayersFeatureSize(1, 0, 2))
            .dirtProvider(BlockStateProvider.of(Blocks.GRASS_BLOCK)).build());
        register(context, WHITE_PALM_TREE_KEY, Feature.TREE, new TreeFeatureConfig.Builder(
            BlockStateProvider.of(WoodBlockSetRegistryME.WHITE_PALM_SET.logBlocks.log()),
            new ArcTrunkPlacer(10, 2, 0.02f, 0.07f, 0),
            palmCrown(),
            new PalmFoliagePlacer(4, ConstantIntProvider.create(0), ConstantIntProvider.create(1), -0.3f, 0.3f),
            new TwoLayersFeatureSize(1, 0, 2))
            .dirtProvider(BlockStateProvider.of(Blocks.GRASS_BLOCK)).build());

        register(context, PINE_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.PINE_SET.logBlocks.log(),
            new PineTrunkPlacer(22, 6, 0, growth(0.2f, 1.2f, 5f, 32f), 0.35f, 0.65f, 2.2f, 3, 3.5f, 0.35f, 0.3f, 0.55f, 0.6f, 1f),
            WoodBlockSetRegistryME.PINE_SET.leaves, pinePads(leaves(WoodBlockSetRegistryME.PINE_SET.leaves), 0.25f)).build());
        register(context, DEAD_PINE_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.PINE_SET.logBlocks.log(),
            new PineTrunkPlacer(22, 6, 0, growth(0.4f, 1f, 0.2f, 1.2f, 5f, 32f).withSnag(), 0.35f, 0.65f, 2.2f, 3, 3.5f, 0.35f, 0.3f, 0.55f, 0.6f, 1f),
            Blocks.AIR, broadleafPads(List.of())).build());
        register(context, DRY_PINE_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.PINE_SET.logBlocks.log(),
            new PineTrunkPlacer(16, 4, 0, growth(0.18f, 0.9f, 3.2f, 14f), 0.35f, 0.65f, 2.4f, 3, 3f, 0.3f, 0.45f, 0.6f, 0.7f, 1f),
            NatureBlockRegistryME.DRY_PINE_LEAVES, pinePads(leaves(NatureBlockRegistryME.DRY_PINE_LEAVES), 0.4f)).build());
        register(context, DRY_PINE_BUSH_TREE_KEY, Feature.TREE, new TreeFeatureConfig.Builder(
            BlockStateProvider.of(NatureBlockRegistryME.PINE_BRANCHES),
            new StraightTrunkPlacer(1, 0, 0), BlockStateProvider.of(NatureBlockRegistryME.DRY_PINE_LEAVES),
            new BushFoliagePlacer(ConstantIntProvider.create(2), ConstantIntProvider.create(1), 2),
            new TwoLayersFeatureSize(0, 0, 0)).build());

        register(context, BLACK_PINE_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.BLACK_PINE_SET.logBlocks.log(),
            new PineTrunkPlacer(20, 5, 0, growth(0.2f, 1.2f, 5f, 28f), 0.3f, 0.38f, 1.6f, 4, 2.8f, 0.15f, 0.15f, 0f, 0.5f, 0f),
            WoodBlockSetRegistryME.BLACK_PINE_SET.leaves, pinePads(leaves(WoodBlockSetRegistryME.BLACK_PINE_SET.leaves), 0.25f)).build());
        register(context, DEAD_BLACK_PINE_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.BLACK_PINE_SET.logBlocks.log(),
            new PineTrunkPlacer(20, 5, 0, growth(0.4f, 1f, 0.2f, 1.2f, 5f, 28f).withSnag(), 0.3f, 0.38f, 1.6f, 4, 2.8f, 0.15f, 0.15f, 0f, 0.5f, 0f),
            Blocks.AIR, broadleafPads(List.of())).build());

        // Taur-nu-Fuin: towering near-black pines with drooping, crossing boughs and claw roots arching into the ground
        RootTangleTreeDecorator delduwathRoots = new RootTangleTreeDecorator(NatureBlockRegistryME.MIRKWOOD_ROOTS.getDefaultState(),
                NatureBlockRegistryME.MIRKWOOD_HANGING_ROOTS.getDefaultState(), 0.4f, 0.3f);
        register(context, DELDUWATH_PINE_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.DELDUWATH_PINE_SET.logBlocks.log(),
            new ConiferTrunkPlacer(22, 5, 1, growth(0.2f, 1.4f, 5f, 38f).withRoots(6, 0.75f), 0.35f, 1.5f, 6, 5f, -0.25f, 0.45f, 1, 1.2f),
            WoodBlockSetRegistryME.DELDUWATH_PINE_SET.leaves, coniferPads(leaves(WoodBlockSetRegistryME.DELDUWATH_PINE_SET.leaves), 0.05f))
            .decorators(List.of(delduwathRoots)).build());
        register(context, DEAD_DELDUWATH_PINE_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.DELDUWATH_PINE_SET.logBlocks.log(),
            new ConiferTrunkPlacer(22, 5, 1, growth(0.4f, 1f, 0.2f, 1.4f, 5f, 38f).withSnag().withRoots(6, 0.75f), 0.35f, 1.5f, 6, 5f, -0.25f, 0.45f, 1, 1.2f),
            Blocks.AIR, broadleafPads(List.of())).decorators(List.of(new RootTangleTreeDecorator(NatureBlockRegistryME.MIRKWOOD_ROOTS.getDefaultState(),
                NatureBlockRegistryME.MIRKWOOD_HANGING_ROOTS.getDefaultState(), 0.4f, 0f))).build());

        // Dorthonion: tall, ruler-straight pines, bare to a high crown of level limbs and flat cloud pads; the giant grows from a 2x2 sapling
        register(context, THON_VELEG_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.THON_VELEG_SET.logBlocks.log(),
            new PineTrunkPlacer(24, 6, 0, growth(0.2f, 1f, 5f, 32f), 0.35f, 0.6f, 2.4f, 3, 4f, 0.1f, 0.25f, 0.25f, 0f, 1f),
            WoodBlockSetRegistryME.THON_VELEG_SET.leaves, pinePads(leaves(WoodBlockSetRegistryME.THON_VELEG_SET.leaves), 0.25f)).build());
        register(context, MEGA_THON_VELEG_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.THON_VELEG_SET.logBlocks.log(),
            new PineTrunkPlacer(28, 6, 0, growth(0.5f, 1f, 0.25f, 1.4f, 10f, 45f).withRoots(6, 0f), 0.35f, 0.6f, 2.4f, 3, 5f, 0.1f, 0.25f, 0.25f, 0f, 1f),
            WoodBlockSetRegistryME.THON_VELEG_SET.leaves, pinePads(leaves(WoodBlockSetRegistryME.THON_VELEG_SET.leaves), 0.25f)).build());

        // snags: rotten grows crooked, scorched stiff and short-limbed
        register(context, ROTTEN_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.ROTTEN_SET.logBlocks.log(),
            new BroadleafTrunkPlacer(9, 2, 0, growth(0.4f, 1f, 0.2f, 1.2f, 4f, 16f).withSnag().withRoots(3, 0f), 0.5f, 0.5f, 0.9f, 4f, 4f, 45, 0.4f, 0.3f, 0.25f, 0f),
            Blocks.AIR, broadleafPads(List.of())).dirtProvider(BlockStateProvider.of(BlockRegistryME.FOUL_DIRT)).build());

        register(context, SCORCHED_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.SCORCHED_SET.logBlocks.log(),
            new BroadleafTrunkPlacer(9, 2, 0, growth(0.4f, 1f, 0.2f, 1.2f, 4f, 16f).withSnag(), 0.6f, 0.1f, 0.05f, 3.5f, 4f, 35, 0f, 0.2f, 0.15f, 0f),
            Blocks.AIR, broadleafPads(List.of())).dirtProvider(BlockStateProvider.of(BlockRegistryME.ASHEN_DIRT)).build());

        register(context, SPRUCE_TREE_KEY, Feature.TREE, procedural(Blocks.SPRUCE_LOG,
            new ConiferTrunkPlacer(22, 6, 0, growth(0.2f, 1.25f, 5.4f, 45f), 0.15f, 1.6f, 4, 5f, -0.15f, 0.12f, 2, 0.6f),
            Blocks.SPRUCE_LEAVES, coniferPads(leaves(Blocks.SPRUCE_LEAVES), 0.15f)).build());
        register(context, SPRUCE_BUSH_TREE_KEY, Feature.TREE, new TreeFeatureConfig.Builder(
            BlockStateProvider.of(Blocks.SPRUCE_LOG),
            new StraightTrunkPlacer(1, 0, 0), BlockStateProvider.of(Blocks.SPRUCE_LEAVES),
            new BushFoliagePlacer(ConstantIntProvider.create(2), ConstantIntProvider.create(1), 2),
            new TwoLayersFeatureSize(0, 0, 0)).build());

        register(context, WHITE_SPRUCE_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.WHITE_SPRUCE_SET.logBlocks.log(),
            new ConiferTrunkPlacer(20, 5, 0, growth(0.2f, 1.2f, 5f, 30f), 0.15f, 1.5f, 4, 4f, -0.1f, 0.1f, 2, 0.5f),
            WoodBlockSetRegistryME.WHITE_SPRUCE_SET.leaves, coniferPads(leaves(WoodBlockSetRegistryME.WHITE_SPRUCE_SET.leaves), 0.15f)).build());
        register(context, WHITE_SPRUCE_BUSH_TREE_KEY, Feature.TREE, new TreeFeatureConfig.Builder(
                BlockStateProvider.of(WoodBlockSetRegistryME.WHITE_SPRUCE_SET.logBlocks.log()),
                new StraightTrunkPlacer(1, 0, 0), BlockStateProvider.of(WoodBlockSetRegistryME.WHITE_SPRUCE_SET.leaves),
                new BushFoliagePlacer(ConstantIntProvider.create(2), ConstantIntProvider.create(1), 2),
                new TwoLayersFeatureSize(0, 0, 0)).build());

        // willow: base, rand a, rand b, growth, trunk ratio, lean, kink, crown radius, crown height, attractors, droop, split, curtain
        register(context, WILLOW_TREE_KEY, Feature.TREE, procedural(WoodBlockSetRegistryME.WILLOW_SET.logBlocks.log(),
            new WillowTrunkPlacer(10, 2, 0, growth(0.45f, 1f, 0.2f, 1.5f, 4f, 22f).withRoots(4, 0f), 0.35f, 0.3f, 0.3f, 5.5f, 5f, 90, 0.3f, 0.7f, 0.42f),
            WoodBlockSetRegistryME.WILLOW_SET.leaves, broadleafPads(leaves(WoodBlockSetRegistryME.WILLOW_SET.leaves)))
            .decorators(List.of(new HangingVinesTreeDecorator(NatureBlockRegistryME.WILLOW_VINES.getDefaultState(), 0.35f))).build());
    }

    private static TreeFeatureConfig.Builder builder(Block log, Block leaves, int baseHeight, int firstRandomHeight, int secondRandomHeight, int radius) {
        return new TreeFeatureConfig.Builder(BlockStateProvider.of(log), new StraightTrunkPlacer(baseHeight, firstRandomHeight, secondRandomHeight), BlockStateProvider.of(leaves), new BlobFoliagePlacer(ConstantIntProvider.create(radius), ConstantIntProvider.create(0), 3), new TwoLayersFeatureSize(1, 0, 1));
    }

    private static TreeFeatureConfig.Builder oak() {
        return builder(Blocks.OAK_LOG, Blocks.OAK_LEAVES, 4, 2, 0, 2).ignoreVines();
    }

    // Growth: age min, age max (0 young .. 1 ancient), twig radius, max radius
    // Real-scale height: young (age 0) and old (age 1) heights in metres, at 0.9 m a block. The trunk is capped at
    // 0.06 blocks of radius per block of height, so young trees stand on wall or fence trunks
    static Growth growth(float twig, float max, float youngMetres, float oldMetres) {
        return growth(0f, 1f, twig, max, youngMetres, oldMetres);
    }

    static Growth growth(float ageMin, float ageMax, float twig, float max, float youngMetres, float oldMetres) {
        return new Growth(ageMin, ageMax, twig, max, 0.15f, 0.2f, false, 0.06f,
                youngMetres / Growth.METRES_PER_BLOCK, oldMetres / Growth.METRES_PER_BLOCK, 0, 0f, Optional.empty());
    }

    // Mirkwood: gnarled, kinked trunk, often split, under a wide closed dome
    private static BroadleafTrunkPlacer mirkwood(int base, int rand, Growth growth, float crownRadius, float crownHeight, int attractors) {
        return new BroadleafTrunkPlacer(base, rand, 0, growth, 0.4f, 0.35f, 0.75f, crownRadius, crownHeight, attractors, 0.35f, 0.6f, 0.3f, 0f);
    }

    private static BroadleafTrunkPlacer cherry() {
        return new BroadleafTrunkPlacer(14, 2, 0, growth(0.24f, 1.4f, 4f, 12.5f), 0.3f, 0.1f, 0.15f, 6.5f, 5f, 110, 0.4f, 0.5f, 0.45f, 0f);
    }

    static TreeFeatureConfig.Builder procedural(Block log, TrunkPlacer trunk, Block leaves, FoliagePlacer foliage) {
        return new TreeFeatureConfig.Builder(BlockStateProvider.of(log), trunk, BlockStateProvider.of(leaves), foliage, new TwoLayersFeatureSize(1, 0, 2))
                .dirtProvider(BlockStateProvider.of(Blocks.GRASS_BLOCK));
    }

    // Repeat a block to weight it; the leaf colours form patches
    // palm crowns carry some date blossom and ripe dates among the plain fronds (see FruitLeavesBlock)
    static BlockStateProvider palmCrown() {
        return new net.minecraft.world.gen.stateprovider.WeightedBlockStateProvider(net.minecraft.util.collection.WeightedPool.<BlockState>builder()
            .add(WoodBlockSetRegistryME.PALM_SET.leaves.getDefaultState(), 8)
            .add(NatureBlockRegistryME.DATE_BLOSSOM_LEAVES.getDefaultState(), 1)
            .add(NatureBlockRegistryME.DATE_FRUIT_LEAVES.getDefaultState(), 1));
    }

    // cherry crowns carry some fruiting blossom (see FruitLeavesBlock)
    static List<BlockState> cherryCrown() {
        return leaves(NatureBlockRegistryME.CHERRY_LEAVES, NatureBlockRegistryME.CHERRY_LEAVES, NatureBlockRegistryME.CHERRY_LEAVES, NatureBlockRegistryME.CHERRY_LEAVES, NatureBlockRegistryME.CHERRY_LEAVES, NatureBlockRegistryME.CHERRY_BLOSSOM_LEAVES, NatureBlockRegistryME.CHERRY_FRUIT_LEAVES);
    }

    static List<BlockState> leaves(Block... blocks) {
        return Arrays.stream(blocks).map(Block::getDefaultState).toList();
    }

    // radius, offset, flatness, hole chance, patch size, leaves, pad depth
    static ClusterFoliagePlacer broadleafPads(List<BlockState> leaves) {
        return new ClusterFoliagePlacer(ConstantIntProvider.create(2), ConstantIntProvider.create(0), 0.6f, 0.25f, 4f, leaves, 1);
    }

    // big rounded clouds on mallorn forks and tips
    private static ClusterFoliagePlacer mallornClouds(List<BlockState> leaves) {
        return new ClusterFoliagePlacer(ConstantIntProvider.create(3), ConstantIntProvider.create(0), 0.8f, 0.1f, 4f, leaves, 2);
    }

    // flat shelves along the great mallorns' level limbs
    private static ClusterFoliagePlacer mallornShelves(List<BlockState> leaves) {
        return new ClusterFoliagePlacer(ConstantIntProvider.create(3), ConstantIntProvider.create(0), 0.55f, 0.08f, 4f, leaves, 1);
    }

    // thin, level, gappy layers: the acacia umbrella
    static ClusterFoliagePlacer thornCanopy(List<BlockState> leaves) {
        return new ClusterFoliagePlacer(ConstantIntProvider.create(2), ConstantIntProvider.create(0), 0.25f, 0.22f, 4f, leaves, 0);
    }

    // birch and aspen: few gaps, so the thin pads still read as a full crown
    static ClusterFoliagePlacer slenderPads(List<BlockState> leaves) {
        return new ClusterFoliagePlacer(ConstantIntProvider.create(1), ConstantIntProvider.create(0), 0.6f, 0.06f, 3f, leaves, 0);
    }

    // small flat shelves on every conifer branch node
    private static ClusterFoliagePlacer coniferPads(List<BlockState> leaves, float holes) {
        return new ClusterFoliagePlacer(ConstantIntProvider.create(1), ConstantIntProvider.create(0), 0.6f, holes, 3f, leaves, 0);
    }

    // pads along pine limbs: tufts when young, flat-bottomed clouds at the ends of old layered branches
    private static ClusterFoliagePlacer pinePads(List<BlockState> leaves, float holes) {
        return new ClusterFoliagePlacer(ConstantIntProvider.create(1), ConstantIntProvider.create(0), 0.6f, holes, 3f, leaves, 1);
    }

    public static RegistryKey<ConfiguredFeature<?, ?>> registerKey(String name) {
        return RegistryKey.of(RegistryKeys.CONFIGURED_FEATURE, Identifier.of(MiddleEarth.MOD_ID, name));
    }

    private static <FC extends FeatureConfig, F extends Feature<FC>> void register(
            Registerable<ConfiguredFeature<?, ?>> context,
            RegistryKey<ConfiguredFeature<?, ?>> key, F feature, FC configuration) {
        context.register(key, new ConfiguredFeature<>(feature, configuration));
    }
}
