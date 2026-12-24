package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.chunk.BlockBufferAllocatorStorage;
import net.minecraft.client.render.chunk.BlockBufferBuilderPool;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.minecraft.client.render.chunk.ChunkRenderTaskScheduler;
import net.minecraft.util.crash.CrashReport;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.thread.NameableExecutor;
import net.minecraft.util.thread.SimpleConsecutiveExecutor;
import net.sevenstars.middleearth.client.render.RebuildBudget;
import net.sevenstars.middleearth.client.render.RebuildQueue;
import net.sevenstars.middleearth.client.render.RunOnce;
import net.sevenstars.middleearth.client.render.SeenSection;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReferenceArray;

// Starting section builds so a failure can't stall meshing. Vanilla hands a build to a thread and only then attaches
// the step that returns its buffers and starts the next build; running out of memory in between lost those buffers for
// good, and once all were lost nothing was meshed again. Here every step is attached before the build is handed over,
// so any failure, out of memory included, reaches one handler that returns the buffers, starts the next build and
// queues the section again. Real faults in build code still raise vanilla's crash report.
// The pool's buffers are only touched on the builder's own queue thread. A send there can throw after the step is
// already queued, so the return step runs once however often it is sent (RunOnce), and a step whose send failed waits
// in a fixed array to be sent again next frame. The frame check also restarts a build chain lost to a failure.
// This replaces vanilla's scheduleRunTasks outright, so another mod's hooks inside that method don't run.
@Mixin(ChunkBuilder.class)
public abstract class RebuildQueueMixin implements RebuildQueue {
    @Shadow @Final private ChunkRenderTaskScheduler scheduler;
    @Shadow @Final private BlockBufferBuilderPool buffersPool;
    @Shadow @Final private SimpleConsecutiveExecutor consecutiveExecutor;
    @Shadow @Final private NameableExecutor executor;
    @Shadow volatile boolean stopped;
    @Shadow Vec3d cameraPosition;

    @Shadow
    private void scheduleRunTasks() {
        throw new AssertionError();
    }

    @Unique
    private final AtomicInteger middleearth$running = new AtomicInteger();
    // tasks sent by the render thread that haven't reached the scheduler yet
    @Unique
    private final AtomicInteger middleearth$sending = new AtomicInteger();
    // buffers whose return step couldn't even be made, and return steps whose send failed
    @Unique
    private final AtomicReferenceArray<BlockBufferAllocatorStorage> middleearth$strandedBuffers = new AtomicReferenceArray<>(64);
    @Unique
    private final AtomicReferenceArray<Runnable> middleearth$strandedReturns = new AtomicReferenceArray<>(64);
    @Unique
    private boolean middleearth$warnedStall;

    @Inject(method = "send", at = @At("HEAD"))
    private void middleearth$sending(ChunkBuilder.BuiltChunk.Task task, CallbackInfo ci) {
        if (!stopped) middleearth$sending.incrementAndGet();
    }

    // the queued step of send() that puts the task in the scheduler
    @Inject(method = "method_23086", at = @At("HEAD"))
    private void middleearth$arrived(ChunkBuilder.BuiltChunk.Task task, CallbackInfo ci) {
        middleearth$sending.decrementAndGet();
    }

    @Inject(method = "scheduleRunTasks", at = @At("HEAD"), cancellable = true, require = 1)
    private void middleearth$runNext(CallbackInfo ci) {
        ci.cancel();
        if (stopped || buffersPool.hasNoAvailableBuilder()) return;
        ChunkBuilder.BuiltChunk.Task task;
        try {
            task = scheduler.dequeueNearest(cameraPosition);
        } catch (OutOfMemoryError e) {
            // the next frame starts the chain again
            RebuildBudget.failed(e);
            return;
        }
        if (task == null) return;
        BlockBufferAllocatorStorage buffers = buffersPool.acquire();
        if (buffers == null) {
            scheduler.enqueue(task);
            return;
        }
        CompletableFuture<Void> start;
        try {
            start = new CompletableFuture<>();
            RebuildTaskAccessor access = (RebuildTaskAccessor) task;
            start.thenComposeAsync(v -> middleearth$run(task, buffers), executor.named(access.middleearth$name()))
                    .whenComplete((result, error) -> middleearth$finished(task, buffers, result, error));
        } catch (OutOfMemoryError e) {
            // nothing reached a thread yet, and this is the queue thread: the buffers and the section go straight back
            try {
                buffers.reset();
            } finally {
                buffersPool.release(buffers);
            }
            RebuildBudget.failed(e);
            middleearth$dropRegion(task);
            middleearth$requeue(task);
            return;
        }
        middleearth$running.incrementAndGet();
        // handing over happens here; if the pool refuses, the handler above still runs with the error
        start.complete(null);
    }

    @Unique
    @SuppressWarnings("unchecked")
    private static CompletableFuture<Object> middleearth$run(ChunkBuilder.BuiltChunk.Task task, BlockBufferAllocatorStorage buffers) {
        return (CompletableFuture<Object>) (CompletableFuture<?>) task.run(buffers);
    }

    @Unique
    private void middleearth$finished(ChunkBuilder.BuiltChunk.Task task, BlockBufferAllocatorStorage buffers, Object result, Throwable error) {
        middleearth$running.decrementAndGet();
        boolean built = error == null && "SUCCESSFUL".equals(String.valueOf(result));
        if (error == null) ((RebuildTaskAccessor) task).middleearth$finished().set(true);
        Runnable giveBack = null;
        try {
            giveBack = middleearth$giveBack(buffers, built);
        } catch (Throwable t) {
            middleearth$park(middleearth$strandedBuffers, buffers);
        }
        if (giveBack != null) middleearth$send(giveBack);
        if (error == null) return;
        middleearth$dropRegion(task);
        // a builder shutting down refuses work; nothing to recover or report
        if (stopped) return;
        if (RebuildBudget.failed(error)) middleearth$requeue(task);
        else MinecraftClient.getInstance().setCrashReportSupplierAndAddDetails(CrashReport.create(error, "Batching sections"));
    }

    // returns the buffers to the pool on the queue thread, then starts the next build
    @Unique
    private Runnable middleearth$giveBack(BlockBufferAllocatorStorage buffers, boolean built) {
        return new RunOnce(() -> {
            try {
                if (built) buffers.clear();
                else buffers.reset();
            } finally {
                buffersPool.release(buffers);
            }
            scheduleRunTasks();
        });
    }

    // false if the send threw; the step is kept and sent again next frame
    @Unique
    private boolean middleearth$send(Runnable giveBack) {
        try {
            consecutiveExecutor.send(giveBack);
            return true;
        } catch (Throwable t) {
            middleearth$park(middleearth$strandedReturns, giveBack);
            return false;
        }
    }

    @Unique
    private static <T> void middleearth$park(AtomicReferenceArray<T> slots, T value) {
        for (int i = 0; i < slots.length(); i++) {
            if (slots.compareAndSet(i, null, value)) return;
        }
        RebuildBudget.parkFull();
    }

    // cancelling a rebuild flags its section to rebuild again; done on the render thread, which owns those flags
    @Unique
    private static void middleearth$requeue(ChunkBuilder.BuiltChunk.Task task) {
        try {
            MinecraftClient.getInstance().execute(task::cancel);
        } catch (Throwable ignored) {
            // the section rebuilds on its next change instead
        }
    }

    // only for a task that can't run any more (out of the queue under its lock, or failed); a section keeps its last task
    @Unique
    private static void middleearth$dropRegion(ChunkBuilder.BuiltChunk.Task task) {
        if (task instanceof RebuildRegionAccessor rebuild) rebuild.middleearth$setRegion(null);
    }

    @Override
    public int middleearth$frame(int staleBefore, boolean sweep) {
        for (int i = 0; i < middleearth$strandedReturns.length(); i++) {
            Runnable giveBack = middleearth$strandedReturns.getAndSet(i, null);
            if (giveBack != null && !middleearth$send(giveBack)) break;
        }
        for (int i = 0; i < middleearth$strandedBuffers.length(); i++) {
            BlockBufferAllocatorStorage buffers = middleearth$strandedBuffers.getAndSet(i, null);
            if (buffers == null) continue;
            Runnable giveBack;
            try {
                giveBack = middleearth$giveBack(buffers, false);
            } catch (Throwable t) {
                middleearth$strandedBuffers.set(i, buffers);
                break;
            }
            if (!middleearth$send(giveBack)) break;
        }
        int queued;
        if (sweep) {
            int dropped = 0;
            synchronized (scheduler) {
                List<ChunkBuilder.BuiltChunk.Task> queue = ((RebuildSchedulerAccessor) scheduler).middleearth$queue();
                for (int i = queue.size() - 1; i >= 0; i--) {
                    ChunkBuilder.BuiltChunk.Task task = queue.get(i);
                    RebuildTaskAccessor access = (RebuildTaskAccessor) task;
                    boolean drop = access.middleearth$cancelled().get();
                    if (!drop && task instanceof RebuildRegionAccessor
                            && ((SeenSection) access.middleearth$section()).middleearth$seen() < staleBefore) {
                        task.cancel();
                        drop = true;
                    }
                    if (drop) {
                        queue.remove(i);
                        middleearth$dropRegion(task);
                        dropped++;
                    }
                }
                queued = queue.size();
            }
            if (dropped > 0) RebuildBudget.dropped(dropped);
        } else {
            queued = scheduler.size();
        }
        // builds waiting and buffers free means a chain was lost; start one build, the next frame starts another
        if (!stopped && queued > 0 && buffersPool.getAvailableBuilderCount() > 0) {
            try {
                consecutiveExecutor.send(this::scheduleRunTasks);
            } catch (Throwable ignored) {
                // tried again next frame
            }
        }
        // a queue thread that stopped draining (its hand-off to a pool thread failed) leaves steps piling up unrun
        if (!middleearth$warnedStall && consecutiveExecutor.queueSize() > 4096) {
            middleearth$warnedStall = true;
            RebuildBudget.stalled(consecutiveExecutor.queueSize());
        }
        return queued + middleearth$running.get() + Math.max(0, middleearth$sending.get());
    }
}
