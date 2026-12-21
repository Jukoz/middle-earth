package net.sevenstars.middleearth.perf;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.ChunkPos;

import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Vanilla gave the world's single disk thread each save as "wait for this chunk to finish packing", and that thread
 * waited on them one by one instead of writing. A save now reaches the disk thread only once it is packed. Until then
 * it is held here by position, so reads and flushes of that chunk wait for it rather than seeing older data.
 * -Dmiddleearth.saveHandoff=false keeps vanilla's handoff.
 */
public interface SaveHandoffs {
    /** chunks written since the stats log last read it */
    java.util.concurrent.atomic.AtomicLong WRITTEN = new java.util.concurrent.atomic.AtomicLong();

    boolean ENABLED = PerfSettings.flag("saveHandoff", true);

    /** submit queues the packed data with the disk thread; its future completes once written. */
    CompletableFuture<Void> middleearth$handOff(ChunkPos pos, CompletableFuture<NbtCompound> packing,
                                                Function<NbtCompound, CompletableFuture<Void>> submit);
}
