package net.sevenstars.middleearth.features.generation.chunkgen.map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.util.math.MathHelper;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapConfigs;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

// Lore streams: small named streams drawn to the block, too narrow for the river channels' 4-block pixels (which also
// taper a course to a point at its source). Each comes from relief/lore_streams.json beside relief.u16: a line of
// {x, z, water top y} points from source to mouth. The water is two blocks across and one deep unless the stream's
// "water" sets half_width and depth (a river leaving a mountain): the offset from the line is measured along the minor
// axis of the line's direction, so each step along the major axis holds the same columns, diagonals included.
// A stream may leave a cave: the line runs `depth` blocks back into the rock past its first point, and the tunnel goes on
// down the course while rock stands more than a roof over the water; there the water runs under an arched roof. Inside
// the tunnel the drawn water heights are kept, and where the hill over it is too low it is raised, filling back into the
// slope behind so no trough is left between the two.
// Past the tunnel the drawn heights only set where the water starts: once per world the open course is graded against
// the real ground, a block under the lowest ground across the channel and never rising downstream, so the water sits in
// the land instead of on a raised bank, and steep ground gives falls. Where the course reaches a lake or river the
// stream ends at that water's level and leaves its bed alone.
public final class LoreStreams {
    public static final int NONE = 0, AIR = 1, WATER = 2;

    private static final float HALF = 1; // default half width of the water, along the minor axis
    private static final float BANK = 2; // blocks of bank beyond the water held at least a block over it
    private static final float FADE = 4; // blocks over which a raised bank eases back to the ground
    private static final float CAVE_RUN = 48; // how far down the course the tunnel may run on under standing rock
    private static final int CRUST = 2; // rock kept over the arch
    private static final int QUIET = 4; // other caves keep this far off a stream's tunnel
    private static final float BACK = 24; // how far behind the tunnel's end a raised hill is held level into the slope
    private static final float RAISE_REACH = 16; // a raised hill falls 1:1 to the ground within this many blocks

    private record Stream(int id, float[][] pts, float[] start, float[][] dir, float[] len, float length, float half, int depth,
                          float caveDepth, float caveHalf, float caveRoof,
                          int minX, int maxX, int minZ, int maxZ,
                          int caveMinX, int caveMaxX, int caveMinZ, int caveMaxZ, int caveMinY, int caveMaxY) {
    }

    // one world's graded courses: where each tunnel opens (blocks along) and the water top at each whole block along
    private record Graded(long seed, float[] mouth, float[][] level) {
    }

    private static final List<String> NAMES = new ArrayList<>(); // filled by load(), so declared before it runs
    private static final List<Stream> STREAMS = load();
    private static volatile Graded graded;

    private LoreStreams() {
    }

    public static boolean nearChunk(int startX, int startZ) {
        for (Stream s : STREAMS)
            if (s.caveDepth > 0 && startX + 15 >= s.caveMinX - QUIET && startX <= s.caveMaxX + QUIET && startZ + 15 >= s.caveMinZ - QUIET && startZ <= s.caveMaxZ + QUIET)
                return true;
        return false;
    }

    // worked out once per world seed and shared by every worldgen thread; grading reads only the ground below the
    // streams' own carve, so it never comes back here
    private static Graded graded() {
        long seed = MiddleEarthHeightMap.getSeed();
        Graded g = graded;
        if (g != null && g.seed == seed) return g;
        synchronized (LoreStreams.class) {
            g = graded;
            if (g == null || g.seed != seed) {
                g = grade(seed);
                graded = g;
            }
            return g;
        }
    }

    private static Graded grade(long seed) {
        float[] mouth = new float[STREAMS.size()];
        float[][] level = new float[STREAMS.size()][];
        for (Stream s : STREAMS) {
            int n = (int) Math.ceil(s.length) + 1;
            float[] lv = new float[n];
            // the tunnel runs on while the ground over the course stands clear of its roof
            int open = 0;
            if (s.caveDepth > 0) {
                while (open < n && open <= CAVE_RUN) {
                    float[] p = pointAt(s, open);
                    if (groundTop(Math.round(p[0]), Math.round(p[1])) <= Math.round(p[2]) + s.caveRoof + CRUST) break;
                    open++;
                }
            }
            float water = pointAt(s, open)[2];
            for (int a = 0; a < n; a++) {
                float[] p = pointAt(s, a);
                if (a < open) {
                    lv[a] = p[2];
                    continue;
                }
                water = Math.min(water, (float) Math.floor(lowestAcross(s, p) + 0.5f) - 1);
                lv[a] = water;
            }
            // never under the lake or river it runs into while the ground holds it; where the shore drops below that
            // water before the lake's own edge, the stream follows the ground down instead of standing on raised banks
            int into = receiving(s);
            if (into != Integer.MIN_VALUE) for (int a = open; a < n; a++) {
                float[] p = pointAt(s, a);
                if (inReceivingWater(Math.round(p[0]), Math.round(p[1]))) break;
                if ((float) Math.floor(lowestAcross(s, p) + 0.5f) - 1 < into) break;
                lv[a] = Math.max(lv[a], into);
            }
            mouth[s.id] = open;
            level[s.id] = lv;
        }
        return new Graded(seed, mouth, level);
    }

    // {x, z, drawn water top} at a distance along the course; behind the first point it runs on back along the first leg
    private static float[] pointAt(Stream s, float along) {
        int i = 0;
        while (i < s.len.length - 1 && along > s.start[i + 1]) i++;
        float d = along - s.start[i];
        float t = MathHelper.clamp(d / s.len[i], 0f, 1f);
        return new float[]{s.pts[i][0] + s.dir[i][0] * d, s.pts[i][1] + s.dir[i][1] * d,
                s.pts[i][2] + (s.pts[i + 1][2] - s.pts[i][2]) * t};
    }

    // the top of the ground at a column, before the streams' own carve
    private static float groundTop(int x, int z) {
        return MiddleEarthChunkGenerator.DIRT_HEIGHT + MiddleEarthHeightMap.getStreamGround(x, z);
    }

    // the lowest ground top across the channel and a block either side of it
    private static float lowestAcross(Stream s, float[] p) {
        int i = 0;
        // the leg this point lies on, for the direction across it
        for (int k = 0; k < s.len.length; k++) {
            float ux = s.dir[k][0], uz = s.dir[k][1];
            float t = (p[0] - s.pts[k][0]) * ux + (p[1] - s.pts[k][1]) * uz;
            if (t >= -0.01f && t <= s.len[k] + 0.01f) {
                i = k;
                break;
            }
        }
        float nx = -s.dir[i][1], nz = s.dir[i][0];
        float low = Float.MAX_VALUE;
        for (float off = -s.half - 1; off <= s.half + 1; off += 1) {
            low = Math.min(low, groundTop(Math.round(p[0] + nx * off), Math.round(p[1] + nz * off)));
        }
        return low;
    }

    // the level of the lake or river at the course's end, or Integer.MIN_VALUE where it runs into none
    private static int receiving(Stream s) {
        int best = Integer.MIN_VALUE;
        float[] end = pointAt(s, s.length);
        float[] d = s.dir[s.dir.length - 1];
        for (int step = -2; step <= 6; step++) {
            best = Math.max(best, receivingAt(Math.round(end[0] + d[0] * step), Math.round(end[1] + d[1] * step)));
        }
        return best;
    }

    // a lake's or river's water standing over the ground at a column, or Integer.MIN_VALUE
    private static int receivingAt(int x, int z) {
        int w = Math.max(MiddleEarthHeightMap.waterHeight(MiddleEarthHeightMap.getBiomeFromMap(x, z), x, z), MiddleEarthHeightMap.riverWaterY(x, z));
        return w > groundTop(x, z) ? w : Integer.MIN_VALUE;
    }

    // {distance along (negative inside the cave), offset along the minor axis, water top y, distance from the line}
    private static float[] nearest(Stream s, float x, float z) {
        float best = Float.MAX_VALUE, along = 0, off = 0;
        float[][] p = s.pts;
        int last = p.length - 1;
        for (int i = 1; i <= last; i++) {
            float ax = p[i - 1][0], az = p[i - 1][1], ux = s.dir[i - 1][0], uz = s.dir[i - 1][1], l = s.len[i - 1];
            float t = (x - ax) * ux + (z - az) * uz;
            float lo = i == 1 ? (s.caveDepth > 0 ? -s.caveDepth - BACK : 0) : 0, hi = i == last ? l + s.half : l;
            t = MathHelper.clamp(t, lo, hi);
            float ex = x - (ax + ux * t), ez = z - (az + uz * t);
            float d2 = ex * ex + ez * ez;
            if (d2 < best) {
                best = d2;
                along = s.start[i - 1] + t;
                off = (ex * uz - ez * ux) / Math.max(Math.abs(ux), Math.abs(uz));
            }
        }
        return new float[]{along, off, water(s, along), (float) Math.sqrt(best)};
    }

    // the water top at a distance along: drawn in the tunnel, graded on the open course
    private static float water(Stream s, float along) {
        Graded g = graded();
        float[] lv = g.level[s.id];
        if (along < g.mouth[s.id]) return pointAt(s, Math.max(along, -s.caveDepth))[2];
        return lv[MathHelper.clamp(Math.round(along), 0, lv.length - 1)];
    }

    private static float mouth(Stream s) {
        return graded().mouth[s.id];
    }

    private static Stream at(int x, int z) {
        for (Stream s : STREAMS)
            if (x >= s.minX && x <= s.maxX && z >= s.minZ && z <= s.maxZ) return s;
        return null;
    }

    // a lake's or river's own water over this column: the stream has ended
    private static boolean inReceivingWater(int x, int z) {
        return receivingAt(x, z) != Integer.MIN_VALUE;
    }

    /** Whether a column holds the stream's open water (its top block is to be water). */
    public static boolean stream(int x, int z) {
        Stream s = at(x, z);
        if (s == null) return false;
        float[] n = nearest(s, x + 0.5f, z + 0.5f);
        if (n[0] < mouth(s) || n[0] > s.length || n[1] < -s.half || n[1] >= s.half) return false;
        return !inReceivingWater(x, z);
    }

    /** The y of a stream's open water top at a column, or Integer.MIN_VALUE off its course. */
    public static int waterTop(int x, int z) {
        Stream s = at(x, z);
        if (s == null) return Integer.MIN_VALUE;
        float[] n = nearest(s, x + 0.5f, z + 0.5f);
        if (n[0] < mouth(s) || n[0] > s.length || n[1] < -s.half || n[1] >= s.half) return Integer.MIN_VALUE;
        if (inReceivingWater(x, z)) return Integer.MIN_VALUE;
        return Math.round(n[2]);
    }

    /** The ground under and beside a stream's open course: the bed a block under the water, the banks over it. */
    static float carve(int x, int z, float height) {
        if (STREAMS.isEmpty()) return height;
        Stream s = at(x, z);
        if (s == null) return height;
        float[] n = nearest(s, x + 0.5f, z + 0.5f);
        if (n[0] > s.length + s.half) return height;
        int top = Math.round(n[2]); // the water's top face
        if (n[0] < mouth(s)) return s.caveDepth > 0 ? overTunnel(s, n, top, height) : height;
        if (inReceivingWater(x, z)) return height;
        float off = Math.abs(n[1]);
        // the column writer takes heights whole: half a block of margin keeps the truncation on the right side
        float bed = top - s.depth - MiddleEarthChunkGenerator.DIRT_HEIGHT + 0.5f;
        float bank = top - 1 - MiddleEarthChunkGenerator.DIRT_HEIGHT + 0.5f; // flush with the water's top, no lip
        if (n[1] >= -s.half && n[1] < s.half) return bed;
        if (off < s.half + BANK) return Math.max(height, bank);
        if (off < s.half + BANK + FADE) return Math.max(height, MathHelper.lerp((off - s.half - BANK) / FADE, bank, height));
        return height;
    }

    // rock enough over the tunnel for its arch and crust: level over it and back into the slope behind, then 1:1 down
    private static float overTunnel(Stream s, float[] n, int top, float height) {
        float need = top + s.caveRoof + CRUST + 1 - MiddleEarthChunkGenerator.DIRT_HEIGHT;
        if (height >= need) return height;
        float core = s.caveHalf + 1;
        float out = Math.max(0, n[3] - core);
        if (out > RAISE_REACH) return height;
        return Math.max(height, need - out);
    }

    /** Whether other caves must keep out of this block: the rock round a stream's tunnel and under its first open run. */
    public static boolean quiet(int x, int y, int z) {
        for (Stream s : STREAMS) {
            if (s.caveDepth <= 0 || y < s.caveMinY - QUIET || y > s.caveMaxY + QUIET || x < s.caveMinX - QUIET || x > s.caveMaxX + QUIET
                    || z < s.caveMinZ - QUIET || z > s.caveMaxZ + QUIET)
                continue;
            float[] n = nearest(s, x + 0.5f, z + 0.5f);
            if (n[0] > mouth(s) + 1 + QUIET || n[0] < -s.caveDepth - QUIET) continue;
            int top = Math.round(n[2]);
            if (y < top - s.depth - QUIET || y > top + s.caveRoof + QUIET) continue;
            if (Math.abs(n[1]) < Math.max(s.caveHalf, s.half) + QUIET) return true;
        }
        return false;
    }

    /** The tunnel a stream leaves: WATER in its channel, AIR under its arched roof, NONE elsewhere. */
    public static int caveState(int x, int y, int z) {
        for (Stream s : STREAMS) {
            if (s.caveDepth <= 0 || y < s.caveMinY || y > s.caveMaxY || x < s.caveMinX || x > s.caveMaxX || z < s.caveMinZ || z > s.caveMaxZ)
                continue;
            float[] n = nearest(s, x + 0.5f, z + 0.5f);
            float along = n[0], mouth = mouth(s);
            if (along >= mouth + 1 || along < -s.caveDepth) continue;
            int top = Math.round(n[2]);
            if (y < top - s.depth || y > top + s.caveRoof) continue;
            float ground = MiddleEarthHeightMap.getHeight(x, z) + MiddleEarthChunkGenerator.DIRT_HEIGHT;
            if (along > mouth - 1 && ground < y + 1) continue; // the mouth opens to the air
            if (along <= mouth - 1) if (y >= ground - CRUST) continue; // never through the hill's skin
            float back = MathHelper.clamp((along + s.caveDepth) / s.caveHalf, 0f, 1f);
            float half = s.caveHalf * (float) Math.sqrt(back * (2 - back));
            if (y < top) return n[1] >= -s.half && n[1] < s.half && back > 0 ? WATER : NONE;
            float rise = (y - top) / s.caveRoof;
            return Math.abs(n[1]) < half * (float) Math.sqrt(1 - rise * rise) ? AIR : NONE;
        }
        return NONE;
    }

    /** One line per stream for tests and logs: where its tunnel opens, its water at the mouth and end, its biggest fall. */
    public static List<String> describe() {
        List<String> out = new ArrayList<>();
        Graded g = graded();
        for (Stream s : STREAMS) {
            float[] lv = g.level[s.id];
            int open = (int) g.mouth[s.id];
            float fall = 0, raise = 0, drawnEnd = s.pts[s.pts.length - 1][2];
            for (int a = Math.max(1, open + 1); a < lv.length; a++) fall = Math.max(fall, lv[a - 1] - lv[a]);
            if (s.caveDepth > 0) {
                for (float a = -s.caveDepth - BACK; a < open; a += 1) {
                    float[] p = pointAt(s, a);
                    float need = Math.round(water(s, a)) + s.caveRoof + CRUST + 1;
                    raise = Math.max(raise, need - groundTop(Math.round(p[0]), Math.round(p[1])));
                }
            }
            out.add("%s: tunnel opens %d blocks along; water %.0f there, %.0f at the end (drawn %.0f); biggest fall %.0f; most hill raised over the tunnel %.1f; runs into water at %s"
                    .formatted(nameOf(s), open, lv[Math.min(open, lv.length - 1)], lv[lv.length - 1], drawnEnd, fall, raise,
                            receiving(s) == Integer.MIN_VALUE ? "none" : String.valueOf(receiving(s))));
            // the last stretch, where it meets the water it runs into
            StringBuilder tail = new StringBuilder("  last stretch (along: water top / lowest ground across / in the receiving water):");
            for (int a = Math.max(open, lv.length - 80); a < lv.length; a += 4) {
                float[] p = pointAt(s, a);
                tail.append(" %d: %.0f/%.0f%s".formatted(a, lv[a] + 1, lowestAcross(s, p), inReceivingWater(Math.round(p[0]), Math.round(p[1])) ? "w" : ""));
            }
            out.add(tail.toString());
        }
        return out;
    }

    /** Every open-course column's water top against the ground beside it: the largest height water stands over its bank. */
    public static float highestOverGround() {
        float worst = Float.NEGATIVE_INFINITY;
        Graded g = graded();
        for (Stream s : STREAMS) {
            float[] lv = g.level[s.id];
            for (int a = (int) g.mouth[s.id]; a < lv.length; a++) {
                float[] p = pointAt(s, a);
                if (inReceivingWater(Math.round(p[0]), Math.round(p[1]))) continue;
                float over = lv[a] + 1 - lowestAcross(s, p);
                if (over > worst) {
                    worst = over;
                    worstWhere = "%s at %d blocks along (x %d, z %d): water top %.1f, lowest ground across %.1f, receiving water %d"
                        .formatted(nameOf(s), a, Math.round(p[0]), Math.round(p[1]), lv[a] + 1, lowestAcross(s, p), receiving(s));
                }
            }
        }
        return worst;
    }

    private static String worstWhere = "none";

    /** Where highestOverGround found its worst column; for the test log. */
    public static String highestOverGroundWhere() {
        return worstWhere;
    }

    private static String nameOf(Stream s) {
        return s.id < NAMES.size() ? NAMES.get(s.id) : "stream " + s.id;
    }

    private static List<Stream> load() {
        List<Stream> out = new ArrayList<>();
        Path file = Path.of(MiddleEarthMapConfigs.MOD_DATA, "relief", "lore_streams.json");
        if (!ReliefLayer.ENABLED || !Files.exists(file)) return out;
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonObject doc = JsonParser.parseReader(r).getAsJsonObject();
            for (JsonElement e : doc.getAsJsonArray("streams")) {
                JsonObject o = e.getAsJsonObject();
                JsonArray pa = o.getAsJsonArray("points");
                float caveDepth = 0, caveHalf = 2.5f, caveRoof = 4.5f, half = HALF;
                int depth = 1;
                if (o.has("water")) {
                    JsonObject w = o.getAsJsonObject("water");
                    if (w.has("half_width")) half = w.get("half_width").getAsFloat();
                    if (w.has("depth")) depth = Math.max(1, w.get("depth").getAsInt());
                }
                if (o.has("cave")) {
                    JsonObject c = o.getAsJsonObject("cave");
                    caveDepth = c.get("depth").getAsFloat();
                    if (c.has("half_width")) caveHalf = c.get("half_width").getAsFloat();
                    if (c.has("roof")) caveRoof = c.get("roof").getAsFloat();
                }
                List<float[]> raw = new ArrayList<>();
                for (JsonElement pe : pa) {
                    JsonArray a = pe.getAsJsonArray();
                    float[] p = {a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()};
                    if (!raw.isEmpty() && Math.hypot(p[0] - raw.getLast()[0], p[1] - raw.getLast()[1]) < 0.5) continue;
                    raw.add(p);
                }
                if (raw.size() < 2) continue;
                float[][] pts = raw.toArray(new float[0][]);
                // never rising downstream, whatever the file says
                for (int i = 1; i < pts.length; i++) pts[i][2] = Math.min(pts[i][2], pts[i - 1][2]);
                float[] start = new float[pts.length], len = new float[pts.length - 1];
                float[][] dir = new float[pts.length - 1][];
                for (int i = 1; i < pts.length; i++) {
                    float dx = pts[i][0] - pts[i - 1][0], dz = pts[i][1] - pts[i - 1][1];
                    len[i - 1] = (float) Math.sqrt(dx * dx + dz * dz);
                    dir[i - 1] = new float[]{dx / len[i - 1], dz / len[i - 1]};
                    start[i] = start[i - 1] + len[i - 1];
                }
                // the raised hill over a tunnel reaches further than the banks
                float reach = Math.max(half * 1.5f + BANK + FADE + 2, caveDepth > 0 ? caveHalf + 1 + RAISE_REACH + 2 : 0);
                float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, minZ = Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;
                for (float[] p : pts) {
                    minX = Math.min(minX, p[0]);
                    maxX = Math.max(maxX, p[0]);
                    minZ = Math.min(minZ, p[1]);
                    maxZ = Math.max(maxZ, p[1]);
                }
                // the tunnel's box: from `depth` behind the first point to CAVE_RUN down the course
                float cr = caveHalf + 2;
                float bx0 = pts[0][0] - dir[0][0] * caveDepth, bz0 = pts[0][1] - dir[0][1] * caveDepth;
                float cMinX = bx0, cMaxX = bx0, cMinZ = bz0, cMaxZ = bz0, lowTop = pts[0][2];
                for (int i = 0; i < pts.length && start[i] <= CAVE_RUN + len[Math.min(i, len.length - 1)]; i++) {
                    cMinX = Math.min(cMinX, pts[i][0]);
                    cMaxX = Math.max(cMaxX, pts[i][0]);
                    cMinZ = Math.min(cMinZ, pts[i][1]);
                    cMaxZ = Math.max(cMaxZ, pts[i][1]);
                    lowTop = Math.min(lowTop, pts[i][2]);
                }
                // the raised hill runs on BACK behind the tunnel's end
                float back = caveDepth > 0 ? caveDepth + BACK : 0;
                float hx = pts[0][0] - dir[0][0] * back, hz = pts[0][1] - dir[0][1] * back;
                minX = Math.min(minX, hx);
                maxX = Math.max(maxX, hx);
                minZ = Math.min(minZ, hz);
                maxZ = Math.max(maxZ, hz);
                NAMES.add(o.has("name") ? o.get("name").getAsString() : "stream " + out.size());
                out.add(new Stream(out.size(), pts, start, dir, len, start[pts.length - 1], half, depth, caveDepth, caveHalf, caveRoof,
                        (int) Math.floor(minX - reach), (int) Math.ceil(maxX + reach), (int) Math.floor(minZ - reach), (int) Math.ceil(maxZ + reach),
                        (int) Math.floor(cMinX - cr), (int) Math.ceil(cMaxX + cr), (int) Math.floor(cMinZ - cr), (int) Math.ceil(cMaxZ + cr),
                        Math.round(lowTop) - depth - 1, Math.round(pts[0][2]) + (int) Math.ceil(caveRoof) + 1));
            }
            MiddleEarth.LOGGER.logInfoMsg("Lore streams: %s".formatted(out.size()));
        } catch (Exception e) {
            MiddleEarth.LOGGER.logError("Lore streams: couldn't read %s".formatted(file), e);
        }
        return out;
    }
}
