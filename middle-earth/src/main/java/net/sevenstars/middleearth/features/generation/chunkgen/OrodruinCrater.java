package net.sevenstars.middleearth.features.generation.chunkgen;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.SnowBlock;
import net.sevenstars.middleearth.block.registration.BlockRegistryME;
import net.sevenstars.middleearth.features.generation.caves.BlockBuffer;
import net.sevenstars.middleearth.features.generation.chunkgen.map.ReliefLayer;

import java.util.ArrayList;
import java.util.List;

/**
 * Orodruin: the crater inside the mountain and the dressing of its outer cone. The relief holds the cone with its mouth
 * capped at the rim; everything inside the mouth is carved here, block by block, as a pure function of world position
 * (a fixed-seed value-noise lattice, no world seed), so every world has the same mountain and chunks agree at their
 * edges whatever order they are made in.
 * <p>
 * Inside, by absolute height: sheer walls under the lip (y 600-470, radius 42-46), rough cave-like cliffs in uneven
 * undercut bands broken by big crags (470-215, 46-64), then the domed hall of the Crack of Doom over a lava lake (top
 * y 100, floor y 66) with spires, mounds and buttresses rising from it, so the lava lies in sealed channels and pools.
 * A ledge on a jagged pillar and arch juts over the fire from the east wall, and one rough cave stair climbs from it to
 * the road's low landing on the east flank. Magma veins and blackstone dress the faces.
 * <p>
 * Outside: blackstone and basalt on the upper cone with magma in the floors of its gullies, pale ash over the skirt with
 * dark gravel in the gullies, and a few small sealed lava pools in hollows of the upper cone.
 */
public final class OrodruinCrater {
    public static final int ROCK = 0, AIR = 1, LAVA = 2, MAGMA = 3, BLACKSTONE = 4, BRINK = 5;

    // the axis, in double precision so the carver and its reference agree to the block
    static final double CX = 2131.5 * MiddleEarthChunkGenerator.mapMultiplier;
    static final double CZ = 1715.2 * MiddleEarthChunkGenerator.mapMultiplier;
    public static final double RIM = 600, MOUTH = 42;
    static final double LAVA_Y = MiddleEarthChunkGenerator.MOUNT_DOOM_LAVA_TOP, FLOOR = 66;
    static final double A_BOT = 470, B_BOT = 215, HALL_TOP = 150, HALL_R = 105, LAKE_R = 92;
    static final double BAND = 22, BAND_STEP = 7;
    static final double SPUR_TOP = 140, SPUR_THICK = 4, SPUR_FROM = HALL_R + 4, SPUR_TO = 50;
    static final double PILLAR_X = 68, PILLAR_Z = 0, PILLAR_R = 13;
    static final double ARCH_FROM = 81, ARCH_TO = 107, ARCH_CROWN = 24;
    // the road's low landing, where the cave stair opens; the stair's centre line as offsets from the axis and floor y
    static final double LANDING_X = 136960.9, LANDING_Z = 109772.1, LANDING_Y = 220;
    static final double[][] STAIR = {{LANDING_X - CX - 22, LANDING_Z - CZ, LANDING_Y}, {391.3, -83.2, 192.0}, {120.0, 0.0, SPUR_TOP}, {96.0, 0.0, SPUR_TOP}};
    static final double STAIR_W = 2.6, STAIR_H = 6;

    // furthest the void can reach at a height (the noise is bounded by 1), and the carved block range
    private static final double REACH_A = 48.5, REACH_B = 77, REACH_C = 116;
    private static final int Y_LOW = 60, Y_HIGH = 603;
    // the caves keep out of the cone's heart and a sleeve round the stair
    private static final double GUARD_R = 330, GUARD_Y = 60, SLEEVE = 12;
    private static final double STAIR_REACH = STAIR_W + 1.5;

    private static final double[][] CRAGS = crags(), SPIRES = spires(), BUTTRESSES = buttresses();

    private OrodruinCrater() {
    }

    // NOISE

    static double hash(long ix, long iy, long iz, long seed) {
        long h = (ix * 374761393L + iy * 668265263L + iz * 2147483647L + seed * 144665L) & 0xFFFFFFFFL;
        h = ((h ^ (h >>> 13)) * 1274126177L) & 0xFFFFFFFFL;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 32767.5 - 1.0;
    }

    // smooth value noise in about -1..1
    static double vnoise(double x, double y, double z, double wave, int seed) {
        double fx = x / wave, fy = y / wave, fz = z / wave;
        double flx = Math.floor(fx), fly = Math.floor(fy), flz = Math.floor(fz);
        long ix = (long) flx, iy = (long) fly, iz = (long) flz;
        double tx = fx - flx, ty = fy - fly, tz = fz - flz;
        double sx = tx * tx * (3 - 2 * tx), sy = ty * ty * (3 - 2 * ty), sz = tz * tz * (3 - 2 * tz);
        double out = 0;
        for (int dx = 0; dx <= 1; dx++) {
            for (int dy = 0; dy <= 1; dy++) {
                for (int dz = 0; dz <= 1; dz++) {
                    double w = (dx == 1 ? sx : 1 - sx) * (dy == 1 ? sy : 1 - sy) * (dz == 1 ? sz : 1 - sz);
                    out = out + w * hash(ix + dx, iy + dy, iz + dz, seed);
                }
            }
        }
        return out;
    }

    static double smooth(double e0, double e1, double v) {
        double t = Math.min(Math.max((v - e0) / (e1 - e0), 0), 1);
        return t * t * (3 - 2 * t);
    }

    private static double clip01(double v) {
        return Math.min(Math.max(v, 0), 1);
    }

    // a fixed number in [0, 1) for feature i, field k: the feature lists are the same in every world
    private static double u(int i, int k, int seed) {
        return (hash(i, k, 0, seed) + 1.0) / 2.0001;
    }

    // the angle between two bearings, -pi..pi
    private static double wrap(double a) {
        return Math.atan2(Math.sin(a), Math.cos(a));
    }

    // FEATURE LISTS

    // big shelves in the shaft: bearing, height, reach, half-width (radians), thickness
    private static double[][] crags() {
        List<double[]> out = new ArrayList<>();
        for (int i = 0; i < 60 && out.size() < 38; i++) {
            double y = 236 + 222 * u(i, 1, 40);
            double bearing = 2 * Math.PI * u(i, 0, 40);
            boolean clash = false;
            for (double[] c : out) clash |= Math.abs(y - c[1]) < 12 && Math.abs(wrap(bearing - c[0])) < 0.7;
            if (clash) continue;
            out.add(new double[]{bearing, y, 10 + 20 * Math.pow(u(i, 2, 40), 0.7), Math.toRadians(14 + 30 * u(i, 3, 40)), 5 + 8 * u(i, 4, 40)});
        }
        return out.toArray(new double[0][]);
    }

    // pillars and mounds rising out of the lava: x/z offset from the axis, base radius, top y, taper exponent
    private static double[][] spires() {
        List<double[]> out = new ArrayList<>();
        for (int i = 0; i < 400 && out.size() < 72; i++) {
            double a = 2 * Math.PI * u(i, 0, 41), rr = (LAKE_R - 6) * Math.sqrt(u(i, 1, 41));
            double px = Math.cos(a) * rr, pz = -Math.sin(a) * rr;
            double rb, top, k;
            if (u(i, 2, 41) < 0.5) {
                boolean needle = u(i, 6, 41) < 0.35;
                rb = needle ? 3 + 3 * u(i, 3, 41) : 6 + 9 * u(i, 3, 41);
                top = 112 + 58 * Math.pow(u(i, 4, 41), 0.8);
                k = needle ? 0.8 + 0.5 * u(i, 5, 41) : 0.3 + 0.4 * u(i, 5, 41);
            } else {
                rb = 6 + 11 * u(i, 3, 41);
                top = 101 + 10 * u(i, 4, 41);
                k = 0.35 + 0.3 * u(i, 5, 41);
            }
            // the air under the ledge and the view off its tip stay open
            if (px > 40 && Math.abs(pz) < 12) top = Math.min(top, 127.0);
            if (-25 < px && px <= 40 && Math.abs(pz) < 10 + 0.3 * (40 - px)) top = Math.min(top, 108.0);
            boolean clash = false;
            for (double[] q : out) clash |= Math.hypot(px - q[0], pz - q[1]) < 0.75 * (rb + q[2]) + 3;
            if (clash) continue;
            out.add(new double[]{px, pz, rb, top, k});
        }
        return out.toArray(new double[0][]);
    }

    // ribs from the hall walls into the lava: bearing, reach, half-width (radians), top y
    private static double[][] buttresses() {
        double[][] out = new double[11][];
        for (int i = 0; i < 11; i++) {
            out[i] = new double[]{2 * Math.PI * (i + 0.6 * u(i, 0, 42)) / 11, 8 + 13 * u(i, 1, 42), Math.toRadians(5 + 8 * u(i, 2, 42)), 112 + 60 * u(i, 3, 42)};
        }
        return out;
    }

    // THE CRATER

    /** the void's radius at height y on bearing th (radians, east 0, north +pi/2) */
    static double wallRadius(double y, double th, double x, double z) {
        boolean blend = Math.abs(y - A_BOT) < 8;
        double a = 0, b = 0;
        if (y > A_BOT || blend) a = MOUTH + 4 * smooth(RIM, A_BOT, y) + 1.2 * vnoise(th * 300, y * 0.15, 0, 4, 11);
        if ((y <= A_BOT && y > B_BOT) || blend) {
            double warp = 6 * vnoise(Math.cos(th) * 60, 0, Math.sin(th) * 60, 25, 12);
            double phase = ((A_BOT - y + warp) / BAND) % 1.0;
            if (phase < 0) phase += 1.0;
            double mean = 46 + 18 * smooth(A_BOT, B_BOT, y);
            double rough = 6.0 * vnoise(x, y, z, 11, 13) + 3.0 * vnoise(x, y, z, 5, 14);
            b = mean + BAND_STEP * (phase - 0.5) + rough;
        }
        if (blend) {
            double s = smooth(A_BOT - 8, A_BOT + 8, y);
            return a * s + b * (1 - s);
        }
        if (y > A_BOT) return a;
        if (y > B_BOT) return b;
        double dome = 64 + (HALL_R - 64) * Math.sqrt(clip01(smooth(B_BOT, HALL_TOP, y)));
        return dome + 7 * vnoise(x, y, z, 14, 15) + 3 * vnoise(x, y, z, 6, 16);
    }

    private static double reach(double y) {
        return y > A_BOT + 8 ? REACH_A : y > B_BOT ? REACH_B : REACH_C;
    }

    /** rock added back into the void: crags in the shaft, spires, mounds and buttresses in the hall */
    static boolean feature(double x, double y, double z, double r, double th, double wall) {
        if (y > 225 && y < 470) {
            for (int j = 0; j < CRAGS.length; j++) {
                double[] c = CRAGS[j];
                double hw = c[3], thick = c[4];
                double dth = Math.abs(wrap(th - c[0]));
                if (dth >= hw || Math.abs(y - c[1]) >= thick + 40 || r >= wall + 1) continue;
                double f = Math.sqrt(clip01(1 - (dth / hw) * (dth / hw)));
                double rch = c[2] * f * (0.7 + 0.45 * (vnoise(x, 0, z, 6, 50 + j) + 1) / 2);
                double q = clip01((wall - r) / Math.max(rch, 1e-3));
                double top = c[1] + 2.0 * vnoise(x, 0, z, 9, 80 + j) - 2.5 * (dth / hw) - 1.5 * q;
                double bot = top - thick * (1 - 0.55 * q) - 8 * Math.abs(vnoise(x, 0, z, 3.5, 110 + j)) * q;
                boolean shelf = r > wall - rch && y <= top && y >= bot;
                boolean rib = r > wall - rch * 0.35 * (1 - clip01((bot - y) / 30)) && y < bot && y > bot - 30;
                if (shelf || rib) return true;
            }
        }
        if (y < 216) {
            double dx = x - CX, dz = z - CZ;
            for (int j = 0; j < SPIRES.length; j++) {
                double[] s = SPIRES[j];
                double px = s[0], pz = s[1], rb = s[2], top = s[3], k = s[4];
                if (Math.abs(dx - px) >= rb * 1.6 + 3 || Math.abs(dz - pz) >= rb * 1.6 + 3 || y >= top + 2) continue;
                double d = Math.hypot(dx - px, dz - pz);
                // full width at the lava's surface, tapering to the top, flaring a little under the lava
                double prof = y >= LAVA_Y ? Math.pow(clip01((top - y) / Math.max(top - LAVA_Y, 1.0)), k) : 1 + 0.3 * (LAVA_Y - y) / (LAVA_Y - FLOOR);
                double rad = rb * prof * (1 + 0.28 * vnoise(x, y, z, 4, 140 + j)) + 1.3 * vnoise(x, y, z, 2.5, 190 + j);
                if (d < rad) return true;
            }
            for (int j = 0; j < BUTTRESSES.length; j++) {
                double[] b = BUTTRESSES[j];
                double hw = b[2], top = b[3];
                double dth = Math.abs(wrap(th - b[0]));
                if (dth >= hw * 1.5 || y >= top || r >= wall + 1) continue;
                double f = Math.sqrt(clip01(1 - (dth / hw) * (dth / hw)));
                double rch = b[1] * f * Math.pow(clip01((top - y) / (top - FLOOR)), 0.8) * (1 + 0.3 * vnoise(x, y, z, 5, 230 + j));
                if (r > wall - rch) return true;
            }
        }
        return false;
    }

    /** the cave stair: inside its rough bore, the floor stepping down a block at a time along its centre line */
    static boolean stair(double x, double y, double z) {
        double dx = x - CX, dz = z - CZ;
        double hw = Double.NaN, wobble = 0;
        for (int s = 0; s + 1 < STAIR.length; s++) {
            double ax = STAIR[s][0], az = STAIR[s][1], ay = STAIR[s][2];
            double bx = STAIR[s + 1][0], bz = STAIR[s + 1][1], by = STAIR[s + 1][2];
            double vx = bx - ax, vz = bz - az, l2 = vx * vx + vz * vz;
            double t = clip01(((dx - ax) * vx + (dz - az) * vz) / l2);
            double perp = Math.hypot(dx - (ax + vx * t), dz - (az + vz * t));
            if (perp >= STAIR_REACH + 1.5) continue;
            double floor = Math.floor(ay + (by - ay) * t);
            if (y < floor || y >= floor + STAIR_H + 1) continue;
            if (Double.isNaN(hw)) {
                hw = STAIR_W + 0.9 * vnoise(x, y, z, 4, 60) + 0.5 * vnoise(x, y, z, 2, 61);
                wobble = 1.0 * vnoise(x, 0, z, 6, 62);
            }
            double ht = STAIR_H + wobble - 0.22 * perp * perp;
            if (perp < hw && y < floor + ht) return true;
        }
        return false;
    }

    /** the ledge and its support: walk slab, root wedge, pillar and arch web, with jagged faces */
    static boolean ledge(double x, double y, double z) {
        double dx = x - CX, dz = z - CZ;
        if (dx < PILLAR_X - 30 || dx >= SPUR_FROM + 14 || Math.abs(dz) > 40 || y <= FLOOR - 20 || y > SPUR_TOP + 1) return false;
        double jag = 1.4 * vnoise(x, y, z, 3.5, 63) + 0.8 * vnoise(x, y, z, 7, 64);
        double top = SPUR_TOP + 0.5 * vnoise(x, 0, z, 5, 21);
        double halfTop = 2.6 + 1.4 * smooth(SPUR_TO, 100, dx) + 0.5 * vnoise(x, 0, z, 6, 19);
        double flare = 0.32 * Math.max(top - y, 0);
        double half = halfTop + flare + jag;
        // the walk: thin at the tip, thickening towards the root, where a wedge runs down into the wall
        double under = top - SPUR_THICK - 4 * smooth(SPUR_TO, 78, dx) - 2.2 * Math.max(dx - 92, 0) - 2.5 * Math.abs(vnoise(x, 0, z, 3, 20));
        if (dx > SPUR_TO && Math.abs(dz) < halfTop + flare + 0.6 * jag && y <= top && y > under) return true;
        // the pillar: a broad foot in the lava, tapering up into the walk's underside
        double rad = (y <= LAVA_Y ? PILLAR_R + 0.15 * (LAVA_Y - y) : PILLAR_R - 9 * smooth(LAVA_Y, top - 8, y))
                + 2.5 * vnoise(x, y, z, 3.5, 65) + 1.2 * vnoise(x, y, z, 7, 66);
        if (Math.hypot(dx - PILLAR_X, (dz - PILLAR_Z) * 1.25) < rad && y < top - 2 && y > FLOOR) return true;
        // the web between pillar and wall, opened by a natural arch over the lava
        if (dx > PILLAR_X && Math.abs(dz) < half * 0.85 && y <= top && y > FLOOR) {
            double arch = LAVA_Y - 2 + ARCH_CROWN * Math.sin(Math.PI * clip01((dx - ARCH_FROM) / (ARCH_TO - ARCH_FROM))) + 1.5 * vnoise(x, y, z, 4, 67);
            return y > (dx < ARCH_FROM ? FLOOR : arch);
        }
        return false;
    }

    /** what the crater makes of the block centred at (x, y, z): one of ROCK (left as it is), AIR, LAVA, MAGMA, BLACKSTONE, BRINK */
    public static int classify(double x, double y, double z) {
        double dx = x - CX, dz = z - CZ;
        double r = Math.hypot(dx, dz);
        if (y > RIM + 3 || r >= reach(y) + 3) return stair(x, y, z) && !ledge(x, y, z) ? AIR : ROCK;
        double th = Math.atan2(-dz, dx);
        double wall = wallRadius(y, th, x, z);
        boolean inVoid = r < wall && y <= RIM + 2;
        boolean rock = inVoid && feature(x, y, z, r, th, wall);
        boolean open = inVoid && !rock;
        double lakeR = LAKE_R + 5 * vnoise(x, 0, z, 18, 17);
        boolean lake = open && y <= LAVA_Y && r < lakeR && y > FLOOR;
        boolean brink = open && y <= LAVA_Y + 3 + 2 * vnoise(x, 0, z, 7, 18) && r >= lakeR;
        open &= y > FLOOR && !brink;
        boolean spur = ledge(x, y, z);
        open &= !spur;
        boolean cut = stair(x, y, z) && !(spur && r < HALL_R - 6);
        if (!spur) {
            if (brink) return BRINK;
            if (lake) return LAVA;
            if (open || cut) return AIR;
        }
        return veinOrFace(x, y, z, r, wall, rock, cut);
    }

    // the rock next to the void: magma veins in patches, commoner with depth, blackstone on the faces
    private static int veinOrFace(double x, double y, double z, double r, double wall, boolean rock, boolean cut) {
        boolean near = (!cut && r < wall + 3 && y > FLOOR && y < RIM) || (rock && !cut && y >= LAVA_Y);
        if (!near) return ROCK;
        boolean vein = Math.abs(vnoise(x, y, z, 9, 22)) < 0.03 + 0.025 * smooth(B_BOT, LAVA_Y, y) && vnoise(x, y, z, 23, 24) > 0.15;
        if (vein) return MAGMA;
        if (r > wall - 0.5 || (rock && vnoise(x, y, z, 7, 23) > -0.2)) return BLACKSTONE;
        return ROCK;
    }

    // CHUNKS

    private static double stairDistance(double dx, double dz) {
        double best = Double.MAX_VALUE;
        for (int s = 0; s + 1 < STAIR.length; s++) {
            double ax = STAIR[s][0], az = STAIR[s][1], vx = STAIR[s + 1][0] - ax, vz = STAIR[s + 1][1] - az;
            double t = clip01(((dx - ax) * vx + (dz - az) * vz) / (vx * vx + vz * vz));
            best = Math.min(best, Math.hypot(dx - (ax + vx * t), dz - (az + vz * t)));
        }
        return best;
    }

    // the stair floor's height under the nearest point of its centre line
    private static double stairFloor(double dx, double dz) {
        double best = Double.MAX_VALUE, floor = 0;
        for (int s = 0; s + 1 < STAIR.length; s++) {
            double ax = STAIR[s][0], az = STAIR[s][1], vx = STAIR[s + 1][0] - ax, vz = STAIR[s + 1][1] - az;
            double t = clip01(((dx - ax) * vx + (dz - az) * vz) / (vx * vx + vz * vz));
            double d = Math.hypot(dx - (ax + vx * t), dz - (az + vz * t));
            if (d < best) {
                best = d;
                floor = STAIR[s][2] + (STAIR[s + 1][2] - STAIR[s][2]) * t;
            }
        }
        return floor;
    }

    /** whether the crater or its stair can reach into the chunk starting at (startX, startZ) */
    public static boolean touchesChunk(int startX, int startZ) {
        double nx = Math.max(startX, Math.min(CX, startX + 15)), nz = Math.max(startZ, Math.min(CZ, startZ + 15));
        if (Math.hypot(nx - CX, nz - CZ) < REACH_C + 4) return true;
        for (int i = 0; i < 4; i++) {
            if (stairDistance(startX + (i & 1) * 15 + 0.5 - CX, startZ + (i >> 1) * 15 + 0.5 - CZ) < STAIR_REACH + 1.5 + 12) return true;
        }
        return stairDistance(startX + 8 - CX, startZ + 8 - CZ) < STAIR_REACH + 14;
    }

    /** whether the cave chunks near Orodruin need to ask guards() at all */
    public static boolean nearChunk(int startX, int startZ) {
        double nx = Math.max(startX, Math.min(CX, startX + 15)), nz = Math.max(startZ, Math.min(CZ, startZ + 15));
        return Math.hypot(nx - CX, nz - CZ) < GUARD_R || stairDistance(startX + 8 - CX, startZ + 8 - CZ) < 12 + SLEEVE + STAIR_REACH;
    }

    /** the cone's heart and a sleeve round the stair, where no other cave may open */
    public static boolean guards(int x, int y, int z) {
        double dx = x + 0.5 - CX, dz = z + 0.5 - CZ;
        if (y > GUARD_Y && dx * dx + dz * dz < GUARD_R * GUARD_R) return true;
        if (stairDistance(dx, dz) >= STAIR_REACH + SLEEVE) return false;
        double floor = stairFloor(dx, dz);
        return y >= floor - SLEEVE && y < floor + STAIR_H + 1 + SLEEVE;
    }

    /** whether the crater opens air at this block */
    public static boolean opens(int x, int y, int z) {
        return classify(x + 0.5, y + 0.5, z + 0.5) == AIR;
    }

    // the blocks, held apart so the shape above can be used without the block registries
    private static final class States {
        static final BlockState AIR = Blocks.AIR.getDefaultState();
        static final BlockState LAVA = Blocks.LAVA.getDefaultState();
        static final BlockState MAGMA = Blocks.MAGMA_BLOCK.getDefaultState();
        static final BlockState BLACKSTONE = Blocks.BLACKSTONE.getDefaultState();
        static final BlockState BRINK = Blocks.BASALT.getDefaultState();
        static final BlockState EMBERS = BlockRegistryME.EMBERS.getDefaultState();
    }

    /** carves the crater and the stair into the chunk; the only place lava goes into the crater */
    public static void carve(BlockBuffer out, int startX, int startZ) {
        int span = Y_HIGH - Y_LOW + 1;
        int[] column = new int[span];
        for (int i = 0; i < 16; i++) {
            for (int k = 0; k < 16; k++) {
                int x = startX + i, z = startZ + k;
                double dx = x + 0.5 - CX, dz = z + 0.5 - CZ;
                boolean inner = Math.hypot(dx, dz) < REACH_C + 3;
                if (!inner && stairDistance(dx, dz) >= STAIR_REACH + 1.5) continue;
                for (int y = Y_LOW; y <= Y_HIGH; y++) column[y - Y_LOW] = classify(x + 0.5, y + 0.5, z + 0.5);
                for (int y = Y_LOW; y <= Y_HIGH; y++) {
                    int c = column[y - Y_LOW];
                    if (c == ROCK) continue;
                    BlockState state = switch (c) {
                        case AIR -> States.AIR;
                        case LAVA -> States.LAVA;
                        case MAGMA -> States.MAGMA;
                        case BLACKSTONE -> States.BLACKSTONE;
                        // embers smoulder on the brink's open top
                        default -> y < Y_HIGH && column[y + 1 - Y_LOW] == AIR ? States.EMBERS : States.BRINK;
                    };
                    out.put(x, y, z, state);
                }
            }
        }
    }

    // THE OUTER CONE

    // the cone profile's height and the collar it was pushed out by (radius = COLLAR + share * HEIGHT)
    private static final double HEIGHT = 499.4, COLLAR = 25.0;
    private static final double SKIRT_END = 1185;
    private static final double VEIN_FINE = -2.5;
    private static final int POOLS = 12;
    private static final double[][] POOL_SITES = poolSites();

    /** the ash on the skirt: the block where it lies thick, and its layer where it dusts the ground */
    public static final class SkirtAsh {
        public static final BlockState BLOCK = BlockRegistryME.PALE_ASH.getDefaultState();
        public static final BlockState LAYER = BlockRegistryME.PALE_ASH_LAYER.getDefaultState();

        private SkirtAsh() {
        }
    }

    /** the cone's ground at a column: top and soil blocks, pale ash layers to lay on top (0-3), and a sealed pool's level */
    public record Skin(Block top, Block under, int layers, int poolLevel) {
    }

    /** the runtime detail noise fades out over Orodruin's cone: 0 on it, 1 beyond */
    public static double detailScale(int x, int z) {
        return smooth(SKIRT_END, SKIRT_END + 200, Math.hypot(x + 0.5 - CX, z + 0.5 - CZ));
    }

    private static double ground(int x, int z) {
        return MiddleEarthChunkGenerator.DIRT_HEIGHT + ReliefLayer.height(x, z);
    }

    // how far a column lies below the ground round it: negative in gully floors, positive on fans and spurs
    private static double fine(int x, int z, double here) {
        double sum = 0;
        for (int a = 0; a < 8; a++) {
            double ang = a * Math.PI / 4;
            sum += ground(x + (int) Math.round(Math.cos(ang) * 40), z + (int) Math.round(Math.sin(ang) * 40));
        }
        return here - sum / 8;
    }

    private static double[][] poolSites() {
        double[][] out = new double[POOLS][];
        for (int i = 0; i < POOLS; i++) {
            double a = 2 * Math.PI * u(i, 0, 43), rr = 90 + 210 * u(i, 1, 43);
            out[i] = new double[]{CX + Math.cos(a) * rr, CZ - Math.sin(a) * rr, 2 + 2 * u(i, 2, 43)};
        }
        return out;
    }

    // a pool's level: a block under the lowest ground on a ring just outside it, NaN where the ground there is no hollow
    private static int poolLevel(double[] site) {
        double low = Double.MAX_VALUE;
        for (int a = 0; a < 12; a++) {
            double ang = a * Math.PI / 6;
            low = Math.min(low, ground((int) Math.floor(site[0] + Math.cos(ang) * (site[2] + 2)), (int) Math.floor(site[1] + Math.sin(ang) * (site[2] + 2))));
        }
        int level = (int) Math.floor(low) - 1;
        return (int) ground((int) Math.floor(site[0]), (int) Math.floor(site[1])) < level ? level : Integer.MIN_VALUE;
    }

    private static int poolAt(int x, int z) {
        for (double[] site : POOL_SITES) {
            if (Math.hypot(x + 0.5 - site[0], z + 0.5 - site[1]) < site[2]) {
                int level = poolLevel(site);
                if (level != Integer.MIN_VALUE) return level;
            }
        }
        return Integer.MIN_VALUE;
    }

    /** the cone's own ground for a column, or null off the cone (or with no relief to stand on) */
    public static Skin skin(int x, int z, int surfaceY, float slope) {
        if (!ReliefLayer.ENABLED) return null;
        double r = Math.hypot(x + 0.5 - CX, z + 0.5 - CZ);
        if (r >= SKIRT_END || r < MOUTH) return null;
        double rn = Math.max(r - COLLAR, 0) / HEIGHT;
        double mottle = 0.18 * vnoise(x, 0, z, 23, 300) + 0.08 * vnoise(x, 0, z, 7, 301);
        // the skirt's foot: the pale ash thins out over the plain
        if (rn + mottle > 2.05) return null;
        double fine = fine(x, z, ground(x, z));
        boolean dark = 1 - smooth(0.3, 0.5, rn) + mottle > 0.5;
        if (dark) {
            if (rn > 0.03 && rn < 0.33 && fine < VEIN_FINE && slope < 40 && vnoise(x, 0, z, 9, 302) > 0.1) return new Skin(Blocks.MAGMA_BLOCK, Blocks.BLACKSTONE, 0, Integer.MIN_VALUE);
            int pool = rn < 0.6 ? poolAt(x, z) : Integer.MIN_VALUE;
            if (pool != Integer.MIN_VALUE) return new Skin(Blocks.BLACKSTONE, Blocks.BLACKSTONE, 0, pool);
            if (fine < VEIN_FINE + 0.7) return new Skin(Blocks.BLACKSTONE, Blocks.BLACKSTONE, 0, Integer.MIN_VALUE);
            if (slope < 25) return new Skin(Blocks.SMOOTH_BASALT, Blocks.BASALT, 0, Integer.MIN_VALUE);
            Block rock = vnoise(x, surfaceY, z, 6, 303) > 0 ? Blocks.BLACKSTONE : Blocks.BASALT;
            return new Skin(rock, Blocks.BLACKSTONE, 0, Integer.MIN_VALUE);
        }
        if (fine < VEIN_FINE) return new Skin(BlockRegistryME.ASHEN_GRAVEL, BlockRegistryME.ASHEN_GRAVEL, 0, Integer.MIN_VALUE);
        if (slope > 45) return new Skin(vnoise(x, surfaceY, z, 8, 304) > 0 ? Blocks.TUFF : Blocks.BASALT, Blocks.TUFF, 0, Integer.MIN_VALUE);
        Block ash = SkirtAsh.BLOCK.getBlock();
        if (fine > 1.0 && slope < 25) return new Skin(ash, ash, 0, Integer.MIN_VALUE);
        double dust = vnoise(x, 0, z, 5, 305);
        if (slope < 30) return new Skin(ash, BlockRegistryME.ASH_BLOCK, slope < 15 ? (dust > 0.3 ? 3 : dust > -0.2 ? 2 : 1) : dust > 0 ? 1 : 0, Integer.MIN_VALUE);
        return new Skin(BlockRegistryME.ASH_BLOCK, BlockRegistryME.ASH_BLOCK, dust > 0 ? 1 : 0, Integer.MIN_VALUE);
    }

    /** what lies on top of the cone's ground: the ash layers, or a sealed pool of lava (magma where it could spill) */
    public static void dress(BlockBuffer out, int x, int z, int surfaceY, Skin skin) {
        if (skin.poolLevel() != Integer.MIN_VALUE) {
            for (int y = surfaceY + 1; y <= skin.poolLevel(); y++) {
                boolean sealed = true;
                for (int d = 0; d < 4 && sealed; d++) {
                    int nx = x + (d == 0 ? 1 : d == 1 ? -1 : 0), nz = z + (d == 2 ? 1 : d == 3 ? -1 : 0);
                    sealed = (int) ground(nx, nz) >= y || poolAt(nx, nz) >= y;
                }
                out.put(x, y, z, sealed ? States.LAVA : States.MAGMA);
            }
            return;
        }
        if (skin.layers() > 0) out.put(x, surfaceY + 1, z, SkirtAsh.LAYER.with(SnowBlock.LAYERS, skin.layers()));
    }
}
