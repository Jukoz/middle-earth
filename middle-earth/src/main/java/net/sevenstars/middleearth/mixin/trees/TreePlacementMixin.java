package net.sevenstars.middleearth.mixin.trees;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.BitSetVoxelSet;
import net.minecraft.util.shape.VoxelSet;
import net.minecraft.world.TestableWorld;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.gen.feature.TreeFeature;
import net.minecraft.world.gen.feature.TreeFeatureConfig;
import net.sevenstars.middleearth.block.special.plants.CustomLeavesBlock;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.trunks.ProceduralTreePlacer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.OptionalInt;
import java.util.Set;

// Fixes to how vanilla places a tree: a tree a structure plants (the talan mallorn) grows through the structure's own
// blocks instead of giving up, leaf distances are worked out in linear time, Middle-earth leaves get the 26-neighbour
// distance their block uses, and leaves no wood holds are left out
@Mixin(TreeFeature.class)
public abstract class TreePlacementMixin {
    @WrapOperation(method = "generate(Lnet/minecraft/world/StructureWorldAccess;Lnet/minecraft/util/math/random/Random;Lnet/minecraft/util/math/BlockPos;Ljava/util/function/BiConsumer;Ljava/util/function/BiConsumer;Lnet/minecraft/world/gen/foliage/FoliagePlacer$BlockPlacer;Lnet/minecraft/world/gen/feature/TreeFeatureConfig;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/gen/feature/TreeFeature;getTopPosition(Lnet/minecraft/world/TestableWorld;ILnet/minecraft/util/math/BlockPos;Lnet/minecraft/world/gen/feature/TreeFeatureConfig;)I"))
    private int middleearth$structureTreesIgnoreClearance(TreeFeature feature, TestableWorld world, int height, BlockPos pos, TreeFeatureConfig config, Operation<Integer> original) {
        if (config.trunkPlacer instanceof ProceduralTreePlacer placer && placer.placedByStructure()) return height;
        return original.call(feature, world, height, pos, config);
    }

    // Vanilla's pass re-opens a hash set iterator for every block it takes, which grows with the square of the tree's
    // size; this does the same walk from bucket queues in one go, then the Middle-earth leaf pass below
    @Inject(method = "placeLogsAndLeaves", at = @At("HEAD"), cancellable = true)
    private static void middleearth$placeLogsAndLeaves(WorldAccess world, BlockBox box, Set<BlockPos> trunkPositions, Set<BlockPos> decorationPositions, Set<BlockPos> rootPositions, CallbackInfoReturnable<VoxelSet> cir) {
        VoxelSet voxels = new BitSetVoxelSet(box.getBlockCountX(), box.getBlockCountY(), box.getBlockCountZ());
        for (BlockPos pos : decorationPositions) mark(voxels, box, pos);
        for (BlockPos pos : trunkPositions) mark(voxels, box, pos);
        vanillaDistances(world, box, voxels, trunkPositions);
        allNeighbourDistances(world, box, trunkPositions, rootPositions);
        cir.setReturnValue(voxels);
    }

    private static void mark(VoxelSet voxels, BlockBox box, BlockPos pos) {
        if (box.contains(pos)) voxels.set(pos.getX() - box.getMinX(), pos.getY() - box.getMinY(), pos.getZ() - box.getMinZ());
    }

    // vanilla's 6-neighbour distances: lowest bucket first, a log met on the way drops back to bucket 0
    private static void vanillaDistances(WorldAccess world, BlockBox box, VoxelSet voxels, Set<BlockPos> trunkPositions) {
        LongArrayFIFOQueue[] buckets = new LongArrayFIFOQueue[LeavesBlock.MAX_DISTANCE];
        for (int i = 0; i < buckets.length; i++) buckets[i] = new LongArrayFIFOQueue();
        for (BlockPos pos : trunkPositions) buckets[0].enqueue(pos.asLong());
        LongOpenHashSet done = new LongOpenHashSet();
        BlockPos.Mutable pos = new BlockPos.Mutable(), side = new BlockPos.Mutable();
        int k = 0;
        while (true) {
            while (k < buckets.length && buckets[k].isEmpty()) k++;
            if (k >= buckets.length) return;
            long key = buckets[k].dequeueLong();
            pos.set(key);
            if (!box.contains(pos) || !done.add(key)) continue;
            if (k != 0) {
                BlockState state = world.getBlockState(pos);
                // Middle-earth leaves get their distance from the 26-neighbour pass instead
                if (!(state.getBlock() instanceof CustomLeavesBlock) && state.contains(LeavesBlock.DISTANCE)) {
                    world.setBlockState(pos, state.with(LeavesBlock.DISTANCE, k), Block.NOTIFY_ALL | Block.FORCE_STATE);
                }
            }
            voxels.set(pos.getX() - box.getMinX(), pos.getY() - box.getMinY(), pos.getZ() - box.getMinZ());
            for (Direction direction : Direction.values()) {
                side.set(pos, direction);
                if (!box.contains(side) || voxels.contains(side.getX() - box.getMinX(), side.getY() - box.getMinY(), side.getZ() - box.getMinZ())) continue;
                OptionalInt distance = LeavesBlock.getOptionalDistanceFromLog(world.getBlockState(side));
                if (distance.isEmpty()) continue;
                int level = Math.min(distance.getAsInt(), k + 1);
                if (level < buckets.length) {
                    buckets[level].enqueue(side.asLong());
                    k = Math.min(k, level);
                }
            }
        }
    }

    // Middle-earth leaves get the 26-neighbour distance their block uses, so the first block update near a fresh
    // tree does not send a wave of distance fixes through the whole crown
    private static void allNeighbourDistances(WorldAccess world, BlockBox box, Set<BlockPos> trunkPositions, Set<BlockPos> rootPositions) {
        LongArrayList frontier = new LongArrayList(trunkPositions.size() + rootPositions.size());
        for (BlockPos pos : trunkPositions) frontier.add(pos.asLong());
        for (BlockPos pos : rootPositions) frontier.add(pos.asLong());
        LongOpenHashSet seen = new LongOpenHashSet(frontier);
        BlockPos.Mutable mutable = new BlockPos.Mutable();
        for (int distance = 1; distance < LeavesBlock.MAX_DISTANCE && !frontier.isEmpty(); distance++) {
            LongArrayList next = new LongArrayList();
            for (int i = 0; i < frontier.size(); i++) {
                long from = frontier.getLong(i);
                int fx = BlockPos.unpackLongX(from), fy = BlockPos.unpackLongY(from), fz = BlockPos.unpackLongZ(from);
                for (int x = -1; x <= 1; x++) {
                    for (int y = -1; y <= 1; y++) {
                        for (int z = -1; z <= 1; z++) {
                            mutable.set(fx + x, fy + y, fz + z);
                            long key = mutable.asLong();
                            if (!box.contains(mutable) || seen.contains(key)) continue;
                            BlockState state = world.getBlockState(mutable);
                            if (!(state.getBlock() instanceof CustomLeavesBlock)) continue;
                            seen.add(key);
                            next.add(key);
                            if (state.get(LeavesBlock.DISTANCE) != distance) {
                                world.setBlockState(mutable, state.with(LeavesBlock.DISTANCE, distance), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
                            }
                        }
                    }
                }
            }
            frontier = next;
        }
        // a leaf that touches the tree only at an edge or corner would decay as soon as it ticks; leave it out instead
        for (BlockPos pos : BlockPos.iterate(box.getMinX(), box.getMinY(), box.getMinZ(), box.getMaxX(), box.getMaxY(), box.getMaxZ())) {
            BlockState state = world.getBlockState(pos);
            if (state.getBlock() instanceof LeavesBlock && !state.get(LeavesBlock.PERSISTENT) && state.get(LeavesBlock.DISTANCE) >= LeavesBlock.MAX_DISTANCE) {
                world.setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
            }
        }
    }
}
