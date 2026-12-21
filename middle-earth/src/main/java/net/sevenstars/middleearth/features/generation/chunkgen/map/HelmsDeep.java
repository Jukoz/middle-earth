package net.sevenstars.middleearth.features.generation.chunkgen.map;

import net.minecraft.util.math.MathHelper;
import net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapConfigs;
import net.sevenstars.middleearth.features.generation.noise.SaltedSimplexNoise;

// Helm's Deep: the gorge from the Deeping-coomb to the Glittering Caves. It only lowers the ground.
// Drawn on the iteration-3 world; it stretches with the map across (ACROSS) and with the relief's mountains up (UP).
// When the relief carries the gorge, cut and eroded in the bake (helms_deep.txt beside relief.u16), only the floor is
// squared off here, below what 8-block relief cells can hold; otherwise the whole gorge is cut here.
// The Deeping-stream runs on a graded bed that only ever falls toward the Coomb, and caves keep out of the walls.
public final class HelmsDeep {
    private static final boolean BAKED = ReliefLayer.ENABLED
            && java.nio.file.Files.exists(java.nio.file.Path.of(MiddleEarthMapConfigs.MOD_DATA, "relief", "helms_deep.txt"));
    private static final float FOOT = 6; // blocks up per block out where the baked floor meets its walls
    private static final float BAKED_FLOOR_SHARE = 0.8f; // of the unwobbled half-width, so it stays inside the baked floor
    private static final float ACROSS = 1 << (MiddleEarthMapConfigs.MAP_ITERATION - 3);
    private static final float UP = ReliefLayer.ENABLED ? 1.3f : 1f; // the relief's White Mountains stand ~1.3x the map's here
    private static final float[][] LINE = scaled(new float[][]{{46790, 50228}, {46802, 50290}, {46826, 50360}, {46842, 50430}, {46850, 50492}});

    private static float[][] scaled(float[][] line) {
        for (float[] p : line) { p[0] *= ACROSS; p[1] *= ACROSS; }
        return line;
    }
    private static final float RISE = 34 * UP;
    private static final float MOUTH_HALF_WIDTH = 20 * ACROSS;
    private static final float HEAD_HALF_WIDTH = 9 * ACROSS;
    // the last stretch narrows to the cave mouth, so the gorge never opens the outer cave's roof (it starts ~17 past the end)
    private static final float END_HALF_WIDTH = 8;
    private static final float END_TAPER = 24 * ACROSS;
    private static final float WALL = 7 * UP / ACROSS; // blocks up per block out, keeping the drawn proportions
    private static final float FLARE = 0.18f;
    private static final float WOBBLE = 0.35f;
    private static final double WOBBLE_SCALE = 34 * ACROSS;
    private static final int WOBBLE_SALT = 0x2d7a91c3;
    private static final float JAG = 7 * UP;
    private static final double JAG_SCALE = 9 * ACROSS;
    private static final float FLOOR_ROUGH = 1.5f * UP;
    private static final double FLOOR_SCALE = 9 * ACROSS;
    private static final float STREAM_HALF_WIDTH = 0.9f * ACROSS;
    private static final float STREAM_MEANDER = 1.2f * ACROSS;
    private static final double STREAM_SCALE = 11 * ACROSS;
    private static final float BANK = 4; // the floor is level this far either side of the stream, so it cannot spill
    private static final float REACH = MOUTH_HALF_WIDTH * (1 + 1.5f * WOBBLE) + 320 * UP / (WALL * 0.3f);
    private static final int CAVE_SKIN = 12; // caves keep this far back from the gorge's open air
    private static final int CAVE_FLOOR_SKIN = 8; // and this far under it

    private static final float LENGTH;
    private static final float[] START = new float[LINE.length]; // distance along the line per point
    private static final int MIN_X, MAX_X, MIN_Z, MAX_Z;

    static {
        float total = 0;
        for (int i = 1; i < LINE.length; i++) {
            total += (float) Math.hypot(LINE[i][0] - LINE[i - 1][0], LINE[i][1] - LINE[i - 1][1]);
            START[i] = total;
        }
        LENGTH = total;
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

    // the ground at the mouth before the gorge
    private static final PerSeedHeight MOUTH_GROUND = new PerSeedHeight(() -> MiddleEarthHeightMap.getRaisedHeight((int) LINE[0][0], (int) LINE[0][1]));

    private record Bed(long seed, float[] level) {
    }

    private static volatile Bed bed;

    private HelmsDeep() {
    }

    public static boolean stream(int x, int z) {
        if (outside(x, z)) return false;
        float[] near = nearest(x, z);
        return Math.abs(near[2] - meander(near[1])) < STREAM_HALF_WIDTH;
    }

    private static boolean outside(int x, int z) {
        return x < MIN_X || x > MAX_X || z < MIN_Z || z > MAX_Z;
    }

    public static boolean nearChunk(int startX, int startZ) {
        return startX + 15 >= MIN_X && startX <= MAX_X && startZ + 15 >= MIN_Z && startZ <= MAX_Z;
    }

    private static float meander(float along) {
        return STREAM_MEANDER * (float) SaltedSimplexNoise.noise(along / STREAM_SCALE, 0.5, WOBBLE_SALT + 4);
    }

    // {distance to the line, distance along it, signed distance, nearest x, nearest z}
    private static float[] nearest(int x, int z) {
        float best = Float.MAX_VALUE;
        float along = 0;
        float side = 0;
        float px = 0, pz = 0;
        for (int i = 1; i < LINE.length; i++) {
            float ax = LINE[i - 1][0], az = LINE[i - 1][1];
            float sx = LINE[i][0] - ax, sz = LINE[i][1] - az;
            float span = sx * sx + sz * sz;
            float t = MathHelper.clamp(((x - ax) * sx + (z - az) * sz) / span, 0f, 1f);
            float d = (float) Math.hypot(x - (ax + sx * t), z - (az + sz * t));
            if (d < best) {
                best = d;
                along = START[i - 1] + t * (START[i] - START[i - 1]);
                side = Math.signum((x - ax) * sz - (z - az) * sx) * d;
                px = ax + sx * t;
                pz = az + sz * t;
            }
        }
        return new float[]{best, along, side, px, pz};
    }

    // the baked floor under the line: the lowest relief round its point, as the cells blur a narrow floor upward
    private static float bakedFloor(float px, float pz) {
        int x = (int) px, z = (int) pz;
        float low = ReliefLayer.height(x, z);
        for (int d = -4; d <= 4; d += 4) {
            low = Math.min(low, ReliefLayer.height(x + d, z - 4));
            low = Math.min(low, ReliefLayer.height(x + d, z + 4));
        }
        return Math.min(low, Math.min(ReliefLayer.height(x - 4, z), ReliefLayer.height(x + 4, z)));
    }

    static float carve(int x, int z, float height) {
        if (outside(x, z)) return height;
        float[] near = nearest(x, z);
        float ground = gorge(x, z, height, near);
        return Math.abs(near[2] - meander(near[1])) < STREAM_HALF_WIDTH ? Math.min(ground, bedAt(near[1])) : ground;
    }

    private static float gorge(int x, int z, float height, float[] near) {
        float best = near[0];
        float along = near[1];
        float share = along / LENGTH;
        if (BAKED) {
            float half = BAKED_FLOOR_SHARE * MathHelper.lerp(MathHelper.clamp((LENGTH - along) / END_TAPER, 0f, 1f),
                    END_HALF_WIDTH, MathHelper.lerp(share, MOUTH_HALF_WIDTH, HEAD_HALF_WIDTH));
            if (best - half > 8) return height; // past the foot the baked walls stand as they are
            return Math.min(height, bakedFloor(near[3], near[4]) + Math.max(0, best - half) * FOOT);
        }
        float wobble = 1 + WOBBLE * (float) (SaltedSimplexNoise.noise(x / WOBBLE_SCALE, z / WOBBLE_SCALE, WOBBLE_SALT)
                + 0.5 * SaltedSimplexNoise.noise(x / (WOBBLE_SCALE / 2.5), z / (WOBBLE_SCALE / 2.5), WOBBLE_SALT + 2));
        float halfWidth = MathHelper.lerp(MathHelper.clamp((LENGTH - along) / END_TAPER, 0f, 1f),
                END_HALF_WIDTH, MathHelper.lerp(share, MOUTH_HALF_WIDTH, HEAD_HALF_WIDTH) * wobble);
        // the floor's roughness dies out toward the stream, so its banks are level
        float rough = MathHelper.clamp((Math.abs(near[2] - meander(along)) - STREAM_HALF_WIDTH - BANK) / BANK, 0f, 1f);
        float floor = MOUTH_GROUND.get() + RISE * (float) Math.pow(share, 1.3)
                + rough * FLOOR_ROUGH * (float) SaltedSimplexNoise.noise(x / FLOOR_SCALE, z / FLOOR_SCALE, WOBBLE_SALT + 1);
        float steep = WALL * MathHelper.clamp(share / FLARE, 0.3f, 1f);
        float out = Math.max(0, best - halfWidth);
        float jag = JAG * (float) SaltedSimplexNoise.noise(x / JAG_SCALE, z / JAG_SCALE, WOBBLE_SALT + 3) * Math.min(1, out / (4 * ACROSS));
        return Math.min(height, floor + out * steep + jag);
    }

    // The stream's bed, a whole block per step along the line: the ground under its course, then from the cave mouth
    // down to the Coomb never higher than just upstream, so it notches through any rise and only ever falls.
    private static float bedAt(float along) {
        long seed = MiddleEarthHeightMap.getSeed();
        Bed known = bed;
        if (known == null || known.seed != seed) {
            int n = (int) LENGTH + 1;
            float[] level = new float[n];
            for (int i = 0; i < n; i++) {
                float[] p = pointAt(i);
                int x = Math.round(p[0]), z = Math.round(p[1]);
                level[i] = (float) Math.floor(gorge(x, z, MiddleEarthHeightMap.getRaisedHeight(x, z), nearest(x, z)));
            }
            for (int i = n - 2; i >= 0; i--) level[i] = Math.min(level[i], level[i + 1]);
            bed = known = new Bed(seed, level);
        }
        return known.level[MathHelper.clamp(Math.round(along), 0, known.level.length - 1)];
    }

    // the stream's course at a distance along the line
    private static float[] pointAt(float along) {
        int i = 1;
        while (i < LINE.length - 1 && START[i] < along) i++;
        float sx = LINE[i][0] - LINE[i - 1][0], sz = LINE[i][1] - LINE[i - 1][1];
        float span = START[i] - START[i - 1];
        float t = MathHelper.clamp((along - START[i - 1]) / span, 0f, 1f);
        float m = meander(along) / span;
        return new float[]{LINE[i - 1][0] + sx * t + sz * m, LINE[i - 1][1] + sz * t - sx * m};
    }

    // Caves keep out of the gorge's walls and floor: in this column none opens at or above the returned y, which is
    // the lowest ground within CAVE_SKIN blocks toward the gorge, less CAVE_FLOOR_SKIN. MAX_VALUE where there is none.
    public static int caveCeiling(int x, int z) {
        if (outside(x, z)) return Integer.MAX_VALUE;
        float[] near = nearest(x, z);
        float best = near[0];
        if (best > REACH) return Integer.MAX_VALUE;
        float own = MiddleEarthHeightMap.getHeight(x, z);
        float low = own;
        for (int s = 4; s <= CAVE_SKIN && s - 4 < best; s += 4) {
            float t = Math.min(s, best) / Math.max(best, 1e-3f);
            low = Math.min(low, MiddleEarthHeightMap.getHeight(Math.round(x + (near[3] - x) * t), Math.round(z + (near[4] - z) * t)));
        }
        if (low > own - 3 && best > MOUTH_HALF_WIDTH * 2) return Integer.MAX_VALUE; // open ground with no drop near it
        return (int) (MiddleEarthChunkGenerator.DIRT_HEIGHT + low) - CAVE_FLOOR_SKIN;
    }
}
