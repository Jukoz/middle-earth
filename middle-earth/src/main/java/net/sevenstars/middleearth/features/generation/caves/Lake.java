package net.sevenstars.middleearth.features.generation.caves;

import net.sevenstars.middleearth.features.generation.noise.SimplexNoise;
import net.minecraft.util.math.MathHelper;

import static net.sevenstars.middleearth.features.generation.caves.MistyCaves.mix;
import static net.sevenstars.middleearth.features.generation.caves.MistyCaves.sq;

// a dark lake cavern: black still water under a high dome, an islet with a boulder, shore shelves, a ledge path round
// one wall, a stretch of low roof, and one or two rivers running down into it. Two tiers: medgon level and the deep dark.
// The dome and walls are warped like the caves around them, 2-4 rough side passages run out from the shore into the
// cave network, and each river rises in a spring chamber at the end of a dry passage, drops over a fall or two on its
// way and fans out shallow where it meets the lake
public final class Lake {
    static final float TURN = (float) (Math.PI * 2);
    static final int LAKE_CELL = 192; // multiple of 16, so a chunk sits in one cell
    static final int LAKE_EDGE = 66; // widest basin plus shell, so lakes never meet
    static final int LAKE_CHANCE = 115; // out of 256, about one lake per 8x8 chunks
    static final int LAKE_CHANCE_PEAKS = 230; // around Gundabad and Moria's three mountains
    static final float LAKE_MIN_WEIGHT = 0.95f;
    static final float LAKE_RIM_WEIGHT = 0.5f;
    static final float LAKE_WOBBLE = 0.32f;
    static final float LAKE_DOME_WOBBLE = 0.25f;
    static final int LAKE_SHELL = 5;
    static final int LAKE_ABYSS_GAP = 12; // blocks of rock kept between a lake and an abyss
    static final int MEDGON_WATER_MIN_Y = -70;
    static final int MEDGON_WATER_MAX_Y = -40;
    static final int DEEP_WATER_MIN_Y = -200;
    static final int DEEP_WATER_MAX_Y = -120;
    static final int LAKE_FLOOR_CLEARANCE = 16; // shell bottom above the deep floor, clear of the basement
    static final int LAKE_TUNNEL_MAX_Y = 75;
    static final int LAKE_TUNNEL_LENGTH = 130;
    static final int LAKE_TUNNEL_STEP = 8; // between fit checks along the tunnel
    static final float LAKE_TUNNEL_SLOPE = 0.8f; // steep enough to clear the rising floor at the edge of the deep region
    static final float LAKE_TUNNEL_RADIUS = 3.2f;
    static final int LAKE_SURFACE_CLEARANCE = 40;
    static final int LAKE_REACH = 256; // tunnel and rivers included

    static final float SHELF_INNER = 0.72f; // squared share of the radius past which the water is a shallow shelf
    static final int SHELF_DEPTH = 2;
    static final float LEDGE_INNER = 0.8f; // squared share of the radius past which the ledge path runs
    static final float LEDGE_SPAN = 0.3f; // share of the way round
    static final float LOW_SPAN = 0.22f;
    static final float LOW_ROOF = 7; // blocks over the water at the middle of the low stretch

    static final int RIVER_MAX = 2;
    static final float RIVER_HALF_WIDTH = 3;
    static final int RIVER_WATER_DEPTH = 2;
    static final float RIVER_ROOF = 5;
    static final float RIVER_SLOPE = 0.06f; // rise per block upstream, taken in one-block steps
    static final int RIVER_SHELL = 2;
    static final int RIVER_STRAIGHT = 30; // blocks off the shore before the meander sets in
    static final int RIVER_STEP = 4; // between fit checks along a river or passage, under a border wall's thickness
    static final int RIVER_FALLS = 2; // at most, each FALL_DROP blocks
    static final int FALL_DROP = 2;
    static final float FAN_LENGTH = 12; // blocks off the shore over which a river widens to double
    static final float SPRING_RADIUS = 5;
    static final float SPRING_PASSAGE = 28; // dry passage beyond the spring, toward the caves it drains

    static final float ROUGH = 0.3f; // warp of the dome and walls, as a share of the basin's squared radius
    static final float ROUGH_SCALE = 9;
    static final int OPENING_MAX = 4;
    static final float OPENING_RADIUS = 3.5f; // plus up to 2
    static final float OPENING_LENGTH = 28; // plus up to 28

    final int x;
    final int z;
    final boolean deep;
    final float rx;
    final float rz;
    final int waterTop; // highest water block
    final int depth;
    final int height;
    final float wobble;
    final int islands;
    final float[] islandX = new float[2];
    final float[] islandZ = new float[2];
    final float[] islandRadius = new float[2];
    final int boulder; // blocks the first islet's boulder stands over the water
    final int pillars;
    final float[] pillarX = new float[8];
    final float[] pillarZ = new float[8];
    final float[] pillarRadius = new float[8];
    final float[] pillarPhase = new float[8];
    final float ledgeAngle;
    final float tunnelX;
    final float tunnelY;
    final float tunnelZ;
    final float tunnelDx;
    final float tunnelDz;
    int rivers; // cut down to those that fit
    final float[] riverX = new float[RIVER_MAX];
    final float[] riverZ = new float[RIVER_MAX];
    final float[] riverDx = new float[RIVER_MAX];
    final float[] riverDz = new float[RIVER_MAX];
    final float[] riverLength = new float[RIVER_MAX];
    final float[] riverAmp = new float[RIVER_MAX];
    final float[] riverWave = new float[RIVER_MAX];
    final float[] riverPhase = new float[RIVER_MAX];
    final int[] falls = new int[RIVER_MAX];
    final float[][] fallAt = new float[RIVER_MAX][RIVER_FALLS];
    final boolean[] passage = new boolean[RIVER_MAX];
    final float[] endX = new float[RIVER_MAX]; // where each river rises
    final float[] endZ = new float[RIVER_MAX];
    final int[] springTop = new int[RIVER_MAX];
    float openReach; // from the centre, past which no side passage reaches
    int openings; // cut down to those that fit
    final float[] openX = new float[OPENING_MAX];
    final float[] openZ = new float[OPENING_MAX];
    final float[] openDx = new float[OPENING_MAX];
    final float[] openDz = new float[OPENING_MAX];
    final float[] openY = new float[OPENING_MAX];
    final float[] openRise = new float[OPENING_MAX];
    final float[] openLength = new float[OPENING_MAX];
    final float[] openRadius = new float[OPENING_MAX];
    final float[] openPhase = new float[OPENING_MAX];

    Lake(MistyCaves caves, int x, int z, int h, boolean deep) {
        this.x = x;
        this.z = z;
        this.deep = deep;
        this.rx = 20 + (mix(h, 21, 0) & 0xFF) / 255f * 25;
        this.rz = 20 + (mix(h, 22, 0) & 0xFF) / 255f * 25;
        this.depth = 6 + (mix(h, 24, 0) & 0xFF) % 15;
        int low = deep ? DEEP_WATER_MIN_Y : MEDGON_WATER_MIN_Y;
        int high = deep ? DEEP_WATER_MAX_Y : MEDGON_WATER_MAX_Y;
        this.waterTop = low + (mix(h, 23, 0) & 0xFFFF) % (high - low + 1);
        this.height = 25 + (mix(h, 25, 0) & 0xFF) % 21;
        this.wobble = (mix(h, 26, 0) & 0xFFF);
        this.islands = 1 + ((mix(h, 27, 0) & 0xFF) % 5 < 2 ? 1 : 0);
        for (int i = 0; i < islands; i++) {
            double angle = (mix(h, 28, i) & 0xFFFF) / 65536.0 * TURN;
            float rho = (i == 0 ? 0.1f : 0.3f) + 0.25f * (mix(h, 29, i) & 0xFF) / 255f;
            islandX[i] = x + (float) Math.cos(angle) * rho * rx;
            islandZ[i] = z + (float) Math.sin(angle) * rho * rz;
            islandRadius[i] = 4 + (mix(h, 30, i) & 0xFF) / 255f * 5;
        }
        this.boulder = 2 + (mix(h, 32, 0) & 0xFF) % 3;
        this.pillars = 3 + (mix(h, 40, 0) & 0xFF) % 6;
        for (int i = 0; i < pillars; i++) {
            double angle = (mix(h, 41, i) & 0xFFFF) / 65536.0 * TURN;
            float rho = 0.25f + 0.45f * (mix(h, 42, i) & 0xFF) / 255f;
            pillarX[i] = x + (float) Math.cos(angle) * rho * rx;
            pillarZ[i] = z + (float) Math.sin(angle) * rho * rz;
            pillarRadius[i] = 2 + (mix(h, 43, i) & 0xFF) / 255f * 3;
            pillarPhase[i] = (mix(h, 44, i) & 0xFF) / 255f * 6.28f;
        }
        this.ledgeAngle = (mix(h, 33, 0) & 0xFFFF) / 65536f * TURN;
        // the tunnel leaves from the middle of the ledge, so the path leads somewhere
        this.tunnelDx = MathHelper.cos(ledgeAngle);
        this.tunnelDz = MathHelper.sin(ledgeAngle);
        // starts a little inside the rim, at the water line, so it opens onto the shore
        float rim = rimAlong(tunnelDx, tunnelDz);
        float start = rim * caves.outline(wobble, x + tunnelDx * rim, z + tunnelDz * rim) - 6;
        this.tunnelX = x + tunnelDx * start;
        this.tunnelZ = z + tunnelDz * start;
        this.tunnelY = waterTop + 3.5f;
        // rivers come in away from the ledge and the low roof
        this.rivers = 1 + ((mix(h, 50, 0) & 0xFF) % 3 == 0 ? 1 : 0);
        for (int i = 0; i < rivers; i++) {
            float angle = ledgeAngle + TURN * (i == 0 ? 0.3f : 0.7f) + ((mix(h, 51, i) & 0xFF) / 255f - 0.5f) * 0.6f;
            riverDx[i] = MathHelper.cos(angle);
            riverDz[i] = MathHelper.sin(angle);
            float r = rimAlong(riverDx[i], riverDz[i]);
            float from = r * caves.outline(wobble, x + riverDx[i] * r, z + riverDz[i] * r) - 4;
            riverX[i] = x + riverDx[i] * from;
            riverZ[i] = z + riverDz[i] * from;
            riverLength[i] = 90 + (mix(h, 52, i) & 0xFF) % 71;
            riverAmp[i] = 8 + (mix(h, 53, i) & 0xFF) / 255f * 6;
            riverWave[i] = 90 + (mix(h, 54, i) & 0xFF) / 255f * 40;
            riverPhase[i] = (mix(h, 55, i) & 0xFF) / 255f * TURN;
            falls[i] = (mix(h, 56, i) & 0xFF) % (RIVER_FALLS + 1);
            for (int f = 0; f < falls[i]; f++) {
                float lo = 25, hi = riverLength[i] - 20;
                fallAt[i][f] = lo + (mix(h, 57 + f, i) & 0xFF) / 255f * (hi - lo);
            }
            passage[i] = true;
            settleSpring(i);
        }
        // side passages out from the shore, spread round the lake
        this.openings = 2 + (mix(h, 60, 0) & 0xFF) % (OPENING_MAX - 1);
        for (int i = 0; i < openings; i++) {
            float angle = ledgeAngle + TURN * (i + 0.5f) / openings + ((mix(h, 61, i) & 0xFF) / 255f - 0.5f) * 0.5f;
            openDx[i] = MathHelper.cos(angle);
            openDz[i] = MathHelper.sin(angle);
            float r = rimAlong(openDx[i], openDz[i]);
            float from = r * caves.outline(wobble, x + openDx[i] * r, z + openDz[i] * r) - 3;
            openX[i] = x + openDx[i] * from;
            openZ[i] = z + openDz[i] * from;
            openRadius[i] = OPENING_RADIUS + (mix(h, 62, i) & 0xFF) / 255f * 2;
            openY[i] = waterTop + 2 + openRadius[i];
            openRise[i] = -0.12f + (mix(h, 63, i) & 0xFF) / 255f * 0.32f;
            openLength[i] = OPENING_LENGTH + (mix(h, 64, i) & 0xFF) / 255f * 28;
            openPhase[i] = (mix(h, 65, i) & 0xFF) / 255f * TURN;
        }
        settleOpenings();
    }

    private void settleSpring(int i) {
        float along = riverLength[i];
        float offset = riverAmp[i] * MathHelper.sin(along * TURN / riverWave[i] + riverPhase[i]);
        endX[i] = riverX[i] + riverDx[i] * along - riverDz[i] * offset;
        endZ[i] = riverZ[i] + riverDz[i] * along + riverDx[i] * offset;
        springTop[i] = riverSurface(i, along);
    }

    private void settleOpenings() {
        openReach = 0;
        for (int i = 0; i < openings; i++) {
            float sx = openX[i] - x, sz = openZ[i] - z;
            float start = (float) Math.sqrt(sx * sx + sz * sz);
            openReach = Math.max(openReach, start + openLength[i] + 4 + openRadius[i] + 2);
        }
    }

    public int centreX() {
        return x;
    }

    public int centreZ() {
        return z;
    }

    public boolean deepTier() {
        return deep;
    }

    /** The y of the lowest water block at the lake's centre. */
    public int bottomWater() {
        return waterTop - depth + 1;
    }

    public int topWater() {
        return waterTop;
    }

    // keeps the rivers whose bit is set, in order
    void keepRivers(int mask) {
        int kept = 0;
        for (int i = 0; i < rivers; i++) {
            if ((mask & 1 << i) == 0) continue;
            riverX[kept] = riverX[i];
            riverZ[kept] = riverZ[i];
            riverDx[kept] = riverDx[i];
            riverDz[kept] = riverDz[i];
            riverLength[kept] = riverLength[i];
            riverAmp[kept] = riverAmp[i];
            riverWave[kept] = riverWave[i];
            riverPhase[kept] = riverPhase[i];
            falls[kept] = falls[i];
            fallAt[kept] = fallAt[i].clone();
            passage[kept] = (mask & 1 << (16 + i)) != 0;
            settleSpring(kept);
            kept++;
        }
        rivers = kept;
    }

    // keeps the side passages whose bit is set, in order
    void keepOpenings(int mask) {
        int kept = 0;
        for (int i = 0; i < openings; i++) {
            if ((mask & 1 << i) == 0) continue;
            openX[kept] = openX[i];
            openZ[kept] = openZ[i];
            openDx[kept] = openDx[i];
            openDz[kept] = openDz[i];
            openY[kept] = openY[i];
            openRise[kept] = openRise[i];
            openLength[kept] = openLength[i];
            openRadius[kept] = openRadius[i];
            openPhase[kept] = openPhase[i];
            kept++;
        }
        openings = kept;
        settleOpenings();
    }

    // a point along a side passage: x, y, z of its centre line
    void openingPoint(int i, float along, float[] out) {
        float swing = 4 * MathHelper.sin(along * TURN / 50 + openPhase[i]) * MathHelper.clamp(along / 10, 0, 1);
        out[0] = openX[i] + openDx[i] * along - openDz[i] * swing;
        out[1] = openY[i] + openRise[i] * along + 1.5f * MathHelper.sin(along * TURN / 23 + openPhase[i]);
        out[2] = openZ[i] + openDz[i] * along + openDx[i] * swing;
    }

    // inside a side passage, above the lake's water
    boolean inOpening(int px, int py, int pz) {
        if (py <= waterTop + 1 || openings == 0) return false;
        if (sq(px - x) + sq(pz - z) > openReach * openReach) return false;
        for (int i = 0; i < openings; i++) {
            float dx = px + 0.5f - openX[i], dz = pz + 0.5f - openZ[i];
            float along = dx * openDx[i] + dz * openDz[i];
            if (along < -2 || along > openLength[i]) continue;
            float swing = 4 * MathHelper.sin(along * TURN / 50 + openPhase[i]) * MathHelper.clamp(along / 10, 0, 1);
            float across = -dx * openDz[i] + dz * openDx[i] - swing;
            float cy = openY[i] + openRise[i] * along + 1.5f * MathHelper.sin(along * TURN / 23 + openPhase[i]);
            float r = openRadius[i] * (0.75f + 0.25f * MathHelper.sin(along * TURN / 17 + 2 * openPhase[i]));
            if (sq(across / r) + sq((py + 0.5f - cy) / (r * 0.75f)) < 1) return true;
        }
        return false;
    }

    // where a river rises: x, z of the end of its channel
    void riverEnd(int i, float[] out) {
        out[0] = endX[i];
        out[1] = endZ[i];
    }

    // 1 inside the spring chamber's air, 2 in its pool, 3 in the rock holding the pool, 0 elsewhere; the dry passage
    // beyond it counts as air
    int springState(int i, int px, int py, int pz) {
        int surface = springTop[i];
        if (py <= surface - 3 || py > surface + 9 + SPRING_PASSAGE * 0.15f) return 0;
        float dx = px + 0.5f - endX[i], dz = pz + 0.5f - endZ[i];
        float reach = SPRING_PASSAGE + SPRING_RADIUS;
        if (dx * dx + dz * dz > reach * reach) return 0;
        float d2 = (dx * dx + dz * dz) / (SPRING_RADIUS * SPRING_RADIUS);
        if (py > surface) {
            if (d2 + sq((py - surface - 0.5f) / 4.5f) < 1) return 1;
            if (passage[i] && py > surface + 1) {
                float along = dx * riverDx[i] + dz * riverDz[i];
                if (along > 0 && along < SPRING_PASSAGE) {
                    float across = -dx * riverDz[i] + dz * riverDx[i] - 2.5f * MathHelper.sin(along * TURN / 30 + riverPhase[i]);
                    float cy = surface + 3 + along * 0.15f;
                    if (sq(across / 2.6f) + sq((py + 0.5f - cy) / 2.2f) < 1) return 1;
                }
            }
            return 0;
        }
        if (py == surface && d2 < 0.55f) return 2;
        if (py > surface - 3 && d2 < 1) return 3;
        return 0;
    }

    // the passage beyond a river's spring: x, z of its far end
    void passageEnd(int i, float[] out) {
        riverEnd(i, out);
        out[0] += riverDx[i] * SPRING_PASSAGE;
        out[1] += riverDz[i] * SPRING_PASSAGE;
    }

    // warp of the dome and walls at a block, -ROUGH..ROUGH
    float rough(int px, int py, int pz) {
        return ROUGH * (float) SimplexNoise.noise(
                (px + wobble) / ROUGH_SCALE, py / (ROUGH_SCALE * 0.7f), (pz - wobble) / ROUGH_SCALE);
    }

    private float rimAlong(float dx, float dz) {
        return 1 / (float) Math.sqrt(sq(dx / rx) + sq(dz / rz));
    }

    // 0 to 1: how far a direction from the centre lies inside a sector of the given share of the way round
    static float sector(float angle, float centre, float span) {
        float diff = angle - centre;
        diff -= TURN * Math.round(diff / TURN);
        return 1 - MistyCaves.smoothstep(span * 0.35f, span * 0.5f, Math.abs(diff) / TURN);
    }

    float lowAngle() {
        return ledgeAngle + TURN / 2;
    }

    float ceilingMax() {
        return height * (1 + LAKE_DOME_WOBBLE);
    }

    int lowestY() {
        return waterTop - depth - LAKE_SHELL;
    }

    // water surface of a river at a distance upstream from the shore, stepping up at its falls
    int riverSurface(int i, float along) {
        int s = waterTop + (int) Math.floor(RIVER_SLOPE * Math.max(0, along));
        for (int f = 0; f < falls[i]; f++) if (along > fallAt[i][f]) s += FALL_DROP;
        return s;
    }

    // shallow over the fan where it meets the lake
    boolean inFan(float along) {
        return along < FAN_LENGTH * 0.7f;
    }

    // out: distance upstream, then distance across measured square to the channel; NaN across when off the river's length
    void riverPlace(int i, float px, float pz, float[] out) {
        float dx = px - riverX[i];
        float dz = pz - riverZ[i];
        float along = dx * riverDx[i] + dz * riverDz[i];
        out[0] = along;
        if (along < -RIVER_HALF_WIDTH - RIVER_SHELL || along > riverLength[i] + RIVER_SHELL) {
            out[1] = Float.NaN;
            return;
        }
        float ramp = MathHelper.clamp(along / RIVER_STRAIGHT, 0, 1);
        float k = TURN / riverWave[i];
        float offset = riverAmp[i] * ramp * MathHelper.sin(along * k + riverPhase[i]);
        float lean = riverAmp[i] * ramp * k * MathHelper.cos(along * k + riverPhase[i]);
        float across = -dx * riverDz[i] + dz * riverDx[i] - offset;
        out[1] = across / (float) Math.sqrt(1 + lean * lean);
    }

    // half width of the channel: doubled at the shore over the fan, full width up to the spring chamber it rises in
    float riverHalfWidth(int i, float along) {
        if (along > riverLength[i]) return 0;
        return RIVER_HALF_WIDTH * (1 + MathHelper.clamp(1 - along / FAN_LENGTH, 0, 1));
    }

    boolean touches(int startX, int startZ) {
        int reach = (int) (Math.max(rx, rz) * (1 + LAKE_WOBBLE)) + LAKE_SHELL + 1;
        if (x + reach >= startX && x - reach <= startX + 15 && z + reach >= startZ && z - reach <= startZ + 15) return true;
        float cx = startX + 8 - tunnelX;
        float cz = startZ + 8 - tunnelZ;
        float t = MathHelper.clamp(cx * tunnelDx + cz * tunnelDz, 0, LAKE_TUNNEL_LENGTH);
        float pad = LAKE_TUNNEL_RADIUS + 13; // half a chunk diagonal
        if (sq(cx - t * tunnelDx) + sq(cz - t * tunnelDz) <= pad * pad) return true;
        for (int i = 0; i < rivers; i++) {
            float ox = startX + 8 - riverX[i];
            float oz = startZ + 8 - riverZ[i];
            float along = MathHelper.clamp(ox * riverDx[i] + oz * riverDz[i], 0, riverLength[i]);
            float across = riverAmp[i] + RIVER_HALF_WIDTH * 2 + RIVER_SHELL + 13;
            if (sq(ox - along * riverDx[i]) + sq(oz - along * riverDz[i]) <= across * across) return true;
            float ex = startX + 8 - endX[i], ez = startZ + 8 - endZ[i];
            float run = MathHelper.clamp(ex * riverDx[i] + ez * riverDz[i], 0, SPRING_PASSAGE);
            float spring = SPRING_RADIUS + 3 + 13;
            if (sq(ex - run * riverDx[i]) + sq(ez - run * riverDz[i]) <= spring * spring) return true;
        }
        for (int i = 0; i < openings; i++) {
            float ox = startX + 8 - openX[i];
            float oz = startZ + 8 - openZ[i];
            float along = MathHelper.clamp(ox * openDx[i] + oz * openDz[i], 0, openLength[i]);
            float across = 4 + openRadius[i] + 13;
            if (sq(ox - along * openDx[i]) + sq(oz - along * openDz[i]) <= across * across) return true;
        }
        return false;
    }
}
