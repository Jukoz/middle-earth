package net.sevenstars.middleearth.perf;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.world.chunk.ChunkNibbleArray;

/** Implemented on light section maps: the next snapshot of the live map, built from what changed since the last one. */
public interface LightSnapshotSource {
    Long2ObjectOpenHashMap<ChunkNibbleArray> middleearth$snapshot(Long2ObjectOpenHashMap<ChunkNibbleArray> live);
}
