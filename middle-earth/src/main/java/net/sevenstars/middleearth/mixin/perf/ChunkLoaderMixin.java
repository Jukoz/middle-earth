package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.server.world.ServerChunkLoadingManager;
import net.minecraft.util.thread.TaskExecutor;
import net.minecraft.world.ChunkLoadingManager;
import net.minecraft.world.chunk.ChunkLoader;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;

/**
 * A chunk's generation job claims up to 21x21 neighbours. When the chunk is downgraded or falls out of range the job
 * is cancelled, but it lets go of those claims only on its next turn in the generation queue, which serves the
 * nearest chunks first and files a cancelled job behind all of them. While generation stays busy that turn never
 * comes: cancelled jobs held about 90% of all claims and kept tens of thousands of chunks in memory within minutes,
 * in vanilla too. On cancel, the job's cleanup is sent straight to the generation executor instead. Every job turn
 * runs on that one-at-a-time executor, so cleanup never overlaps one; it runs once, and later turns do nothing.
 */
@Mixin(ChunkLoader.class)
public abstract class ChunkLoaderMixin implements net.sevenstars.middleearth.perf.LoaderRef {
    @Unique private final java.util.concurrent.atomic.AtomicReference<ChunkLoader> middleearth$ref = new java.util.concurrent.atomic.AtomicReference<>((ChunkLoader) (Object) this);

    @Override
    public java.util.concurrent.atomic.AtomicReference<ChunkLoader> middleearth$ref() {
        return middleearth$ref;
    }

    @Shadow @Final private ChunkLoadingManager chunkLoadingManager;
    @Shadow @Final private net.minecraft.util.math.ChunkPos pos;
    @Shadow @Final private net.minecraft.util.collection.BoundedRegionArray<net.minecraft.world.chunk.AbstractChunkHolder> chunks;
    @Shadow @Final private java.util.List<CompletableFuture<net.minecraft.server.world.OptionalChunk<net.minecraft.world.chunk.Chunk>>> futures;
    @Unique private volatile boolean middleearth$disposed;
    @Unique private volatile boolean middleearth$cleanupSent;

    @Shadow public abstract CompletableFuture<?> run();

    @Inject(method = "markPendingDisposal", at = @At("TAIL"))
    private void middleearth$cleanUpNow(CallbackInfo ci) {
        if (middleearth$cleanupSent || middleearth$disposed || !(chunkLoadingManager instanceof ServerChunkLoadingManager manager)) return;
        middleearth$cleanupSent = true;
        middleearth$sendCleanup(((ChunkTaskSchedulerAccessor) ((ServerChunkLoadingManagerAccessor) manager).middleearth$getWorldGenScheduler()).middleearth$getExecutor());
    }

    // a step already started on a neighbour must finish before the claims go; then try again
    @Unique
    private void middleearth$sendCleanup(TaskExecutor<Runnable> executor) {
        executor.send(() -> {
            CompletableFuture<?> pending = run();
            if (pending != null) pending.thenRun(() -> middleearth$sendCleanup(executor));
        });
    }

    @Inject(method = "run", at = @At("HEAD"), cancellable = true)
    private void middleearth$alreadyDisposed(CallbackInfoReturnable<CompletableFuture<?>> cir) {
        if (middleearth$disposed) cir.setReturnValue(null);
    }

    @Inject(method = "dispose", at = @At("HEAD"), cancellable = true)
    private void middleearth$disposeOnce(CallbackInfo ci) {
        if (middleearth$disposed) {
            ci.cancel();
            return;
        }
        middleearth$disposed = true;
    }

    // The job's old turns stay queued as no-ops; the generation queue serves the nearest chunks first, so while players
    // explore they may never run. They reach the job only through middleearth$ref, cut here, and a disposed job reads
    // no holder again, so none of its chunks stay in memory (~3,500 chunks a minute with 50 explorers otherwise).
    @Inject(method = "dispose", at = @At("TAIL"))
    private void middleearth$dropNeighbourhood(CallbackInfo ci) {
        Object[] holders = ((BoundedRegionArrayAccessor) chunks).middleearth$getArray();
        java.util.Arrays.fill(holders, null);
        futures.clear();
        middleearth$ref.set(null);
    }
}
