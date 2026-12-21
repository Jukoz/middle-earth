package net.sevenstars.middleearth.features.generation.chunkgen.map;

import net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME;
import net.sevenstars.middleearth.features.generation.biomes.surface.BiomeSourceME;
import net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator;

import java.util.concurrent.ConcurrentHashMap;

/**
 * The Harad desert's ground, one field shared by the terrain and the biomes. The sub-biome noise splits it
 * into stone badlands (low), Saharan dunes (the middle, most of it) and great dunes (high); oases are scattered points
 * in the Saharan part. Heights are blocks above the desert base.
 * <p>
 * A dune field is rows of ridges across the wind. Each row is cut into crests whose height runs along the crest and
 * which break off here and there; the row is bent by noise so crests wind. Profile: long gentle windward slope, a slip
 * face short of the angle of repose, and wide flat corridors between rows.
 */
public final class HaradDesert {
    public static final float FREQUENCY = 10f;
    public static final float BADLANDS_BELOW = -0.2f;
    public static final float GREAT_FROM = 0.22f;
    private static final float BLEND = 0.05f;

    private static final Field SAHARAN = new Field(20, 50, 470, Math.tan(Math.toRadians(13)), Math.tan(Math.toRadians(27)), false, 0.13, 2.2, 31);
    private static final Field GREAT = new Field(30, 70, 580, Math.tan(Math.toRadians(14)), Math.tan(Math.toRadians(29)), true, 0.1, 4.5, 47);

    private static final double BADLANDS_SCALE = 260, STEP = 7;
    private static final int OASIS_CELL = 768, OASIS_INSET = 200, OASIS_DEPTH = 4;
    private static final double OASIS_CHANCE = 0.45, OASIS_TAPER_IN = 1.3, OASIS_TAPER_OUT = 3.5;

    private HaradDesert() {
    }

    private record Field(double low, double high, double wavelength, double stoss, double lee, boolean sharp, double bend, double bendScale, int salt) {
        double stossLength(double h) {
            return 1.18 * h / stoss;
        }

        double leeLength(double h) {
            return (sharp ? 1.18 : 1.5) * h / lee;
        }
    }

    /** the sub-biome noise, as the biome source reads it */
    public static double field(int x, int z) {
        return BiomeSourceME.getSubBiomeNoise(x, z, FREQUENCY);
    }

    static double badlandsWeight(double n) {
        return 1 - smooth(BADLANDS_BELOW - BLEND, BADLANDS_BELOW + BLEND, n);
    }

    static double greatWeight(double n) {
        return smooth(GREAT_FROM - BLEND, GREAT_FROM + BLEND, n);
    }

    /** blocks above the desert base; the landform "dune_sea" in landforms.json. base: the map's height here, NaN if unknown */
    static double height(double x, double z, double base) {
        int s = saltFor();
        int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
        double n = field(ix, iz);
        double wb = badlandsWeight(n), wg = greatWeight(n), ws = Math.max(0, 1 - wb - wg);
        double h = 0;
        double dunes = 0;
        if (ws > 0) dunes += ws * dune(SAHARAN, x, z, s)[0];
        if (wg > 0) dunes += wg * dune(GREAT, x, z, s)[0];
        Oasis o = oasisNear(ix, iz);
        if (o != null) {
            double d = Math.hypot(x - o.x, z - o.z);
            dunes *= smooth(OASIS_TAPER_IN * o.r, OASIS_TAPER_OUT * o.r, d);
            // the oasis floor is levelled to its centre, so the spring's pool holds water on sloping ground
            if (!Double.isNaN(base)) h += (1 - smooth(LEVEL_IN * o.r, LEVEL_OUT * o.r, d)) * (o.level - base);
            double pool = o.r * 0.5;
            if (d < pool) h -= OASIS_DEPTH * (1 - (d / pool) * (d / pool));
        }
        h += dunes;
        if (wb > 0) h += wb * badlands(x, z, s);
        return h;
    }

    /** the dune part of a column's height and how far up its crest it stands (0..1), for the surface */
    public static double[] duneAt(int x, int z) {
        int s = saltFor();
        double n = field(x, z);
        double wb = badlandsWeight(n), wg = greatWeight(n), ws = Math.max(0, 1 - wb - wg);
        double h = 0, crest = 0, crestHeight = 0;
        if (ws > 0) {
            double[] d = dune(SAHARAN, x, z, s);
            h += ws * d[0];
            crestHeight += ws * d[1];
        }
        if (wg > 0) {
            double[] d = dune(GREAT, x, z, s);
            h += wg * d[0];
            crestHeight += wg * d[1];
        }
        Oasis o = oasisNear(x, z);
        if (o != null) h *= smooth(OASIS_TAPER_IN * o.r, OASIS_TAPER_OUT * o.r, Math.hypot(x - o.x, z - o.z));
        if (crestHeight > 1) crest = Math.clamp(h / crestHeight, 0, 1);
        return new double[]{h, crest};
    }

    /** the badlands' rise above the base at a column, weighted by how much badlands it is */
    public static double badlandsAt(int x, int z) {
        double wb = badlandsWeight(field(x, z));
        return wb <= 0 ? 0 : wb * badlands(x, z, saltFor());
    }

    // {height, the crest's full height here}
    private static double[] dune(Field fd, double x, double z, int s) {
        double a = Math.toRadians(WIND);
        double ca = Math.cos(a), sa = Math.sin(a);
        double u = x * ca + z * sa, v = -x * sa + z * ca;
        double lambda = fd.wavelength;
        // rows sweep in long curves and wind along their length, gently enough that the slip face keeps its slope
        double q = u + 0.45 * lambda * LandformShape.fbm(x, z, lambda * 7, 2, s + fd.salt + 4)
                + fd.bend * lambda * LandformShape.fbm(u * 0.35, v, lambda * fd.bendScale, 2, s + fd.salt);
        double k = Math.floor(q / lambda);
        double f = q - k * lambda;
        double h = fd.low + (fd.high - fd.low) * smooth(0.15, 0.85, unit(LandformShape.fbm(k * 7919.0, v, lambda * 1.3, 2, s + fd.salt + 1)));
        // crests break off now and then, tapering out over a long run of the crest
        h *= smooth(-0.85, -0.6, LandformShape.fbm(k * 7919.0 + 3001, v, lambda * 4, 2, s + fd.salt + 2));
        if (h <= 0.01) return new double[]{0, 0};
        // the crest line itself does not move with the dune's height, so the faces keep their slope as it changes
        double ls = fd.stossLength(h), ll = fd.leeLength(h);
        double slack = Math.max(0, lambda - fd.stossLength(fd.high) - fd.leeLength(fd.high) - 40) * 0.5;
        double c = fd.stossLength(fd.high) + 20 + slack * (1 + Math.clamp(LandformShape.fbm(k * 7919.0 + 6007, v, lambda * 2, 1, s + fd.salt + 3), -1, 1));
        double d = f - c;
        double p;
        if (d <= 0) {
            double t = 1 + d / ls;
            p = t <= 0 ? 0 : ramp(t);
        } else {
            double t = 1 - d / ll;
            p = t <= 0 ? 0 : fd.sharp ? ramp(t) : smooth(0, 1, t);
        }
        return new double[]{h * p, h};
    }

    // rounded at the foot, straight to the top: slope at most 1.18 times the average
    private static double ramp(double t) {
        double a = 0.3;
        return (t < a ? t * t / (2 * a) : t - a / 2) / (1 - a / 2);
    }

    // flat-topped mesas and lone buttes in layered rock, stepped at the strata's height, over low hummocky ground
    private static double badlands(double x, double z, int s) {
        double wx = x + 0.15 * BADLANDS_SCALE * LandformShape.fbm(x, z, BADLANDS_SCALE * 1.7, 2, s + 61);
        double wz = z + 0.15 * BADLANDS_SCALE * LandformShape.fbm(x, z, BADLANDS_SCALE * 1.7, 2, s + 62);
        // tops sit on whole strata courses (7, 14 or 21 up), so a plateau is level and only its edges step down
        double tiers = Math.min(3, 1 + Math.floor(3 * unit(LandformShape.fbm(x, z, BADLANDS_SCALE * 2, 2, s + 63))));
        double mesa = smooth(0.1, 0.22, LandformShape.fbm(wx, wz, BADLANDS_SCALE, 2, s + 64));
        double butte = smooth(0.55, 0.62, LandformShape.fbm(wx, wz, BADLANDS_SCALE / 2, 2, s + 65));
        double t = Math.max(mesa, butte) * tiers;
        double frac = t - Math.floor(t);
        double stepped = STEP * (Math.floor(t) + smooth(0.7, 1, frac));
        return Math.max(stepped, 2 * unit(LandformShape.fbm(x, z, BADLANDS_SCALE / 3, 2, s + 66)));
    }

    // oases

    record Oasis(int x, int z, double r, float level) {
    }

    private static final Oasis NONE = new Oasis(0, 0, 0, 0);
    private static final double LEVEL_IN = 1.25, LEVEL_OUT = 2.6, MAX_SLOPE_ACROSS = 8;
    private static final ConcurrentHashMap<Long, Oasis> OASES = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Long, Integer> SPRINGS = new ConcurrentHashMap<>();
    private static volatile long oasisSeed = Long.MIN_VALUE;

    // at most one per cell, far enough inside it that only the column's own cell can reach it
    static Oasis oasisNear(int x, int z) {
        long seed = MiddleEarthHeightMap.getSeed();
        if (oasisSeed != seed) {
            synchronized (OASES) {
                if (oasisSeed != seed) {
                    OASES.clear();
                    SPRINGS.clear();
                    oasisSeed = seed;
                }
            }
        }
        int ci = Math.floorDiv(x, OASIS_CELL), ck = Math.floorDiv(z, OASIS_CELL);
        long key = it.unimi.dsi.fastutil.HashCommon.mix((long) ci << 32 | (ck & 0xFFFFFFFFL));
        Oasis o = OASES.computeIfAbsent(key, k -> place(ci, ck, seed));
        if (o == NONE) return null;
        double reach = OASIS_TAPER_OUT * o.r;
        return Math.abs(x - o.x) <= reach && Math.abs(z - o.z) <= reach ? o : null;
    }

    private static Oasis place(int ci, int ck, long seed) {
        long h = mix(ci * 0x9E3779B97F4A7C15L ^ ck * 0xC2B2AE3D27D4EB4FL ^ seed);
        if ((h >>> 11) * 0x1.0p-53 >= OASIS_CHANCE) return NONE;
        int span = OASIS_CELL - 2 * OASIS_INSET;
        int x = ci * OASIS_CELL + OASIS_INSET + (int) ((h & 0xFFFF) * span / 65536);
        int z = ck * OASIS_CELL + OASIS_INSET + (int) ((h >>> 16 & 0xFFFF) * span / 65536);
        double r = 26 + 18 * ((h >>> 32 & 0xFF) / 255.0);
        // only in open Saharan dunes, well inside the desert
        double reach = OASIS_TAPER_OUT * r;
        int[][] probes = {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] p : probes) {
            int px = x + (int) (p[0] * reach), pz = z + (int) (p[1] * reach);
            if (MiddleEarthHeightMap.getBiomeFromMap(px, pz).getBiomeKey() != BiomeKeyRegistryME.HARAD_DESERT) return NONE;
            double n = field(px, pz);
            if (n < BADLANDS_BELOW + BLEND || n > GREAT_FROM - BLEND) return NONE;
        }
        // and on ground level enough that levelling its floor needs no deep cut or fill
        float level = MiddleEarthHeightMap.baseHeight(x, z);
        int edge = (int) (LEVEL_OUT * r);
        for (int[] p : probes) {
            if (Math.abs(MiddleEarthHeightMap.baseHeight(x + p[0] * edge, z + p[1] * edge) - level) > MAX_SLOPE_ACROSS) return NONE;
        }
        return new Oasis(x, z, r, level);
    }

    /** an oasis's grass and palms, for the biome source */
    /** within an oasis's reach, where its ground and dunes are reshaped */
    public static boolean nearOasis(int x, int z) {
        return oasisNear(x, z) != null;
    }

    public static boolean inOasis(int x, int z) {
        Oasis o = oasisNear(x, z);
        return o != null && Math.hypot(x - o.x, z - o.z) < o.r;
    }

    /** the spring's still water inside an oasis pool, or Integer.MIN_VALUE: one block under the flat ring round it */
    public static int springLevel(int x, int z) {
        Oasis o = oasisNear(x, z);
        if (o == null || Math.hypot(x - o.x, z - o.z) >= o.r * 0.5 + 1) return Integer.MIN_VALUE;
        long key = it.unimi.dsi.fastutil.HashCommon.mix((long) o.x << 32 | (o.z & 0xFFFFFFFFL));
        return SPRINGS.computeIfAbsent(key, k -> {
            int ring = (int) Math.round(o.r * 1.15);
            float low = Float.MAX_VALUE;
            for (int[] p : new int[][]{{ring, 0}, {-ring, 0}, {0, ring}, {0, -ring}}) {
                low = Math.min(low, MiddleEarthHeightMap.getHeight(o.x + p[0], o.z + p[1]));
            }
            return (int) (MiddleEarthChunkGenerator.DIRT_HEIGHT + low) - 1;
        });
    }

    /** a 2-octave noise roughly -1..1 for surface patches, seeded like the terrain */
    public static double patch(int x, int z, double scale, int salt) {
        return LandformShape.fbm(x, z, scale, 2, saltFor() + salt);
    }

    private static int saltFor() {
        int seed = (int) (MiddleEarthHeightMap.getSeed() ^ (MiddleEarthHeightMap.getSeed() >>> 32));
        return seed * 31 + SALT * 1013;
    }

    /** must match the "dune_sea" entry's salt in landforms.json */
    static final int SALT = 11;
    /** must match its wind */
    public static final double WIND = 25;

    private static long mix(long z) {
        z = (z ^ (z >>> 33)) * 0xFF51AFD7ED558CCDL;
        z = (z ^ (z >>> 33)) * 0xC4CEB9FE1A85EC53L;
        return z ^ (z >>> 33);
    }

    private static double unit(double n) {
        return Math.clamp(0.5 + 0.5 * n, 0, 1);
    }

    private static double smooth(double a, double b, double v) {
        double t = Math.clamp((v - a) / (b - a), 0, 1);
        return t * t * (3 - 2 * t);
    }
}
