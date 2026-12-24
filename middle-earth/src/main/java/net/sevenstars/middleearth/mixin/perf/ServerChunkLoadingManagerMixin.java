package net.sevenstars.middleearth.mixin.perf;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.world.ServerChunkLoadingManager;
import net.minecraft.world.chunk.Chunk;
import net.sevenstars.middleearth.MiddleEarth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;

/**
 * Each chunk save copies the chunk, turns it into save data and queues that for the disk. Vanilla caps the queue only
 * for timed autosaves; chunks unloading behind players and the save-everything on stop are queued without limit, so
 * when the disk falls behind the queue grows into gigabytes (it ran an 8 GB server out of memory at shutdown).
 * Here unloading pauses within a tick while the queue is full, and on shutdown a save that would overfill it waits for room.
 * Turning chunks into save data and compressing it runs on threads of its own (idle unless saving), so the disk thread
 * only writes; GenTraffic closes generation lanes while saves pile up, handing those cores to these threads.
 * -Dmiddleearth.maxSavesInFlight=N (default 256).
 */
@Mixin(ServerChunkLoadingManager.class)
public abstract class ServerChunkLoadingManagerMixin {
    @Unique private static final int MAX_SAVES_IN_FLIGHT = net.sevenstars.middleearth.perf.PerfSettings.number("maxSavesInFlight", 256);
    // a disk that never catches up must not hang the server
    @Unique private static final long MAX_WAIT_NANOS = 30_000_000_000L;

    @Shadow @Final private AtomicInteger chunksBeingSavedCount;
    @Shadow @Final net.minecraft.server.world.ServerWorld world;
    @Shadow @Final private it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap<net.minecraft.server.world.ChunkHolder> currentChunkHolders;
    @Shadow @Final private it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap<net.minecraft.server.world.ChunkHolder> chunksToUnload;
    @Shadow @Final private java.util.Queue<Runnable> unloadTaskQueue;
    @Unique private long middleearth$waitNanos; // time saves spent waiting, for the stats log

    // -Dmiddleearth.saveStats=true logs the save backlog every 10 s, for tuning
    @Unique private static final boolean MIDDLEEARTH$STATS = Boolean.getBoolean("middleearth.saveStats");
    @Unique private int middleearth$statsTicks;

    @Inject(method = "tick(Ljava/util/function/BooleanSupplier;)V", at = @At("TAIL"))
    private void middleearth$logStats(BooleanSupplier shouldKeepTicking, CallbackInfo ci) {
        if (!MIDDLEEARTH$STATS || ++middleearth$statsTicks % 200 != 0) return;
        Runtime rt = Runtime.getRuntime();
        MiddleEarth.LOGGER.logInfoMsg("[saveStats] saving " + chunksBeingSavedCount.get() + ", unload tasks " + unloadTaskQueue.size()
                + ", waiting to unload " + chunksToUnload.size() + ", holders " + currentChunkHolders.size()
                + ", written " + net.sevenstars.middleearth.perf.SaveHandoffs.WRITTEN.getAndSet(0) + ", heap used " + ((rt.totalMemory() - rt.freeMemory()) >> 20) + " MB, waited " + middleearth$waitNanos / 1_000_000 + " ms");
        middleearth$waitNanos = 0;
    }

    // vanilla runs queued unloads past the tick's time budget only beyond 2000 waiting; each one holds a whole chunk,
    // so while memory is tight the backlog is held to 500
    @org.spongepowered.asm.mixin.injection.ModifyConstant(method = "unloadChunks", constant = @org.spongepowered.asm.mixin.injection.Constant(intValue = 2000))
    private int middleearth$unloadBacklog(int vanilla) {
        // and while the disk is behind, nothing runs past the budget at all: an unloading chunk becomes one more unwritten save
        if (middleearth$diskBehind()) return Integer.MAX_VALUE;
        return net.sevenstars.middleearth.perf.GenTraffic.memoryTight() ? 500 : vanilla;
    }

    @Unique
    private boolean middleearth$diskBehind() {
        return chunksBeingSavedCount.get() >= MAX_SAVES_IN_FLIGHT;
    }

    // unloads beyond the tick's time budget stay queued while the disk is behind
    @WrapOperation(method = "unloadChunks", at = @At(value = "INVOKE", target = "Ljava/util/function/BooleanSupplier;getAsBoolean()Z"))
    private boolean middleearth$unloadWhenDiskKeepsUp(BooleanSupplier shouldKeepTicking, Operation<Boolean> original) {
        return !middleearth$diskBehind() && original.call(shouldKeepTicking);
    }

    // Vanilla turns chunks into save data on the world-generation workers, where saves queue behind generation while
    // the single disk thread waits for them. A few threads of their own keep saving at the disk's pace.
    @Unique private static final java.util.concurrent.ExecutorService MIDDLEEARTH$SERIALIZERS = java.util.concurrent.Executors.newFixedThreadPool(
            Math.max(2, Math.min(16, Runtime.getRuntime().availableProcessors() / 2)), new java.util.concurrent.ThreadFactory() {
                private final AtomicInteger count = new AtomicInteger();

                @Override
                public Thread newThread(Runnable runnable) {
                    Thread thread = new Thread(runnable, "ME Chunk Saver " + count.incrementAndGet());
                    thread.setDaemon(true);
                    return thread;
                }
            });

    @WrapOperation(method = "save(Lnet/minecraft/world/chunk/Chunk;)Z", at = @At(value = "INVOKE",
            target = "Ljava/util/concurrent/CompletableFuture;supplyAsync(Ljava/util/function/Supplier;Ljava/util/concurrent/Executor;)Ljava/util/concurrent/CompletableFuture;"))
    private java.util.concurrent.CompletableFuture<?> middleearth$serializeOnSavers(java.util.function.Supplier<?> supplier, java.util.concurrent.Executor vanilla,
                                                                                 Operation<java.util.concurrent.CompletableFuture<?>> original) {
        // compressed here as well, so the world's single disk thread only writes bytes (see PrecompressedChunks)
        // each save takes one of the core budget's save permits while it runs
        java.util.function.Supplier<?> encoding = () -> net.sevenstars.middleearth.perf.cpu.CoreBudget.SAVES.run(() -> {
            Object nbt = supplier.get();
            if (nbt instanceof net.minecraft.nbt.NbtCompound compound) net.sevenstars.middleearth.perf.PrecompressedChunks.encode(compound);
            return nbt;
        });
        java.util.concurrent.CompletableFuture<?> packing = original.call(encoding, MIDDLEEARTH$SERIALIZERS);
        middleearth$packing = packing;
        return packing;
    }

    // the packing future from the line above, picked up by the handoff below (both run on the server thread in save)
    @Unique private java.util.concurrent.CompletableFuture<?> middleearth$packing;

    @SuppressWarnings("unchecked")
    @WrapOperation(method = "save(Lnet/minecraft/world/chunk/Chunk;)Z", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/world/ServerChunkLoadingManager;set(Lnet/minecraft/util/math/ChunkPos;Ljava/util/function/Supplier;)Ljava/util/concurrent/CompletableFuture;"))
    private java.util.concurrent.CompletableFuture<Void> middleearth$handOffWhenPacked(ServerChunkLoadingManager self, net.minecraft.util.math.ChunkPos pos,
                                                                                    java.util.function.Supplier<net.minecraft.nbt.NbtCompound> join,
                                                                                    Operation<java.util.concurrent.CompletableFuture<Void>> original) {
        java.util.concurrent.CompletableFuture<?> packing = middleearth$packing;
        middleearth$packing = null;
        if (packing == null || !net.sevenstars.middleearth.perf.SaveHandoffs.ENABLED) return original.call(self, pos, join);
        net.sevenstars.middleearth.perf.SaveHandoffs worker = (net.sevenstars.middleearth.perf.SaveHandoffs) ((VersionedChunkStorageAccessor) self).middleearth$getWorker();
        return worker.middleearth$handOff(pos, (java.util.concurrent.CompletableFuture<net.minecraft.nbt.NbtCompound>) packing,
                nbt -> original.call(self, pos, (java.util.function.Supplier<net.minecraft.nbt.NbtCompound>) () -> nbt));
    }

    @Inject(method = "save(Lnet/minecraft/world/chunk/Chunk;)Z", at = @At("HEAD"))
    private void middleearth$waitForDisk(Chunk chunk, CallbackInfoReturnable<Boolean> cir) {
        // while the server runs, unloading already pauses for the disk; stalling the tick here froze it for seconds
        if (!middleearth$diskBehind() || world.getServer().isRunning()) return;
        long start = System.nanoTime();
        try {
            while (middleearth$diskBehind()) {
                if (System.nanoTime() - start > MAX_WAIT_NANOS) {
                    MiddleEarth.LOGGER.logWarn("Chunk saves are " + chunksBeingSavedCount.get() + " behind the disk after 30 s; saving on regardless");
                    return;
                }
                LockSupport.parkNanos(1_000_000L);
            }
        } finally {
            middleearth$waitNanos += System.nanoTime() - start;
        }
    }

    @Shadow @Final private net.minecraft.server.world.ChunkTaskScheduler worldGenScheduler;

    // Vanilla's queued turn holds the job itself; this one holds the job's cut-on-dispose link (see ChunkLoaderMixin).
    @Inject(method = "schedule", at = @At("HEAD"), cancellable = true)
    private void middleearth$scheduleByRef(net.minecraft.world.chunk.ChunkLoader loader, CallbackInfo ci) {
        ci.cancel();
        middleearth$schedule(loader);
    }

    @Unique
    private void middleearth$schedule(net.minecraft.world.chunk.ChunkLoader loader) {
        java.util.concurrent.atomic.AtomicReference<net.minecraft.world.chunk.ChunkLoader> ref = ((net.sevenstars.middleearth.perf.LoaderRef) loader).middleearth$ref();
        if (ref.get() == null) return; // cancelled and cleaned up before its first turn
        net.minecraft.world.chunk.AbstractChunkHolder holder = loader.getHolder();
        worldGenScheduler.add(() -> {
            net.minecraft.world.chunk.ChunkLoader live = ref.get();
            if (live == null) return;
            java.util.concurrent.CompletableFuture<?> pending = live.run();
            if (pending != null) pending.thenRun(() -> middleearth$schedule(live));
        }, holder.getPos().toLong(), holder::getCompletedLevel);
    }
}
