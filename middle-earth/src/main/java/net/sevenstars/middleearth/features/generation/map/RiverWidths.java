package net.sevenstars.middleearth.features.generation.map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.water.RiverFlow;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Channel widths of the painted rivers, in blocks, per map pixel. Widths are set to look right from the bank, not to the
 * map's horizontal scale. The named rivers take theirs reach by reach from data/middle-earth/map/river_widths.json
 * (points along each painted course; an optional fourth number is a ford's or shoal's depth). Every other river grows
 * with the water flowing into it, scale x sqrt(river pixels upstream), never under the minimum.
 */
final class RiverWidths {
    private static final String FILE = "data/%s/map/river_widths.json".formatted(MiddleEarth.MOD_ID);
    private static final int REACH = 3; // map pixels around a named course's points that take its width
    private static final int SEARCH = 2; // map pixels searched for a river pixel when asked off one
    private static volatile Table table;

    private record Table(int width, Int2FloatOpenHashMap widths, Int2FloatOpenHashMap depths) {
    }

    private RiverWidths() {
    }

    /** Full channel width in blocks at a map pixel, from the nearest river pixel within SEARCH; NaN if none. */
    static float width(int px, int pz) {
        Table t = table();
        int q = nearest(t, px, pz);
        return q < 0 ? Float.NaN : t.widths.get(q);
    }

    /** A ford's or shoal's bed depth in blocks near a map pixel, NaN where the depth follows the width. */
    static float depth(int px, int pz) {
        Table t = table();
        int q = nearest(t, px, pz);
        return q < 0 ? Float.NaN : t.depths.get(q);
    }

    private static int nearest(Table t, int px, int pz) {
        int best = -1, bestD = Integer.MAX_VALUE;
        for (int dz = -SEARCH; dz <= SEARCH; dz++)
            for (int dx = -SEARCH; dx <= SEARCH; dx++) {
                int x = px + dx, z = pz + dz, d = dx * dx + dz * dz;
                if (x < 0 || z < 0 || x >= t.width || d >= bestD) continue;
                int q = z * t.width + x;
                if (!t.widths.containsKey(q)) continue;
                best = q;
                bestD = d;
            }
        return best;
    }

    private static Table table() {
        Table t = table;
        return t != null ? t : build();
    }

    private static synchronized Table build() {
        if (table != null) return table;
        Int2FloatOpenHashMap head = RiverFlow.headNow();
        int w = Math.max(1, RiverFlow.mapWidth());
        Int2FloatOpenHashMap widths = new Int2FloatOpenHashMap();
        Int2FloatOpenHashMap depths = new Int2FloatOpenHashMap();
        depths.defaultReturnValue(Float.NaN);
        float scale = 1.28f, min = 8;
        JsonObject doc = read();
        if (doc != null && doc.has("formula")) {
            JsonObject formula = doc.getAsJsonObject("formula");
            if (formula.has("scale")) scale = formula.get("scale").getAsFloat();
            if (formula.has("min")) min = formula.get("min").getAsFloat();
        }

        // water collected downstream: each pixel hands what it has to its lowest neighbour on the network
        int[] pixels = head.keySet().toIntArray();
        float[] heads = new float[pixels.length];
        Integer[] order = new Integer[pixels.length];
        for (int k = 0; k < pixels.length; k++) {
            heads[k] = head.get(pixels[k]);
            order[k] = k;
        }
        java.util.Arrays.sort(order, (a, b) -> Float.compare(heads[b], heads[a]));
        Int2FloatOpenHashMap upstream = new Int2FloatOpenHashMap();
        for (int k : order) {
            int p = pixels[k], x = p % w;
            float got = upstream.get(p) + 1;
            int low = -1;
            float lowHead = heads[k];
            int[] next = {x + 1 < w ? p + 1 : -1, x > 0 ? p - 1 : -1, p + w, p - w};
            for (int q : next) {
                if (q < 0 || !head.containsKey(q)) continue;
                float hq = head.get(q);
                if (hq < lowHead) {
                    lowHead = hq;
                    low = q;
                }
            }
            if (low >= 0) upstream.addTo(low, got);
            widths.put(p, Math.max(min, scale * (float) Math.sqrt(got)));
        }

        // the named rivers: the widest course within REACH of a pixel sets it
        Int2FloatOpenHashMap named = new Int2FloatOpenHashMap();
        int courses = 0;
        if (doc != null && doc.has("rivers")) for (JsonElement r : doc.getAsJsonArray("rivers")) {
            courses++;
            for (JsonElement e : r.getAsJsonObject().getAsJsonArray("points")) {
                JsonArray a = e.getAsJsonArray();
                int x = a.get(0).getAsInt(), z = a.get(1).getAsInt();
                float width = a.get(2).getAsFloat();
                float depth = a.size() > 3 ? a.get(3).getAsFloat() : Float.NaN;
                for (int dz = -REACH; dz <= REACH; dz++)
                    for (int dx = -REACH; dx <= REACH; dx++) {
                        int qx = x + dx, qz = z + dz;
                        if (qx < 0 || qz < 0 || qx >= w || dx * dx + dz * dz > REACH * REACH) continue;
                        int q = qz * w + qx;
                        if (!head.containsKey(q)) continue;
                        if (!named.containsKey(q) || named.get(q) < width) named.put(q, width);
                        if (!Float.isNaN(depth)) depths.put(q, depth);
                    }
            }
        }
        widths.putAll(named);
        table = new Table(w, widths, depths);
        MiddleEarth.LOGGER.logInfoMsg("River widths: %s river pixels, %s named courses".formatted(widths.size(), courses));
        return table;
    }

    private static JsonObject read() {
        try (InputStream in = RiverWidths.class.getClassLoader().getResourceAsStream(FILE)) {
            if (in == null) return null;
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            MiddleEarth.LOGGER.logError("River widths: could not read " + FILE + ": " + e);
            return null;
        }
    }
}
