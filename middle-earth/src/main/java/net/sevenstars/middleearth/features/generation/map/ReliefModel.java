package net.sevenstars.middleearth.features.generation.map;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The terrain's large forms, read from the biome map as a mosaic.
 * Each range is a stack of nested tiers (foothills, base, main, peaks...). A tier lifts its own ground and everything
 * inside it; its lift ramps from the tier's outer edge to the edge of the next tier up, or to its own spine where no
 * higher tier is near, so tier borders become contour lines and the top tier ends in crests, never tables. Lowland is
 * a smooth field of each lowland biome's height that also runs under the ranges as their floor.
 * Pure arithmetic on arrays.
 */
public final class ReliefModel {
    public static final class Tier {
        public final String[] biomes;
        public final float rise, shape, peakDepth, peakWave, valley;

        public Tier(String[] biomes, float rise, float shape, float peakDepth, float peakWave, float valley) {
            this.biomes = biomes;
            this.rise = rise;
            this.shape = shape;
            this.peakDepth = peakDepth;
            this.peakWave = peakWave;
            this.valley = valley;
        }
    }

    public static final class Group {
        public final String name;
        public final List<Tier> tiers = new ArrayList<>();
        public int minPixels;   // stray patches of the range smaller than this are left as lowland

        public Group(String name) {
            this.name = name;
        }
    }

    public static final class Params {
        public float blocksPerPixel = 32;
        public float floorSigmaBlocks = 320;   // how far lowland heights blend into each other and under ranges
        public float reachBlocks = 2400;      // beyond this the next tier up counts as absent
        public float maskSigmaBlocks = 48;    // smooths the map's pixel noise out of the tier borders
        public final List<float[]> cones = new ArrayList<>();
        public final List<float[]> crests = new ArrayList<>();   // x1 z1 y1 x2 z2 y2 saddleY, map px: a ridge joining two high points
        public float slopeMaxDeg = 58;              // nothing steeper survives at the grid's scale: the high side is trimmed
        public float seaCliff = 50;                 // land may stand this far above the sea at the shore, then climb at slopeMaxDeg
        public final java.util.Set<String> sea = new java.util.HashSet<>();
        public final List<float[]> zones = new ArrayList<>();  // x, z, radius (blocks), factor: range lift scaled to factor at the centre, back to 1 at the radius
        public final List<float[]> summits = new ArrayList<>(); // x, z (blocks), top world y, radius (blocks)
        public float valleyAreaBlocks2 = 1_000_000;  // drainage area at which a valley reaches its tier's full depth
        public float valleyWallDeg = 32;            // valley side slope
        public float valleyNoiseBlocks = 30, valleyNoiseWave = 700; // breaks the envelope's straight fall lines so valleys branch // x, z (blocks), base radius, height, top radius, crater radius, crater depth
        public final Map<String, Float> lowland = new HashMap<>();
        public final List<Group> groups = new ArrayList<>();
        public final java.util.Set<String> water = new java.util.HashSet<>();
        public final Map<String, Float> surface = new HashMap<>();   // water surface where it isn't 64; land blends toward the surface, not the bed
        public float edgeDeg = 38;                  // a range climbs from its outer edge no steeper than this (crest envelope)
        public float floorShare = 0.6f;             // valleys stop this share of the way down to the tier below's top contour
        public float mouthBlocks = 0;               // valley and massif floors fall to the lowland over this distance from the range's edge
    }

    private ReliefModel() {
    }

    /** heights in world y for every pixel; biome[i] indexes names */
    public static float[] compute(int w, int h, short[] biome, String[] names, Params p, long seed) {
        int n = w * h;
        float[] out = floor(w, h, biome, names, p);
        float[] base = out.clone();
        float[] valleyDepth = new float[n];
        float[] valleyFloor = new float[n];   // lowest a valley may cut to, in lift above the floor
        Map<String, Integer> index = new HashMap<>();
        for (int i = 0; i < names.length; i++) index.put(names[i], i);
        for (Group g : p.groups) {
            int k = g.tiers.size();
            // level[i]: highest tier the pixel belongs to, -1 outside the group
            byte[] level = new byte[n];
            Arrays.fill(level, (byte) -1);
            boolean[] in = new boolean[names.length];
            int[] tierOf = new int[names.length];
            Arrays.fill(tierOf, -1);
            for (int t = 0; t < k; t++)
                for (String b : g.tiers.get(t).biomes) {
                    Integer id = index.get(b);
                    if (id != null) tierOf[id] = t;
                }
            boolean any = false;
            for (int i = 0; i < n; i++) {
                int t = tierOf[biome[i]];
                if (t >= 0) { level[i] = (byte) t; any = true; }
            }
            if (!any) continue;
            if (g.minPixels > 0) dropSmall(level, w, h, g.minPixels);
            float reach = p.reachBlocks / p.blocksPerPixel;
            float sig = p.maskSigmaBlocks / p.blocksPerPixel;
            byte[] smooth = new byte[n];
            java.util.Arrays.fill(smooth, (byte) -1);
            for (int t = 0; t < k; t++) {
                float[] ind = new float[n];
                for (int i = 0; i < n; i++) ind[i] = level[i] >= t ? 1 : 0;
                if (sig > 0.3f) gauss(ind, w, h, sig);
                for (int i = 0; i < n; i++) if (ind[i] >= 0.5f) smooth[i] = (byte) t;
            }
            for (int i = 0; i < n; i++) if (smooth[i] >= 0 && p.water.contains(names[biome[i]])) smooth[i] = -1;
            level = smooth;
            // cum[j]: lift at the bottom contour of tier j; a tier's top contour is cum[j + 1]. Each tier ramps from
            // the top contour of whatever lies below it (so a skipped tier leaves no wall) to its own top contour.
            float[] cum = new float[k + 1];
            for (int t = 0; t < k; t++) cum[t + 1] = cum[t] + g.tiers.get(t).rise;
            float[] lift = new float[n];
            for (int t = 0; t < k; t++) {
                Tier tier = g.tiers.get(t);
                boolean[] below = new boolean[n], above = new boolean[n];
                boolean anyAt = false;
                for (int i = 0; i < n; i++) {
                    below[i] = level[i] < t;
                    above[i] = level[i] > t;
                    anyAt |= level[i] == t;
                }
                if (!anyAt) continue;
                int[] nearest = new int[n];
                float[] dLo = edtIndex(below, w, h, nearest);
                float[] dHi = edt(above, w, h, false);
                float[] dAt = new float[n];
                for (int i = 0; i < n; i++) dAt[i] = level[i] >= t ? dLo[i] : 0;
                float[] spine = maxFilter(dAt, w, h, (int) Math.ceil(reach));
                for (int i = 0; i < n; i++) {
                    if (level[i] != t) continue;
                    int q = nearest[i];
                    float lo = q < 0 || level[q] < 0 ? 0 : cum[level[q] + 1];
                    float hi = cum[t + 1];
                    float d = dLo[i];
                    float u = spine[i] > 0 ? d / spine[i] : 1;
                    if (dHi[i] < reach) u = Math.max(u, d / Math.max(1e-3f, d + dHi[i]));
                    u = Math.min(1, Math.max(0, u));
                    float sh = (float) Math.pow(u, tier.shape);
                    float rise = (hi - lo) * sh;
                    if (tier.peakDepth > 0) {
                        float x = (i % w) * p.blocksPerPixel, z = (i / w) * p.blocksPerPixel;
                        float m = valueNoise(x / tier.peakWave, z / tier.peakWave, seed + g.name.hashCode() * 31L + t);
                        rise *= 1 - tier.peakDepth * (1 - m) * sh;
                    }
                    lift[i] = lo + rise;
                    valleyDepth[i] = Math.max(valleyDepth[i], tier.valley);
                    valleyFloor[i] = p.floorShare * cum[t];
                }
            }
            for (float[] zn : p.zones) {
                float zx = zn[0] / p.blocksPerPixel, zz = zn[1] / p.blocksPerPixel, zr = zn[2] / p.blocksPerPixel;
                for (int i = 0; i < n; i++) {
                    if (lift[i] <= 0) continue;
                    float r = (float) Math.hypot(i % w - zx, i / w - zz) / zr;
                    if (r >= 1) continue;
                    float sm = r * r * (3 - 2 * r);
                    float f = zn[3] + (1 - zn[3]) * sm;
                    lift[i] *= f;
                    // a raised massif keeps high valleys: floors rise with it and cuts are shallower
                    if (f > 1) { valleyFloor[i] *= f * f; valleyDepth[i] /= f; }
                }
            }
            // a ceiling climbing at edgeDeg from the range's edge and from the low side of every skipped-tier border;
            // everywhere else the tier contours stand as they are
            float[] ceil = new float[n];
            Arrays.fill(ceil, Float.MAX_VALUE);
            for (int i = 0; i < n; i++) {
                if (level[i] < 0) { ceil[i] = 0; continue; }
                int x = i % w, z = i / w;
                int[] nb = {x > 0 ? i - 1 : -1, x < w - 1 ? i + 1 : -1, z > 0 ? i - w : -1, z < h - 1 ? i + w : -1};
                for (int j : nb)
                    if (j >= 0 && level[j] >= 0 && level[j] <= level[i] - 2) ceil[j] = Math.min(ceil[j], lift[j]);
            }
            limitSlope(ceil, w, h, (float) Math.tan(Math.toRadians(p.edgeDeg)) * p.blocksPerPixel);
            for (int i = 0; i < n; i++) lift[i] = Math.min(lift[i], ceil[i]);
            for (int i = 0; i < n; i++) if (level[i] >= 0) out[i] += lift[i];
        }
        // valley depth and floor blend across tier borders, so a deep main-tier valley never ends in a wall at the peaks
        smoothInside(valleyDepth, w, h, 4f);
        smoothInside(valleyFloor, valleyDepth, w, h, 4f);
        // near the range's edge its floors come down to the lowland it opens onto, so valleys and high ground end in
        // graded mouths and slopes, not a shelf and a wall above a vale that reaches into the range
        float[] mouth = new float[n];
        Arrays.fill(mouth, 1);
        if (p.mouthBlocks > 0) {
            boolean[] range = new boolean[n];
            for (int i = 0; i < n; i++) range[i] = valleyDepth[i] > 0;
            float[] dEdge = edt(range, w, h, true);
            for (int i = 0; i < n; i++) {
                if (!range[i]) continue;
                float u = Math.min(1, dEdge[i] * p.blocksPerPixel / p.mouthBlocks);
                mouth[i] = u * u * (3 - 2 * u);
            }
        }
        float[] minY = new float[n];
        for (int i = 0; i < n; i++) minY[i] = base[i] + valleyFloor[i] * mouth[i];
        for (float[] zn : p.zones) {
            if (zn.length < 5) continue;   // a massif zone with a valley-floor minimum
            float zx = zn[0] / p.blocksPerPixel, zz = zn[1] / p.blocksPerPixel, zr = zn[2] / p.blocksPerPixel;
            for (int i = 0; i < n; i++) {
                if (valleyDepth[i] <= 0) continue;
                float r = (float) Math.hypot(i % w - zx, i / w - zz) / zr;
                if (r >= 1) continue;
                float sm = r * r * (3 - 2 * r);
                float massif = zn[4] + (minY[i] - zn[4]) * sm;
                minY[i] = Math.max(minY[i], base[i] + (massif - base[i]) * mouth[i]);
                out[i] = Math.max(out[i], minY[i]);   // the massif's lowest ground, passes included, stands at least this high
            }
        }
        for (float[] sm : p.summits) summit(out, valleyDepth, w, h, p.blocksPerPixel, sm);
        for (float[] cr : p.crests) crest(out, valleyDepth, w, h, p.blocksPerPixel, cr);
        valleys(out, minY, base, valleyDepth, w, h, p, seed);
        float k = (float) Math.tan(Math.toRadians(p.slopeMaxDeg)) * p.blocksPerPixel;
        boolean[] sea = new boolean[n];
        for (int i = 0; i < n; i++) sea[i] = p.sea.contains(names[biome[i]]);
        seaCap(out, sea, w, h, p.seaCliff, k);
        // the steepest ground left is trimmed from the top down, never filled from below
        limitSlope(out, w, h, k);
        // the trim may shave a one-cell apex; each named summit gets its top back as a 40° cone a few cells wide
        for (float[] sm : p.summits) {
            float cx = sm[0] / p.blocksPerPixel, cz = sm[1] / p.blocksPerPixel, coneK = (float) Math.tan(Math.toRadians(40)) * p.blocksPerPixel;
            for (int z = Math.max(0, (int) cz - 4); z <= Math.min(h - 1, (int) cz + 4); z++)
                for (int x = Math.max(0, (int) cx - 4); x <= Math.min(w - 1, (int) cx + 4); x++)
                    out[z * w + x] = Math.max(out[z * w + x], sm[2] - coneK * (float) Math.hypot(x - cx, z - cz));
        }
        // dry hollows anywhere on land keep their bowl but stay shallow, draining toward the nearest water
        float[] land = new float[n], spill = out.clone();
        for (int i = 0; i < n; i++) land[i] = p.water.contains(names[biome[i]]) ? 0 : 1;
        fillPits(spill, land, w, h, 0);
        tarns(out, spill, land, w, h, 12);
        for (int i = 0; i < n; i++) {
            if (land[i] == 0) continue;
            float x = (i % w) * p.blocksPerPixel, z = (i / w) * p.blocksPerPixel;
            float u = 2 * valueNoise(x / 900f, z / 900f, seed + 501) - 1 + 0.5f * (2 * valueNoise(x / 300f, z / 300f, seed + 502) - 1);
            float away = Math.max(0, Math.min(1, (out[i] - 67) / 6f));
            out[i] += 2.5f * u * away;
        }
        for (float[] c : p.cones) cone(out, w, h, p.blocksPerPixel, c);
        // the game interpolates between cell centres, so a shore cell and its water neighbour must straddle the surface
        // closely: water next to land stays 2 under, land next to water 3 over
        float[] shore = out.clone();
        for (int i = 0; i < n; i++) {
            int x = i % w, z = i / w;
            boolean wet = land[i] == 0;
            float surf = wet ? p.surface.getOrDefault(names[biome[i]], 64f) : 0;
            for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
                int xx = x + dx, zz = z + dz;
                if (xx < 0 || zz < 0 || xx >= w || zz >= h) continue;
                int j = zz * w + xx;
                if (wet && land[j] > 0) shore[i] = Math.max(shore[i], surf - 2);
                if (!wet && land[j] == 0) shore[i] = Math.max(shore[i], p.surface.getOrDefault(names[biome[j]], 64f) + 3);
            }
        }
        System.arraycopy(shore, 0, out, 0, n);
        return out;
    }

    // Valleys cut into the ranges along the way water would drain the envelope: depth grows with drainage area up to
    // the tier's valley depth, and the walls spread out from each channel at a fixed slope. Crests keep their height
    // where drainage parts, so summits and saddles come out between the valleys.
    private static void valleys(float[] y, float[] floor, float[] ground, float[] depthMax, int w, int h, Params p, long seed) {
        int n = w * h;
        int count = 0;
        for (int i = 0; i < n; i++) if (depthMax[i] > 0) count++;
        if (count == 0) return;
        float[] e = new float[n];
        for (int i = 0; i < n; i++) {
            float x = (i % w) * p.blocksPerPixel, z = (i / w) * p.blocksPerPixel;
            e[i] = y[i] + (depthMax[i] > 0 ? p.valleyNoiseBlocks * (2 * valueNoise(x / p.valleyNoiseWave, z / p.valleyNoiseWave, seed + 77) - 1
                    + 0.5f * (2 * valueNoise(x / (p.valleyNoiseWave / 2.7f), z / (p.valleyNoiseWave / 2.7f), seed + 78) - 1)) : 0);
        }
        fillPits(e, depthMax, w, h, 1e-3f);
        int[] idx = new int[count];
        int c = 0;
        for (int i = 0; i < n; i++) if (depthMax[i] > 0) idx[c++] = i;
        // highest first
        Integer[] boxed = new Integer[count];
        for (int k = 0; k < count; k++) boxed[k] = idx[k];
        final float[] ef = e;
        Arrays.sort(boxed, (a, b) -> Float.compare(ef[b], ef[a]));
        float[] area = new float[n];
        int[] rec = new int[n];
        float cell = p.blocksPerPixel * p.blocksPerPixel;
        int[] dx = {1, -1, 0, 0, 1, 1, -1, -1}, dz = {0, 0, 1, -1, 1, -1, 1, -1};
        float[] dist = {1, 1, 1, 1, 1.4142f, 1.4142f, 1.4142f, 1.4142f};
        for (int k = 0; k < count; k++) {
            int i = boxed[k];
            area[i] += cell;
            int x = i % w, z = i / w, best = -1;
            float bestDrop = 0;
            for (int d = 0; d < 8; d++) {
                int xx = x + dx[d], zz = z + dz[d];
                if (xx < 0 || zz < 0 || xx >= w || zz >= h) continue;
                int j = zz * w + xx;
                float drop = (e[i] - e[j]) / dist[d];
                if (drop > bestDrop) { bestDrop = drop; best = j; }
            }
            rec[i] = best;
            if (best >= 0) area[best] += area[i];
        }
        float[] carve = new float[n];
        for (int i = 0; i < n; i++) {
            if (depthMax[i] <= 0) continue;
            float a = (float) Math.sqrt(area[i] / p.valleyAreaBlocks2);
            float cut = depthMax[i] * Math.min(1, a);
            carve[i] = Math.min(cut, Math.max(0, y[i] - floor[i] - 2));
        }
        // beds fall all the way downstream: a channel cell below an upstream bed lowers its outlet instead of ponding
        for (int k = 0; k < count; k++) {
            int i = boxed[k], j = rec[i];
            if (j < 0 || depthMax[j] <= 0) continue;
            float bedI = y[i] - carve[i], bedJ = y[j] - carve[j];
            float want = bedI - 0.3f;
            // the outlet may cut past the tier limit, down to the range's own floor, so no hollow is left closed
            if (bedJ > want) carve[j] = Math.min(Math.max(0, y[j] - floor[j]), y[j] - want);
        }
        // walls: spread each cut outwards, losing the wall slope per pixel (two-pass chamfer)
        float k1 = (float) Math.tan(Math.toRadians(p.valleyWallDeg)) * p.blocksPerPixel, k2 = k1 * 1.4142f;
        for (int z = 0; z < h; z++)
            for (int x = 0; x < w; x++) {
                int i = z * w + x;
                float v = carve[i];
                if (x > 0) v = Math.max(v, carve[i - 1] - k1);
                if (z > 0) {
                    v = Math.max(v, carve[i - w] - k1);
                    if (x > 0) v = Math.max(v, carve[i - w - 1] - k2);
                    if (x < w - 1) v = Math.max(v, carve[i - w + 1] - k2);
                }
                carve[i] = v;
            }
        for (int z = h - 1; z >= 0; z--)
            for (int x = w - 1; x >= 0; x--) {
                int i = z * w + x;
                float v = carve[i];
                if (x < w - 1) v = Math.max(v, carve[i + 1] - k1);
                if (z < h - 1) {
                    v = Math.max(v, carve[i + w] - k1);
                    if (x < w - 1) v = Math.max(v, carve[i + w + 1] - k2);
                    if (x > 0) v = Math.max(v, carve[i + w - 1] - k2);
                }
                carve[i] = v;
            }
        // soften the V into a rounded floor, then cut; never below the floor the range stands on
        gauss(carve, w, h, 1.0f);
        for (int i = 0; i < n; i++) {
            if (carve[i] <= 0 || depthMax[i] < 0) continue;
            y[i] = Math.max(Math.min(y[i], ground[i] + 1), y[i] - carve[i]);
        }
        // a hollow the outlets could not drain stays as a tarn no deeper than 20 below its spill point
        float[] spill = y.clone();
        fillPits(spill, depthMax, w, h, 0);
        tarns(y, spill, depthMax, w, h, 20);
    }

    // lowers any lift that climbs faster than k per pixel from its neighbours (lift outside a range is 0), so a range
    // rises from its edge and across skipped tiers at most this steeply instead of standing as a wall
    private static void limitSlope(float[] v, int w, int h, float k) {
        float k2 = k * 1.4142f;
        for (int pass = 0; pass < 2; pass++) {
            for (int z = 0; z < h; z++)
                for (int x = 0; x < w; x++) {
                    int i = z * w + x;
                    float m = v[i];
                    if (x > 0) m = Math.min(m, v[i - 1] + k);
                    if (z > 0) {
                        m = Math.min(m, v[i - w] + k);
                        if (x > 0) m = Math.min(m, v[i - w - 1] + k2);
                        if (x < w - 1) m = Math.min(m, v[i - w + 1] + k2);
                    }
                    v[i] = m;
                }
            for (int z = h - 1; z >= 0; z--)
                for (int x = w - 1; x >= 0; x--) {
                    int i = z * w + x;
                    float m = v[i];
                    if (x < w - 1) m = Math.min(m, v[i + 1] + k);
                    if (z < h - 1) {
                        m = Math.min(m, v[i + w] + k);
                        if (x < w - 1) m = Math.min(m, v[i + w + 1] + k2);
                        if (x > 0) m = Math.min(m, v[i + w - 1] + k2);
                    }
                    v[i] = m;
                }
        }
    }

    // priority-flood: raises every closed hollow inside the ranges to its spill level (plus a tiny slope), so water
    // routed over e always reaches the range's edge and valleys run all the way out instead of ending in noise pits
    private static void fillPits(float[] e, float[] inside, int w, int h, float eps) {
        int n = w * h;
        boolean[] done = new boolean[n];
        java.util.PriorityQueue<long[]> pq = new java.util.PriorityQueue<>((a, b) -> Long.compare(a[0], b[0]));
        for (int i = 0; i < n; i++) {
            if (inside[i] <= 0) continue;
            int x = i % w, z = i / w;
            boolean edge = x == 0 || z == 0 || x == w - 1 || z == h - 1
                    || inside[i - 1] <= 0 || inside[i + 1] <= 0 || inside[i - w] <= 0 || inside[i + w] <= 0;
            if (edge) {
                done[i] = true;
                pq.add(new long[]{Float.floatToIntBits(Math.max(0, e[i])), i});
            }
        }
        int[] dx = {1, -1, 0, 0}, dz = {0, 0, 1, -1};
        while (!pq.isEmpty()) {
            long[] top = pq.poll();
            int i = (int) top[1];
            int x = i % w, z = i / w;
            for (int d = 0; d < 4; d++) {
                int xx = x + dx[d], zz = z + dz[d];
                if (xx < 0 || zz < 0 || xx >= w || zz >= h) continue;
                int j = zz * w + xx;
                if (done[j] || inside[j] <= 0) continue;
                done[j] = true;
                if (e[j] < e[i] + eps) e[j] = e[i] + eps;
                pq.add(new long[]{Float.floatToIntBits(Math.max(0, e[j])), j});
            }
        }
    }

    // a named summit too small on the map for its tier ramp: lifts the envelope by a horn-shaped bump so its top
    // reaches the summit height; valleys are cut into its flanks afterwards, never into its top
    private static void summit(float[] out, float[] valleyDepth, int w, int h, float bpp, float[] sm) {
        float cx = sm[0] / bpp, cz = sm[1] / bpp, top = sm[2], rad = sm[3] / bpp;
        int arms = 3 + (int) (Math.abs(Float.floatToIntBits(cx * 31 + cz)) % 2);
        double phase = (Math.abs(Float.floatToIntBits(cz * 17 + cx)) % 628) / 100.0;
        int ci = Math.max(1, Math.min(w - 2, Math.round(cx))), ck = Math.max(1, Math.min(h - 2, Math.round(cz)));
        float core = 0;
        for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) core += out[(ck + dz) * w + ci + dx];
        float lift = Math.max(0, top - core / 9);
        float coneK = (float) Math.tan(Math.toRadians(40)) * bpp;
        int x0 = Math.max(0, (int) (cx - rad)), x1 = Math.min(w - 1, (int) (cx + rad)), z0 = Math.max(0, (int) (cz - rad)), z1 = Math.min(h - 1, (int) (cz + rad));
        for (int z = z0; z <= z1; z++)
            for (int x = x0; x <= x1; x++) {
                // a horn: three or four arêtes run out from the top, faces between them fall faster
                double th = Math.atan2(z - cz, x - cx);
                double ridge = 0;
                for (int k = 0; k < arms; k++) ridge = Math.max(ridge, Math.pow(Math.max(0, Math.cos(th - phase - k * 2 * Math.PI / arms)), 12));
                float r = (float) (Math.hypot(x - cx, z - cz) / rad / (0.55 + 0.45 * ridge));
                if (r >= 1) continue;
                int i = z * w + x;
                // a broad shoulder carrying a sharp top, so the summit stands on a massif rather than as a needle
                // the horn stays on the range: low tiers such as foothills (shallow valleys) take only part of it
                float share = valleyDepth[i] < 0 ? 1 : Math.min(1, valleyDepth[i] / 150f);
                float raised = out[i] + share * lift * (0.55f * (float) Math.pow(1 - r, 0.8) + 0.45f * (float) Math.pow(1 - r, 3));
                // never above a 40° cone from this top, so overlapping horns keep pointed tops instead of level caps
                float cap = top - coneK * (float) Math.hypot(x - cx, z - cz);
                out[i] = raised > cap ? Math.max(out[i], cap) : raised;
                if (r < 0.2f) valleyDepth[i] = -1;   // the top itself: no valley cuts or walls reach it
            }
    }

    // caps the land near the sea: at most seaCliff above the water at the shore, rising inland no faster than k per pixel
    private static void seaCap(float[] y, boolean[] sea, int w, int h, float cliff, float k) {
        int n = w * h;
        float[] cap = new float[n];
        for (int i = 0; i < n; i++) cap[i] = sea[i] ? 64 + cliff : Float.MAX_VALUE;
        float k2 = k * 1.4142f;
        for (int pass = 0; pass < 2; pass++) {
            for (int z = 0; z < h; z++)
                for (int x = 0; x < w; x++) {
                    int i = z * w + x;
                    float v = cap[i];
                    if (x > 0) v = Math.min(v, cap[i - 1] + k);
                    if (z > 0) {
                        v = Math.min(v, cap[i - w] + k);
                        if (x > 0) v = Math.min(v, cap[i - w - 1] + k2);
                        if (x < w - 1) v = Math.min(v, cap[i - w + 1] + k2);
                    }
                    cap[i] = v;
                }
            for (int z = h - 1; z >= 0; z--)
                for (int x = w - 1; x >= 0; x--) {
                    int i = z * w + x;
                    float v = cap[i];
                    if (x < w - 1) v = Math.min(v, cap[i + 1] + k);
                    if (z < h - 1) {
                        v = Math.min(v, cap[i + w] + k);
                        if (x < w - 1) v = Math.min(v, cap[i + w + 1] + k2);
                        if (x > 0) v = Math.min(v, cap[i + w - 1] + k2);
                    }
                    cap[i] = v;
                }
        }
        for (int i = 0; i < n; i++) if (!sea[i]) y[i] = Math.min(y[i], cap[i]);
    }

    // clears 4-connected patches of the group smaller than min pixels
    private static void dropSmall(byte[] level, int w, int h, int min) {
        int n = w * h;
        int[] stack = new int[n], comp = new int[n];
        boolean[] seen = new boolean[n];
        for (int s0 = 0; s0 < n; s0++) {
            if (level[s0] < 0 || seen[s0]) continue;
            int sp = 0, cn = 0;
            stack[sp++] = s0;
            seen[s0] = true;
            while (sp > 0) {
                int i = stack[--sp];
                comp[cn++] = i;
                int x = i % w, z = i / w;
                if (x > 0 && level[i - 1] >= 0 && !seen[i - 1]) { seen[i - 1] = true; stack[sp++] = i - 1; }
                if (x < w - 1 && level[i + 1] >= 0 && !seen[i + 1]) { seen[i + 1] = true; stack[sp++] = i + 1; }
                if (z > 0 && level[i - w] >= 0 && !seen[i - w]) { seen[i - w] = true; stack[sp++] = i - w; }
                if (z < h - 1 && level[i + w] >= 0 && !seen[i + w]) { seen[i + w] = true; stack[sp++] = i + w; }
            }
            if (cn < min) for (int k = 0; k < cn; k++) level[comp[k]] = -1;
        }
    }

    // every closed hollow keeps its bowl shape, scaled as a whole so its deepest point lies at most maxDepth under the spill
    private static void tarns(float[] y, float[] spill, float[] inside, int w, int h, float maxDepth) {
        int n = w * h;
        int[] label = new int[n];
        int[] stack = new int[n];
        List<Integer> members = new ArrayList<>();
        int next = 0;
        for (int s0 = 0; s0 < n; s0++) {
            if (label[s0] != 0 || inside[s0] <= 0 || spill[s0] - y[s0] <= 0) continue;
            next++;
            members.clear();
            int top = 0;
            stack[top++] = s0;
            label[s0] = next;
            float dmax = 0;
            while (top > 0) {
                int i = stack[--top];
                members.add(i);
                dmax = Math.max(dmax, spill[i] - y[i]);
                int x = i % w, z = i / w;
                int[] nb = {x > 0 ? i - 1 : -1, x < w - 1 ? i + 1 : -1, z > 0 ? i - w : -1, z < h - 1 ? i + w : -1};
                for (int j : nb)
                    if (j >= 0 && label[j] == 0 && inside[j] > 0 && spill[j] - y[j] > 0) { label[j] = next; stack[top++] = j; }
            }
            if (dmax <= maxDepth) continue;
            float f = maxDepth / dmax;
            for (int i : members) y[i] = spill[i] - (spill[i] - y[i]) * f;
        }
    }

    private static void smoothInside(float[] f, int w, int h, float sigma) { smoothInside(f, f, w, h, sigma); }

    // normalised blur over the pixels where mask > 0, leaving the rest untouched
    private static void smoothInside(float[] f, float[] mask, int w, int h, float sigma) {
        int n = w * h;
        float[] val = new float[n], wt = new float[n];
        boolean[] in = new boolean[n];
        for (int i = 0; i < n; i++) if (mask[i] > 0) { in[i] = true; val[i] = f[i]; wt[i] = 1; }
        gauss(val, w, h, sigma);
        gauss(wt, w, h, sigma);
        for (int i = 0; i < n; i++) if (in[i] && wt[i] > 1e-4f) f[i] = val[i] / wt[i];
    }

    // a ridge between two high points: the ground along the line is lifted so its crest dips from each end to the saddle
    // in the middle, the lift fading over the flanks so the range's own relief shows through; valleys never cut the crest
    private static void crest(float[] out, float[] valleyDepth, int w, int h, float bpp, float[] c) {
        float x1 = c[0] / bpp, z1 = c[1] / bpp, y1 = c[2], x2 = c[3] / bpp, z2 = c[4] / bpp, y2 = c[5], sad = c[6];
        float lx = x2 - x1, lz = z2 - z1, len2 = lx * lx + lz * lz, len = (float) Math.sqrt(len2);
        int steps = Math.max(2, (int) Math.ceil(len * 2));
        float[] need = new float[steps + 1];
        for (int s = 0; s <= steps; s++) {
            float t = s / (float) steps;
            int px = Math.max(1, Math.min(w - 2, Math.round(x1 + t * lx))), pz = Math.max(1, Math.min(h - 2, Math.round(z1 + t * lz)));
            float m = 0;
            for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) m += out[(pz + dz) * w + px + dx];
            float top = t < 0.5f ? sad + (y1 - sad) * (float) Math.pow(1 - 2 * t, 1.5) : sad + (y2 - sad) * (float) Math.pow(2 * t - 1, 1.5);
            need[s] = Math.max(0, top - m / 9);
        }
        float width = 8 * 32 / bpp;   // flanks fade over ~260 blocks each side
        int xa = (int) Math.max(0, Math.min(x1, x2) - width - 3), xb = (int) Math.min(w - 1, Math.max(x1, x2) + width + 3);
        int za = (int) Math.max(0, Math.min(z1, z2) - width - 3), zb = (int) Math.min(h - 1, Math.max(z1, z2) + width + 3);
        float[] add = new float[(xb - xa + 1) * (zb - za + 1)];
        for (int z = za; z <= zb; z++) for (int x = xa; x <= xb; x++) {
            int i = z * w + x;
            if (valleyDepth[i] == 0) continue;   // ridges stay inside the ranges
            float t = Math.max(0, Math.min(1, ((x - x1) * lx + (z - z1) * lz) / len2));
            float d = (float) Math.hypot(x - x1 - t * lx, z - z1 - t * lz);
            d = Math.abs(d + 3.0f * (2 * valueNoise(x / 11f, z / 11f, 991) - 1) + 1.0f * (2 * valueNoise(x / 4f, z / 4f, 994) - 1));
            float u = d / (width * (0.8f + 0.4f * valueNoise(x / 5f, z / 5f, 993)));
            if (u >= 1) continue;
            float lift = need[Math.round(t * steps)] * (float) Math.pow(1 - u, 1.6);
            // never above the crest line itself, so the ends meet their summits instead of stacking on them
            float top = t < 0.5f ? sad + (y1 - sad) * (float) Math.pow(1 - 2 * t, 1.5) : sad + (y2 - sad) * (float) Math.pow(2 * t - 1, 1.5);
            add[(z - za) * (xb - xa + 1) + x - xa] = Math.max(0, Math.min(lift, top - out[i]));
            // valleys shallow out toward the crest instead of stopping at a hard line
            if (t > 0.03f && t < 0.97f) {
                if (d < 0.7f) valleyDepth[i] = -1;
                else if (valleyDepth[i] > 0) valleyDepth[i] *= Math.min(1, u * 3f);
            }
        }
        for (int z = za; z <= zb; z++) for (int x = xa; x <= xb; x++) out[z * w + x] += add[(z - za) * (xb - xa + 1) + x - xa];
    }

    // a volcano: a broad lower cone to the top radius, a steeper upper cone, a crater; never lowers the ground
    private static void cone(float[] out, int w, int h, float bpp, float[] c) {
        float cx = c[0] / bpp, cz = c[1] / bpp, base = c[2] / bpp, height = c[3], top = c[4] / bpp, crater = c[5] / bpp, depth = c[6];
        float split = c.length > 7 ? c[7] : 0.45f;   // share of the height in the broad base below the shoulder
        int x0 = Math.max(0, (int) (cx - base)), x1 = Math.min(w - 1, (int) (cx + base)), z0 = Math.max(0, (int) (cz - base)), z1 = Math.min(h - 1, (int) (cz + base));
        for (int z = z0; z <= z1; z++)
            for (int x = x0; x <= x1; x++) {
                float r = (float) Math.hypot(x - cx, z - cz);
                if (r >= base) continue;
                int i = z * w + x;
                float ground = out[i];
                float y;
                if (r > top) {
                    float t = (base - r) / (base - top);       // 0 at the foot, 1 at the shoulder
                    y = split * height * (float) Math.pow(t, 1.3);
                } else {
                    float t = (top - r) / top;
                    y = split * height + (1 - split) * height * (float) Math.pow(t, 0.9);
                }
                if (r < crater) y -= depth * (1 - (r / crater) * (r / crater));
                out[i] = Math.max(ground, ground + y * 1f);
            }
    }

    // lowland heights blended by a normalised Gaussian, so they also run on under the ranges as their floor
    private static float[] floor(int w, int h, short[] biome, String[] names, Params p) {
        int n = w * h;
        float[] val = new float[n], wt = new float[n];
        boolean[] inGroup = new boolean[names.length];
        for (Group g : p.groups) for (Tier t : g.tiers) for (String b : t.biomes)
            for (int i = 0; i < names.length; i++) if (names[i].equals(b)) inGroup[i] = true;
        for (int i = 0; i < n; i++) {
            int b = biome[i];
            if (inGroup[b]) continue;
            Float y = p.water.contains(names[b]) ? p.surface.getOrDefault(names[b], 64f) : p.lowland.get(names[b]);
            if (y == null) continue;
            val[i] = y;
            wt[i] = 1;
        }
        float sigma = p.floorSigmaBlocks / p.blocksPerPixel;
        gauss(val, w, h, sigma);
        gauss(wt, w, h, sigma);
        // ranges wider than the blur: widen the fill until every pixel has a floor
        float s2 = sigma;
        float[] v2 = null, w2 = null;
        for (int i = 0; i < n; i++) {
            if (wt[i] > 1e-4f) continue;
            if (v2 == null) {
                v2 = new float[n];
                w2 = new float[n];
                for (int j = 0; j < n; j++) {
                    int b = biome[j];
                    Float y = inGroup[b] ? null : p.water.contains(names[b]) ? p.surface.getOrDefault(names[b], 64f) : p.lowland.get(names[b]);
                    if (y != null) { v2[j] = y; w2[j] = 1; }
                }
                s2 = sigma * 6;
                gauss(v2, w, h, s2);
                gauss(w2, w, h, s2);
            }
            break;
        }
        float[] out = new float[n];
        for (int i = 0; i < n; i++) {
            if (wt[i] > 1e-4f) out[i] = val[i] / wt[i];
            else if (v2 != null && w2[i] > 1e-6f) out[i] = v2[i] / w2[i];
            else out[i] = 70;
            Float own = p.lowland.get(names[biome[i]]);
            if (p.water.contains(names[biome[i]]) && own != null) out[i] = own; // water beds stay put
        }
        return out;
    }

    // exact Euclidean distance (Felzenszwalb-Huttenlocher), in pixels; inside=true measures pixels in the mask to the
    // nearest pixel outside it, otherwise pixels outside to the mask
    public static float[] edt(boolean[] mask, int w, int h, boolean inside) {
        final float INF = 1e12f;
        float[] f = new float[w * h];
        for (int i = 0; i < f.length; i++) f[i] = (mask[i] == inside) ? INF : 0;
        float[] col = new float[Math.max(w, h)], res = new float[Math.max(w, h)];
        int[] v = new int[Math.max(w, h)];
        float[] zz = new float[Math.max(w, h) + 1];
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) col[y] = f[y * w + x];
            dt1(col, h, res, v, zz);
            for (int y = 0; y < h; y++) f[y * w + x] = res[y];
        }
        for (int y = 0; y < h; y++) {
            System.arraycopy(f, y * w, col, 0, w);
            dt1(col, w, res, v, zz);
            for (int x = 0; x < w; x++) f[y * w + x] = (float) Math.sqrt(res[x]);
        }
        return f;
    }

    /** distance from every pixel to the nearest feature pixel, and that pixel's index (-1 if there is none) */
    public static float[] edtIndex(boolean[] feature, int w, int h, int[] nearest) {
        final float INF = 1e12f;
        float[] g = new float[w * h];
        int[] rowOf = new int[w * h];
        float[] col = new float[Math.max(w, h)], res = new float[Math.max(w, h)];
        int[] v = new int[Math.max(w, h)], arg = new int[Math.max(w, h)];
        float[] zz = new float[Math.max(w, h) + 1];
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) col[y] = feature[y * w + x] ? 0 : INF;
            dt1Arg(col, h, res, v, zz, arg);
            for (int y = 0; y < h; y++) { g[y * w + x] = res[y]; rowOf[y * w + x] = arg[y]; }
        }
        float[] out = new float[w * h];
        for (int y = 0; y < h; y++) {
            System.arraycopy(g, y * w, col, 0, w);
            dt1Arg(col, w, res, v, zz, arg);
            for (int x = 0; x < w; x++) {
                out[y * w + x] = (float) Math.sqrt(res[x]);
                int cx = arg[x];
                nearest[y * w + x] = res[x] >= INF * 0.5f ? -1 : rowOf[y * w + cx] * w + cx;
            }
        }
        return out;
    }

    private static void dt1Arg(float[] f, int n, float[] d, int[] v, float[] z, int[] arg) {
        dt1(f, n, d, v, z);
        int k = 0;
        // dt1 leaves the envelope in v and z; read the parabola owning each position back out
        for (int q = 0; q < n; q++) {
            while (z[k + 1] < q) k++;
            arg[q] = v[k];
        }
    }

    private static void dt1(float[] f, int n, float[] d, int[] v, float[] z) {
        int k = 0;
        v[0] = 0;
        z[0] = -Float.MAX_VALUE;
        z[1] = Float.MAX_VALUE;
        for (int q = 1; q < n; q++) {
            float s;
            while (true) {
                int r = v[k];
                s = ((f[q] + (float) q * q) - (f[r] + (float) r * r)) / (2f * q - 2f * r);
                if (s <= z[k] && k > 0) k--;
                else break;
            }
            if (s <= z[k]) { // k == 0
                v[0] = q;
                z[0] = -Float.MAX_VALUE;
                z[1] = Float.MAX_VALUE;
                continue;
            }
            k++;
            v[k] = q;
            z[k] = s;
            z[k + 1] = Float.MAX_VALUE;
        }
        k = 0;
        for (int q = 0; q < n; q++) {
            while (z[k + 1] < q) k++;
            float dq = q - v[k];
            d[q] = dq * dq + f[v[k]];
        }
    }

    // square max filter of radius r (separable, van Herk / Gil-Werman)
    public static float[] maxFilter(float[] a, int w, int h, int r) {
        float[] tmp = new float[w * h], out = new float[w * h];
        float[] line = new float[Math.max(w, h)], o = new float[Math.max(w, h)];
        for (int y = 0; y < h; y++) {
            System.arraycopy(a, y * w, line, 0, w);
            max1(line, w, r, o);
            System.arraycopy(o, 0, tmp, y * w, w);
        }
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) line[y] = tmp[y * w + x];
            max1(line, h, r, o);
            for (int y = 0; y < h; y++) out[y * w + x] = o[y];
        }
        return out;
    }

    // sliding-window maximum over [i - r, i + r] with a monotonic queue
    private static void max1(float[] a, int n, int r, float[] out) {
        int[] q = new int[n];
        int head = 0, tail = 0, next = 0;
        for (int i = 0; i < n; i++) {
            int hi = Math.min(n - 1, i + r);
            while (next <= hi) {
                while (tail > head && a[q[tail - 1]] <= a[next]) tail--;
                q[tail++] = next++;
            }
            while (q[head] < i - r) head++;
            out[i] = a[q[head]];
        }
    }

    // three box passes approximate a Gaussian of the given sigma, in pixels
    public static void gauss(float[] a, int w, int h, float sigma) {
        int r = Math.max(1, Math.round((float) Math.sqrt(12 * sigma * sigma / 3 + 1) / 2f));
        for (int pass = 0; pass < 3; pass++) {
            boxH(a, w, h, r);
            boxV(a, w, h, r);
        }
    }

    private static void boxH(float[] a, int w, int h, int r) {
        float[] row = new float[w];
        for (int y = 0; y < h; y++) {
            int o = y * w;
            double sum = 0;
            int cnt = 0;
            for (int x = 0; x < Math.min(w, r + 1); x++) { sum += a[o + x]; cnt++; }
            for (int x = 0; x < w; x++) {
                row[x] = (float) (sum / cnt);
                int add = x + r + 1, rem = x - r;
                if (add < w) { sum += a[o + add]; cnt++; }
                if (rem >= 0) { sum -= a[o + rem]; cnt--; }
            }
            System.arraycopy(row, 0, a, o, w);
        }
    }

    private static void boxV(float[] a, int w, int h, int r) {
        float[] colv = new float[h];
        for (int x = 0; x < w; x++) {
            double sum = 0;
            int cnt = 0;
            for (int y = 0; y < Math.min(h, r + 1); y++) { sum += a[y * w + x]; cnt++; }
            for (int y = 0; y < h; y++) {
                colv[y] = (float) (sum / cnt);
                int add = y + r + 1, rem = y - r;
                if (add < h) { sum += a[add * w + x]; cnt++; }
                if (rem >= 0) { sum -= a[rem * w + x]; cnt--; }
            }
            for (int y = 0; y < h; y++) a[y * w + x] = colv[y];
        }
    }

    // smooth value noise in [0, 1], cubic-interpolated lattice
    public static float valueNoise(float x, float z, long seed) {
        int x0 = (int) Math.floor(x), z0 = (int) Math.floor(z);
        float fx = x - x0, fz = z - z0;
        float sx = fx * fx * (3 - 2 * fx), sz = fz * fz * (3 - 2 * fz);
        float a = hash(x0, z0, seed), b = hash(x0 + 1, z0, seed), c = hash(x0, z0 + 1, seed), d = hash(x0 + 1, z0 + 1, seed);
        return (a + (b - a) * sx) + ((c + (d - c) * sx) - (a + (b - a) * sx)) * sz;
    }

    private static float hash(int x, int z, long seed) {
        long hsh = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL);
        hsh ^= hsh >>> 31;
        hsh *= 0xBF58476D1CE4E5B9L;
        hsh ^= hsh >>> 29;
        return (hsh >>> 40) / (float) (1L << 24);
    }
}
