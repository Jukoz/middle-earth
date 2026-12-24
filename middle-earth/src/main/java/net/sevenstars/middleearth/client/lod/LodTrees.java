package net.sevenstars.middleearth.client.lod;

import com.google.gson.stream.JsonReader;
import it.unimi.dsi.fastutil.bytes.ByteArrayList;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.FoliageColors;
import org.lwjgl.system.MemoryUtil;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The far view's trees from data/me/lod/tree_silhouettes.json (made by TreeSilhouetteTests): every tree the
 * biomes grow, flattened to a front, a side and a top view one pixel per block, and each biome's trees per chunk by
 * species. A far tree is the two views as crossed cut-out cards textured from one atlas (laid out here, uploaded by
 * LodTreeCards). Trees found in loaded chunks (LodTreeCache) are matched to the closest view by wood, height and width.
 */
@Environment(EnvType.CLIENT)
final class LodTrees {
    static final int GRID = 4;

    /** atlas: the front, side and top content rects in the card atlas, {fx, fy, sx, sy, tx, ty} in texels (filled once at load) */
    record View(int x0, int z0, int y0, int w, int d, int h, byte[] front, byte[] side, byte[] top, short[] topY, int[] atlas) {
    }

    record Mix(float perChunk, String[] species, float[] cumulative) {
        String pick(float r) {
            for (int i = 0; i < cumulative.length; i++) if (r <= cumulative[i]) return species[i];
            return species[species.length - 1];
        }
    }

    private static volatile boolean loaded;
    private static volatile boolean done;
    private static Block[] palette = new Block[0];
    private static final Map<String, View[]> TREES = new HashMap<>();
    private static final Map<String, Mix> BIOMES = new HashMap<>();

    private LodTrees() {
    }

    static boolean available() {
        load();
        return !TREES.isEmpty();
    }

    static final int MIN_TREE_HEIGHT = 4;

    private static final Mix NO_MIX = new Mix(0, new String[0], new float[0]);
    private static final Map<Identifier, Mix> BY_ID = new java.util.concurrent.ConcurrentHashMap<>();

    static Mix mix(Identifier biome) {
        load();
        if (biome == null) return null;
        if (!done) return BIOMES.get(biome.toString());
        Mix m = BY_ID.computeIfAbsent(biome, id -> {
            Mix found = BIOMES.get(id.toString());
            return found != null ? found : NO_MIX;
        });
        return m == NO_MIX ? null : m;
    }

    static View[] views(String species) {
        return TREES.get(species);
    }

    private static void load() {
        if (!done) loadOnce();
    }

    private static synchronized void loadOnce() {
        if (loaded) return;
        loaded = true;
        // a freshly generated file in the game folder wins; otherwise the copy shipped in the jar
        Path file = FabricLoader.getInstance().getGameDir().resolve("data/me/lod/tree_silhouettes.json");
        try (java.io.Reader in = open(file)) {
            if (in == null) return;
            read(new JsonReader(in));
            layout();
        } catch (Exception ex) {
            TREES.clear();
            BIOMES.clear();
            org.slf4j.LoggerFactory.getLogger("ME long views").warn("Tree silhouettes unreadable: {}", file, ex);
        } finally {
            done = true;
        }
    }

    /** true once the silhouettes have been read; never blocks (false while loading, or when there are none) */
    static boolean ready() {
        return done && !TREES.isEmpty();
    }

    /** true once loading has finished without any silhouettes */
    static boolean absent() {
        return done && TREES.isEmpty();
    }

    // card atlas: every view's front, side and top, S texels per block (4 on High: each block its own texture boxed down,
    // 1 otherwise). Slots start on a 4-block grid, padded to it, with a 4-block gutter, so the coarser mips (down to a
    // quarter texel per block) never mix two views
    private static int S = 1;
    private static int SLOT = 4;
    private static int atlasW, atlasH;

    /** atlas texels per block, fixed when the atlas is laid out */
    static int texelsPerBlock() {
        return S;
    }

    static int atlasMips() {
        return 3 + Integer.numberOfTrailingZeros(S);
    }
    // texel alpha: 0 empty, TINTED a leaf taking the tree's biome foliage colour (rgb is the untinted texture), SOLID as is
    static final int ALPHA_TINTED = 153, ALPHA_SOLID = 255;

    static int atlasWidth() {
        return atlasW;
    }

    static int atlasHeight() {
        return atlasH;
    }

    private static int pad(int v) {
        return (v + SLOT - 1) / SLOT * SLOT;
    }

    // shelves, tallest first; content sits at the bottom-left of its slot
    private static void layout() {
        int maxSize = maxTextureSize();
        layout(net.sevenstars.middleearth.client.settings.MeOptions.farTreeDetail() >= 2 ? 4 : 1, maxSize);
        // the High atlas can outgrow what the GPU takes (8192 on many integrated chips): fall back to a texel per block
        if (atlasH > maxSize && S > 1) layout(1, maxSize);
        if (atlasH > maxSize) {
            org.slf4j.LoggerFactory.getLogger("ME long views").warn("Tree card atlas {}x{} exceeds the GPU's {} texture limit; far trees are off", atlasW, atlasH, maxSize);
            TREES.clear();
            BIOMES.clear();
        }
    }

    // the device's limit once the renderer is up; before that the common floor of the GPUs the game runs on
    private static int maxTextureSize() {
        try {
            var device = com.mojang.blaze3d.systems.RenderSystem.tryGetDevice();
            if (device != null && device.getMaxTextureSize() > 0) return device.getMaxTextureSize();
        } catch (Throwable ignored) {
        }
        return 8192;
    }

    private static void layout(int texelsPerBlock, int maxSize) {
        S = texelsPerBlock;
        SLOT = 4 * S;
        List<View> all = new ArrayList<>();
        for (View[] vs : TREES.values()) java.util.Collections.addAll(all, vs);
        List<int[]> slots = new ArrayList<>();   // {w, h, view, side} in texels
        long area = 0;
        for (int i = 0; i < all.size(); i++) {
            View v = all.get(i);
            slots.add(new int[]{v.w() * S, v.h() * S, i, 0});
            slots.add(new int[]{v.d() * S, v.h() * S, i, 1});
            slots.add(new int[]{v.w() * S, v.d() * S, i, 2});
            area += (long) (pad(v.w() * S) + pad(v.d() * S) + 2 * SLOT) * (pad(v.h() * S) + SLOT) + (long) (pad(v.w() * S) + SLOT) * (pad(v.d() * S) + SLOT);
        }
        slots.sort((a, b) -> Integer.compare(pad(b[1]), pad(a[1])));
        int width = 256;
        int maxWidth = Math.min(8192, Integer.highestOneBit(Math.max(256, maxSize)));
        while ((long) width * width < area * 2 && width < maxWidth) width *= 2;
        int x = SLOT, y = SLOT, shelf = 0;
        for (int[] s : slots) {
            int pw = pad(s[0]), ph = pad(s[1]);
            if (x + pw + SLOT > width) {
                x = SLOT;
                y += shelf + SLOT;
                shelf = 0;
            }
            int[] rect = all.get(s[2]).atlas();
            rect[s[3] * 2] = x;
            rect[s[3] * 2 + 1] = y + ph - s[1];
            x += pw + SLOT;
            shelf = Math.max(shelf, ph);
        }
        atlasW = width;
        atlasH = pad(y + shelf + SLOT);
    }

    // one atlas level in native memory, read and written as ARGB: the atlas is built straight into the images it is
    // uploaded from, with no int[] copy of it on the heap beside them
    private static final class Level {
        final NativeImage image;
        final long ptr;
        final int w, h;

        Level(int w, int h) {
            this.w = w;
            this.h = h;
            image = new NativeImage(w, h, false);
            ptr = image.imageId();
            MemoryUtil.memSet(ptr, 0, (long) w * h * 4);
        }

        int get(int x, int y) {
            return swapRedBlue(MemoryUtil.memGetInt(at(x, y)));
        }

        void set(int x, int y, int argb) {
            MemoryUtil.memPutInt(at(x, y), swapRedBlue(argb));
        }

        private long at(int x, int y) {
            if (x < 0 || y < 0 || x >= w || y >= h) throw new IndexOutOfBoundsException("atlas texel " + x + ", " + y + " outside " + w + "x" + h);
            return ptr + ((long) y * w + x) * 4;
        }
    }

    // ARGB <-> the image's ABGR words
    private static int swapRedBlue(int c) {
        return c & 0xFF00FF00 | (c >>> 16 & 0xFF) | (c & 0xFF) << 16;
    }

    /** Off-thread: the atlas and its coarser mips as images (level i is (w >> i) x (h >> i)); the caller closes them. */
    static NativeImage[] atlasImages() {
        int w = atlasW, h = atlasH;
        int mips = atlasMips();
        Level[] levels = new Level[mips];
        try {
            buildAtlas(levels, w, h);
        } catch (Throwable e) {
            for (Level level : levels) if (level != null) level.image.close();
            throw e;
        }
        NativeImage[] images = new NativeImage[mips];
        for (int l = 0; l < mips; l++) images[l] = levels[l].image;
        return images;
    }

    private static void buildAtlas(Level[] levels, int w, int h) {
        int mips = levels.length;
        Level base = levels[0] = new Level(w, h);
        int[] colours = new int[palette.length];
        int[][] sides = new int[palette.length][], tops = new int[palette.length][];
        for (int i = 1; i < palette.length; i++) {
            colours[i] = texel(i);
            sides[i] = detail(i, colours[i], Direction.NORTH);
            tops[i] = detail(i, colours[i], Direction.UP);
        }
        for (View[] vs : TREES.values()) {
            for (View v : vs) {
                blit(base, v.front(), v.w(), v.h(), v.atlas()[0], v.atlas()[1], colours, sides);
                blit(base, v.side(), v.d(), v.h(), v.atlas()[2], v.atlas()[3], colours, sides);
                blitTop(base, v, colours, tops);
            }
        }
        dilate(base);
        for (int l = 1; l < mips; l++) {
            int nw = (w >> (l - 1)) >> 1, nh = (h >> (l - 1)) >> 1;
            Level prev = levels[l - 1], next = levels[l] = new Level(nw, nh);
            for (int y = 0; y < nh; y++) {
                for (int x = 0; x < nw; x++) {
                    int n = 0, tinted = 0, r = 0, g = 0, b = 0;
                    for (int k = 0; k < 4; k++) {
                        int c = prev.get(x * 2 + (k & 1), y * 2 + (k >> 1));
                        int a = c >>> 24;
                        if (a == 0) continue;
                        n++;
                        if (a == ALPHA_TINTED) tinted++;
                        r += (c >> 16) & 0xFF;
                        g += (c >> 8) & 0xFF;
                        b += c & 0xFF;
                    }
                    // half covered or more stays (a one-texel trunk still covers two of four); a lone leaf texel stays on
                    // one place in four of an ordered pattern, so thin crowns keep their share of cover instead of
                    // thinning away mip by mip; the commoner kind wins
                    boolean keep = n >= 2 || n == 1 && ((x ^ y) & 1) == 0 && (((x >> 1) ^ (y >> 1)) & 1) == 0;
                    int a = keep ? (tinted * 2 >= n ? ALPHA_TINTED : ALPHA_SOLID) : 0;
                    if (n > 0) next.set(x, y, a << 24 | (r / n) << 16 | (g / n) << 8 | (b / n));
                }
            }
            dilate(next);
        }
    }

    // tinted leaves keep their untinted texture for the shader to tint per tree; fixed tints and untinted blocks are baked
    private static int texel(int index) {
        Block block = palette[index];
        if (block == null) return 0;
        // hanging roots and vines are thin strands up close, but a silhouette fills every texel they cross and they
        // would read as solid grey curtains, so the far cards leave them out
        String path = Registries.BLOCK.getId(block).getPath();
        if (path.contains("hanging") || path.equals("vine") || block instanceof net.minecraft.block.VineBlock) return 0;
        int c = LodColours.face(block, Direction.NORTH);
        if ((c & LodColours.TINTED) == 0) return ALPHA_SOLID << 24 | (c & 0xFFFFFF);
        int t;
        try {
            t = MinecraftClient.getInstance().getBlockColors().getColor(block.getDefaultState(), null, null, 0);
        } catch (Throwable ignored) {
            t = -1;
        }
        // a tinted face with no colour provider draws its texture as it is in game (the fruit-tree leaves are coloured)
        if (t == -1) return ALPHA_SOLID << 24 | (c & 0xFFFFFF);
        if (t == FoliageColors.DEFAULT) return ALPHA_TINTED << 24 | (c & 0xFFFFFF);
        return ALPHA_SOLID << 24 | LodTiles.tint(c & 0xFFFFFF, t & 0xFFFFFF);
    }

    // view rows run bottom-up; the atlas holds them upright, S x S texels a block. Leaves are shaded for volume: the
    // crown's underside and its inside (blocks two or more in from the outline) darker, its outer top leaves full bright,
    // each block a touch lighter or darker than the next as real leaves catch the light, so a card reads as a rounded,
    // leafy crown rather than a flat cut-out. On High each block carries its own texture boxed down: its gaps let the
    // sky through on the crown's outline and show the shade inside it everywhere else
    private static void blit(Level dst, byte[] pix, int pw, int ph, int fx, int fy, int[] colours, int[][] detail) {
        int leafLow = ph, leafHigh = -1;
        for (int r = 0; r < ph; r++) {
            for (int k = 0; k < pw; k++) {
                if (isLeaf(pix[r * pw + k] & 0xFF)) {
                    leafLow = Math.min(leafLow, r);
                    leafHigh = Math.max(leafHigh, r);
                }
            }
        }
        for (int r = 0; r < ph; r++) {
            for (int k = 0; k < pw; k++) {
                int idx = pix[r * pw + k] & 0xFF;
                if (idx <= 0 || idx >= colours.length || colours[idx] == 0) continue;
                float f = 1f;
                boolean leaf = isLeaf(idx);
                int inside = 0;
                if (leaf) {
                    float up = leafHigh > leafLow ? (r - leafLow) / (float) (leafHigh - leafLow) : 1f;
                    inside = Math.min(2, depthIn(pix, pw, ph, k, r));
                    f = (0.8f + 0.2f * up) * (1f - 0.08f * inside) * blockTone(fx + k, fy + r);
                } else if (leafHigh >= 0) {
                    // wood under and inside a crown stands in its shade, so long bare trunks read dark like a real forest's understory
                    f = r < leafLow ? 0.45f : 0.7f;
                }
                put(dst, fx + k * S, fy + (ph - 1 - r) * S, colours[idx], detail[idx], f, leaf && inside > 0);
            }
        }
    }

    // the top view, north to south, lighter where the crown stands higher
    private static void blitTop(Level dst, View v, int[] colours, int[][] detail) {
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
        for (int i = 0; i < v.top().length; i++) {
            if ((v.top()[i] & 0xFF) == 0) continue;
            lo = Math.min(lo, v.topY()[i]);
            hi = Math.max(hi, v.topY()[i]);
        }
        int tx = v.atlas()[4], ty = v.atlas()[5], vw = v.w();
        byte[] top = v.top();
        for (int z = 0; z < v.d(); z++) {
            for (int x = 0; x < vw; x++) {
                int i = z * vw + x, idx = top[i] & 0xFF;
                if (idx <= 0 || idx >= colours.length || colours[idx] == 0) continue;
                float up = hi > lo ? (v.topY()[i] - lo) / (float) (hi - lo) : 1f;
                boolean edge = x == 0 || z == 0 || x == vw - 1 || z == v.d() - 1 || top[i - 1] == 0 || top[i + 1] == 0 || top[i - vw] == 0 || top[i + vw] == 0;
                put(dst, tx + x * S, ty + z * S, colours[idx], detail[idx], (0.82f + 0.18f * up) * blockTone(tx + x, ty + z), !edge);
            }
        }
    }

    // one block's S x S texels: its texture boxed down (or its mean colour), shaded by f. A gap in the texture is the
    // sky on the crown's outline, and inside the crown (filled) the shade of the leaves behind it
    private static void put(Level dst, int x0, int y0, int flat, int[] detail, float f, boolean filled) {
        for (int sy = 0; sy < S; sy++) {
            for (int sx = 0; sx < S; sx++) {
                int c = detail != null ? detail[sy * S + sx] : flat;
                if (c >>> 24 == 0) {
                    if (filled) dst.set(x0 + sx, y0 + sy, shade(flat, 0.55f));
                    continue;
                }
                dst.set(x0 + sx, y0 + sy, shade(c, f));
            }
        }
    }

    // a block's own tone, ±5%, the same atlas place always the same
    private static float blockTone(int a, int b) {
        int h = a * 73856093 ^ b * 19349663;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        h ^= h >>> 15;
        return 0.95f + (h & 0xFF) / 255f * 0.1f;
    }

    // a block's texture boxed down to S x S, in the atlas's own terms: alpha its kind (TINTED or SOLID, 0 a gap) and its
    // colour as the flat texel gives it (a fixed tint carried over channel by channel); null on Low/Medium
    private static int[] detail(int index, int flat, Direction face) {
        if (S == 1 || flat == 0 || palette[index] == null) return null;
        int[] p = LodColours.pattern(palette[index], face, S);
        if (p == null) return null;
        int avg = LodColours.face(palette[index], face) & 0xFFFFFF, kind = flat >>> 24;
        int[] out = new int[S * S];
        for (int i = 0; i < out.length; i++) {
            int c = p[i];
            if (c >>> 24 == 0) continue;
            int rgb = 0;
            for (int ch = 16; ch >= 0; ch -= 8) {
                int a = Math.max(1, (avg >> ch) & 0xFF), want = (flat >> ch) & 0xFF;
                rgb |= Math.min(255, ((c >> ch) & 0xFF) * want / a) << ch;
            }
            out[i] = kind << 24 | rgb;
        }
        return out;
    }

    /** a view's crown height for its top card: the mean top of its columns over the foot, in blocks (topY counts from the view's bottom) */
    static float crownTop(View v) {
        double sum = 0;
        int n = 0;
        for (int i = 0; i < v.top().length; i++) {
            if ((v.top()[i] & 0xFF) == 0) continue;
            sum += v.y0() + v.topY()[i] + 1;
            n++;
        }
        return n == 0 ? v.y0() + v.h() : (float) (sum / n);
    }

    private static boolean isLeaf(int idx) {
        return idx > 0 && idx < palette.length && palette[idx] instanceof net.minecraft.block.LeavesBlock;
    }

    // how many texels in from the outline (0 on the edge), looked for up to two out
    private static int depthIn(byte[] pix, int pw, int ph, int k, int r) {
        for (int d = 1; d <= 2; d++) {
            for (int dy = -d; dy <= d; dy++) {
                for (int dx = -d; dx <= d; dx++) {
                    if (Math.max(Math.abs(dx), Math.abs(dy)) != d) continue;
                    int x = k + dx, y = r + dy;
                    if (x < 0 || y < 0 || x >= pw || y >= ph || (pix[y * pw + x] & 0xFF) == 0) return d - 1;
                }
            }
        }
        return 2;
    }

    private static int shade(int argb, float f) {
        int r = Math.min(255, Math.round(((argb >> 16) & 0xFF) * f)), g = Math.min(255, Math.round(((argb >> 8) & 0xFF) * f)), b = Math.min(255, Math.round((argb & 0xFF) * f));
        return argb & 0xFF000000 | r << 16 | g << 8 | b;
    }

    // empty texels beside filled ones take their colour (alpha stays 0), so blending towards the next mip never darkens.
    // Neighbours are read as they were before this pass: three rows kept as read, rolled down the image
    private static void dilate(Level img) {
        int w = img.w, h = img.h;
        int[] above = new int[w], row = new int[w], below = new int[w];
        readRow(img, 0, row);
        for (int y = 0; y < h; y++) {
            if (y + 1 < h) readRow(img, y + 1, below);
            for (int x = 0; x < w; x++) {
                if (row[x] != 0) continue;
                int n = 0, r = 0, g = 0, b = 0;
                for (int dy = -1; dy <= 1; dy++) {
                    if (y + dy < 0 || y + dy >= h) continue;
                    int[] src = dy < 0 ? above : dy == 0 ? row : below;
                    for (int dx = -1; dx <= 1; dx++) {
                        int xx = x + dx;
                        if (xx < 0 || xx >= w) continue;
                        int c = src[xx];
                        if (c >>> 24 == 0) continue;
                        n++;
                        r += (c >> 16) & 0xFF;
                        g += (c >> 8) & 0xFF;
                        b += c & 0xFF;
                    }
                }
                if (n > 0) img.set(x, y, (r / n) << 16 | (g / n) << 8 | (b / n));
            }
            int[] t = above;
            above = row;
            row = below;
            below = t;
        }
    }

    private static void readRow(Level img, int y, int[] out) {
        for (int x = 0; x < img.w; x++) out[x] = img.get(x, y);
    }

    private record Candidate(View view, String species, int log, int leaf, String family, int height, int width, int crownBase) {
    }

    private static volatile List<Candidate> candidates;
    private static final Map<Long, View[]> MATCHES = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Map<Mix, Map<Long, View[]>> MIX_MATCHES = new java.util.concurrent.ConcurrentHashMap<>();

    // a real tree's card: among the biome's own species first, so a stand never shows a tree the biome doesn't grow;
    // then by its leaves and wood, then by shape: height, crown width and where the crown starts (a spruce's skirt
    // near the ground, an oak's crown high on a bare trunk)
    static View match(int logRaw, int leafRaw, int height, int width, int crownBase, long hash, Mix mix) {
        if (!available()) return null;
        long key = (long) (logRaw & 0xFFFFF) << 44 | (long) (leafRaw & 0xFFFFF) << 24 | (long) Math.min(255, height) << 16
                | (long) Math.min(255, width) << 8 | Math.min(255, crownBase);
        Map<Long, View[]> cache = mix == null ? MATCHES : MIX_MATCHES.computeIfAbsent(mix, k -> new java.util.concurrent.ConcurrentHashMap<>());
        View[] near = cache.computeIfAbsent(key, k -> {
            List<Candidate> pool = candidates();
            if (mix != null) {
                java.util.Set<String> own = java.util.Set.of(mix.species());
                List<Candidate> mine = new ArrayList<>();
                for (Candidate c : pool) if (own.contains(c.species())) mine.add(c);
                if (!mine.isEmpty()) pool = mine;
            }
            return nearest(pool, logRaw, leafRaw, height, width, crownBase);
        });
        return near.length == 0 ? null : near[(int) Math.floorMod(hash, (long) near.length)];
    }

    private static View[] nearest(List<Candidate> all, int logRaw, int leafRaw, int height, int width, int crownBase) {
        String family = family(Registries.BLOCK.get(logRaw));
        List<Candidate> pool = new ArrayList<>();
        if (leafRaw != 0) for (Candidate c : all) if (c.leaf() == leafRaw && c.log() == logRaw) pool.add(c);
        if (pool.isEmpty() && leafRaw != 0) for (Candidate c : all) if (c.leaf() == leafRaw) pool.add(c);
        if (pool.isEmpty()) for (Candidate c : all) if (c.log() == logRaw) pool.add(c);
        if (pool.isEmpty()) for (Candidate c : all) if (!family.isEmpty() && c.family().equals(family)) pool.add(c);
        if (pool.isEmpty()) pool = all;
        float best = Float.MAX_VALUE;
        for (Candidate c : pool) best = Math.min(best, score(c, height, width, crownBase));
        // everything within a block or so of the best, so a stand of like trees still varies
        List<View> out = new ArrayList<>();
        for (Candidate c : pool) if (score(c, height, width, crownBase) <= best + 2.5f) out.add(c.view());
        return out.toArray(View[]::new);
    }

    private static float score(Candidate c, int height, int width, int crownBase) {
        float dh = c.height() - height, dw = c.width() - width, dc = c.crownBase() - crownBase;
        return dh * dh + 0.5f * dw * dw + 0.5f * dc * dc;
    }

    private static List<Candidate> candidates() {
        List<Candidate> list = candidates;
        if (list != null) return list;
        list = new ArrayList<>();
        for (Map.Entry<String, View[]> e : TREES.entrySet()) {
            for (View v : e.getValue()) {
                // the view's wood: its commonest non-leaf block across front and side
                int[] counts = new int[palette.length];
                for (byte p : v.front()) if ((p & 0xFF) < counts.length) counts[p & 0xFF]++;
                for (byte p : v.side()) if ((p & 0xFF) < counts.length) counts[p & 0xFF]++;
                int best = 0;
                for (int i = 1; i < counts.length; i++) {
                    if (palette[i] == null || counts[i] == 0 || isLeaves(palette[i])) continue;
                    if (best == 0 || counts[i] > counts[best]) best = i;
                }
                Block log = best > 0 ? palette[best] : null;
                // its leaves: the commonest leaf block; its crown base: the lowest row with leaves in either view
                int leafBest = 0;
                for (int i = 1; i < counts.length; i++) {
                    if (palette[i] == null || counts[i] == 0 || !isLeaves(palette[i])) continue;
                    if (leafBest == 0 || counts[i] > counts[leafBest]) leafBest = i;
                }
                int lowRow = v.h();
                for (int r = 0; r < v.h() && lowRow == v.h(); r++) {
                    for (int k = 0; k < v.w() && lowRow == v.h(); k++) if (leafRow(v.front()[r * v.w() + k])) lowRow = r;
                    for (int k = 0; k < v.d() && lowRow == v.h(); k++) if (leafRow(v.side()[r * v.d() + k])) lowRow = r;
                }
                list.add(new Candidate(v, e.getKey(), log != null ? Registries.BLOCK.getRawId(log) : -1,
                        leafBest > 0 ? Registries.BLOCK.getRawId(palette[leafBest]) : 0, family(log), v.y0() + v.h(),
                        Math.max(v.w(), v.d()), v.y0() + (lowRow == v.h() ? v.h() / 2 : lowRow)));
            }
        }
        candidates = list;
        return list;
    }

    private static boolean leafRow(byte p) {
        int i = p & 0xFF;
        return i > 0 && i < palette.length && palette[i] != null && isLeaves(palette[i]);
    }

    private static boolean isLeaves(Block block) {
        return block.getDefaultState().isIn(BlockTags.LEAVES) || Registries.BLOCK.getId(block).getPath().contains("leaves");
    }

    // a log's wood: its id without the stripped/log/wood/stem parts
    static String family(Block log) {
        if (log == null) return "";
        return Registries.BLOCK.getId(log).getPath().replace("stripped_", "").replace("_log", "").replace("_wood", "").replace("_stem", "");
    }

    private static final Map<Mix, Float> HEIGHTS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Map<Mix, Integer> COLOURS = new java.util.concurrent.ConcurrentHashMap<>();

    /** The biome's trees as one canopy: their mean top height and their crowns' mean colour seen from above. */
    static float crownHeight(Mix mix) {
        return HEIGHTS.computeIfAbsent(mix, k -> crown(mix, null)[0]);
    }

    static int crownColour(Mix mix, Biome mc) {
        return COLOURS.computeIfAbsent(mix, k -> (int) crown(mix, mc)[1]);
    }

    private static final Map<String, float[]> SPECIES = new java.util.concurrent.ConcurrentHashMap<>();

    /** one species' mean height and top-view colour under a biome's tint, for far canopies built tree by tree */
    static float[] species(String id, Biome mc, String biomeKey) {
        return SPECIES.computeIfAbsent(id + "|" + biomeKey, k -> {
            View[] views = TREES.get(id);
            if (views == null || views.length == 0) return new float[]{0, 0x3F6A2A};
            double h = 0, r = 0, g = 0, b = 0, n = 0;
            for (View v : views) {
                h += (v.y0() + v.h()) / (double) views.length;
                for (byte p : v.top()) {
                    if ((p & 0xFF) == 0) continue;
                    int c = colour(p & 0xFF, mc, Direction.UP);
                    r += (c >> 16) & 0xFF;
                    g += (c >> 8) & 0xFF;
                    b += c & 0xFF;
                    n++;
                }
            }
            int rgb = n > 0 ? ((int) (r / n) << 16) | ((int) (g / n) << 8) | (int) (b / n) : 0x3F6A2A;
            return new float[]{(float) h, rgb};
        });
    }

    private static float[] crown(Mix mix, Biome mc) {
        double height = 0, r = 0, g = 0, b = 0, n = 0;
        float prev = 0;
        for (int s = 0; s < mix.species().length; s++) {
            float weight = mix.cumulative()[s] - prev;
            prev = mix.cumulative()[s];
            for (View v : TREES.get(mix.species()[s])) {
                height += weight * (v.y0() + v.h()) / TREES.get(mix.species()[s]).length;
                for (byte p : v.top()) {
                    if ((p & 0xFF) == 0) continue;
                    int c = colour(p & 0xFF, mc, Direction.UP);
                    r += weight * ((c >> 16) & 0xFF);
                    g += weight * ((c >> 8) & 0xFF);
                    b += weight * (c & 0xFF);
                    n += weight;
                }
            }
        }
        int rgb = n > 0 ? ((int) (r / n) << 16) | ((int) (g / n) << 8) | (int) (b / n) : 0x3F6A2A;
        return new float[]{(float) height, rgb};
    }

    /** A pixel's colour: the block's texture average, tinted the way the game tints it (biome foliage or its fixed colour). */
    static int colour(int index, Biome mc, Direction face) {
        if (index <= 0 || index >= palette.length || palette[index] == null) return 0;
        Block block = palette[index];
        int c = LodColours.face(block, face);
        if ((c & LodColours.TINTED) == 0) return c & 0xFFFFFF;
        int t;
        try {
            t = MinecraftClient.getInstance().getBlockColors().getColor(block.getDefaultState(), null, null, 0);
        } catch (Throwable ignored) {
            t = -1;
        }
        if (t == -1) return c & 0xFFFFFF;
        if (t == FoliageColors.DEFAULT) t = mc != null ? mc.getFoliageColor() : 0x59AE30;
        return LodTiles.tint(c & 0xFFFFFF, t & 0xFFFFFF);
    }

    private static java.io.Reader open(Path file) throws IOException {
        if (Files.exists(file)) return Files.newBufferedReader(file, StandardCharsets.UTF_8);
        InputStream in = LodTrees.class.getResourceAsStream("/assets/middle-earth/lod/tree_silhouettes.json");
        return in == null ? null : new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
    }

    // streamed rather than parsed into a tree: the file holds close to a million numbers, ~70 MB as Gson elements
    private static void read(JsonReader r) throws IOException {
        // biome mixes name trees, so they are kept as read and resolved once every tree is in, whatever the key order
        Map<String, Map<String, String>> mixes = new LinkedHashMap<>();
        r.beginObject();
        while (r.hasNext()) {
            switch (r.nextName()) {
                case "palette" -> {
                    List<String> ids = new ArrayList<>();
                    r.beginArray();
                    while (r.hasNext()) ids.add(r.nextString());
                    r.endArray();
                    palette = new Block[ids.size() + 1];
                    for (int i = 0; i < ids.size(); i++) palette[i + 1] = Registries.BLOCK.get(Identifier.of(ids.get(i)));
                }
                case "trees" -> {
                    r.beginObject();
                    while (r.hasNext()) {
                        String species = r.nextName();
                        List<View> views = new ArrayList<>();
                        r.beginArray();
                        while (r.hasNext()) views.add(view(r));
                        r.endArray();
                        // scrub and bushes are no trees from afar: drawn as cards they grew whole trees on bare peaks
                        int tallest = 0;
                        for (View v : views) tallest = Math.max(tallest, v.h());
                        boolean scrub = species.contains("bush") || species.contains("fallen");
                        if (!views.isEmpty() && !scrub && tallest >= MIN_TREE_HEIGHT) TREES.put(species, views.toArray(View[]::new));
                    }
                    r.endObject();
                }
                case "biomes" -> {
                    r.beginObject();
                    while (r.hasNext()) {
                        String biome = r.nextName();
                        r.beginObject();
                        while (r.hasNext()) {
                            if (!r.nextName().equals("mix")) {
                                r.skipValue();
                                continue;
                            }
                            Map<String, String> mix = new LinkedHashMap<>();
                            r.beginObject();
                            while (r.hasNext()) mix.put(r.nextName(), r.nextString());
                            r.endObject();
                            mixes.put(biome, mix);
                        }
                        r.endObject();
                    }
                    r.endObject();
                }
                default -> r.skipValue();
            }
        }
        r.endObject();
        for (Map.Entry<String, Map<String, String>> e : mixes.entrySet()) {
            List<String> species = new ArrayList<>();
            List<Float> weights = new ArrayList<>();
            float total = 0;
            for (Map.Entry<String, String> t : e.getValue().entrySet()) {
                if (!TREES.containsKey(t.getKey())) continue;
                float weight = Float.parseFloat(t.getValue());
                species.add(t.getKey());
                weights.add(weight);
                total += weight;
            }
            if (species.isEmpty() || total <= 0) continue;
            float[] cum = new float[species.size()];
            float run = 0;
            for (int i = 0; i < cum.length; i++) cum[i] = (run += weights.get(i) / total);
            BIOMES.put(e.getKey(), new Mix(total, species.toArray(String[]::new), cum));
        }
    }

    private static View view(JsonReader r) throws IOException {
        int x0 = 0, z0 = 0, y0 = 0, w = 0, d = 0, h = 0;
        byte[] front = null, side = null, top = null;
        short[] topY = null;
        r.beginObject();
        while (r.hasNext()) {
            switch (r.nextName()) {
                case "x0" -> x0 = r.nextInt();
                case "z0" -> z0 = r.nextInt();
                case "y0" -> y0 = r.nextInt();
                case "w" -> w = r.nextInt();
                case "d" -> d = r.nextInt();
                case "h" -> h = r.nextInt();
                case "front" -> front = bytes(r);
                case "side" -> side = bytes(r);
                case "top" -> top = bytes(r);
                case "topY" -> topY = shorts(r);
                default -> r.skipValue();
            }
        }
        r.endObject();
        if (front == null || side == null || top == null || topY == null) throw new IllegalStateException("tree view without its pixels");
        return new View(x0, z0, y0, w, d, h, front, side, top, topY, new int[6]);
    }

    private static byte[] bytes(JsonReader r) throws IOException {
        ByteArrayList out = new ByteArrayList();
        r.beginArray();
        while (r.hasNext()) out.add((byte) r.nextInt());
        r.endArray();
        return out.toByteArray();
    }

    private static short[] shorts(JsonReader r) throws IOException {
        ShortArrayList out = new ShortArrayList();
        r.beginArray();
        while (r.hasNext()) out.add((short) r.nextInt());
        r.endArray();
        return out.toShortArray();
    }
}
