package net.sevenstars.middleearth.features.generation.map;

import net.minecraft.registry.RegistryKey;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedBiomePool;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedCustomBiome;
import net.sevenstars.middleearth.features.generation.biomes.surface.RiverStyles;
import net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator;

import net.sevenstars.middleearth.features.water.RiverFlow;

import java.awt.image.BufferedImage;

/**
 * River channels. A painted river pixel is 64 blocks at 20 m a block, and the height blur widened it further,
 * so painted rivers (RIVER, MIRKWOOD_RIVER, GREAT_RIVER) only mark a course now. At bake time their blurred water is taken out, and a
 * channel of the river's own width is cut down the middle of the painted course: its centreline is the thinned spine of
 * the smoothed course with its spurs pruned, and the distance from that spine shapes a rounded bed and a short bank.
 * The channel is written into the height map's blue channel as codes above the plain depths (which stay under 128):
 * 128..191 a bed this many quarter blocks under the channel's surface, 192..255 a bank pulling the ground down to it.
 * The surface itself is worked out at runtime from the valley floor (MiddleEarthHeightMap.riverSurface), so a stream
 * coming down from the hills runs down with the land instead of being dug to the sea's level.
 */
public final class RiverChannels {
    public static final int CODE = 128;
    private static final int BANK_CODE = 192;
    private static final float WATER_LINE = MapBasedCustomBiome.DEFAULT_WATER_HEIGHT - MiddleEarthChunkGenerator.DIRT_HEIGHT;
    private static final float PLAIN_DEPTH_MAX = 24; // matches MiddleEarthHeightMap.WATER_MAX for the hill fade
    private static final int GROW = 20; // biome pixels a channel may spread past its painted band
    private static final float FALLBACK_WIDTH = 8; // blocks, where no river pixel is near
    private static final float DEPTH_PER_WIDTH = 0.1f;
    private static final float MIN_DEPTH = 2, MAX_DEPTH = 15;
    private static final float LEVEE = 1.3f;
    private static final int SPUR = 14;
    private static final int MOUTH = 8; // biome pixels a mouth runs on into the water it meets
    private static final int MOUTH_SEARCH = 20; // how far from a river's end its lake or sea may lie
    private static final int MOUTH_WIDTH = 4; // biome pixels either side of a run-on mouth the channel may cut
    private static final int TAPER = 16; // biome pixels over which a river narrows to its source // biome pixels of side branch the spine drops

    private RiverChannels() {
    }

    // runtime

    public static boolean isCode(int blue) {
        return blue >= CODE;
    }

    public static boolean isBed(int blue) {
        return blue >= CODE && blue < BANK_CODE;
    }

    /** The water line under the sea's, as a land height: the lowest a channel's surface may sit. */
    public static float seaLine() {
        return WATER_LINE;
    }

    /**
     * The ground under a channel code, from the ground the land would have there and the channel's water surface. A bank
     * is pulled down towards the water but never left under LEVEE above it, so a river can't spill over low ground beside
     * it; only at the sea's own level, where a river opens into the sea, is no bank raised.
     */
    public static float apply(int blue, float land, float surface) {
        if (blue < BANK_CODE) return Math.min(land, surface - (blue - CODE) / 4f);
        float w = (blue - BANK_CODE) / 63f;
        float top = surface + 0.8f;
        float ground = land > top ? land + (top - land) * w : land;
        return surface > WATER_LINE + 0.5f ? Math.max(ground, surface + LEVEE) : ground;
    }

    /** How much of the terrain noise a column keeps: little on a bed, so a stream never breaks its own surface. */
    public static float noiseScale(int blue) {
        if (blue < CODE) return 1;
        if (blue < BANK_CODE) return 0.1f;
        return 1 - 0.9f * (blue - BANK_CODE) / 63f;
    }

    /** A plain river depth for the hill and landform fades. */
    public static float fadeDepth(int blue) {
        if (blue < CODE) return blue;
        if (blue < BANK_CODE) return PLAIN_DEPTH_MAX;
        return PLAIN_DEPTH_MAX * (blue - BANK_CODE) / 63f;
    }

    // bake

    /** Per-region channel field, on the padded biome image. */
    public static final class Field {
        final int width, height;
        final byte[] mask;
        final short[] code; // blue code per biome pixel, 0 where none

        Field(int width, int height) {
            this.width = width;
            this.height = height;
            this.mask = new byte[width * height];
            this.code = new short[width * height];
        }

        /** Before the blur: small rivers lose their plain water so the blur doesn't spread it. */
        public void clearWater(BufferedImage heights, int offset) {
            for (int z = 0; z < heights.getHeight(); z++) {
                int bz = z + offset;
                if (bz < 0 || bz >= height) continue;
                for (int x = 0; x < heights.getWidth(); x++) {
                    int bx = x + offset;
                    if (bx < 0 || bx >= width || mask[bz * width + bx] == 0) continue;
                    heights.setRGB(x, z, heights.getRGB(x, z) & 0xFFFFFF00);
                }
            }
        }

        /** After the blur: the channel codes go in over whatever the blur left. */
        public void cut(BufferedImage blurred, int offset) {
            for (int z = 0; z < blurred.getHeight(); z++) {
                int bz = z + offset;
                if (bz < 0 || bz >= height) continue;
                for (int x = 0; x < blurred.getWidth(); x++) {
                    int bx = x + offset;
                    if (bx < 0 || bx >= width) continue;
                    int c = code[bz * width + bx];
                    if (c == 0) continue;
                    blurred.setRGB(x, z, (blurred.getRGB(x, z) & 0xFFFFFF00) | c);
                }
            }
        }
    }

    /**
     * Builds the field for one region. Global final pixel of biome pixel (bx, bz) is (originX + bx, originZ + bz);
     * the painted map's pixel is that shifted down by the map iteration.
     */
    public static Field field(BufferedImage biomes, int originX, int originZ) {
        int w = biomes.getWidth(), h = biomes.getHeight();
        Field f = new Field(w, h);
        int[] rgb = biomes.getRGB(0, 0, w, h, null, 0, w);
        // 1 a small river, 2 standing water it can run into (sea, lake, pond), 3 a bigger river, 0 anything else
        it.unimi.dsi.fastutil.ints.Int2ByteOpenHashMap small = new it.unimi.dsi.fastutil.ints.Int2ByteOpenHashMap();
        byte[] wet = new byte[w * h];
        boolean any = false;
        for (int i = 0; i < rgb.length; i++) {
            int c = rgb[i] & 0xFFFFFF;
            byte s;
            if (small.containsKey(c)) s = small.get(c);
            else {
                MapBasedCustomBiome b = MapBasedBiomePool.getBiomeByColor(c);
                RegistryKey<Biome> key = b != null ? b.getBiomeKey() : null;
                s = (byte) (key != null && RiverStyles.channelled(key) ? 1 : RiverFlow.standing(key) ? 2 : key != null && RiverFlow.isRiver(key) ? 3 : 0);
                small.put(c, s);
            }
            f.mask[i] = (byte) (s == 1 ? 1 : 0);
            wet[i] = s;
            any |= s == 1;
        }
        if (!any) return f;

        // the painted course, smoothed so its stair-stepped edges don't grow spurs, thinned to a one-pixel spine and
        // its short side branches pruned; the channel is cut at a distance from that spine
        byte[] smooth = smoothMask(f.mask, w, h);
        for (int i = 0; i < smooth.length; i++) if (smooth[i] != 0 && wet[i] == 0) f.mask[i] = 1;
        byte[] spine = prune(thin(smooth, w, h), w, h, SPUR);
        // an end within MOUTH_SEARCH pixels of a lake or sea is a mouth: the painted course often stops short of the
        // shore, so the channel is run on to the nearest water and MOUTH pixels into it, its bed cutting through the
        // shore (only the bed in the water: no bank is raised there). Any other end is a source, where the river narrows
        // and shallows to a point rather than ending in a round pool.
        byte[] reach = f.mask.clone();
        it.unimi.dsi.fastutil.ints.IntOpenHashSet mouths = extendMouths(spine, wet, f.mask, reach, w, h);
        float[] taper = taper(spine, wet, mouths, w, h);
        // a wide river needs more room than its painted band: the channel may spread GROW pixels past it onto dry land
        short[] out = chamfer(allOf(w, h), w, h, reach);
        for (int i = 0; i < reach.length; i++) if (reach[i] == 0 && wet[i] == 0 && out[i] <= GROW * 3) reach[i] = 1;
        // each spine point reaches out its half width plus its bank; where several reach a pixel the one reaching
        // furthest past it wins, so a wide river's channel runs on over a tributary's last stretch without a notch
        it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap sizes = new it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap();
        int shift = MiddleEarthMapConfigs.MAP_ITERATION;
        int[] cover = new int[w * h], from = new int[w * h];
        it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap halfOf = new it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap();
        it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap depthOf = new it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap();
        java.util.Arrays.fill(cover, Integer.MIN_VALUE);
        java.util.Arrays.fill(from, -1);
        for (int i = 0; i < spine.length; i++) {
            if (spine[i] == 0 || reach[i] == 0) continue;
            int px = (originX + i % w) >> shift, pz = (originZ + i / w) >> shift;
            long size = sizes.computeIfAbsent(((long) px << 32) | (pz & 0xFFFFFFFFL), k -> size(px, pz));
            float full = Float.intBitsToFloat((int) (size >>> 32)), ford = Float.intBitsToFloat((int) size);
            float hw = full / 2 / MiddleEarthMapConfigs.PIXEL_WEIGHT * taper[i];
            float depth = (Float.isNaN(ford) ? Math.max(MIN_DEPTH, Math.min(MAX_DEPTH, full * DEPTH_PER_WIDTH)) : ford) * taper[i];
            halfOf.put(i, hw);
            depthOf.put(i, depth);
            cover[i] = Math.round((hw + Math.max(2f, hw)) * 3);
            from[i] = i;
        }
        spread(cover, from, reach, w, h);

        for (int z = 0; z < h; z++) {
            for (int x = 0; x < w; x++) {
                int i = z * w + x;
                int s = from[i];
                if (reach[i] == 0 || s < 0 || cover[i] < 0) continue;
                float hw = halfOf.get(s), depth = depthOf.get(s);
                float bank = Math.max(2f, hw);
                float d = hw + bank - cover[i] / 3f;
                if (d < hw) {
                    float q = d / hw;
                    f.code[i] = (short) (CODE + Math.min(63, Math.round(depth * (1 - q * q) * 4)));
                } else if (d <= hw + bank && wet[i] <= 1) {
                    f.code[i] = (short) (BANK_CODE + Math.round((1 - (d - hw) / bank) * 63));
                }
            }
        }
        return f;
    }

    // three running box blurs of radius 2 (near a gaussian of 2.5 pixels), kept where over half
    private static byte[] smoothMask(byte[] mask, int w, int h) {
        int[] a = new int[w * h], t = new int[w * h];
        for (int i = 0; i < a.length; i++) a[i] = mask[i] != 0 ? 1 << 16 : 0;
        for (int pass = 0; pass < 3; pass++) {
            boxRows(a, t, w, h, 2);
            boxColumns(t, a, w, h, 2);
        }
        byte[] out = new byte[w * h];
        for (int i = 0; i < a.length; i++) out[i] = (byte) (a[i] > 1 << 15 ? 1 : 0);
        return out;
    }

    private static void boxRows(int[] in, int[] out, int w, int h, int r) {
        int n = 2 * r + 1;
        for (int z = 0; z < h; z++) {
            int row = z * w;
            long sum = 0;
            for (int k = -r; k <= r; k++) sum += in[row + Math.max(0, Math.min(w - 1, k))];
            for (int x = 0; x < w; x++) {
                out[row + x] = (int) (sum / n);
                sum += in[row + Math.min(w - 1, x + r + 1)] - in[row + Math.max(0, x - r)];
            }
        }
    }

    private static void boxColumns(int[] in, int[] out, int w, int h, int r) {
        int n = 2 * r + 1;
        for (int x = 0; x < w; x++) {
            long sum = 0;
            for (int k = -r; k <= r; k++) sum += in[Math.max(0, Math.min(h - 1, k)) * w + x];
            for (int z = 0; z < h; z++) {
                out[z * w + x] = (int) (sum / n);
                sum += in[Math.min(h - 1, z + r + 1) * w + x] - in[Math.max(0, z - r) * w + x];
            }
        }
    }

    // Zhang-Suen thinning, run only over the pixels still set
    private static byte[] thin(byte[] mask, int w, int h) {
        byte[] m = mask.clone();
        it.unimi.dsi.fastutil.ints.IntArrayList live = new it.unimi.dsi.fastutil.ints.IntArrayList();
        for (int z = 1; z < h - 1; z++)
            for (int x = 1; x < w - 1; x++) if (m[z * w + x] != 0) live.add(z * w + x);
        for (int i = 0; i < m.length; i++) {
            int x = i % w, z = i / w;
            if (x == 0 || z == 0 || x == w - 1 || z == h - 1) m[i] = 0;
        }
        it.unimi.dsi.fastutil.ints.IntArrayList gone = new it.unimi.dsi.fastutil.ints.IntArrayList();
        boolean changed = true;
        while (changed) {
            changed = false;
            for (int step = 0; step < 2; step++) {
                gone.clear();
                for (int k = 0; k < live.size(); k++) {
                    int i = live.getInt(k);
                    if (m[i] == 0) continue;
                    int p2 = m[i - w], p3 = m[i - w + 1], p4 = m[i + 1], p5 = m[i + w + 1], p6 = m[i + w], p7 = m[i + w - 1], p8 = m[i - 1], p9 = m[i - w - 1];
                    int b = p2 + p3 + p4 + p5 + p6 + p7 + p8 + p9;
                    if (b < 2 || b > 6) continue;
                    int a = (p2 == 0 && p3 == 1 ? 1 : 0) + (p3 == 0 && p4 == 1 ? 1 : 0) + (p4 == 0 && p5 == 1 ? 1 : 0) + (p5 == 0 && p6 == 1 ? 1 : 0)
                            + (p6 == 0 && p7 == 1 ? 1 : 0) + (p7 == 0 && p8 == 1 ? 1 : 0) + (p8 == 0 && p9 == 1 ? 1 : 0) + (p9 == 0 && p2 == 1 ? 1 : 0);
                    if (a != 1) continue;
                    if (step == 0 ? (p2 * p4 * p6 != 0 || p4 * p6 * p8 != 0) : (p2 * p4 * p8 != 0 || p2 * p6 * p8 != 0)) continue;
                    gone.add(i);
                }
                for (int k = 0; k < gone.size(); k++) m[gone.getInt(k)] = 0;
                changed |= !gone.isEmpty();
            }
            int keep = 0;
            for (int k = 0; k < live.size(); k++) if (m[live.getInt(k)] != 0) live.set(keep++, live.getInt(k));
            live.size(keep);
        }
        return m;
    }

    // drops side branches up to `length` pixels: ends are eaten back that far, then what is left regrows along the
    // spine as far again, which gives the real ends of a river back but not the spurs that were eaten away entirely
    private static byte[] prune(byte[] spine, int w, int h, int length) {
        byte[] s = spine.clone();
        it.unimi.dsi.fastutil.ints.IntArrayList on = new it.unimi.dsi.fastutil.ints.IntArrayList();
        for (int i = 0; i < s.length; i++) if (s[i] != 0) on.add(i);
        it.unimi.dsi.fastutil.ints.IntArrayList ends = new it.unimi.dsi.fastutil.ints.IntArrayList();
        for (int round = 0; round < length; round++) {
            ends.clear();
            for (int k = 0; k < on.size(); k++) {
                int i = on.getInt(k);
                if (s[i] != 0 && neighbours(s, i, w, h) <= 1) ends.add(i);
            }
            for (int k = 0; k < ends.size(); k++) s[ends.getInt(k)] = 0;
        }
        for (int round = 0; round < length; round++) {
            ends.clear();
            for (int k = 0; k < on.size(); k++) {
                int i = on.getInt(k);
                if (s[i] == 0 && neighbours(s, i, w, h) > 0) ends.add(i);
            }
            for (int k = 0; k < ends.size(); k++) s[ends.getInt(k)] = 1;
        }
        return s;
    }

    private static int neighbours(byte[] s, int i, int w, int h) {
        int x = i % w, z = i / w, n = 0;
        for (int dz = -1; dz <= 1; dz++)
            for (int dx = -1; dx <= 1; dx++) {
                if (dx == 0 && dz == 0) continue;
                int nx = x + dx, nz = z + dz;
                if (nx >= 0 && nz >= 0 && nx < w && nz < h && s[nz * w + nx] != 0) n++;
            }
        return n;
    }

    // 3-4 chamfer distance (in thirds of a pixel) inside the mask: from its edge, or from seed pixels when given
    private static short[] chamfer(byte[] mask, int w, int h, byte[] seeds) {
        return chamfer(mask, w, h, seeds, null);
    }

    // the same, and `from` is filled with the seed each pixel is nearest to (-1 where none reaches)
    private static short[] chamfer(byte[] mask, int w, int h, byte[] seeds, int[] from) {
        short[] d = new short[w * h];
        if (from != null) java.util.Arrays.fill(from, -1);
        for (int i = 0; i < d.length; i++) {
            if (mask[i] == 0) d[i] = seeds == null ? 0 : Short.MAX_VALUE;
            else d[i] = seeds != null && seeds[i] != 0 ? 0 : Short.MAX_VALUE;
            if (from != null && d[i] == 0 && mask[i] != 0) from[i] = i;
        }
        int[] fwd = {-1, -w, -w - 1, -w + 1}, back = {1, w, w + 1, w - 1};
        int[] cost = {3, 3, 4, 4};
        for (int pass = 0; pass < 2; pass++) {
            int[] off = pass == 0 ? fwd : back;
            for (int k = 0; k < w * h; k++) {
                int i = pass == 0 ? k : w * h - 1 - k;
                if (mask[i] == 0) continue;
                int x = i % w, z = i / w;
                for (int n = 0; n < 4; n++) {
                    int dx = n == 0 ? (pass == 0 ? -1 : 1) : n == 1 ? 0 : n == 2 ? (pass == 0 ? -1 : 1) : (pass == 0 ? 1 : -1);
                    int dz = n == 0 ? 0 : (pass == 0 ? -1 : 1);
                    if (x + dx < 0 || x + dx >= w || z + dz < 0 || z + dz >= h) continue;
                    int j = i + off[n];
                    int v = d[j] + cost[n];
                    if (v < d[i]) {
                        d[i] = (short) Math.min(Short.MAX_VALUE, v);
                        if (from != null) from[i] = from[j];
                    }
                }
            }
        }
        return d;
    }

    // a chamfer pass of what's left of each seed's reach (in thirds of a pixel) inside the mask, keeping the most
    private static void spread(int[] cover, int[] from, byte[] mask, int w, int h) {
        int[] fwd = {-1, -w, -w - 1, -w + 1}, back = {1, w, w + 1, w - 1};
        int[] cost = {3, 3, 4, 4};
        for (int pass = 0; pass < 2; pass++) {
            int[] off = pass == 0 ? fwd : back;
            for (int k = 0; k < w * h; k++) {
                int i = pass == 0 ? k : w * h - 1 - k;
                if (mask[i] == 0) continue;
                int x = i % w, z = i / w;
                for (int n = 0; n < 4; n++) {
                    int dx = n == 0 ? (pass == 0 ? -1 : 1) : n == 1 ? 0 : n == 2 ? (pass == 0 ? -1 : 1) : (pass == 0 ? 1 : -1);
                    int dz = n == 0 ? 0 : (pass == 0 ? -1 : 1);
                    if (x + dx < 0 || x + dx >= w || z + dz < 0 || z + dz >= h) continue;
                    int j = i + off[n];
                    if (cover[j] == Integer.MIN_VALUE) continue;
                    int v = cover[j] - cost[n];
                    if (v > cover[i]) {
                        cover[i] = v;
                        from[i] = from[j];
                    }
                }
            }
        }
    }

    // runs each mouth on to its water (see field); returns the spine ends that were mouths
    private static it.unimi.dsi.fastutil.ints.IntOpenHashSet extendMouths(byte[] spine, byte[] wet, byte[] mask, byte[] reach, int w, int h) {
        it.unimi.dsi.fastutil.ints.IntOpenHashSet mouths = new it.unimi.dsi.fastutil.ints.IntOpenHashSet();
        it.unimi.dsi.fastutil.ints.IntArrayList ends = new it.unimi.dsi.fastutil.ints.IntArrayList();
        for (int i = 0; i < spine.length; i++) if (spine[i] != 0 && neighbours(spine, i, w, h) == 1) ends.add(i);
        for (int k = 0; k < ends.size(); k++) {
            int end = ends.getInt(k), ex = end % w, ez = end / w;
            int target = -1, best = Integer.MAX_VALUE;
            for (int dz = -MOUTH_SEARCH; dz <= MOUTH_SEARCH; dz++)
                for (int dx = -MOUTH_SEARCH; dx <= MOUTH_SEARCH; dx++) {
                    int nx = ex + dx, nz = ez + dz, dd = dx * dx + dz * dz;
                    if (nx < 0 || nz < 0 || nx >= w || nz >= h || dd >= best || dd > MOUTH_SEARCH * MOUTH_SEARCH) continue;
                    if (wet[nz * w + nx] == 2) {
                        best = dd;
                        target = nz * w + nx;
                    }
                }
            if (target < 0) continue;
            mouths.add(end);
            float dx = target % w - ex, dz = target / w - ez, len = (float) Math.sqrt(dx * dx + dz * dz);
            if (len > 0) {
                dx /= len;
                dz /= len;
            }
            for (int step = 1; step <= Math.round(len) + MOUTH; step++) {
                int x = Math.round(ex + dx * step), z = Math.round(ez + dz * step);
                if (x < 0 || z < 0 || x >= w || z >= h) break;
                spine[z * w + x] = 1;
                for (int oz = -MOUTH_WIDTH; oz <= MOUTH_WIDTH; oz++)
                    for (int ox = -MOUTH_WIDTH; ox <= MOUTH_WIDTH; ox++) {
                        int nx = x + ox, nz = z + oz;
                        if (nx < 0 || nz < 0 || nx >= w || nz >= h || ox * ox + oz * oz > MOUTH_WIDTH * MOUTH_WIDTH) continue;
                        int j = nz * w + nx;
                        reach[j] = 1;
                        if (wet[j] == 0) mask[j] = 1;
                    }
            }
        }
        return mouths;
    }

    // along the spine, from each end that isn't at a sea or lake (a source), 0.3 at the end rising to 1 TAPER pixels in
    private static float[] taper(byte[] spine, byte[] wet, it.unimi.dsi.fastutil.ints.IntSet mouths, int w, int h) {
        float[] t = new float[w * h];
        java.util.Arrays.fill(t, 1);
        int[] dist = new int[w * h];
        java.util.Arrays.fill(dist, Integer.MAX_VALUE);
        it.unimi.dsi.fastutil.ints.IntArrayList edge = new it.unimi.dsi.fastutil.ints.IntArrayList();
        for (int i = 0; i < spine.length; i++) {
            if (spine[i] == 0 || neighbours(spine, i, w, h) != 1 || mouths.contains(i) || nearWater(wet, i, w, h, 4)) continue;
            dist[i] = 0;
            edge.add(i);
        }
        for (int step = 1; step <= TAPER && !edge.isEmpty(); step++) {
            it.unimi.dsi.fastutil.ints.IntArrayList next = new it.unimi.dsi.fastutil.ints.IntArrayList();
            for (int k = 0; k < edge.size(); k++) {
                int i = edge.getInt(k), x = i % w, z = i / w;
                for (int dz = -1; dz <= 1; dz++)
                    for (int dx = -1; dx <= 1; dx++) {
                        int nx = x + dx, nz = z + dz;
                        if (nx < 0 || nz < 0 || nx >= w || nz >= h) continue;
                        int j = nz * w + nx;
                        if (spine[j] == 0 || dist[j] <= step) continue;
                        dist[j] = step;
                        next.add(j);
                    }
            }
            edge = next;
        }
        for (int i = 0; i < t.length; i++) if (dist[i] != Integer.MAX_VALUE) t[i] = 0.3f + 0.7f * Math.min(1f, dist[i] / (float) TAPER);
        return t;
    }

    private static boolean nearWater(byte[] wet, int i, int w, int h, int r) {
        int x = i % w, z = i / w;
        for (int dz = -r; dz <= r; dz++)
            for (int dx = -r; dx <= r; dx++) {
                int nx = x + dx, nz = z + dz;
                if (nx >= 0 && nz >= 0 && nx < w && nz < h && wet[nz * w + nx] != 0) return true;
            }
        return false;
    }

    // full width and ford depth (NaN when none) of a painted pixel, packed as two float bit patterns
    private static long size(int px, int pz) {
        float width = RiverWidths.width(px, pz);
        if (Float.isNaN(width)) width = FALLBACK_WIDTH;
        return ((long) Float.floatToIntBits(width) << 32) | (Float.floatToIntBits(RiverWidths.depth(px, pz)) & 0xFFFFFFFFL);
    }

    private static byte[] allOf(int w, int h) {
        byte[] a = new byte[w * h];
        java.util.Arrays.fill(a, (byte) 1);
        return a;
    }
}
