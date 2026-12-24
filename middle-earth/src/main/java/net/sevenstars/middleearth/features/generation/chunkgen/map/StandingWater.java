package net.sevenstars.middleearth.features.generation.chunkgen.map;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.registry.RegistryKey;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedCustomBiome;
import net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapConfigs;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapUtils;
import net.sevenstars.middleearth.features.generation.map.RiverChannels;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.PriorityQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Levels for lifted lakes and wetlands, one body at a time. The relief's water lift is blended between 32-block cells,
 * so on its own a lake comes out at many levels and a marsh stands in walls over lower ground. Here each body (the
 * connected cells of painted standing water, or of a wetland biome) is filled as a whole: a wetland keeps each cell's
 * own lifted level as its pools, but no cell holds water above the lowest way out of it (priority flood over the relief),
 * over a dry rim cell's ground or into a graded river beside it. A lake takes the most common lifted level among its
 * cells, flooded the same way, and then stands as one sheet at the lowest level that leaves. Rivers and other standing water never lower a lake; it is the other way round.
 * Bodies with no lifted cell keep their biome's level. Worked out on first use and kept per 64x64-cell tile.
 */
public final class StandingWater {
    private static final Logger LOGGER = LoggerFactory.getLogger("middle-earth/water");
    static final int CELL = 32;
    private static final int TILE = 64;
    private static final int MAX_CELLS = 250_000;
    private static final float LIFTED = 0.5f;
    // tile values: 0 not worked out yet, NONE no treated body, otherwise level + OFFSET
    private static final short NONE = 1;
    private static final int OFFSET = 2048;
    private static final ConcurrentHashMap<Integer, short[]> TILES = new ConcurrentHashMap<>();
    private static final ConcurrentLinkedQueue<Body> BODIES = new ConcurrentLinkedQueue<>();

    private enum Kind { LAKE, WETLAND }

    /** One treated body, for the water survey. */
    public record Body(String biome, int x, int z, int cells, int target, int lowest, int highest, boolean wetland) {
    }

    private StandingWater() {
    }

    private static int cells() {
        return MiddleEarthMapConfigs.FULL_MAP_SIZE / CELL;
    }

    /**
     * The body level for a column whose biome is standing water, or Integer.MIN_VALUE where none applies (not a lifted
     * lake or wetland, or the column's own biome isn't one).
     */
    static int level(MapBasedCustomBiome biome, int x, int z) {
        if (!ReliefLayer.ENABLED || kind(biome.getBiomeKey(), MiddleEarthHeightMap.riverBlue(x, z)) == null) return Integer.MIN_VALUE;
        return nearest(x, z);
    }

    /** The level of the nearest treated body cell within one cell of a column, whatever the column's biome. */
    static int nearest(int x, int z) {
        int ci = Math.floorDiv(x, CELL), ck = Math.floorDiv(z, CELL);
        int own = cell(ci, ck);
        if (own != Integer.MIN_VALUE) return own;
        int best = Integer.MIN_VALUE;
        long bestD = Long.MAX_VALUE;
        for (int dk = -1; dk <= 1; dk++)
            for (int di = -1; di <= 1; di++) {
                if (di == 0 && dk == 0) continue;
                int v = cell(ci + di, ck + dk);
                if (v == Integer.MIN_VALUE) continue;
                long ex = (long) (ci + di) * CELL + CELL / 2 - x, ez = (long) (ck + dk) * CELL + CELL / 2 - z;
                long d = ex * ex + ez * ez;
                if (d < bestD) {
                    bestD = d;
                    best = v;
                }
            }
        return best;
    }

    /** Whether any treated body cell lies within one cell of a column (working out any body found there first). */
    static boolean near(int x, int z) {
        return near(x, z, 1);
    }

    /** Whether any treated body cell lies within this many cells of a column. */
    static boolean near(int x, int z, int cells) {
        int ci = Math.floorDiv(x, CELL), ck = Math.floorDiv(z, CELL);
        for (int dk = -cells; dk <= cells; dk++)
            for (int di = -cells; di <= cells; di++) if (cell(ci + di, ck + dk) != Integer.MIN_VALUE) return true;
        return false;
    }

    /** Every body treated so far. */
    public static java.util.List<Body> bodies() {
        return java.util.List.copyOf(BODIES);
    }

    private static int cell(int ci, int ck) {
        int n = cells();
        if (ci < 0 || ck < 0 || ci >= n || ck >= n) return Integer.MIN_VALUE;
        short v = read(ci, ck);
        if (v == 0) {
            synchronized (StandingWater.class) {
                v = read(ci, ck);
                if (v == 0) {
                    work(ci, ck);
                    v = read(ci, ck);
                }
            }
        }
        return v == NONE || v == 0 ? Integer.MIN_VALUE : v - OFFSET;
    }

    private static short[] tile(int ci, int ck) {
        int key = (ck / TILE) * ((cells() + TILE - 1) / TILE) + ci / TILE;
        return TILES.computeIfAbsent(key, k -> new short[TILE * TILE]);
    }

    private static short read(int ci, int ck) {
        int key = (ck / TILE) * ((cells() + TILE - 1) / TILE) + ci / TILE;
        short[] t = TILES.get(key);
        return t == null ? 0 : t[(ck % TILE) * TILE + ci % TILE];
    }

    private static void write(int ci, int ck, short v) {
        tile(ci, ck)[(ck % TILE) * TILE + ci % TILE] = v;
    }

    private static int cx(int ci) {
        return ci * CELL + CELL / 2;
    }

    private static MapBasedCustomBiome biomeAt(int ci, int ck) {
        return MiddleEarthHeightMap.getBiomeFromMap(cx(ci), cx(ck));
    }

    private static Kind kind(RegistryKey<Biome> key, float blue) {
        if (key == null || !MiddleEarthHeightMap.standingWater(key) || MiddleEarthHeightMap.springWater(key)) return null;
        if (key.getValue().getPath().contains("ocean")) return null;
        if (MiddleEarthHeightMap.wetland(key)) return Kind.WETLAND;
        return blue > 0 && !RiverChannels.isCode((int) blue) ? Kind.LAKE : null;
    }

    private static Kind kindAt(int ci, int ck) {
        int x = cx(ci), z = cx(ck);
        if (!MiddleEarthMapUtils.getInstance().isWorldCoordinateInBorder(x, z)) return null;
        return kind(biomeAt(ci, ck).getBiomeKey(), MiddleEarthHeightMap.riverBlue(x, z));
    }

    private static float ground(int ci, int ck) {
        return MiddleEarthChunkGenerator.DIRT_HEIGHT + ReliefLayer.height(cx(ci), cx(ck));
    }

    private static int target(int ci, int ck) {
        return biomeAt(ci, ck).getWaterHeight() + Math.round(ReliefLayer.waterLift(cx(ci), cx(ck)));
    }

    private static final int[] DI = {1, -1, 0, 0}, DK = {0, 0, 1, -1};

    // floods the body holding a cell (or marks the cell as none) and writes every cell's level
    private static void work(int ci, int ck) {
        Kind kind = kindAt(ci, ck);
        if (kind == null) {
            write(ci, ck, NONE);
            return;
        }
        int n = cells();
        Int2IntOpenHashMap index = new Int2IntOpenHashMap();
        index.defaultReturnValue(-1);
        IntArrayList members = new IntArrayList();
        index.put(ck * n + ci, 0);
        members.add(ck * n + ci);
        long started = System.nanoTime();
        boolean lifted = false;
        // the whole body is always walked, so a body too big to level is left alone however it is first reached
        for (int head = 0; head < members.size(); head++) {
            int c = members.getInt(head), i = c % n, k = c / n;
            if (!lifted && ReliefLayer.waterLift(cx(i), cx(k)) >= LIFTED) lifted = true;
            for (int d = 0; d < 4; d++) {
                int a = i + DI[d], b = k + DK[d];
                if (a < 0 || b < 0 || a >= n || b >= n) continue;
                int m = b * n + a;
                if (index.containsKey(m) || read(a, b) != 0 || kindAt(a, b) != kind) continue;
                index.put(m, members.size());
                members.add(m);
            }
        }
        boolean tooBig = members.size() > MAX_CELLS;
        if (tooBig || !lifted) {
            if (tooBig) LOGGER.warn("Standing water at cell {} {} spans over {} cells; it keeps its blended levels", ci, ck, MAX_CELLS);
            for (int j = 0; j < members.size(); j++) write(members.getInt(j) % n, members.getInt(j) / n, NONE);
            return;
        }

        int size = members.size();
        int[] target = new int[size];
        float[] ground = new float[size];
        for (int j = 0; j < size; j++) {
            int c = members.getInt(j);
            target[j] = target(c % n, c / n);
            ground[j] = ground(c % n, c / n);
        }
        if (kind == Kind.LAKE) {
            int mode = mode(target);
            Arrays.fill(target, mode);
        }

        // priority flood: a cell's level is its target, but never above the lowest way out of it
        float[] level = new float[size];
        PriorityQueue<long[]> queue = new PriorityQueue<>((p, q) -> Float.compare(Float.intBitsToFloat((int) p[0]), Float.intBitsToFloat((int) q[0])));
        for (int j = 0; j < size; j++) {
            int c = members.getInt(j), i = c % n, k = c / n;
            float l = target[j];
            for (int d = 0; d < 4; d++) {
                int a = i + DI[d], b = k + DK[d];
                if (a < 0 || b < 0 || a >= n || b >= n || index.get(b * n + a) >= 0) continue;
                l = Math.min(l, outlet(kind, a, b));
            }
            level[j] = l;
            queue.add(new long[]{Float.floatToRawIntBits(l), j});
        }
        boolean[] done = new boolean[size];
        while (!queue.isEmpty()) {
            long[] top = queue.poll();
            int j = (int) top[1];
            if (done[j] || Float.intBitsToFloat((int) top[0]) != level[j]) continue;
            done[j] = true;
            int c = members.getInt(j), i = c % n, k = c / n;
            float over = Math.max(ground[j], level[j]);
            for (int d = 0; d < 4; d++) {
                int a = i + DI[d], b = k + DK[d];
                if (a < 0 || b < 0 || a >= n || b >= n) continue;
                int m = index.get(b * n + a);
                if (m < 0 || done[m]) continue;
                float cand = Math.min(target[m], over);
                if (cand < level[m]) {
                    level[m] = cand;
                    queue.add(new long[]{Float.floatToRawIntBits(cand), m});
                }
            }
        }

        // a lake is one sheet of water: where part of it would run out lower, all of it stands at that level
        if (kind == Kind.LAKE) {
            float low = Float.MAX_VALUE;
            for (float l : level) low = Math.min(low, l);
            Arrays.fill(level, low);
        }
        int lowest = Integer.MAX_VALUE, highest = Integer.MIN_VALUE;
        for (int j = 0; j < size; j++) {
            int l = (int) Math.floor(level[j]);
            lowest = Math.min(lowest, l);
            highest = Math.max(highest, l);
            write(members.getInt(j) % n, members.getInt(j) / n, (short) (l + OFFSET));
        }
        long ms = (System.nanoTime() - started) / 1_000_000;
        if (ms > 250) LOGGER.info("Standing water at cell {} {} ({} cells) took {} ms to level", ci, ck, size, ms);
        BODIES.add(new Body(biomeAt(ci, ck).getBiomeKey().getValue().getPath(), cx(ci), cx(ck), size, kind == Kind.LAKE ? target[0] : mode(target), lowest, highest, kind == Kind.WETLAND));
    }

    // how high water can stand next to a cell outside the body before it runs out there; +inf where it can't run out
    private static float outlet(Kind kind, int a, int b) {
        int x = cx(a), z = cx(b);
        if (!MiddleEarthMapUtils.getInstance().isWorldCoordinateInBorder(x, z)) return Float.POSITIVE_INFINITY;
        MapBasedCustomBiome biome = biomeAt(a, b);
        RegistryKey<Biome> key = biome.getBiomeKey();
        float blue = MiddleEarthHeightMap.riverBlue(x, z);
        boolean water = MiddleEarthHeightMap.standingWater(key) || blue > 0 || RiverChannels.isCode((int) blue);
        if (!water) return ground(a, b);
        if (kind == Kind.LAKE) return Float.POSITIVE_INFINITY;
        // a wetland drains into a graded river beside it; other water beside it sets nothing
        float graded = MiddleEarthHeightMap.gradedRiverLevel(key, x, z);
        return Float.isNaN(graded) ? Float.POSITIVE_INFINITY : Math.round(graded);
    }

    private static int mode(int[] values) {
        int[] sorted = values.clone();
        Arrays.sort(sorted);
        int best = sorted[0], bestRun = 0, run = 0;
        for (int j = 0; j < sorted.length; j++) {
            run = j > 0 && sorted[j] == sorted[j - 1] ? run + 1 : 1;
            if (run > bestRun) {
                bestRun = run;
                best = sorted[j];
            }
        }
        return best;
    }
}
