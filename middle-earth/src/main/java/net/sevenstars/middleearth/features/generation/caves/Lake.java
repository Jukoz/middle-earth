package net.sevenstars.middleearth.features.generation.caves;

import net.minecraft.util.math.MathHelper;

import static net.sevenstars.middleearth.features.generation.caves.MistyCaves.mix;
import static net.sevenstars.middleearth.features.generation.caves.MistyCaves.sq;

// a dark lake cavern: black still water under a high dome, an islet with a boulder, shore shelves, a ledge path round
// one wall, a stretch of low roof, and one or two rivers running down into it. Two tiers: medgon level and the deep dark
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
    static final int RIVER_STEP = 8; // between fit checks along a river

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
        }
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
            kept++;
        }
        rivers = kept;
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

    // water surface of a river at a distance upstream from the shore
    int riverSurface(float along) {
        return waterTop + (int) Math.floor(RIVER_SLOPE * Math.max(0, along));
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

    // half width of the channel, closing over the last stretch into the spring it rises from
    float riverHalfWidth(int i, float along) {
        float end = riverLength[i] - along;
        return end >= 10 ? RIVER_HALF_WIDTH : RIVER_HALF_WIDTH * Math.max(0, end + 2) / 12f;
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
            float across = riverAmp[i] + RIVER_HALF_WIDTH + RIVER_SHELL + 13;
            if (sq(ox - along * riverDx[i]) + sq(oz - along * riverDz[i]) <= across * across) return true;
        }
        return false;
    }
}
