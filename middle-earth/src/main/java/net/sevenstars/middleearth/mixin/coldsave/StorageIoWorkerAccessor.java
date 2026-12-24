package net.sevenstars.middleearth.mixin.coldsave;

import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.storage.RegionBasedStorage;
import net.minecraft.world.storage.StorageIoWorker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.SequencedMap;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

// lets cold-chunk packing run its region steps on the world's own disk thread, in order with every read and save
@Mixin(StorageIoWorker.class)
public interface StorageIoWorkerAccessor {
    @Accessor("storage")
    RegionBasedStorage middleearth$coldStorage();

    @Accessor("results")
    SequencedMap<ChunkPos, ?> middleearth$coldPending();

    @Invoker("run")
    <T> CompletableFuture<T> middleearth$coldRun(Supplier<T> task);
}
