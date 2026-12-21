package net.sevenstars.middleearth.client.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.function.Supplier;

/**
 * GPU buffers for section meshes, pooled instead of allocated (glNamedBufferStorage) on every first upload and growth
 * and freed on unload. Buffers come in size classes (eight per power of two, so at most 1/8 spare room) and go back
 * to a pool when a section lets go of them. A returned buffer rests ~100 ms before reuse so frames still drawing it
 * finish first. Render thread only; anything else falls back to vanilla.
 */
@Environment(EnvType.CLIENT)
public final class SectionBufferPool {
    private static final long REST_NANOS = 100_000_000L;
    private static final long MIN_CLASS = 4096;
    private static long maxPooledBytes = 128L << 20;

    private static final Long2ObjectOpenHashMap<ArrayDeque<Entry>> FREE = new Long2ObjectOpenHashMap<>();
    private static long pooledBytes;

    private record Entry(GpuBuffer buffer, long readyAt) {
    }

    private SectionBufferPool() {
    }

    /** Section buffer bytes not holding a live mesh: pooled spare buffers plus free arena space. */
    public static long pooledBytes() {
        return pooledBytes + SectionArena.freeBytes();
    }

    public static void setMaxPooledBytes(long bytes) {
        maxPooledBytes = bytes;
    }

    static long sizeClass(long size) {
        if (size <= MIN_CLASS) return MIN_CLASS;
        long step = Long.highestOneBit(size - 1) >> 3;
        return (size + step - 1) / step * step;
    }

    private static long key(int usage, long size) {
        return size << 16 | usage & 0xFFFF;
    }

    public static GpuBuffer acquire(GpuDevice device, Supplier<String> label, int usage, ByteBuffer data) {
        if (!RenderSystem.isOnRenderThread()) return device.createBuffer(label, usage, data);
        if (SectionArena.wants(usage)) return SectionArena.acquire(device, label, usage, data);
        long size = sizeClass(data.remaining());
        ArrayDeque<Entry> free = FREE.get(key(usage, size));
        GpuBuffer buffer = null;
        if (free != null && !free.isEmpty() && free.peekFirst().readyAt() <= System.nanoTime()) {
            buffer = free.pollFirst().buffer();
            pooledBytes -= size;
        }
        if (buffer == null) buffer = device.createBuffer(label, usage, size);
        device.createCommandEncoder().writeToBuffer(buffer.slice(0, data.remaining()), data);
        return buffer;
    }

    public static void release(GpuBuffer buffer) {
        if (buffer == null || buffer.isClosed()) return;
        if (buffer instanceof ArenaSlice) {
            buffer.close();
            return;
        }
        long size = buffer.size();
        if (!RenderSystem.isOnRenderThread() || size != sizeClass(size) || pooledBytes + size > maxPooledBytes) {
            buffer.close();
            return;
        }
        FREE.computeIfAbsent(key(buffer.usage(), size), k -> new ArrayDeque<>()).addLast(new Entry(buffer, System.nanoTime() + REST_NANOS));
        pooledBytes += size;
    }

    public static void clear() {
        for (ArrayDeque<Entry> free : FREE.values()) for (Entry entry : free) entry.buffer().close();
        FREE.clear();
        pooledBytes = 0;
        SectionArena.clear();
    }
}
