package net.sevenstars.middleearth.features.generation.chunkgen.map;

import net.minecraft.registry.RegistryKey;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedCustomBiome;
import net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapRuntime;

import java.util.concurrent.ConcurrentHashMap;

import static net.sevenstars.middleearth.features.generation.noise.SaltedSimplexNoise.noise;
import static net.sevenstars.middleearth.features.generation.noise.SaltedSimplexNoise.seedOffset;

// Sea cliffs along the cliff-coast biomes (Lindon's shores), shaped like California's: a sheer face from the waterline
// to a flat grassy top, a second bench further in, a wave-cut ledge awash at the foot, coves and headlands where the
// coastline is pushed in and out, pocket beaches in the deepest coves, and sea stacks standing off the face.
// The coast is the sea/land edge of the biome map, measured on an 8-block grid per 64-block tile and interpolated.
final class CoastCliffs {
    static final boolean ENABLED = !"false".equals(System.getProperty("middleearth.coastCliffs"));

    private static final int TILE = 64, STEP = 8, MARGIN = 256;  // past the bench fade's reach plus the warp, or tiles disagree at their seams
    private static final int N = (TILE + 2 * MARGIN) / STEP + 1;
    private static final float FAR = 1e4f;
    // ground y = DIRT_HEIGHT + height; this height puts the ground at the waterline
    private static final float SEA = MiddleEarthChunkGenerator.WATER_HEIGHT - MiddleEarthChunkGenerator.DIRT_HEIGHT;

    private static final float CLIFF_NEAR = 24, CLIFF_FAR = 72;       // full effect within, none past, of a cliff biome
    private static final float TOP_MIN = 24, TOP_RANGE = 32;          // the face's height above the sea
    private static final float FACE = 1.6f;                           // horizontal blocks the face takes
    private static final float BENCH = 40, BENCH_RANGE = 30, BENCH_RISE = 12, BENCH_WIDTH = 60, FADE = 70;
    private static final float WARP = 16, WARP_FINE = 5;
    private static final float STACK_CELL = 44, STACK_SHARE = 0.2f;

    private static final int SALT_TOP = 0x51c0a1, SALT_WARP_X = 0x51c0a2, SALT_WARP_Z = 0x51c0a3, SALT_FINE_X = 0x51c0a4,
            SALT_FINE_Z = 0x51c0a5, SALT_LEDGE = 0x51c0a6, SALT_COVE = 0x51c0a7, SALT_FACE = 0x51c0a8, SALT_BENCH = 0x51c0a9,
            SALT_ROCK = 0x51c0aa, SALT_TOP_FINE = 0x51c0ab;

    private static final Tile EMPTY = new Tile(null, null);
    private static final ConcurrentHashMap<Long, Tile> TILES = new ConcurrentHashMap<>();

    private CoastCliffs() {
    }

    private static final class Tile {
        final float[] coast, cliff;
        volatile long used;

        Tile(float[] coast, float[] cliff) {
            this.coast = coast;
            this.cliff = cliff;
        }
    }

    static float carve(int x, int z, float height) {
        if (!ENABLED) return height;
        Tile tile = tile(Math.floorDiv(x, TILE), Math.floorDiv(z, TILE));
        if (tile == EMPTY) return height;
        long seed = MiddleEarthHeightMap.getSeed();
        int tx = Math.floorDiv(x, TILE) * TILE, tz = Math.floorDiv(z, TILE) * TILE;

        float w = 1 - Math.clamp((sample(tile.cliff, tx, tz, x, z) - CLIFF_NEAR) / (CLIFF_FAR - CLIFF_NEAR), 0, 1);
        if (w <= 0) return height;
        w = w * w * (3 - 2 * w);

        // coves and headlands: the coast is read a little to the side
        double wx = WARP * n(x / 120.0, z / 120.0, seed, SALT_WARP_X) + WARP_FINE * n(x / 31.0, z / 31.0, seed, SALT_FINE_X);
        double wz = WARP * n(x / 120.0, z / 120.0, seed, SALT_WARP_Z) + WARP_FINE * n(x / 31.0, z / 31.0, seed, SALT_FINE_Z);
        float d = sample(tile.coast, tx, tz, (float) (x + wx), (float) (z + wz));
        d += (float) (1.2 * n(x / 6.0, z / 6.0, seed, SALT_FACE));     // buttresses and gullies in the face

        // deep coves keep only a low bluff over a pocket beach
        float cove = (float) Math.clamp((n(x / 260.0, z / 260.0, seed, SALT_COVE) - 0.35) / 0.3, 0, 1);
        float top = (TOP_MIN + TOP_RANGE * (float) (0.5 + 0.5 * n(x / 420.0, z / 420.0, seed, SALT_TOP))) * (1 - 0.85f * cove)
                + (float) (1.5 * n(x / 40.0, z / 40.0, seed, SALT_TOP_FINE));
        float face = FACE + 18 * cove;

        float shaped;
        if (d >= 0) {
            // the face, then the top, a riser to the bench, the bench, then the land as it was
            float bench = BENCH + BENCH_RANGE * (float) (0.5 + 0.5 * n(x / 300.0, z / 300.0, seed, SALT_BENCH));
            float rise = top + BENCH_RISE;
            float p;
            if (d < face) p = SEA + top * smooth(d / face);
            else if (d < bench) p = SEA + top;
            else if (d < bench + 4) p = SEA + top + BENCH_RISE * smooth((d - bench) / 4);
            else p = SEA + rise;
            float fade = Math.clamp((d - bench - BENCH_WIDTH) / FADE, 0, 1);
            p += (height - p) * smooth(fade);
            shaped = Math.max(height, p);
            if (d < face) shaped = p;  // the face itself is cut, whatever stood there
        } else {
            float out = -d;
            float ledge = (float) Math.clamp(n(x / 90.0, z / 90.0, seed, SALT_LEDGE) * 14 + 4, 0, 12) + 10 * cove;
            if (out < ledge) {
                // the wave-cut platform, awash: rocks just above and just below the surface, sand in the coves
                shaped = SEA - 0.6f + (float) (1.1 * n(x / 4.0, z / 4.0, seed, SALT_ROCK)) + 1.2f * cove * (1 - out / Math.max(ledge, 1));
            } else {
                shaped = Math.min(height, SEA - 3 - Math.min(out - ledge, 24) * 0.45f);
            }
            shaped = Math.max(shaped, stack(x, z, out, top, seed));
        }
        return height + (shaped - height) * w;
    }

    // sea stacks: one pillar in some cells off the face, steep sided, a little lower than the cliff
    private static float stack(int x, int z, float out, float top, long seed) {
        if (out < 0 || out > 58) return -FAR;
        int cx = (int) Math.floor(x / STACK_CELL), cz = (int) Math.floor(z / STACK_CELL);
        float best = -FAR;
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) {
                long h = hash(cx + i, cz + j, seed);
                if ((h & 0xFFFF) / 65536f > STACK_SHARE) continue;
                float sx = (cx + i + 0.2f + 0.6f * ((h >>> 16) & 0xFF) / 255f) * STACK_CELL;
                float sz = (cz + j + 0.2f + 0.6f * ((h >>> 24) & 0xFF) / 255f) * STACK_CELL;
                float r = 2.5f + 3.5f * ((h >>> 32) & 0xFF) / 255f;
                float tall = top * (0.45f + 0.5f * ((h >>> 40) & 0xFF) / 255f);
                float dist = (float) Math.hypot(x - sx, z - sz);
                if (dist > r + 1.5f) continue;
                float edge = Math.clamp((r + 1.5f - dist) / 1.5f, 0, 1);
                best = Math.max(best, SEA - 4 + (tall + 4) * edge);
            }
        return best;
    }

    // each thread keeps its last tile, so a chunk's columns skip the shared map
    private static final ThreadLocal<Object[]> LAST = ThreadLocal.withInitial(() -> new Object[]{Long.MIN_VALUE, EMPTY});
    // built tiles kept (~43 KB each), least recently used out first; a generation wave touches only a few
    private static final int MAX_TILES = 256, MAX_KEYS = 65536;
    private static final java.util.concurrent.atomic.AtomicInteger BUILT = new java.util.concurrent.atomic.AtomicInteger();
    private static final Object TRIM_LOCK = new Object();

    private static Tile tile(int ti, int tk) {
        long key = it.unimi.dsi.fastutil.HashCommon.mix((long) ti << 32 ^ (tk & 0xFFFFFFFFL));
        Object[] last = LAST.get();
        if ((long) last[0] == key) return (Tile) last[1];
        Tile t = TILES.get(key);
        if (t == null) {
            t = build(ti * TILE, tk * TILE);
            if (t == EMPTY && TILES.size() > MAX_KEYS) dropEmpty();
            Tile raced = TILES.putIfAbsent(key, t);
            if (raced != null) t = raced;
            else if (t != EMPTY && BUILT.incrementAndGet() > MAX_TILES) trim();
        }
        if (t != EMPTY) t.used = System.nanoTime();
        last[0] = key;
        last[1] = t;
        return t;
    }

    // drops the oldest built tiles down to three quarters of the cap, so a trim runs once per 64 new tiles
    private static void trim() {
        synchronized (TRIM_LOCK) {
            if (BUILT.get() <= MAX_TILES) return;
            // use stamps are copied first: other threads keep writing them while this sorts
            record Use(Long key, Tile tile, long used) {
            }
            java.util.List<Use> built = new java.util.ArrayList<>();
            for (java.util.Map.Entry<Long, Tile> e : TILES.entrySet()) {
                if (e.getValue() != EMPTY) built.add(new Use(e.getKey(), e.getValue(), e.getValue().used));
            }
            built.sort(java.util.Comparator.comparingLong(Use::used));
            int excess = built.size() - MAX_TILES * 3 / 4;
            for (int i = 0; i < excess; i++) {
                if (TILES.remove(built.get(i).key(), built.get(i).tile())) BUILT.decrementAndGet();
            }
        }
    }

    private static void dropEmpty() {
        synchronized (TRIM_LOCK) {
            if (TILES.size() > MAX_KEYS) TILES.values().removeIf(t -> t == EMPTY);
        }
    }

    // signed blocks to the coast (+ land, - sea) and blocks to the nearest cliff-coast column, on the tile's grid
    private static Tile build(int tx, int tz) {
        MiddleEarthMapRuntime map = MiddleEarthMapRuntime.getInstance();
        // map pixels are 64 blocks, so a coarse look finds every cliff coast near the tile
        boolean near = false;
        for (int i = -MARGIN; i <= TILE + MARGIN && !near; i += 32)
            for (int j = -MARGIN; j <= TILE + MARGIN && !near; j += 32) near = cliff(map.getBiome(tx + i, tz + j));
        if (!near) return EMPTY;

        int x0 = tx - MARGIN, z0 = tz - MARGIN;
        boolean[] sea = new boolean[N * N], cliff = new boolean[N * N];
        for (int k = 0; k < N; k++)
            for (int i = 0; i < N; i++) {
                MapBasedCustomBiome b = map.getBiome(x0 + i * STEP, z0 + k * STEP);
                sea[k * N + i] = sea(b);
                cliff[k * N + i] = cliff(b);
            }
        float[] toSea = distance(sea, false), toLand = distance(sea, true), toCliff = distance(cliff, false);
        float[] coast = new float[N * N];
        for (int i = 0; i < N * N; i++) coast[i] = sea[i] ? -(toLand[i] - STEP / 2f) : toSea[i] - STEP / 2f;
        return new Tile(coast, toCliff);
    }

    // chamfer distance in blocks to the nearest cell whose flag is set (unset, when inverted)
    private static float[] distance(boolean[] flag, boolean invert) {
        float[] d = new float[N * N];
        for (int i = 0; i < N * N; i++) d[i] = flag[i] != invert ? 0 : FAR;
        float a = STEP, b = STEP * 1.4142f;
        for (int k = 0; k < N; k++)
            for (int i = 0; i < N; i++) {
                int p = k * N + i;
                float v = d[p];
                if (i > 0) v = Math.min(v, d[p - 1] + a);
                if (k > 0) {
                    v = Math.min(v, d[p - N] + a);
                    if (i > 0) v = Math.min(v, d[p - N - 1] + b);
                    if (i < N - 1) v = Math.min(v, d[p - N + 1] + b);
                }
                d[p] = v;
            }
        for (int k = N - 1; k >= 0; k--)
            for (int i = N - 1; i >= 0; i--) {
                int p = k * N + i;
                float v = d[p];
                if (i < N - 1) v = Math.min(v, d[p + 1] + a);
                if (k < N - 1) {
                    v = Math.min(v, d[p + N] + a);
                    if (i < N - 1) v = Math.min(v, d[p + N + 1] + b);
                    if (i > 0) v = Math.min(v, d[p + N - 1] + b);
                }
                d[p] = v;
            }
        return d;
    }

    private static float sample(float[] grid, int tx, int tz, float x, float z) {
        float gx = Math.clamp((x - tx + MARGIN) / STEP, 0, N - 1.001f), gz = Math.clamp((z - tz + MARGIN) / STEP, 0, N - 1.001f);
        int i = (int) gx, k = (int) gz;
        float fx = gx - i, fz = gz - k;
        float top = grid[k * N + i] * (1 - fx) + grid[k * N + i + 1] * fx;
        float bottom = grid[(k + 1) * N + i] * (1 - fx) + grid[(k + 1) * N + i + 1] * fx;
        return top * (1 - fz) + bottom * fz;
    }

    private static boolean cliff(MapBasedCustomBiome b) {
        return b != null && b.getBiomeKey() == BiomeKeyRegistryME.LINDON_SHORES_CLIFFS;
    }

    private static boolean sea(MapBasedCustomBiome b) {
        RegistryKey<Biome> key = b == null ? null : b.getBiomeKey();
        return key == BiomeKeyRegistryME.OCEAN || key == BiomeKeyRegistryME.OCEAN_COAST || key == BiomeKeyRegistryME.FROZEN_OCEAN;
    }

    private static double n(double x, double z, long seed, int salt) {
        return noise(x + seedOffset(seed, salt), z, salt);
    }

    private static float smooth(float t) {
        t = Math.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static long hash(int x, int z, long seed) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL);
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return h;
    }
}
