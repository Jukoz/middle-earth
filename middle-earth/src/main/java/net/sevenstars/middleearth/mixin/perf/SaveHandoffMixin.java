package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.storage.StorageIoWorker;
import net.sevenstars.middleearth.perf.SaveHandoffs;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;
import java.util.SequencedMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/** See SaveHandoffs. Also lets writes go ahead of incoming work once a backlog builds, and counts them for the stats log. */
@Mixin(StorageIoWorker.class)
public abstract class SaveHandoffMixin implements SaveHandoffs {
    @Unique private static final int URGENT_BACKLOG = 32;

    @Shadow @Final private SequencedMap<ChunkPos, ?> results;
    @Unique private final ConcurrentHashMap<ChunkPos, CompletableFuture<Void>> middleearth$handoffs = new ConcurrentHashMap<>();

    @Override
    public CompletableFuture<Void> middleearth$handOff(ChunkPos pos, CompletableFuture<NbtCompound> packing,
                                                       Function<NbtCompound, CompletableFuture<Void>> submit) {
        CompletableFuture<Void> queued = new CompletableFuture<>();
        CompletableFuture<Void> written = new CompletableFuture<>();
        CompletableFuture<Void> earlier = middleearth$handoffs.put(pos, queued);
        // an earlier save of the same chunk is queued first, so the newer data is the one left on disk
        CompletableFuture<?> ready = earlier == null ? packing : CompletableFuture.allOf(earlier, packing);
        ready.whenComplete((ignored, failure) -> {
            try {
                if (packing.isCompletedExceptionally()) {
                    packing.whenComplete((nbt, error) -> written.completeExceptionally(error));
                    return;
                }
                submit.apply(packing.join()).whenComplete((done, error) -> {
                    if (error != null) written.completeExceptionally(error);
                    else written.complete(null);
                });
            } catch (Throwable t) {
                written.completeExceptionally(t);
            } finally {
                middleearth$handoffs.remove(pos, queued);
                queued.complete(null);
            }
        });
        return written;
    }

    @Inject(method = "readChunkData", at = @At("HEAD"), cancellable = true)
    private void middleearth$readAfterHandoff(ChunkPos pos, CallbackInfoReturnable<CompletableFuture<Optional<NbtCompound>>> cir) {
        CompletableFuture<Void> pending = middleearth$handoffs.get(pos);
        if (pending != null) {
            StorageIoWorker self = (StorageIoWorker) (Object) this;
            cir.setReturnValue(pending.thenCompose(ignored -> self.readChunkData(pos)));
        }
    }

    @Inject(method = "completeAll", at = @At("HEAD"), cancellable = true)
    private void middleearth$flushHandoffs(boolean sync, CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        if (middleearth$handoffs.isEmpty()) return;
        StorageIoWorker self = (StorageIoWorker) (Object) this;
        cir.setReturnValue(CompletableFuture.allOf(middleearth$handoffs.values().toArray(CompletableFuture[]::new))
                .thenCompose(ignored -> self.completeAll(sync)));
    }

    @ModifyArg(method = "writeRemainingResults", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/thread/TaskQueue$PrioritizedTask;<init>(ILjava/lang/Runnable;)V"), index = 0)
    private int middleearth$urgentWrites(int priority) {
        return results.size() > URGENT_BACKLOG ? 0 : priority; // 0 = the worker's foreground priority
    }

    @Inject(method = "write", at = @At("HEAD"))
    private void middleearth$countWrite(CallbackInfo ci) {
        SaveHandoffs.WRITTEN.incrementAndGet();
    }
}
