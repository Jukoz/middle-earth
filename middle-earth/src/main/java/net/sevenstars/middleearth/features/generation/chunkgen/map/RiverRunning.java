package net.sevenstars.middleearth.features.generation.chunkgen.map;

import net.minecraft.util.math.MathHelper;
import net.sevenstars.middleearth.features.generation.noise.SaltedSimplexNoise;

// The River Running from Erebor's Front Gate to the Long Lake, on the map's own river course. Its bed (y, third value)
// only ever falls, so it runs as a real stream down to the lake's level; the ground is only ever lowered round it.
public final class RiverRunning {
    private static final float[][] LINE = {
            {64864, 23166, 182.9f},
            {64874, 23178, 182.5f},
            {64884, 23190, 182.5f},
            {64894, 23202, 181.9f},
            {64906, 23214, 180.7f},
            {64918, 23226, 179.3f},
            {64916, 23238, 178.0f},
            {64916, 23250, 176.6f},
            {64920, 23262, 175.6f},
            {64922, 23274, 174.5f},
            {64924, 23286, 172.7f},
            {64926, 23298, 170.9f},
            {64928, 23310, 169.1f},
            {64926, 23322, 167.3f},
            {64920, 23334, 165.5f},
            {64914, 23346, 163.7f},
            {64894, 23358, 161.9f},
            {64882, 23370, 160.1f},
            {64854, 23382, 157.4f},
            {64828, 23394, 155.8f},
            {64808, 23406, 154.7f},
            {64774, 23418, 153.0f},
            {64754, 23430, 152.1f},
            {64718, 23442, 149.1f},
            {64706, 23454, 146.3f},
            {64684, 23466, 145.5f},
            {64626, 23478, 145.4f},
            {64612, 23490, 144.4f},
            {64576, 23502, 142.6f},
            {64566, 23514, 140.8f},
            {64558, 23526, 139.0f},
            {64536, 23538, 137.2f},
            {64528, 23550, 135.4f},
            {64522, 23562, 133.6f},
            {64512, 23574, 131.8f},
            {64502, 23586, 130.0f},
            {64490, 23598, 128.2f},
            {64480, 23610, 126.4f},
            {64478, 23622, 124.6f},
            {64476, 23634, 122.8f},
            {64478, 23646, 121.0f},
            {64478, 23658, 119.2f},
            {64478, 23670, 117.4f},
            {64474, 23682, 115.6f},
            {64470, 23694, 113.8f},
            {64466, 23706, 111.8f},
            {64464, 23718, 109.9f},
            {64456, 23730, 108.1f},
            {64448, 23742, 106.3f},
            {64446, 23754, 104.5f},
            {64444, 23766, 102.7f},
            {64446, 23778, 100.9f},
            {64448, 23790, 99.3f},
            {64446, 23802, 97.7f},
            {64446, 23814, 96.1f},
            {64444, 23826, 94.8f},
            {64446, 23838, 93.7f},
            {64446, 23850, 92.7f},
            {64446, 23862, 91.7f},
            {64444, 23874, 90.8f},
            {64444, 23886, 89.8f},
            {64448, 23898, 88.9f},
            {64454, 23910, 88.1f},
            {64460, 23922, 87.4f},
            {64466, 23934, 86.7f},
            {64470, 23946, 86.1f},
            {64474, 23958, 85.4f},
            {64474, 23970, 84.9f},
            {64474, 23982, 84.2f},
            {64474, 23994, 83.5f},
            {64476, 24006, 82.8f},
            {64478, 24018, 82.3f},
            {64476, 24030, 81.9f},
            {64476, 24042, 81.5f},
            {64476, 24054, 81.2f},
            {64478, 24066, 80.9f},
            {64488, 24078, 80.6f},
            {64496, 24090, 80.2f},
            {64502, 24102, 79.8f},
            {64504, 24114, 79.4f},
            {64506, 24126, 78.8f},
            {64524, 24138, 78.3f},
            {64536, 24150, 77.9f},
            {64540, 24162, 77.4f},
            {64540, 24174, 76.8f},
            {64540, 24186, 76.2f},
            {64536, 24198, 75.7f},
            {64530, 24210, 75.1f},
            {64526, 24222, 74.5f},
            {64524, 24234, 74.0f},
            {64522, 24246, 73.5f},
            {64520, 24258, 73.1f},
            {64490, 24270, 72.0f},
            {64488, 24282, 70.2f},
            {64484, 24294, 68.4f},
            {64478, 24306, 66.6f},
            {64478, 24318, 64.8f}
    };
    private static final float HALF_WIDTH = 2.4f;
    private static final float WOBBLE = 0.8f;
    private static final int SALT = 0x51a7e3b1;
    private static final float BANK = 0.55f;   // rise per block for the first few blocks out of the water
    private static final float SIDE = 1.1f;    // then the valley side
    private static final float BANK_WIDTH = 5;
    private static final float REACH = 160;
    private static final int MIN_X, MAX_X, MIN_Z, MAX_Z;

    static {
        float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, minZ = Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;
        for (float[] p : LINE) {
            minX = Math.min(minX, p[0]);
            maxX = Math.max(maxX, p[0]);
            minZ = Math.min(minZ, p[1]);
            maxZ = Math.max(maxZ, p[1]);
        }
        MIN_X = (int) (minX - REACH);
        MAX_X = (int) (maxX + REACH);
        MIN_Z = (int) (minZ - REACH);
        MAX_Z = (int) (maxZ + REACH);
    }

    private RiverRunning() {
    }

    public static boolean inArea(int x, int z) {
        return x >= MIN_X && x <= MAX_X && z >= MIN_Z && z <= MAX_Z;
    }

    public static boolean stream(int x, int z) {
        if (x < MIN_X || x > MAX_X || z < MIN_Z || z > MAX_Z) return false;
        float[] near = nearest(x, z);
        return near[0] < halfWidth(x, z);
    }

    // lowers the ground to the stream's bed in its channel and eases the banks up from it
    static float carve(int x, int z, float height) {
        if (x < MIN_X || x > MAX_X || z < MIN_Z || z > MAX_Z) return height;
        float[] near = nearest(x, z);
        // behind the Front Gate the mountain is left whole: the stream comes out of the gate
        if (near[2] > 0 && near[0] > BANK_WIDTH) return height;
        float out = Math.max(0, near[0] - halfWidth(x, z));
        float bed = near[1] - 66;
        float bank = bed + 1 + Math.min(out, BANK_WIDTH) * BANK + Math.max(0, out - BANK_WIDTH) * SIDE;
        return Math.min(height, out == 0 ? bed : bank);
    }

    private static float halfWidth(int x, int z) {
        return HALF_WIDTH + WOBBLE * (float) SaltedSimplexNoise.noise(x / 23.0, z / 23.0, SALT);
    }

    // {distance to the line, bed y there, 1 if nearest the gate end from behind}
    private static float[] nearest(int x, int z) {
        float best = Float.MAX_VALUE, bed = 0, behind = 0;
        for (int i = 1; i < LINE.length; i++) {
            float ax = LINE[i - 1][0], az = LINE[i - 1][1];
            float sx = LINE[i][0] - ax, sz = LINE[i][1] - az;
            float span = Math.max(1e-3f, sx * sx + sz * sz);
            float t = MathHelper.clamp(((x - ax) * sx + (z - az) * sz) / span, 0f, 1f);
            float d = (float) Math.hypot(x - (ax + sx * t), z - (az + sz * t));
            if (d < best) {
                best = d;
                bed = MathHelper.lerp(t, LINE[i - 1][2], LINE[i][2]);
                behind = i == 1 && t == 0 ? 1 : 0;
            }
        }
        return new float[]{best, (float) Math.floor(bed), behind};
    }
}
