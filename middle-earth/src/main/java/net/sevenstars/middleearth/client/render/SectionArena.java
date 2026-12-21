package net.sevenstars.middleearth.client.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.render.VertexFormats;
import net.sevenstars.middleearth.client.settings.OptionsFile;
import net.sevenstars.middleearth.mixin.perf.GlGpuBufferAccessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Section vertex meshes live as ranges inside a few large GPU buffers ("arenas") instead of one GL buffer each, which
 * saves the driver a page-rounded allocation per section. A range is an {@link ArenaSlice} sharing its arena's GL name;
 * the arena mixin adds the slice's offset to each draw and write. Sizes are SectionBufferPool's classes (multiples of
 * 512 bytes, so offsets fall on whole vertices). A freed range rests ~100 ms before reuse. Render thread only.
 */
@Environment(EnvType.CLIENT)
public final class SectionArena {
    private static final Logger LOGGER = LoggerFactory.getLogger("middle-earth/section-arena");
    public static final String SLICE_LABEL = "ME arena slice";
    private static final long REST_NANOS = 100_000_000L;
    private static final long ARENA_BYTES = 64L << 20;
    private static final boolean ENABLED = enabled();

    private static final List<Arena> ARENAS = new ArrayList<>();
    private static final Long2ObjectOpenHashMap<ArrayDeque<Free>> FREE = new Long2ObjectOpenHashMap<>();
    private static long freeBytes;

    static final class Arena {
        final GpuBuffer buffer;
        final int glId;
        long top;
        long liveBytes;
        long restedAt;

        Arena(GpuBuffer buffer) {
            this.buffer = buffer;
            this.glId = ((GlGpuBufferAccessor) buffer).middleearth$id();
        }
    }

    private record Free(Arena arena, long offset, long readyAt) {
    }

    private SectionArena() {
    }

    private static boolean enabled() {
        if (FabricLoader.getInstance().isModLoaded("sodium")) return false;
        if (!OptionsFile.engineSwitch(FabricLoader.getInstance().getGameDir(), "sectionArena", "arena")) return false;
        if (!ArenaEncoderMarker.class.isAssignableFrom(net.minecraft.client.gl.GlCommandEncoder.class)) return false;
        int vertex = VertexFormats.POSITION_COLOR_TEXTURE_LIGHT_NORMAL.getVertexSize();
        if (512 % vertex != 0) {
            LOGGER.warn("Section arenas off: block vertex size {} does not divide the 512-byte range alignment", vertex);
            return false;
        }
        return true;
    }

    public static boolean active() {
        return ENABLED;
    }

    /** True for buffers that should live in an arena: section vertex meshes created on the render thread. */
    static boolean wants(int usage) {
        return ENABLED && RenderSystem.isOnRenderThread() && (usage & GpuBuffer.USAGE_VERTEX) != 0 && (usage & GpuBuffer.USAGE_INDEX) == 0;
    }

    static GpuBuffer acquire(GpuDevice device, Supplier<String> label, int usage, ByteBuffer data) {
        long size = SectionBufferPool.sizeClass(data.remaining());
        Arena arena = null;
        long offset = -1;
        ArrayDeque<Free> free = FREE.get(size);
        if (free != null && !free.isEmpty() && free.peekFirst().readyAt() <= System.nanoTime()) {
            Free f = free.pollFirst();
            arena = f.arena();
            offset = f.offset();
            freeBytes -= size;
        }
        if (arena == null) {
            for (Arena a : ARENAS) {
                if (a.top + size <= ARENA_BYTES) {
                    arena = a;
                    break;
                }
            }
            if (arena == null && size <= ARENA_BYTES) {
                arena = new Arena(device.createBuffer(() -> "ME section arena", GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_COPY_SRC, ARENA_BYTES));
                ARENAS.add(arena);
                freeBytes += ARENA_BYTES;
            }
            if (arena == null) return device.createBuffer(label, usage, data);
            offset = arena.top;
            arena.top += size;
            freeBytes -= size;
        }
        arena.liveBytes += size;
        ArenaSlice slice = new ArenaSlice(arena, offset, size, usage | GpuBuffer.USAGE_COPY_DST,
                ((GlGpuBufferAccessor) arena.buffer).middleearth$bufferManager());
        device.createCommandEncoder().writeToBuffer(slice.slice(0, data.remaining()), data);
        return slice;
    }

    static void release(Arena arena, long offset, long size) {
        long readyAt = System.nanoTime() + REST_NANOS;
        arena.liveBytes -= size;
        arena.restedAt = readyAt;
        FREE.computeIfAbsent(size, k -> new ArrayDeque<>()).addLast(new Free(arena, offset, readyAt));
        freeBytes += size;
        if (arena.liveBytes == 0 && ARENAS.size() > 1 && !PENDING_DROP.contains(arena)) PENDING_DROP.add(arena);
    }

    // an arena with no live slice is deleted once its last range has rested, so walking away from loaded land
    // gives the video memory back instead of keeping every arena it ever grew
    private static final List<Arena> PENDING_DROP = new ArrayList<>();
    private static long nextDropCheck;

    /** Once a frame (cheap): deletes empty arenas whose last ranges have rested. */
    public static void tick() {
        if (PENDING_DROP.isEmpty()) return;
        long now = System.nanoTime();
        if (now < nextDropCheck) return;
        nextDropCheck = now + 250_000_000L;
        PENDING_DROP.removeIf(arena -> {
            if (arena.liveBytes != 0) return true;
            if (arena.restedAt > now || ARENAS.size() <= 1) return false;
            delete(arena);
            return true;
        });
    }

    private static void delete(Arena arena) {
        for (ArrayDeque<Free> list : FREE.values()) list.removeIf(f -> f.arena() == arena);
        freeBytes -= ARENA_BYTES;
        ARENAS.remove(arena);
        arena.buffer.close();
    }

    /** Arena bytes not holding a live mesh: rested and resting ranges plus each arena's untouched tail. */
    public static long freeBytes() {
        return freeBytes;
    }

    public static int arenaCount() {
        return ARENAS.size();
    }

    public static void clear() {
        for (Arena arena : ARENAS) arena.buffer.close();
        ARENAS.clear();
        FREE.clear();
        PENDING_DROP.clear();
        freeBytes = 0;
    }
}
