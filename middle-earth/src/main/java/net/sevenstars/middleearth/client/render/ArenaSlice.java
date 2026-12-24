package net.sevenstars.middleearth.client.render;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gl.BufferManager;
import net.minecraft.client.gl.GlGpuBuffer;

/**
 * One section mesh's range inside a {@link SectionArena}. It carries the arena's GL buffer name, so binding it binds
 * the arena; {@code offset} is where its bytes start, added to every write and turned into a base vertex for every draw
 * by ArenaBufferMixin. Closing it hands the range back instead of deleting the shared GL buffer.
 */
@Environment(EnvType.CLIENT)
public final class ArenaSlice extends GlGpuBuffer {
    final SectionArena.Arena arena;
    public final long offset;
    final long region;

    ArenaSlice(SectionArena.Arena arena, long offset, long size, long region, int usage, BufferManager manager) {
        super(() -> SectionArena.SLICE_LABEL, manager, usage, size, arena.glId, null);
        this.arena = arena;
        this.offset = offset;
        this.region = region;
    }

    public com.mojang.blaze3d.buffers.GpuBuffer arenaBuffer() {
        return arena.buffer;
    }

    @Override
    public void close() {
        if (closed) return;
        closed = true;
        SectionArena.release(arena, offset, size(), region);
    }
}
