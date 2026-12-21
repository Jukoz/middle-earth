package net.sevenstars.middleearth.features.generation.chunkgen.map;

import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;
import net.minecraft.registry.RegistryKey;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedBiomePool;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedCustomBiome;
import net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapConfigs;
import net.sevenstars.middleearth.features.generation.map.RiverChannels;
import net.sevenstars.middleearth.features.water.RiverFlow;
import net.sevenstars.middleearth.utils.resources.FileUtils;

import java.awt.image.BufferedImage;

/**
 * One water level for each river along its whole course, as a land height per painted river pixel. Walking from the
 * sources down (by RiverFlow's head), each pixel takes the lowest ground in its footprint less a block, but never more
 * than the pixel upstream of it: the level only ever falls downstream, and where the land rises in a river's way the
 * river cuts down through it. Then no river may sit below the sea or lake it runs into, and a river leaving a lake
 * starts at the lake's level. Read back bilinear between pixel centres, so across a narrow channel the level is flat
 * and along it the fall is spread evenly; whole blocks of it show as riffles spaced by the slope.
 */
final class RiverProfile {
    interface Land {
        float at(int x, int z);
    }

    private static final float GRADE = 1.5f; // blocks a painted pixel (64 blocks) a river may climb from its mouth
    private static final int SMOOTH_PASSES = 3;
    private static final float STEP = 4; // blocks between neighbouring pixels that make a fall, kept sharp
    private static volatile Int2FloatOpenHashMap levels;
    private static int width, scale;

    private RiverProfile() {
    }

    static boolean ready() {
        return levels != null;
    }

    /** The level at a block, NaN off the rivers (or, without wait, before the profile is built). */
    static float surface(int x, int z, boolean wait, Land land) {
        // the offline river bake (graded beds, lake outlets, falls) wins wherever it reaches
        if (ReliefLayer.hasRiverSurface()) {
            float baked = ReliefLayer.riverSurface(x, z);
            if (!Float.isNaN(baked)) return baked;
        }
        Int2FloatOpenHashMap l = levels;
        if (l == null) {
            if (!wait) return Float.NaN;
            l = build(land);
        }
        float fx = (float) x / scale - 0.5f, fz = (float) z / scale - 0.5f;
        int px = (int) Math.floor(fx), pz = (int) Math.floor(fz);
        float ax = fx - px, az = fz - pz;
        // across a fall (a drop over STEP between pixels) the water steps at the pixel edge instead of sloping
        float lo = Float.MAX_VALUE, hi = -Float.MAX_VALUE;
        for (int k = 0; k < 4; k++) {
            int ix = px + (k & 1), iz = pz + (k >> 1);
            if (ix < 0 || iz < 0 || ix >= width) continue;
            float v = l.getOrDefault(iz * width + ix, Float.NaN);
            if (Float.isNaN(v)) continue;
            lo = Math.min(lo, v);
            hi = Math.max(hi, v);
        }
        if (hi - lo > STEP) {
            float v = l.getOrDefault(Math.floorDiv(z, scale) * width + Math.floorDiv(x, scale), Float.NaN);
            if (!Float.isNaN(v)) return v;
        }
        float sum = 0, weight = 0;
        for (int k = 0; k < 4; k++) {
            int ix = px + (k & 1), iz = pz + (k >> 1);
            if (ix < 0 || iz < 0 || ix >= width) continue;
            float v = l.getOrDefault(iz * width + ix, Float.NaN);
            if (Float.isNaN(v)) continue;
            float w = ((k & 1) == 1 ? ax : 1 - ax) * ((k >> 1) == 1 ? az : 1 - az);
            sum += w * v;
            weight += w;
        }
        if (weight > 1e-3f) return sum / weight;
        // a channel drawn a little off its painted pixels: the nearest river pixel's level
        int cx = Math.floorDiv(x, scale), cz = Math.floorDiv(z, scale);
        float best = Float.NaN;
        int bestD = Integer.MAX_VALUE;
        for (int dz = -2; dz <= 2; dz++)
            for (int dx = -2; dx <= 2; dx++) {
                int ix = cx + dx, iz = cz + dz;
                if (ix < 0 || iz < 0 || ix >= width) continue;
                float v = l.getOrDefault(iz * width + ix, Float.NaN);
                if (!Float.isNaN(v) && dx * dx + dz * dz < bestD) {
                    bestD = dx * dx + dz * dz;
                    best = v;
                }
            }
        return best;
    }

    private static synchronized Int2FloatOpenHashMap build(Land land) {
        if (levels != null) return levels;
        Int2FloatOpenHashMap head = RiverFlow.headNow();
        int w = RiverFlow.mapWidth();
        int blocks = MiddleEarthMapConfigs.PIXEL_WEIGHT << MiddleEarthMapConfigs.MAP_ITERATION;
        BufferedImage image = FileUtils.getInstance().getResourceImage(MiddleEarthMapConfigs.INITIAL_IMAGE);
        Int2FloatOpenHashMap out = new Int2FloatOpenHashMap();
        out.defaultReturnValue(Float.NaN);
        if (image == null || w == 0 || head.isEmpty()) {
            width = Math.max(1, w);
            scale = blocks;
            levels = out;
            return out;
        }
        int h = image.getHeight();
        int[] rgb = image.getRGB(0, 0, w, h, null, 0, w);
        // the level of standing water by colour, NaN for anything else
        java.util.Map<Integer, Float> still = new java.util.HashMap<>();

        int[] pixels = head.keySet().toIntArray();
        float[] heads = new float[pixels.length];
        for (int k = 0; k < pixels.length; k++) heads[k] = head.get(pixels[k]);
        Integer[] order = new Integer[pixels.length];
        for (int k = 0; k < order.length; k++) order[k] = k;
        java.util.Arrays.sort(order, (a, b) -> Float.compare(heads[b], heads[a]));

        Int2FloatOpenHashMap level = new Int2FloatOpenHashMap();
        level.defaultReturnValue(Float.NaN);
        for (int k : order) {
            int p = pixels[k], x = p % w, z = p / w;
            float s = floor(land, x, z, blocks) - 1;
            boolean fed = false;
            for (int d = 0; d < 4; d++) {
                int q = neighbour(p, d, w, h);
                if (q < 0) continue;
                float up = level.get(q);
                if (!Float.isNaN(up) && head.get(q) > heads[k]) {
                    s = Math.min(s, up);
                    fed = true;
                }
            }
            // nothing upstream: a source, or a river leaving a lake, which starts at the lake's level
            if (!fed) for (int d = 0; d < 4; d++) {
                int q = neighbour(p, d, w, h);
                if (q >= 0) s = Math.min(s, still(still, rgb[q]) + lift(q, w, blocks));
            }
            level.put(p, s);
        }
        // no river below the water it runs into: that level carries up the river, raised by each lake on the way; and
        // near its mouth a river is graded down to that water, GRADE blocks a pixel, so it cuts its last stretch into
        // the land instead of standing perched on a plain and spilling over into the lake
        Int2FloatOpenHashMap base = new Int2FloatOpenHashMap();
        it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap toMouth = new it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap();
        float sea = RiverChannels.seaLine();
        for (int i = order.length - 1; i >= 0; i--) {
            int k = order[i], p = pixels[k];
            float b = sea;
            int m = Integer.MAX_VALUE / 2;
            // standing water within two pixels of a river's last pixel: the baked channel is run on to it
            // (RiverChannels.extendMouths). A river leaving a lake keeps its own level, so a lake can spill over a fall.
            int px = p % w, pz = p / w;
            boolean last = true;
            for (int d = 0; d < 4 && last; d++) {
                int q = neighbour(p, d, w, h);
                if (q >= 0 && head.containsKey(q) && head.get(q) < heads[k]) last = false;
            }
            if (last) for (int oz = -2; oz <= 2; oz++)
                for (int ox = -2; ox <= 2; ox++) {
                    int nx = px + ox, nz = pz + oz;
                    if (nx < 0 || nz < 0 || nx >= w || nz >= h || head.containsKey(nz * w + nx)) continue;
                    float lake = still(still, rgb[nz * w + nx]);
                    if (lake != Float.MAX_VALUE) lake += lift(nz * w + nx, w, blocks);
                    if (lake != Float.MAX_VALUE) {
                        b = Math.max(b, lake);
                        m = 0;
                    }
                }
            for (int d = 0; d < 4; d++) {
                int q = neighbour(p, d, w, h);
                if (q < 0) continue;
                if (head.containsKey(q) && head.get(q) < heads[k] && base.containsKey(q)) {
                    b = Math.max(b, base.get(q));
                    m = Math.min(m, toMouth.get(q) + 1);
                }
            }
            base.put(p, b);
            toMouth.put(p, m);
            level.put(p, Math.max(b, Math.min(level.get(p), b + m * GRADE)));
        }
        // a few passes of averaging along the course, each followed by the downstream rule again, so a drop where the
        // measured floor jumps is shared over the pixels around it rather than taken in one go
        for (int pass = 0; pass < SMOOTH_PASSES; pass++) {
            Int2FloatOpenHashMap next = new Int2FloatOpenHashMap();
            for (int k = 0; k < pixels.length; k++) {
                int p = pixels[k];
                float own = level.get(p), sum = own * 2;
                int n = 2;
                for (int d = 0; d < 4; d++) {
                    int q = neighbour(p, d, w, h);
                    if (q < 0 || !head.containsKey(q) || Math.abs(level.get(q) - own) > STEP) continue;
                    sum += level.get(q);
                    n++;
                }
                next.put(p, sum / n);
            }
            for (int k : order) {
                int p = pixels[k];
                float v = next.get(p);
                for (int d = 0; d < 4; d++) {
                    int q = neighbour(p, d, w, h);
                    if (q >= 0 && head.containsKey(q) && head.get(q) > heads[k]) v = Math.min(v, next.get(q));
                }
                next.put(p, Math.max(v, base.get(p)));
            }
            level = next;
        }
        for (int p : pixels) out.put(p, level.get(p));
        width = w;
        scale = blocks;
        levels = out;
        MiddleEarth.LOGGER.logInfoMsg("River profile: %s river pixels levelled".formatted(out.size()));
        return out;
    }

    // the lowest ground in a painted pixel's footprint, on an 8-block grid (the baked channel isn't read here: that
    // would load every region's height image at once)
    private static float floor(Land land, int x, int z, int blocks) {
        float low = Float.MAX_VALUE;
        int step = Math.max(1, blocks / 8);
        for (int j = step / 2; j < blocks; j += step)
            for (int i = step / 2; i < blocks; i += step) low = Math.min(low, land.at(x * blocks + i, z * blocks + j));
        return low;
    }

    // a standing water's level as a land height, MAX_VALUE for anything that isn't standing water
    private static float still(java.util.Map<Integer, Float> cache, int argb) {
        return cache.computeIfAbsent(argb & 0xFFFFFF, c -> {
            MapBasedCustomBiome b;
            try {
                b = MapBasedBiomePool.getBiomeByColor(c);
            } catch (RuntimeException e) {
                return Float.MAX_VALUE;
            }
            RegistryKey<Biome> k = b == null ? null : b.getBiomeKey();
            if (!RiverFlow.standing(k)) return Float.MAX_VALUE;
            return (float) (b.getWaterHeight() - MiddleEarthChunkGenerator.DIRT_HEIGHT);
        });
    }

    // the relief's water lift at a pixel's centre (a lifted lake stands that much higher)
    private static float lift(int p, int w, int blocks) {
        return Math.round(ReliefLayer.waterLift((p % w) * blocks + blocks / 2, (p / w) * blocks + blocks / 2));
    }

    private static int neighbour(int p, int d, int w, int h) {
        int x = p % w + (d == 0 ? 1 : d == 1 ? -1 : 0), z = p / w + (d == 2 ? 1 : d == 3 ? -1 : 0);
        return x < 0 || z < 0 || x >= w || z >= h ? -1 : z * w + x;
    }
}
