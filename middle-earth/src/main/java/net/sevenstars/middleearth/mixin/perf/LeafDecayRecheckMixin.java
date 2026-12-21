package net.sevenstars.middleearth.mixin.perf;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.parts.TreeParts;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A leaf about to decay first recounts its distance from a log (see GenLeafTickMixin). */
@Mixin(LeavesBlock.class)
public abstract class LeafDecayRecheckMixin {
    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void middleearth$recheckBeforeDecay(BlockState state, ServerWorld world, BlockPos pos, Random random, CallbackInfo ci) {
        if (state.get(LeavesBlock.PERSISTENT) || state.get(LeavesBlock.DISTANCE) != LeavesBlock.MAX_DISTANCE) return;
        int distance = middleearth$distanceFromLog(world, pos);
        if (distance < LeavesBlock.MAX_DISTANCE) {
            world.setBlockState(pos, state.with(LeavesBlock.DISTANCE, distance), Block.NOTIFY_ALL);
            ci.cancel();
        }
    }

    // breadth-first through face-touching leaves, the same steps the distance property counts
    private static int middleearth$distanceFromLog(ServerWorld world, BlockPos start) {
        LongOpenHashSet seen = new LongOpenHashSet();
        LongArrayList frontier = LongArrayList.of(start.asLong());
        seen.add(start.asLong());
        BlockPos.Mutable at = new BlockPos.Mutable();
        for (int distance = 1; distance < LeavesBlock.MAX_DISTANCE && !frontier.isEmpty(); distance++) {
            LongArrayList next = new LongArrayList();
            for (int i = 0; i < frontier.size(); i++) {
                long from = frontier.getLong(i);
                for (Direction direction : Direction.values()) {
                    at.set(from).move(direction);
                    if (!seen.add(at.asLong()) || !world.isPosLoaded(at)) continue;
                    BlockState neighbour = world.getBlockState(at);
                    if (TreeParts.isTreeWood(neighbour)) return distance;
                    if (neighbour.getBlock() instanceof LeavesBlock) next.add(at.asLong());
                }
            }
            frontier = next;
        }
        return LeavesBlock.MAX_DISTANCE;
    }
}
