package net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.TestableWorld;
import net.minecraft.world.gen.feature.TreeFeatureConfig;
import net.minecraft.world.gen.foliage.FoliagePlacer;
import net.minecraft.world.gen.treedecorator.BeehiveTreeDecorator;
import net.minecraft.world.gen.treedecorator.TreeDecorator;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.parts.TreeParts;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * A procedural tree worked out in memory from a seed and an age, without touching the world: the trunk placer,
 * foliage placer and decorators run against a view where only the tree's own planned blocks exist. The same seed
 * and age always give the same plan, so a stored tree can be replanned later to find exactly which blocks are
 * its own. Leaf distances are set here, as TreeFeature would. Beehives are left out, so ageing never moves bees.
 */
public final class TreePlan {
    private static final int FLAGS = net.minecraft.block.Block.NOTIFY_ALL | net.minecraft.block.Block.FORCE_STATE;

    public final BlockPos base;
    public final Map<BlockPos, BlockState> wood = new LinkedHashMap<>();
    public final Map<BlockPos, BlockState> leaves = new LinkedHashMap<>();
    public final Map<BlockPos, BlockState> decor = new LinkedHashMap<>();
    public float age;

    private TreePlan(BlockPos base) {
        this.base = base;
    }

    // Same draw order as TreeFeature: trunk height, foliage height, foliage radius, trunk, foliage, decorators
    public static TreePlan of(TreeFeatureConfig config, BlockPos base, long seed, @Nullable Float age) {
        TreePlan plan = new TreePlan(base.toImmutable());
        TestableWorld view = plan.view();
        Random random = Random.create(seed);
        Growth.forceAge(age);
        try {
            int height = config.trunkPlacer.getHeight(random);
            int foliageHeight = config.foliagePlacer.getRandomHeight(random, height, config);
            int radius = config.foliagePlacer.getRandomRadius(random, height - foliageHeight);
            List<FoliagePlacer.TreeNode> nodes = config.trunkPlacer.generate(view, (pos, state) -> {
                if (pos.getY() >= base.getY()) plan.wood.put(pos.toImmutable(), state); // not the dirt under the trunk
            }, random, height, base, config);
            FoliagePlacer.BlockPlacer placer = new FoliagePlacer.BlockPlacer() {
                @Override
                public void placeBlock(BlockPos pos, BlockState state) {
                    plan.leaves.put(pos.toImmutable(), state);
                }

                @Override
                public boolean hasPlacedBlock(BlockPos pos) {
                    return plan.leaves.containsKey(pos);
                }
            };
            for (FoliagePlacer.TreeNode node : nodes) config.foliagePlacer.generate(view, placer, random, config, height, node, foliageHeight, radius);
            plan.age = Growth.lastAge();
        } finally {
            Growth.forceAge(null);
        }
        if (!plan.leaves.isEmpty() || !plan.wood.isEmpty()) {
            TreeDecorator.Generator generator = new TreeDecorator.Generator(view, (pos, state) -> plan.decor.put(pos.toImmutable(), state), random,
                    new HashSet<>(plan.wood.keySet()), new HashSet<>(plan.leaves.keySet()), new HashSet<>());
            for (TreeDecorator decorator : config.decorators) {
                if (!(decorator instanceof BeehiveTreeDecorator)) decorator.generate(generator);
            }
        }
        plan.setLeafDistances();
        return plan;
    }

    private BlockState stateAt(BlockPos pos) {
        BlockState state = wood.get(pos);
        if (state == null) state = leaves.get(pos);
        if (state == null) state = decor.get(pos);
        return state == null ? Blocks.AIR.getDefaultState() : state;
    }

    private TestableWorld view() {
        return new TestableWorld() {
            @Override
            public boolean testBlockState(BlockPos pos, Predicate<BlockState> predicate) {
                return predicate.test(stateAt(pos));
            }

            @Override
            public boolean testFluidState(BlockPos pos, Predicate<FluidState> predicate) {
                return predicate.test(stateAt(pos).getFluidState());
            }

            @Override
            public <T extends BlockEntity> java.util.Optional<T> getBlockEntity(BlockPos pos, BlockEntityType<T> type) {
                return java.util.Optional.empty();
            }

            @Override
            public BlockPos getTopPosition(Heightmap.Type heightmap, BlockPos pos) {
                return new BlockPos(pos.getX(), base.getY(), pos.getZ());
            }
        };
    }

    // Breadth-first from the wood through the leaves, as TreeFeature does after placing
    private void setLeafDistances() {
        Map<BlockPos, Integer> distance = new HashMap<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        for (BlockPos pos : wood.keySet()) {
            for (Direction side : Direction.values()) {
                BlockPos next = pos.offset(side);
                if (leaves.containsKey(next) && distance.putIfAbsent(next, 1) == null) queue.add(next);
            }
        }
        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            int d = distance.get(pos);
            if (d >= 7) continue;
            for (Direction side : Direction.values()) {
                BlockPos next = pos.offset(side);
                if (leaves.containsKey(next) && distance.putIfAbsent(next, d + 1) == null) queue.add(next);
            }
        }
        leaves.replaceAll((pos, state) -> state.contains(LeavesBlock.DISTANCE) ? state.with(LeavesBlock.DISTANCE, distance.getOrDefault(pos, 7)) : state);
    }

    // Air or a plant a tree may grow through; leaves never count, they belong to some tree or a player
    public static boolean isFree(BlockState state) {
        return state.isAir() || (state.isIn(BlockTags.REPLACEABLE_BY_TREES) && !(state.getBlock() instanceof LeavesBlock));
    }

    // Whether the block now at pos is still this (older) tree's own: same block, still a generated part, leaves not player-placed
    public boolean owns(BlockPos pos, BlockState now) {
        BlockState planned = wood.get(pos);
        if (planned != null) {
            return now.isOf(planned.getBlock()) && (!planned.contains(TreeParts.TREE_PART) || now.get(TreeParts.TREE_PART));
        }
        planned = leaves.get(pos);
        if (planned != null) return now.isOf(planned.getBlock()) && !(now.contains(LeavesBlock.PERSISTENT) && now.get(LeavesBlock.PERSISTENT));
        planned = decor.get(pos);
        return planned != null && now.isOf(planned.getBlock());
    }

    // Some of the wood was cut, burned or broken. A cell now holding something solid was clipped by terrain when it grew
    public boolean isChopped(ServerWorld world) {
        for (Map.Entry<BlockPos, BlockState> entry : wood.entrySet()) {
            BlockState now = world.getBlockState(entry.getKey());
            if (!owns(entry.getKey(), now) && isFree(now)) return true;
        }
        return false;
    }

    // Every wood and leaf cell is free or still the old tree's own
    public boolean fits(ServerWorld world, @Nullable TreePlan old) {
        if (!world.isRegionLoaded(min(), max())) return false;
        for (BlockPos pos : cells(wood, leaves)) {
            BlockState now = world.getBlockState(pos);
            if (!isFree(now) && (old == null || !old.owns(pos, now))) return false;
        }
        return true;
    }

    // Clears the old tree's blocks this one does not reuse, then places this one. With no old tree (a sapling),
    // cells that are not free are skipped, the same clipping worldgen does
    public void place(ServerWorld world, @Nullable TreePlan old) {
        if (old != null) {
            for (BlockPos pos : cells(old.wood, old.leaves, old.decor)) {
                if (!wood.containsKey(pos) && !leaves.containsKey(pos) && !decor.containsKey(pos) && old.owns(pos, world.getBlockState(pos))) {
                    world.setBlockState(pos, Blocks.AIR.getDefaultState(), FLAGS);
                }
            }
        }
        for (Map<BlockPos, BlockState> blocks : List.of(wood, leaves, decor)) {
            for (Map.Entry<BlockPos, BlockState> entry : blocks.entrySet()) {
                BlockState now = world.getBlockState(entry.getKey());
                if (isFree(now) || (old != null && old.owns(entry.getKey(), now))) world.setBlockState(entry.getKey(), entry.getValue(), FLAGS);
            }
        }
    }

    @SafeVarargs
    private static Set<BlockPos> cells(Map<BlockPos, BlockState>... maps) {
        Set<BlockPos> cells = new HashSet<>();
        for (Map<BlockPos, BlockState> map : maps) cells.addAll(map.keySet());
        return cells;
    }

    private BlockPos min() {
        int x = base.getX(), y = base.getY(), z = base.getZ();
        for (BlockPos pos : cells(wood, leaves)) {
            x = Math.min(x, pos.getX());
            y = Math.min(y, pos.getY());
            z = Math.min(z, pos.getZ());
        }
        return new BlockPos(x, y, z);
    }

    private BlockPos max() {
        int x = base.getX(), y = base.getY(), z = base.getZ();
        for (BlockPos pos : cells(wood, leaves)) {
            x = Math.max(x, pos.getX());
            y = Math.max(y, pos.getY());
            z = Math.max(z, pos.getZ());
        }
        return new BlockPos(x, y, z);
    }

    public int size() {
        return wood.size() + leaves.size();
    }
}
