package net.sevenstars.middleearth.perf;

import net.minecraft.world.chunk.ChunkLoader;

import java.util.concurrent.atomic.AtomicReference;

// A generation job reached through a link that is cut when the job is disposed, so its leftover queued turns hold nothing.
public interface LoaderRef {
    AtomicReference<ChunkLoader> middleearth$ref();
}
