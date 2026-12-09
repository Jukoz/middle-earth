package net.sevenstars.middleearth.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.TreeFeatureConfig;
import net.minecraft.world.gen.feature.TreeConfiguredFeatures;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;
import net.sevenstars.middleearth.features.building.WoodBlockSetRegistryME;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.TreeConfiguredFeatureRegistryME;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.parts.TreeParts;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.Growth;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.TreeAgeing;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.TreePlan;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.trunks.ProceduralTreePlacer;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Procedural trees: every converted species grows whole, holds its leaves, repeats by seed and drops logs; saplings lean young; bonemeal ages sapling trees. */
public class ProceduralTreeTests {
    private static final int REACH = 18, HEIGHT = 62;

    @GameTest
    public void oldConifersKeepLeavesToTheTop(TestContext context) {
        ServerWorld world = context.getWorld();
        StringBuilder bare = new StringBuilder();
        List<RegistryKey<ConfiguredFeature<?, ?>>> keys = List.of(TreeConfiguredFeatureRegistryME.PINE_TREE_KEY, TreeConfiguredFeatureRegistryME.BLACK_PINE_TREE_KEY,
                TreeConfiguredFeatureRegistryME.DRY_PINE_TREE_KEY, TreeConfiguredFeatureRegistryME.SPRUCE_TREE_KEY, TreeConfiguredFeatureRegistryME.FIR_TREE_KEY,
                TreeConfiguredFeatureRegistryME.WHITE_SPRUCE_TREE_KEY, TreeConfiguredFeatureRegistryME.LARCH_TREE_KEY);
        try {
            for (int i = 0; i < keys.size() * 4; i++) {
                Growth.forceAge(0.7f + 0.1f * (i % 4));
                BlockPos origin = new BlockPos(34_000 + i * 64, 100, 30_000);
                Map<BlockPos, BlockState> tree = grow(context, world, keys.get(i % keys.size()), origin, 777L + i);
                int woodTop = 0, leafTop = 0;
                for (Map.Entry<BlockPos, BlockState> e : tree.entrySet()) {
                    if (TreeParts.isTreeWood(e.getValue())) woodTop = Math.max(woodTop, e.getKey().getY() - origin.getY());
                    if (e.getValue().getBlock() instanceof LeavesBlock) leafTop = Math.max(leafTop, e.getKey().getY() - origin.getY());
                }
                if (woodTop - leafTop > 2) bare.append(keys.get(i % keys.size()).getValue().getPath()).append(" age ").append(0.7f + 0.1f * (i % 4)).append(" wood ").append(woodTop).append(" leaves ").append(leafTop).append("; ");
            }
        } finally {
            Growth.forceAge(null);
        }
        context.assertTrue(bare.isEmpty(), "bare wood above old crowns: " + bare);
        context.complete();
    }

    @GameTest
    public void treesAreConnectedAndHoldTheirLeaves(TestContext context) {
        ServerWorld world = context.getWorld();
        int treeParts = 0;
        StringBuilder bareTops = new StringBuilder();
        List<RegistryKey<ConfiguredFeature<?, ?>>> keys = List.of(TreeConfiguredFeatureRegistryME.RED_MAPLE_TREE_KEY, TreeConfiguredFeatureRegistryME.MAPLE_TREE_KEY,
                TreeConfiguredFeatureRegistryME.SILVER_RED_MAPLE_TREE_KEY, TreeConfiguredFeatureRegistryME.OAK_TREE_KEY, TreeConfiguredFeatureRegistryME.BEES_OAK_TREE_KEY,
                TreeConfiguredFeatureRegistryME.OAK_TREE_VINES_KEY, TreeConfiguredFeatureRegistryME.OAK_SMALL_TREE_VINES_KEY, TreeConfiguredFeatureRegistryME.BEECH_TREE_KEY,
                TreeConfiguredFeatureRegistryME.CHESTNUT_TREE_KEY, TreeConfiguredFeatureRegistryME.DARK_OAK_TREE_KEY, TreeConfiguredFeatureRegistryME.HOLLY_TREE_KEY,
                TreeConfiguredFeatureRegistryME.BLACK_LEBETHRON_TREE_KEY, TreeConfiguredFeatureRegistryME.BIRCH_TREE_KEY, TreeConfiguredFeatureRegistryME.ASPEN_TREE_KEY,
                TreeConfiguredFeatureRegistryME.SPRUCE_TREE_KEY, TreeConfiguredFeatureRegistryME.WHITE_SPRUCE_TREE_KEY, TreeConfiguredFeatureRegistryME.FIR_TREE_KEY,
                TreeConfiguredFeatureRegistryME.LARCH_TREE_KEY, TreeConfiguredFeatureRegistryME.PINE_TREE_KEY, TreeConfiguredFeatureRegistryME.BLACK_PINE_TREE_KEY,
                TreeConfiguredFeatureRegistryME.DRY_PINE_TREE_KEY, TreeConfiguredFeatureRegistryME.WILLOW_TREE_KEY,
                TreeConfiguredFeatureRegistryME.MALLORN_TREE_KEY, TreeConfiguredFeatureRegistryME.SMALL_MALLORN_TREE_KEY, TreeConfiguredFeatureRegistryME.MEGA_MALLORN_TREE_KEY,
                TreeConfiguredFeatureRegistryME.SMALL_MIRKWOOD_TREE_KEY, TreeConfiguredFeatureRegistryME.MIRKWOOD_TREE_KEY, TreeConfiguredFeatureRegistryME.MEGA_MIRKWOOD_TREE_KEY,
                TreeConfiguredFeatureRegistryME.MEGA_OAK_TREE_KEY, TreeConfiguredFeatureRegistryME.MEGA_DARK_OAK_TREE_KEY, TreeConfiguredFeatureRegistryME.MEGA_BIRCH_TREE_KEY);
        for (int i = 0; i < keys.size() * 2; i++) {
            BlockPos origin = new BlockPos(30_000 + i * 64, 100, 30_000);
            Map<BlockPos, BlockState> tree = grow(context, world, keys.get(i % keys.size()), origin, 1234L + i);
            Set<BlockPos> wood = new HashSet<>();
            int woodTop = 0, leafTop = 0;
            for (Map.Entry<BlockPos, BlockState> e : tree.entrySet()) {
                if (TreeParts.isTreeWood(e.getValue())) {
                    wood.add(e.getKey());
                    woodTop = Math.max(woodTop, e.getKey().getY() - origin.getY());
                }
                if (e.getValue().getBlock() instanceof LeavesBlock) leafTop = Math.max(leafTop, e.getKey().getY() - origin.getY());
                if (TreeParts.isTreePart(e.getValue())) treeParts++;
                if (e.getValue().getBlock() instanceof LeavesBlock) {
                    context.assertTrue(e.getValue().get(LeavesBlock.DISTANCE) < 7, "leaf at " + e.getKey() + " is held by wood (tree " + i + ")");
                }
            }
            // a dead leader may poke 1-2 blocks out of the crown, no more
            if (woodTop - leafTop > 2) bareTops.append(keys.get(i % keys.size()).getValue().getPath()).append(" wood ").append(woodTop).append(" leaves ").append(leafTop).append("; ");
            context.assertTrue(wood.size() > 10, "tree " + i + " has wood");
            context.assertEquals(wood.size(), reachable(wood, origin), "every piece of tree " + i + " touches the rest");
        }
        context.assertTrue(bareTops.isEmpty(), "bare wood above the crown: " + bareTops);
        context.assertTrue(treeParts > 0, "the trees use shaped tree parts");
        context.complete();
    }

    @GameTest
    public void talanMallornLeavesRoomForTheTalan(TestContext context) {
        ServerWorld world = context.getWorld();
        Set<BlockPos> plus = Set.of(BlockPos.ORIGIN, BlockPos.ORIGIN.east(), BlockPos.ORIGIN.west(), BlockPos.ORIGIN.north(), BlockPos.ORIGIN.south());
        for (int i = 0; i < 4; i++) {
            BlockPos origin = new BlockPos(37_000 + i * 64, 100, 37_000);
            Map<BlockPos, BlockState> tree = grow(context, world, TreeConfiguredFeatureRegistryME.MEGA_MALLORN_STRUCTURE_TREE_KEY, origin, 900L + i);
            for (int y = 14; y <= 23; y++) {
                Set<BlockPos> layer = new HashSet<>();
                for (Map.Entry<BlockPos, BlockState> e : tree.entrySet()) {
                    BlockPos rel = e.getKey().subtract(origin);
                    if (rel.getY() == y && Math.abs(rel.getX()) <= 4 && Math.abs(rel.getZ()) <= 4) layer.add(rel.withY(0));
                }
                context.assertEquals(plus, layer, "talan mallorn " + i + " at " + y + " is the plus-shaped core alone");
            }
        }
        context.complete();
    }

    @GameTest
    public void treesGrowShorterUpHigh(TestContext context) {
        ServerWorld world = context.getWorld();
        int low = 0, high = 0;
        for (int i = 0; i < 6; i++) {
            low += grow(context, world, TreeConfiguredFeatureRegistryME.OAK_TREE_KEY, new BlockPos(38_000 + i * 64, 100, 38_000), 700L + i).size();
            high += grow(context, world, TreeConfiguredFeatureRegistryME.OAK_TREE_KEY, new BlockPos(38_000 + i * 64, 230, 38_064), 700L + i).size();
        }
        context.assertTrue(high < low * 0.6, "trees at Y 230 are much smaller: " + high + " vs " + low);
        context.complete();
    }

    @GameTest
    public void snagsAreBareAndWhole(TestContext context) {
        ServerWorld world = context.getWorld();
        List<RegistryKey<ConfiguredFeature<?, ?>>> keys = List.of(TreeConfiguredFeatureRegistryME.DEADWOOD_TREE_KEY, TreeConfiguredFeatureRegistryME.ROTTEN_TREE_KEY,
                TreeConfiguredFeatureRegistryME.SCORCHED_TREE_KEY, TreeConfiguredFeatureRegistryME.DEAD_PINE_TREE_KEY, TreeConfiguredFeatureRegistryME.DEAD_BLACK_PINE_TREE_KEY,
                TreeConfiguredFeatureRegistryME.DEAD_MIRKWOOD_TREE_KEY, TreeConfiguredFeatureRegistryME.DEAD_MEGA_MIRKWOOD_TREE_KEY);
        for (int i = 0; i < keys.size() * 2; i++) {
            BlockPos origin = new BlockPos(36_000 + i * 64, 100, 36_000);
            Map<BlockPos, BlockState> tree = grow(context, world, keys.get(i % keys.size()), origin, 4321L + i);
            Set<BlockPos> wood = new HashSet<>();
            for (Map.Entry<BlockPos, BlockState> e : tree.entrySet()) {
                context.assertFalse(e.getValue().getBlock() instanceof LeavesBlock, "snag " + i + " has no leaves");
                if (TreeParts.isTreeWood(e.getValue())) wood.add(e.getKey());
            }
            context.assertTrue(wood.size() > 5, "snag " + i + " has wood");
            context.assertEquals(wood.size(), reachable(wood, origin), "every piece of snag " + i + " touches the rest");
        }
        context.complete();
    }

    @GameTest
    public void sameSeedGivesTheSameTree(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos a = new BlockPos(31_000, 100, 31_000), b = new BlockPos(31_064, 100, 31_000);
        Map<BlockPos, BlockState> first = relative(grow(context, world, TreeConfiguredFeatureRegistryME.RED_MAPLE_TREE_KEY, a, 99L), a);
        Map<BlockPos, BlockState> second = relative(grow(context, world, TreeConfiguredFeatureRegistryME.RED_MAPLE_TREE_KEY, b, 99L), b);
        context.assertEquals(first.keySet(), second.keySet(), "same seed, same shape");
        context.complete();
    }

    @GameTest
    public void saplingsLeanYoung(TestContext context) {
        ServerWorld world = context.getWorld();
        int wild = 0, sapling = 0;
        for (int i = 0; i < 12; i++) {
            wild += grow(context, world, TreeConfiguredFeatureRegistryME.OAK_TREE_KEY, new BlockPos(33_000 + i * 64, 100, 33_000), 500L + i).size();
            Growth.setGrowingSapling(true);
            try {
                sapling += grow(context, world, TreeConfiguredFeatureRegistryME.OAK_TREE_KEY, new BlockPos(33_000 + i * 64, 100, 33_064), 500L + i).size();
            } finally {
                Growth.setGrowingSapling(false);
            }
        }
        context.assertTrue(sapling < wild, "sapling trees lean smaller: " + sapling + " vs " + wild);
        context.complete();
    }

    @GameTest
    public void bonemealAgesSaplingTrees(TestContext context) {
        ServerWorld world = context.getWorld();
        ConfiguredFeature<?, ?> oak = world.getRegistryManager().getOrThrow(RegistryKeys.CONFIGURED_FEATURE).getOrThrow(TreeConfiguredFeatureRegistryME.OAK_TREE_KEY).value();
        TreeFeatureConfig config = (TreeFeatureConfig) oak.config();
        float maxAge = ((ProceduralTreePlacer) config.trunkPlacer).growth().ageMax();
        BlockPos origin = new BlockPos(34_000, 100, 34_000);
        TreeAgeing.TreeRecord record = null;
        for (long seed = 1; record == null || record.age() > maxAge - 0.35f; seed++) {
            clear(world, origin);
            Growth.setGrowingSapling(true);
            try {
                context.assertTrue(TreeAgeing.growSapling(world, oak, Random.create(seed), origin), "sapling tree grows");
            } finally {
                Growth.setGrowingSapling(false);
            }
            record = TreeAgeing.find(world, origin.up());
            context.assertTrue(record != null, "sapling tree is recorded");
        }
        TreePlan old = TreePlan.of(config, origin, record.seed(), record.age());
        context.assertTrue(!old.isChopped(world), "replanning the seed finds the grown tree");
        int before = snapshot(world, origin).size();

        context.assertEquals(TreeAgeing.Outcome.NOT_YET, TreeAgeing.age(world, record, () -> false), "a failed roll changes nothing");
        context.assertEquals(before, snapshot(world, origin).size(), "tree unchanged after a failed roll");
        // three won rolls: each step older, the trunk foot stays put (higher up a fork may form), and the tree is bigger overall
        TreeAgeing.TreeRecord aged = record;
        Set<BlockPos> lastWood = old.wood.keySet();
        for (int step = 0; step < 3; step++) {
            context.assertEquals(TreeAgeing.Outcome.GROWN, TreeAgeing.age(world, aged, () -> true), "a won roll ages the tree");
            TreeAgeing.TreeRecord next = TreeAgeing.find(world, origin);
            context.assertTrue(next != null && next.age() > aged.age(), "the record is one step older");
            Set<BlockPos> nowWood = TreePlan.of(config, origin, next.seed(), next.age()).wood.keySet();
            List<BlockPos> trunk = lastWood.stream().filter(p -> p.getY() - origin.getY() <= 2 && Math.abs(p.getX() - origin.getX()) <= 1 && Math.abs(p.getZ() - origin.getZ()) <= 1).toList();
            long kept = trunk.stream().filter(nowWood::contains).count();
            context.assertTrue(kept >= trunk.size() * 0.8, "step " + step + " keeps its trunk foot in place: " + kept + " of " + trunk.size());
            lastWood = nowWood;
            aged = next;
        }
        Map<BlockPos, BlockState> grown = snapshot(world, origin);
        context.assertTrue(grown.size() > before, "the aged tree is bigger: " + grown.size() + " vs " + before);
        Set<BlockPos> wood = new HashSet<>();
        for (Map.Entry<BlockPos, BlockState> e : grown.entrySet()) {
            if (TreeParts.isTreeWood(e.getValue())) wood.add(e.getKey());
            if (e.getValue().getBlock() instanceof LeavesBlock) context.assertTrue(e.getValue().get(LeavesBlock.DISTANCE) < 7, "aged leaf at " + e.getKey() + " is held");
        }
        context.assertEquals(wood.size(), reachable(wood, origin), "the aged tree is whole");

        // a stone where the next step wants to grow blocks it, and nothing changes
        TreePlan next = TreePlan.of(config, origin, aged.seed(), aged.age() + TreeAgeing.STEP);
        BlockPos blocker = next.wood.keySet().stream().filter(p -> world.getBlockState(p).isAir()).findFirst().orElse(null);
        if (blocker != null) {
            world.setBlockState(blocker, Blocks.STONE.getDefaultState(), Block.NOTIFY_LISTENERS);
            context.assertEquals(TreeAgeing.Outcome.BLOCKED, TreeAgeing.age(world, aged, () -> true), "a stone in the way blocks ageing");
            world.setBlockState(blocker, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
            context.assertEquals(grown.size(), snapshot(world, origin).size(), "a blocked tree is unchanged");
        }

        // a cut log ends ageing for good
        world.setBlockState(origin.up(), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
        context.assertEquals(TreeAgeing.Outcome.CHOPPED, TreeAgeing.age(world, aged, () -> true), "a chopped tree cannot age");
        context.assertTrue(TreeAgeing.find(world, origin) == null, "its record is dropped");
        context.complete();
    }

    @GameTest
    public void oakSaplingGrowsMiddleEarthOakInMiddleEarth(TestContext context) {
        var registry = context.getWorld().getRegistryManager().getOrThrow(RegistryKeys.CONFIGURED_FEATURE);
        ConfiguredFeature<?, ?> vanillaOak = registry.getOrThrow(TreeConfiguredFeatures.OAK).value();
        ConfiguredFeature<?, ?> vanillaBees = registry.getOrThrow(TreeConfiguredFeatures.FANCY_OAK_BEES_005).value();
        ConfiguredFeature<?, ?> vanillaDarkOak = registry.getOrThrow(TreeConfiguredFeatures.DARK_OAK).value();
        context.assertTrue(TreeAgeing.middleEarthStandIn(DimensionRegistryME.ME_WORLD_KEY, registry, vanillaOak) == registry.getOrThrow(TreeConfiguredFeatureRegistryME.OAK_TREE_KEY).value(), "oak sapling grows ME oak in Middle-earth");
        context.assertTrue(TreeAgeing.middleEarthStandIn(DimensionRegistryME.ME_WORLD_KEY, registry, vanillaBees) == registry.getOrThrow(TreeConfiguredFeatureRegistryME.BEES_OAK_TREE_KEY).value(), "bee variant grows ME bees oak");
        context.assertTrue(TreeAgeing.middleEarthStandIn(DimensionRegistryME.ME_WORLD_KEY, registry, vanillaDarkOak) == vanillaDarkOak, "dark oak is left alone");
        context.assertTrue(TreeAgeing.middleEarthStandIn(World.OVERWORLD, registry, vanillaOak) == vanillaOak, "the overworld keeps vanilla oaks");
        context.complete();
    }

    @GameTest
    public void treePartsDropLogsAndHoldLeaves(TestContext context) {
        ServerWorld world = context.getWorld();
        Block log = WoodBlockSetRegistryME.MAPLE_SET.logBlocks.log();
        BlockPos pos = new BlockPos(32_000, 100, 32_000);
        world.getChunk(pos);
        for (Block fence : List.of(WoodBlockSetRegistryME.MAPLE_SET.logBlocks.fence(), WoodBlockSetRegistryME.MAPLE_SET.logBlocks.branch(), WoodBlockSetRegistryME.MAPLE_SET.logBlocks.bough())) {
            BlockState generated = fence.getDefaultState().with(TreeParts.TREE_PART, true);
            List<ItemStack> drops = Block.getDroppedStacks(generated, world, pos, null);
            context.assertTrue(drops.size() == 1 && drops.getFirst().isOf(log.asItem()) && drops.getFirst().getCount() == 1, fence + " generated drops one log: " + drops);
            List<ItemStack> placed = Block.getDroppedStacks(fence.getDefaultState(), world, pos, null);
            context.assertTrue(placed.size() == 1 && placed.getFirst().isOf(fence.asItem()), "placed fence drops itself: " + placed);
            context.assertEquals(0, LeavesBlock.getOptionalDistanceFromLog(generated).orElse(7), "generated piece counts as a log for leaves");
            context.assertEquals(7, LeavesBlock.getOptionalDistanceFromLog(fence.getDefaultState()).orElse(7), "placed piece does not");
            context.assertTrue(!fence.getDefaultState().get(TreeParts.TREE_PART), "placed by default without the flag");
        }
        context.complete();
    }

    private static Map<BlockPos, BlockState> grow(TestContext context, ServerWorld world, RegistryKey<ConfiguredFeature<?, ?>> key, BlockPos origin, long seed) {
        clear(world, origin);
        ConfiguredFeature<?, ?> feature = world.getRegistryManager().getOrThrow(RegistryKeys.CONFIGURED_FEATURE).getOrThrow(key).value();
        context.assertTrue(feature.generate(world, world.getChunkManager().getChunkGenerator(), Random.create(seed), origin), key.getValue() + " grows at " + origin);
        return snapshot(world, origin);
    }

    private static void clear(ServerWorld world, BlockPos origin) {
        for (int cx = -1; cx <= 1; cx++) {
            for (int cz = -1; cz <= 1; cz++) world.getChunk((origin.getX() >> 4) + cx, (origin.getZ() >> 4) + cz);
        }
        for (BlockPos pos : BlockPos.iterate(origin.add(-REACH, -2, -REACH), origin.add(REACH, HEIGHT, REACH))) {
            world.setBlockState(pos, pos.getY() < origin.getY() ? Blocks.DIRT.getDefaultState() : Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        world.setBlockState(origin.down(), Blocks.GRASS_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
    }

    private static Map<BlockPos, BlockState> snapshot(ServerWorld world, BlockPos origin) {
        Map<BlockPos, BlockState> tree = new HashMap<>();
        for (BlockPos pos : BlockPos.iterate(origin.add(-REACH, 0, -REACH), origin.add(REACH, HEIGHT, REACH))) {
            BlockState state = world.getBlockState(pos);
            if (!state.isAir()) tree.put(pos.toImmutable(), state);
        }
        return tree;
    }

    private static Map<BlockPos, BlockState> relative(Map<BlockPos, BlockState> tree, BlockPos origin) {
        Map<BlockPos, BlockState> out = new HashMap<>();
        tree.forEach((pos, state) -> out.put(pos.subtract(origin), state));
        return out;
    }

    // Pieces reachable from the trunk base through the 26 neighbours, as Tree Feller walks them
    private static int reachable(Set<BlockPos> wood, BlockPos origin) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        if (wood.contains(origin)) {
            seen.add(origin);
            queue.add(origin);
        }
        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            for (BlockPos next : BlockPos.iterate(pos.add(-1, -1, -1), pos.add(1, 1, 1))) {
                if (wood.contains(next) && seen.add(next.toImmutable())) queue.add(next.toImmutable());
            }
        }
        return seen.size();
    }
}
