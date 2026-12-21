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
// {x, z, water top y} points from source to mouth, falling only. The water is two blocks across and one deep unless the
// stream's "water" sets half_width and depth (a river leaving a mountain): the offset from the line is measured along the
// minor axis of the line's direction, so each step along the major axis holds the same columns, diagonals included. Banks
// either side are flush with its top, never under it. Equal heights on neighbouring points make a level pool; a drop
// between two close points is a fall.
// A stream may leave a cave: the line runs `depth` blocks back into the rock past its first point, and the tunnel goes on
// down the course while rock stands more than a roof over the water; there the water runs under an arched roof.
public final class LoreStreams {
    public static final int NONE = 0, AIR = 1, WATER = 2;

    private static final float HALF = 1; // default half width of the water, along the minor axis
    private static final float BANK = 2; // blocks of bank beyond the water held at least a block over it
    private static final float FADE = 4; // blocks over which a raised bank eases back to the ground
    private static final float CAVE_RUN = 48; // how far down the course the tunnel may run on under standing rock
    private static final int CRUST = 2; // rock kept over the arch

    private record Stream(float[][] pts, float[] start, float[][] dir, float[] len, float length, float half, int depth,
                          float caveDepth, float caveHalf, float caveRoof,
                          int minX, int maxX, int minZ, int maxZ,
                          int caveMinX, int caveMaxX, int caveMinZ, int caveMaxZ, int caveMinY, int caveMaxY) {
    }

    private static final List<Stream> STREAMS = load();

    private LoreStreams() {
    }

    public static boolean nearChunk(int startX, int startZ) {
        for (Stream s : STREAMS)
            if (s.caveDepth > 0 && startX + 15 >= s.caveMinX && startX <= s.caveMaxX && startZ + 15 >= s.caveMinZ && startZ <= s.caveMaxZ)
                return true;
        return false;
    }

    // {distance along (negative inside the cave), offset along the minor axis, water top y}
    private static float[] nearest(Stream s, float x, float z) {
        float best = Float.MAX_VALUE, along = 0, off = 0, water = 0;
        float[][] p = s.pts;
        int last = p.length - 1;
        for (int i = 1; i <= last; i++) {
            float ax = p[i - 1][0], az = p[i - 1][1], ux = s.dir[i - 1][0], uz = s.dir[i - 1][1], l = s.len[i - 1];
            float t = (x - ax) * ux + (z - az) * uz;
            float lo = i == 1 ? -s.caveDepth : 0, hi = i == last ? l + s.half : l;
            t = MathHelper.clamp(t, lo, hi);
            float ex = x - (ax + ux * t), ez = z - (az + uz * t);
            float d2 = ex * ex + ez * ez;
            if (d2 < best) {
                best = d2;
                along = s.start[i - 1] + t;
                off = (ex * uz - ez * ux) / Math.max(Math.abs(ux), Math.abs(uz));
                float tc = MathHelper.clamp(t / l, 0f, 1f);
                water = p[i - 1][2] + (p[i][2] - p[i - 1][2]) * tc;
            }
        }
        return new float[]{along, off, water};
    }

    private static Stream at(int x, int z) {
        for (Stream s : STREAMS)
            if (x >= s.minX && x <= s.maxX && z >= s.minZ && z <= s.maxZ) return s;
        return null;
    }

    // rock standing over the water here (a tunnel, not an open course)
    private static boolean roofed(Stream s, float along, float height, int top) {
        return along < 0 || along <= CAVE_RUN && height + MiddleEarthChunkGenerator.DIRT_HEIGHT > top + s.caveRoof + CRUST;
    }

    /** Whether a column holds the stream's open water (its top block is to be water). */
    public static boolean stream(int x, int z) {
        Stream s = at(x, z);
        if (s == null) return false;
        float[] n = nearest(s, x + 0.5f, z + 0.5f);
        if (n[0] < 0 || n[0] > s.length || n[1] < -s.half || n[1] >= s.half) return false;
        return n[0] > CAVE_RUN || !roofed(s, n[0], MiddleEarthHeightMap.getHeight(x, z), Math.round(n[2]));
    }

    /** The ground under and beside a stream's open course: the bed a block under the water, the banks over it. */
    static float carve(int x, int z, float height) {
        if (STREAMS.isEmpty()) return height;
        Stream s = at(x, z);
        if (s == null) return height;
        float[] n = nearest(s, x + 0.5f, z + 0.5f);
        if (n[0] < 0 || n[0] > s.length + s.half) return height;
        int top = Math.round(n[2]); // the water's top face
        if (roofed(s, n[0], height, top)) return height;
        float off = Math.abs(n[1]);
        // the column writer takes heights whole: half a block of margin keeps the truncation on the right side
        float bed = top - s.depth - MiddleEarthChunkGenerator.DIRT_HEIGHT + 0.5f;
        float bank = top - 1 - MiddleEarthChunkGenerator.DIRT_HEIGHT + 0.5f; // flush with the water's top, no lip
        if (n[1] >= -s.half && n[1] < s.half) return bed;
        if (off < s.half + BANK) return Math.max(height, bank);
        if (off < s.half + BANK + FADE) return Math.max(height, MathHelper.lerp((off - s.half - BANK) / FADE, bank, height));
        return height;
    }

    /** The tunnel a stream leaves: WATER in its channel, AIR under its arched roof, NONE elsewhere. */
    public static int caveState(int x, int y, int z) {
        for (Stream s : STREAMS) {
            if (s.caveDepth <= 0 || y < s.caveMinY || y > s.caveMaxY || x < s.caveMinX || x > s.caveMaxX || z < s.caveMinZ || z > s.caveMaxZ)
                continue;
            float[] n = nearest(s, x + 0.5f, z + 0.5f);
            float along = n[0];
            if (along > CAVE_RUN + 1 || along < -s.caveDepth) continue;
            int top = Math.round(n[2]);
            if (y < top - s.depth || y > top + s.caveRoof) continue;
            float ground = MiddleEarthHeightMap.getHeight(x, z) + MiddleEarthChunkGenerator.DIRT_HEIGHT;
            if (along > 1 && ground <= top + s.caveRoof + CRUST) continue; // open sky: the course is cut, not tunnelled
            if (along > -1 && along <= 1 && ground < y + 1) continue;
            if (along <= -1 || along > 1) if (y >= ground - CRUST) continue; // never through the hill's skin
            float back = MathHelper.clamp((along + s.caveDepth) / s.caveHalf, 0f, 1f);
            float half = s.caveHalf * (float) Math.sqrt(back * (2 - back));
            if (y < top) return n[1] >= -s.half && n[1] < s.half && back > 0 ? WATER : NONE;
            float rise = (y - top) / s.caveRoof;
            return Math.abs(n[1]) < half * (float) Math.sqrt(1 - rise * rise) ? AIR : NONE;
        }
        return NONE;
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
                float reach = half * 1.5f + BANK + FADE + 2;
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
                minX = Math.min(minX, bx0);
                maxX = Math.max(maxX, bx0);
                minZ = Math.min(minZ, bz0);
                maxZ = Math.max(maxZ, bz0);
                out.add(new Stream(pts, start, dir, len, start[pts.length - 1], half, depth, caveDepth, caveHalf, caveRoof,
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
