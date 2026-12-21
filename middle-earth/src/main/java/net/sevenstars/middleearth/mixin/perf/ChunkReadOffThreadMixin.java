package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.util.Util;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.storage.RegionBasedStorage;
import net.minecraft.world.storage.StorageIoWorker;
import net.sevenstars.middleearth.MiddleEarth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.DataInputStream;
import java.io.IOException;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Supplier;

/**
 * Each world reads saved chunks on one disk thread, which also decompressed them and parsed their data, so a player
 * turning back, teleporting or respawning into saved land queued every chunk behind that one thread. Here the disk
 * thread only reads the bytes (and still answers from unwritten saves first); decompressing and parsing run on the
 * worker pool.
 */
@Mixin(StorageIoWorker.class)
public abstract class ChunkReadOffThreadMixin {
    @Shadow @Final private RegionBasedStorage storage;
    @Shadow @Final private SequencedMap<ChunkPos, StorageIoWorker.Result> results;

    @Shadow
    protected abstract <T> CompletableFuture<T> run(Supplier<T> task);

    @Inject(method = "readChunkData", at = @At("HEAD"), cancellable = true)
    private void middleearth$decodeOnWorkers(ChunkPos pos, CallbackInfoReturnable<CompletableFuture<Optional<NbtCompound>>> cir) {
        CompletableFuture<Object> read = run(() -> {
            StorageIoWorker.Result pending = results.get(pos);
            if (pending != null) return Optional.ofNullable(pending.copyNbt());
            try {
                DataInputStream in = storage.getRegionFile(pos).getChunkInputStream(pos);
                return in == null ? Optional.empty() : in;
            } catch (IOException e) {
                return e;
            }
        });
        cir.setReturnValue(read.thenApplyAsync(value -> {
            if (value instanceof IOException e) {
                MiddleEarth.LOGGER.logWarn("Failed to read chunk " + pos + ": " + e);
                throw new CompletionException(e);
            }
            if (!(value instanceof DataInputStream in)) {
                @SuppressWarnings("unchecked") Optional<NbtCompound> done = (Optional<NbtCompound>) value;
                return done;
            }
            try (in) {
                return Optional.of(NbtIo.readCompound(in));
            } catch (IOException e) {
                MiddleEarth.LOGGER.logWarn("Failed to read chunk " + pos + ": " + e);
                throw new CompletionException(e);
            }
        }, Util.getMainWorkerExecutor()));
    }
}
