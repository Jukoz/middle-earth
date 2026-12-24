package net.sevenstars.middleearth.client.shadows;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gl.MappableRingBuffer;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.client.settings.MeOptions;
import net.sevenstars.middleearth.features.generation.chunkgen.map.MiddleEarthHeightMap;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The land's skyline, baked from the map's height function: for a point, how high the land rises toward the east and
 * toward the west (the sun crosses the sky from one to the other, so those two angles decide whether a ridge hides
 * it), and how open the sky is around it (the valley darkening). The sun then moves smoothly over a fixed skyline: no
 * redraws, no steps. Far-view tiles carry it per vertex (baked with the tile, off-thread); the real chunks out to the
 * render distance read it from a camera-centred grid built on a worker and faded in when it moves.
 * Packed as one int: bits 0-7 the eastward horizon angle (0..90 degrees), 8-15 the westward one, 16-23 sky openness.
 */
@Environment(EnvType.CLIENT)
public final class TerrainHorizons {
    // matches LodTiles.DIRT_HEIGHT: the world height of the map's height 0
    private static final int BASE = 66;
    private static final float HALF_PI = (float) (Math.PI / 2);
    private static final int AO_DIRS = 8;
    // a vertex packs this when no skyline is known: open sky, nothing on either side
    public static final int OPEN = 255 << 16;

    private TerrainHorizons() {
    }

    // shared coarse heights: the land in a cell, cached, for marches past a tile's own grid

    private static final int MIN_P = 3, MAX_P = 9;
    private static final Long2FloatOpenHashMap[] PYRAMID = new Long2FloatOpenHashMap[MAX_P + 1];

    static {
        for (int p = MIN_P; p <= MAX_P; p++) PYRAMID[p] = new Long2FloatOpenHashMap();
    }

    /** The mean land height in the 2^p cell holding (x, z), from 4 x 4 samples, cached (any thread). The mean, not the
     * highest: a march only reads cells an eighth of its distance across, and a cell's top would raise every wall near it */
    private static float coarse(float x, float z, int p) {
        int size = 1 << p;
        int cx = (int) Math.floor(x / size), cz = (int) Math.floor(z / size);
        long key = ((long) cx << 32) | (cz & 0xFFFFFFFFL);
        Long2FloatOpenHashMap map = PYRAMID[p];
        synchronized (map) {
            if (map.containsKey(key)) return map.get(key);
        }
        float sum = 0, step = size / 4f;
        for (int j = 0; j < 4; j++) {
            for (int i = 0; i < 4; i++) {
                sum += (MiddleEarthHeightMap.getHeight((int) (cx * size + (i + 0.5f) * step), (int) (cz * size + (j + 0.5f) * step)));
            }
        }
        float max = sum / 16 + BASE;
        synchronized (map) {
            if (map.size() > 120_000) {
                map.clear();
                map.trim();
            }
            map.put(key, max);
        }
        return max;
    }

    /** A local height grid: n x n samples, spacing {@code cell}, sample (0, 0) at (ox, oz). */
    private record Local(float[] h, int n, float ox, float oz, float cell) {
        // bilinear height, NaN off the grid
        float at(float x, float z) {
            float u = (x - ox) / cell, v = (z - oz) / cell;
            if (u < 0 || v < 0 || u > n - 1.001f || v > n - 1.001f) return Float.NaN;
            int i = (int) u, j = (int) v;
            float fu = u - i, fv = v - j;
            int k = j * n + i;
            float a = h[k] + (h[k + 1] - h[k]) * fu, b = h[k + n] + (h[k + n + 1] - h[k + n]) * fu;
            return a + (b - a) * fv;
        }
    }

    // the height a march step sees: the local grid while it reaches, then cached cells about an eighth of the distance
    private static float sample(Local g, float x, float z, float d) {
        if (d < g.cell * 48) {
            float h = g.at(x, z);
            if (!Float.isNaN(h)) return h;
        }
        int p = Math.max(MIN_P, Math.min(MAX_P, 31 - Integer.numberOfLeadingZeros(Math.max(1, (int) (d / 8)))));
        return coarse(x, z, p);
    }

    /** The packed skyline at (x, z) with ground height y. {@code reach}: how far the sun-side marches go. */
    private static int horizon(Local g, float x, float z, float y, float reach) {
        float eye = y + 0.5f;
        float first = Math.max(g.cell, 2);
        float east = 0, west = 0;
        for (float d = first; d <= reach; d *= 1.35f) {
            east = Math.max(east, (sample(g, x + d, z, d) - eye) / d);
            west = Math.max(west, (sample(g, x - d, z, d) - eye) / d);
        }
        // openness: eight short marches, the valley's walls rather than far ranges
        float aoReach = Math.min(reach, Math.max(64, g.cell * 24)), open = 0;
        for (int k = 0; k < AO_DIRS; k++) {
            float a = k * (float) (Math.PI * 2 / AO_DIRS), dx = (float) Math.cos(a), dz = (float) Math.sin(a);
            float t = 0;
            for (float d = first; d <= aoReach; d *= 1.6f) t = Math.max(t, (sample(g, x + dx * d, z + dz * d, d) - eye) / d);
            // the share of the sky dome's light above a wall at that slope
            open += 1 - (float) Math.sin(Math.atan(t));
        }
        open /= AO_DIRS;
        int e = Math.round((float) Math.atan(east) / HALF_PI * 255), w = Math.round((float) Math.atan(west) / HALF_PI * 255);
        int o = Math.round(Math.min(1, Math.max(0, open)) * 255);
        return Math.min(255, e) | Math.min(255, w) << 8 | o << 16;
    }

    private static float reach(int level) {
        return level >= 4 ? 8192 : 4096;
    }

    // far-view tiles

    /** A tile's skyline grid: size x size points, {@code step} blocks apart, point (0, 0) at (x0, z0). */
    public record Grid(float x0, float z0, float step, int size, int[] v) {
    }

    /**
     * Off-thread, with the tile build: the skyline over the tile's own height grid {@code h} (n x n samples with a border
     * of {@code border} cells, sample (0, 0) at tile origin - border cells + off). Baked sparsely, on a world lattice 32 blocks apart or 4 cells, whichever is wider. Null (open sky everywhere) while the Shadows setting is below Medium.
     */
    public static Grid bake(int level, int x0, int z0, int cell, float[] h, int n, int border, float off) {
        int key = bakeKey();
        if (key == 0) return null;
        // points on a lattice fixed to the world, read from the world's heights alone: a tile rebuilt finer as you come
        // near, and its neighbours at other levels, agree wherever their lattices meet instead of each tile's own
        // grid baking its own answer (which popped the shading as the tiles changed)
        int step = Math.max(LATTICE, cell * 4);
        int cells = n - 1 - 2 * border;
        float sx = x0 + off, sz = z0 + off, span = cells * cell;
        int lx = Math.floorDiv((int) Math.floor(sx), step) * step, lz = Math.floorDiv((int) Math.floor(sz), step) * step;
        int size = (int) Math.ceil((sx + span - lx) / step) + 1;
        size = Math.max(size, (int) Math.ceil((sz + span - lz) / step) + 1);
        int[] v = new int[size * size];
        for (int j = 0; j < size; j++) {
            for (int i = 0; i < size; i++) v[j * size + i] = skyAt(lx + i * step, lz + j * step, key);
        }
        return new Grid(lx, lz, step, size, v);
    }

    private static final int LATTICE = 32;
    private static final it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap[] SKY = {
            new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap(), new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap()};

    private static volatile int skyKey;

    // the packed skyline at a lattice point, from the world's coarse heights only, cached (any thread)
    private static int skyAt(int x, int z, int key) {
        if (key != skyKey) {
            // the other reach's cache is stale once the setting changed: free it rather than keep both
            skyKey = key;
            var other = SKY[2 - key];
            synchronized (other) {
                other.clear();
                other.trim();
            }
        }
        var map = SKY[key - 1];
        long k = ((long) Math.floorDiv(x, LATTICE) << 32) | (Math.floorDiv(z, LATTICE) & 0xFFFFFFFFL);
        synchronized (map) {
            if (map.containsKey(k)) return map.get(k);
        }
        Local none = new Local(new float[4], 2, Float.MAX_VALUE, Float.MAX_VALUE, 8);
        int v = horizon(none, x, z, MiddleEarthHeightMap.getHeight(x, z) + BASE, key == 2 ? 8192 : 4096);
        synchronized (map) {
            if (map.size() > 400_000) {
                map.clear();
                map.trim();
            }
            map.put(k, v);
        }
        return v;
    }

    /**
     * What the far-view tiles bake for, from the Shadows setting as chosen (not as the frame governor lowers it, so its
     * steps never rebuild the far view): 0 nothing, 1 skylines, 2 skylines with the longer Ultra reach. The far view
     * rebuilds its tiles when this changes.
     */
    public static int bakeKey() {
        int s = MeOptions.SHADOWS.option.getValue();
        return s < 2 ? 0 : s >= 4 ? 2 : 1;
    }

    /** The packed skyline for a vertex at (x, z), blended from the grid's four nearest points. */
    public static int at(Grid g, float x, float z) {
        if (g == null) return OPEN;
        float u = Math.max(0, Math.min(g.size - 1.001f, (x - g.x0) / g.step)), v = Math.max(0, Math.min(g.size - 1.001f, (z - g.z0) / g.step));
        int i = (int) u, j = (int) v;
        float fu = u - i, fv = v - j;
        int k = j * g.size + i;
        int a = g.v[k], b = g.v[k + 1], c = g.v[k + g.size], d = g.v[k + g.size + 1];
        int out = 0;
        for (int s = 0; s < 24; s += 8) {
            float ab = ((a >> s) & 255) + (((b >> s) & 255) - ((a >> s) & 255)) * fu;
            float cd = ((c >> s) & 255) + (((d >> s) & 255) - ((c >> s) & 255)) * fu;
            out |= Math.round(ab + (cd - ab) * fv) << s;
        }
        return out;
    }

    // the sun, as the shadow pass found it this frame

    private static final Vector3f light = new Vector3f(0, 1, 0);
    private static float strength;
    private static boolean day;
    private static long lastFrame;
    static volatile int shadowLevel;
    private static MappableRingBuffer sunUbo;

    /** Called by the shadow pass every frame it runs. */
    static void frame(Vector3f worldLight, float sunStrength, int level, boolean daylight) {
        day = daylight;
        light.set(worldLight);
        strength = sunStrength;
        shadowLevel = level;
        lastFrame = System.nanoTime();
    }

    private static boolean on() {
        return shadowLevel >= 2 && System.nanoTime() - lastFrame < 250_000_000L;
    }

    /** The far view's MeHorizonSun block for this frame: the light, its strength and the terms' weights (render thread). */
    public static GpuBuffer sunUbo() {
        if (sunUbo == null) sunUbo = new MappableRingBuffer(() -> "ME horizon sun", 130, 32);
        else sunUbo.rotate();
        boolean on = on();
        try (var mapped = RenderSystem.getDevice().createCommandEncoder().mapBuffer(sunUbo.getBlocking(), false, true)) {
            Std140Builder.intoBuffer(mapped.data())
                    .putVec4(light.x, light.y, light.z, on ? strength : 0)
                    .putVec4(0.45f, on && day ? 0.35f : 0, on ? 1 : 0, 0);
        }
        return sunUbo.getBlocking();
    }

    // the real chunks past the shadow maps: a grid round the camera

    private static final int CELLS = 384, SPACING = 4, SPAN = CELLS * SPACING, SNAP = 128, MARGIN = 64;
    private static final ExecutorService WORKER = net.sevenstars.middleearth.perf.cpu.CoreBudget.SKY.wrap(Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "ME skyline");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    }));
    private record Built(int ox, int oz, ByteBuffer data) {
    }
    private static final AtomicReference<Built> ready = new AtomicReference<>();
    private static boolean building;
    private static float builtReach;
    private static int gridLevel;
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("ME shadows");
    private static GpuTexture front, back;
    private static GpuTextureView frontView, backView;
    private static int fox = Integer.MIN_VALUE, foz, box, boz;
    private static long fadeStart;
    private static boolean hasBack;
    private static final long FADE_NS = 1_500_000_000L;
    static final int UBO_SIZE = 64 * 2 + 16 * 2;

    /** Keeps the grid round the camera: starts a rebuild when it walked off, swaps a finished one in (render thread). */
    static void updateGrid(Vec3d cam, int level) {
        gridLevel = level;
        Built b = ready.getAndSet(null);
        if (b != null) {
            building = false;
            if (b.data != null) upload(b);
        }
        // below High the grid just rests (the frame governor stepping across High must not throw it away)
        if (level < 3) return;
        int ox = (int) Math.floor(cam.x / SNAP) * SNAP - SPAN / 2, oz = (int) Math.floor(cam.z / SNAP) * SNAP - SPAN / 2;
        float reach = reach(level);
        if (!building && (ox != fox || oz != foz || reach != builtReach)) {
            building = true;
            builtReach = reach;
            WORKER.execute(() -> {
                try {
                    ready.set(build(ox, oz, reach));
                } catch (Throwable t) {
                    LOG.warn("Skyline grid build failed", t);
                    ready.set(new Built(Integer.MIN_VALUE, 0, null));
                }
            });
        }
    }

    private static Built build(int ox, int oz, float reach) {
        int n = CELLS + 2 * MARGIN;
        float[] h = new float[n * n];
        float sx = ox - MARGIN * SPACING, sz = oz - MARGIN * SPACING;
        for (int j = 0; j < n; j++) {
            for (int i = 0; i < n; i++) h[j * n + i] = BASE + MiddleEarthHeightMap.getHeight((int) (sx + i * SPACING), (int) (sz + j * SPACING));
        }
        Local g = new Local(h, n, sx, sz, SPACING);
        ByteBuffer data = MemoryUtil.memAlloc(CELLS * CELLS * 4);
        try {
            for (int j = 0; j < CELLS; j++) {
                for (int i = 0; i < CELLS; i++) {
                    int gi = i + MARGIN, gj = j + MARGIN;
                    int v = horizon(g, sx + gi * SPACING, sz + gj * SPACING, h[gj * n + gi], reach);
                    data.put((byte) v).put((byte) (v >> 8)).put((byte) (v >> 16)).put((byte) 255);
                }
            }
        } catch (Throwable t) {
            MemoryUtil.memFree(data);
            throw t;
        }
        data.flip();
        return new Built(ox, oz, data);
    }

    private static void upload(Built b) {
        var device = RenderSystem.getDevice();
        if (front == null) {
            int usage = GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST;
            front = device.createTexture(() -> "ME skyline", usage, TextureFormat.RGBA8, CELLS, CELLS, 1, 1);
            back = device.createTexture(() -> "ME skyline old", usage, TextureFormat.RGBA8, CELLS, CELLS, 1, 1);
            frontView = device.createTextureView(front);
            backView = device.createTextureView(back);
        }
        // the grid it replaces fades out under the new one
        GpuTexture t = back;
        back = front;
        front = t;
        GpuTextureView v = backView;
        backView = frontView;
        frontView = v;
        hasBack = fox != Integer.MIN_VALUE;
        box = fox;
        boz = foz;
        fox = b.ox;
        foz = b.oz;
        fadeStart = System.nanoTime();
        try {
            device.createCommandEncoder().writeToTexture(front, b.data, NativeImage.Format.RGBA, 0, 0, 0, 0, CELLS, CELLS);
        } finally {
            MemoryUtil.memFree(b.data);
        }
    }

    static boolean gridReady() {
        return front != null && fox != Integer.MIN_VALUE && gridLevel >= 3;
    }

    /**
     * The MeHorizonGrid block: view space to each grid's texture space (xz), the light, and
     * (fade of the new grid, distance the grid's shadows start at, AO weight, on).
     */
    static void writeGridUniforms(ByteBuffer target, Matrix4f view, Vec3d cam, float start) {
        Matrix4f invView = new Matrix4f(view).invert();
        Std140Builder b = Std140Builder.intoBuffer(target);
        boolean on = on() && gridReady();
        b.putMat4f(toGrid(invView, cam, fox, foz));
        float fade = hasBack ? Math.min(1, (System.nanoTime() - fadeStart) / (float) FADE_NS) : 1;
        b.putMat4f(hasBack && fade < 1 ? toGrid(invView, cam, box, boz) : new Matrix4f());
        b.putVec4(light.x, light.y, light.z, on ? strength : 0);
        b.putVec4(fade, start, on ? 0.5f : 0, on ? 1 : 0);
    }

    private static Matrix4f toGrid(Matrix4f invView, Vec3d cam, int ox, int oz) {
        return new Matrix4f().scale(1f / SPAN, 1, 1f / SPAN)
                .translate((float) (cam.x - ox) + SPACING * 0.5f, (float) cam.y, (float) (cam.z - oz) + SPACING * 0.5f)
                .mul(invView);
    }

    static void bindGrid(RenderPass pass, GpuTextureView fallback) {
        var linear = RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
        pass.bindTexture("Skyline", gridReady() ? frontView : fallback, linear);
        pass.bindTexture("SkylineOld", gridReady() && hasBack ? backView : fallback, linear);
    }

    static void closeGrid() {
        if (frontView != null) frontView.close();
        if (backView != null) backView.close();
        if (front != null) front.close();
        if (back != null) back.close();
        front = back = null;
        frontView = backView = null;
        fox = Integer.MIN_VALUE;
        hasBack = false;
        Built b = ready.getAndSet(null);
        // a build still running lands later and is dropped by the next call
        if (b != null) {
            MemoryUtil.memFree(b.data);
            building = false;
        }
    }
}
