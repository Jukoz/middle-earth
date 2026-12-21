package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.registry.RegistryKey;
import net.minecraft.server.world.ServerChunkLoadingManager;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.collection.BoundedRegionArray;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.AbstractChunkHolder;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkGenerationContext;
import net.minecraft.world.chunk.ChunkGenerationStep;
import net.minecraft.world.chunk.ChunkStatus;
import net.sevenstars.middleearth.perf.GenTraffic;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

/**
 * Vanilla runs structure placement, surface, caves, features and first mob spawns inside its one-at-a-time
 * generation queue, so chunk generation tops out at one core. In the Middle-earth dimension those steps, and biomes and
 * noise, go through GenTraffic instead: it claims the chunks each step may write (features: the 3x3 around the chunk),
 * orders and spreads them over the worker pool. The queue itself and every chunk's bookkeeping stay one at a time.
 */
@Mixin(ServerChunkLoadingManager.class)
public abstract class ParallelGenerationMixin {
    @Unique private static final RegistryKey<World> MIDDLEEARTH$ME_WORLD = RegistryKey.of(net.minecraft.registry.RegistryKeys.WORLD, Identifier.of("middle-earth", "middle_earth"));
    @Unique private static final Set<ChunkStatus> MIDDLEEARTH$PARALLEL = Set.of(ChunkStatus.STRUCTURE_STARTS, ChunkStatus.BIOMES, ChunkStatus.NOISE, ChunkStatus.STRUCTURE_REFERENCES,
            ChunkStatus.SURFACE, ChunkStatus.CARVERS, ChunkStatus.FEATURES, ChunkStatus.SPAWN);

    @Shadow @Final ServerWorld world;
    @Shadow @Final private ChunkGenerationContext generationContext;
    @Shadow @Final private AtomicInteger chunksBeingSavedCount;
    @Unique private static final int MIDDLEEARTH$SAVE_LIMIT = net.sevenstars.middleearth.perf.PerfSettings.number("maxSavesInFlight", 256);
    @Unique private GenTraffic middleearth$traffic;

    @Inject(method = "tick(Ljava/util/function/BooleanSupplier;)V", at = @At("TAIL"))
    private void middleearth$tickTraffic(BooleanSupplier shouldKeepTicking, CallbackInfo ci) {
        if (middleearth$traffic != null) middleearth$traffic.tick(world, chunksBeingSavedCount.get(), MIDDLEEARTH$SAVE_LIMIT);
    }

    @Inject(method = "generate", at = @At("HEAD"), cancellable = true)
    private void middleearth$generateInParallel(AbstractChunkHolder holder, ChunkGenerationStep step, BoundedRegionArray<AbstractChunkHolder> chunks,
                                                CallbackInfoReturnable<CompletableFuture<Chunk>> cir) {
        if (!MIDDLEEARTH$PARALLEL.contains(step.targetStatus()) || world.getRegistryKey() != MIDDLEEARTH$ME_WORLD) return;
        ChunkPos pos = holder.getPos();
        Chunk chunk = chunks.get(pos.x, pos.z).getUncheckedOrNull(step.targetStatus().getPrevious());
        if (chunk == null) return; // vanilla reports the missing parent
        if (middleearth$traffic == null) middleearth$traffic = new GenTraffic(Util.getMainWorkerExecutor());
        int radius = Math.max(0, step.blockStateWriteRadius());
        CompletableFuture<Chunk> result = middleearth$traffic.submit(step.targetStatus().getIndex(), pos.x, pos.z, radius,
                () -> step.run(generationContext, chunks, chunk));
        cir.setReturnValue(result);
    }
}
