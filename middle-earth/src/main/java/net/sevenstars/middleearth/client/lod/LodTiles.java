package net.sevenstars.middleearth.client.lod;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.client.shadows.TerrainHorizons;
import net.sevenstars.middleearth.features.generation.biomes.SlopeMap;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedCustomBiome;
import net.sevenstars.middleearth.features.generation.chunkgen.LocalGravel;
import net.sevenstars.middleearth.features.generation.chunkgen.Snowline;
import net.sevenstars.middleearth.features.generation.chunkgen.map.MiddleEarthHeightMap;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapRuntime;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.TreeAltitude;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Builds one far-terrain tile of CELLS x CELLS cells. The near levels are blocky like the real world: flat block-top
 * cells at whole-block heights with side faces, the surface block the generator would pick for that biome and slope,
 * and trees. Further levels keep the land's true shape and the shader draws it as small block faces. Trees are cut-out
 * cards (LodTreeCards) out to CARD_LEVELS, from the real chunks where the client has seen them, else the biome's mix;
 * past that, forests are a raised canopy. Colours are the blocks' own texture averages with the biome tint, shaded the
 * way the game shades block faces.
 * Terrain vertex layout is POSITION_COLOR_LIGHT quads; the colour's alpha carries the level so coarse tiles lose depth ties,
 * and the light attribute the baked skyline (TerrainHorizons) the sun shades the land by.
 */
@Environment(EnvType.CLIENT)
final class LodTiles {
    static final int CELLS = 64;
    // real block columns only for 1- and 2-block cells; coarser columns read as big cubes, so the smooth rings
    // beyond carry the voxel look as a fine shaded cell grain (me_lod.fsh)
    static final int BLOCKY_LEVELS = 2;
    // box trees (no silhouettes file) stop here; tree cards reach a level further than the block columns
    private static final int TREE_LEVELS = 3;
    static final int CARD_LEVELS = 5;
    // the great forests keep their trees standing two rings further out, and thicker there, so from afar they read
    // as tall woods rather than a flat green roof
    static final int GREAT_CARD_LEVELS = 7;
    private static final java.util.Set<String> GREAT_FORESTS = java.util.Set.of("mirkwood", "mirkwood_edge", "dark_mirkwood",
            "dark_mirkwood_edge", "mirkwood_swamp", "northern_mirkwood_swamp", "fangorn", "lothlorien", "lothlorien_glade",
            "lothlorien_blossom", "lorien_edge", "the_old_forest");

    // any biome as thick with trees as the great forests counts as one too (the Woodland Realm, Mirkwood's hills and
    // foothills), so a dense wood never turns to a flat sheet beside one that keeps its trees
    private static final float GREAT_DENSITY = 10f;

    private static boolean great(String biomePath) {
        if (GREAT_FORESTS.contains(biomePath)) return true;
        LodTrees.Mix m = LodTrees.mix(Identifier.of("middle-earth", biomePath));
        return m != null && m.perChunk() >= GREAT_DENSITY;
    }

    static int cardLevels(String biomePath) {
        return great(biomePath) ? GREAT_CARD_LEVELS : CARD_LEVELS;
    }

    // the share of trees a card level keeps; past the normal card rings a great forest keeps twice the usual share
    private static float cardKeep(int level, String biomePath) {
        return level >= CARD_LEVELS && great(biomePath) ? keep(CARD_LEVELS - 1) / (1 << (level - CARD_LEVELS)) : keep(level);
    }
    // how far the ground under a thinned-out far forest leans to its leaf colour, so the forest still reads
    private static final float FOREST_FLOOR = 0.5f;
    static final int VERTEX_BYTES = 20;
    private static final int DIRT_HEIGHT = 66;
    private static final int B = 4;
    private static final int WIDE = 16;
    private static final float WIDE_LEEWAY = 4f;
    private static final int TREE_GRID = 7;
    private static final float UP = 1f, DOWN = 0.5f, NS = 0.8f, EW = 0.6f;

    private static final Pattern NO_TREES = Pattern.compile(".*(desert|harad|mordor|gorgoroth|udun|ash|peaks|snow|ice|frozen|ocean|sea|lake|river|beach|shore|pond|brown_lands|dagorlad|dune|barren|withered|forodwaith|tundra|salt|wastes).*");
    private static final Pattern DENSE = Pattern.compile(".*(mirkwood|fangorn|old_forest|lorien|forest|wood|taur|eryn|chetwood|firien|druadan|trollshaws|mallorn|grove).*");
    private static final Pattern CONIFER = Pattern.compile(".*(pine|taiga|spruce|fir|conifer|grey_mountains|misty|gundabad|angmar|ettenmoors|highland|foothills|coldfells).*");
    private static final Pattern WOODED = Pattern.compile(".*(ithilien|shire|bree|anduin|vale|eriador|lindon|dale|rhovanion|lossarnach|lebennin|dol_amroth|belfalas|anorien|eregion|minhiriath|enedwaith|dunland|carrock|beorn|woodland).*");

    private LodTiles() {
    }

    static int cellSize(int level) {
        return 1 << level;
    }

    static int tileSize(int level) {
        return CELLS * cellSize(level);
    }

    private static final int SILHOUETTE = 5;

    // trees per biome: 0 none, 1 sparse, 2 wooded, 3 dense broadleaf, 4 conifer
    private static int treeClass(String key) {
        if (NO_TREES.matcher(key).matches()) return 0;
        if (CONIFER.matcher(key).matches()) return 4;
        if (DENSE.matcher(key).matches()) return 3;
        if (WOODED.matcher(key).matches()) return 2;
        return 1;
    }

    private static float treeChance(int cls) {
        return switch (cls) {
            case 1 -> 0.04f;
            case 2 -> 0.25f;
            case 3 -> 0.95f;
            case 4 -> 0.6f;
            default -> 0;
        };
    }

    private static float canopy(int cls) {
        return switch (cls) {
            case 1 -> 0.04f;
            case 2 -> 0.3f;
            case 3 -> 1f;
            case 4 -> 0.7f;
            default -> 0;
        };
    }

    private static final class Mesh {
        ByteBuffer buf = MemoryUtil.memAlloc(1 << 20);
        final int level;
        // CROWN on a real tree's crown: me_lod.fsh drops it wherever the real chunk is drawn, so the two never overlap
        int flag;
        // the tile's baked skyline, null for open sky
        TerrainHorizons.Grid horizon;

        Mesh(int level) {
            this.level = level;
        }

        void v(float x, float y, float z, int rgb, float shade) {
            if (buf.remaining() < VERTEX_BYTES) buf = MemoryUtil.memRealloc(buf, buf.capacity() * 2);
            buf.putFloat(x).putFloat(y).putFloat(z);
            buf.put((byte) Math.min(255, (int) (((rgb >> 16) & 0xFF) * shade)));
            buf.put((byte) Math.min(255, (int) (((rgb >> 8) & 0xFF) * shade)));
            buf.put((byte) Math.min(255, (int) ((rgb & 0xFF) * shade)));
            buf.put((byte) (level | flag));
            // the land's skyline here (TerrainHorizons), in the light attribute: me_lod.vsh shades it by the sun
            int s = TerrainHorizons.at(horizon, x, z);
            buf.putShort((short) (s & 0xFFFF)).putShort((short) (s >>> 16));
        }

        void quad(float[] a, float[] b, float[] c, float[] d, int rgb, float shade) {
            v(a[0], a[1], a[2], rgb, shade);
            v(b[0], b[1], b[2], rgb, shade);
            v(c[0], c[1], c[2], rgb, shade);
            v(d[0], d[1], d[2], rgb, shade);
        }

        // an axis-aligned box: top, four sides and, when asked, the bottom
        void box(float x0, float y0, float z0, float x1, float y1, float z1, int rgb, boolean bottom) {
            box(x0, y0, z0, x1, y1, z1, rgb, rgb, bottom);
        }

        void box(float x0, float y0, float z0, float x1, float y1, float z1, int rgb, int sideRgb, boolean bottom) {
            quad(new float[]{x0, y1, z0}, new float[]{x0, y1, z1}, new float[]{x1, y1, z1}, new float[]{x1, y1, z0}, rgb, UP);
            if (bottom) quad(new float[]{x0, y0, z0}, new float[]{x1, y0, z0}, new float[]{x1, y0, z1}, new float[]{x0, y0, z1}, sideRgb, DOWN);
            quad(new float[]{x0, y0, z0}, new float[]{x0, y1, z0}, new float[]{x1, y1, z0}, new float[]{x1, y0, z0}, sideRgb, NS);
            quad(new float[]{x0, y0, z1}, new float[]{x1, y0, z1}, new float[]{x1, y1, z1}, new float[]{x0, y1, z1}, sideRgb, NS);
            quad(new float[]{x0, y0, z0}, new float[]{x0, y0, z1}, new float[]{x0, y1, z1}, new float[]{x0, y1, z0}, sideRgb, EW);
            quad(new float[]{x1, y0, z0}, new float[]{x1, y1, z0}, new float[]{x1, y1, z1}, new float[]{x1, y0, z1}, sideRgb, EW);
        }

        ByteBuffer finish() {
            buf.flip();
            return buf;
        }

        // a smooth tile's surface is one shared (CELLS + 1)^2 vertex grid; everything written after it is plain quads.
        // Returns the triangles for both, in the same corner order the quad index buffer uses, or null for a quad-only mesh.
        ByteBuffer indices() {
            if (gridVerts == 0) return null;
            int verts = buf.position() / VERTEX_BYTES;
            int quadVerts = verts - gridVerts;
            int count = CELLS * CELLS * 6 + quadVerts / 4 * 6;
            boolean wide = verts > 0xFFFF;
            ByteBuffer out = MemoryUtil.memAlloc(count * (wide ? 4 : 2));
            int row = CELLS + 1;
            for (int j = 0; j < CELLS; j++) {
                for (int i = 0; i < CELLS; i++) {
                    int a = j * row + i, b = a + 1, d = a + row, e = d + 1;
                    index(out, wide, a, d, e, b);
                }
            }
            for (int q = gridVerts; q + 3 < verts; q += 4) index(out, wide, q, q + 1, q + 2, q + 3);
            out.flip();
            return out;
        }

        private static void index(ByteBuffer out, boolean wide, int a, int b, int c, int d) {
            for (int v : new int[]{a, b, c, c, d, a}) {
                if (wide) out.putInt(v);
                else out.putShort((short) v);
            }
        }

        int gridVerts;
    }

    /** terrain vertices with their triangles (null for plain quads), and tree card quads (null when none), in native buffers the caller uploads and frees */
    record Output(ByteBuffer terrain, ByteBuffer indices, ByteBuffer trees) {
    }

    /** Off-thread: the tile's terrain and tree cards. */
    static Output build(int level, int tx, int tz) {
        int cell = cellSize(level);
        int x0 = tx * tileSize(level), z0 = tz * tileSize(level);
        boolean blocky = level < BLOCKY_LEVELS;
        // blocky cells are sampled at their centres, smooth ones at their corners
        int n = CELLS + 2 * B + 1;
        float off = blocky ? cell * 0.5f : 0;
        float[] h = new float[n * n];
        for (int j = 0; j < n; j++) {
            for (int i = 0; i < n; i++) {
                int x = (int) Math.floor(x0 + (i - B) * cell + off), z = (int) Math.floor(z0 + (j - B) * cell + off);
                h[j * n + i] = DIRT_HEIGHT + (cell <= 8 ? MiddleEarthHeightMap.getHeight(x, z) : highest(x, z, cell));
            }
        }
        TerrainHorizons.Grid horizon = TerrainHorizons.bake(level, x0, z0, cell, h, n, B, off);
        int k = Math.max(1, 4 / cell);
        int cols = CELLS + 1;
        float[] top = new float[cols * cols];
        int[] colour = new int[cols * cols];
        int[] side = new int[cols * cols];
        int[] trees = new int[cols * cols];
        boolean[] water = new boolean[cols * cols];
        MiddleEarthMapRuntime map = MiddleEarthMapRuntime.getInstance();
        Registry<Biome> registry = registry();
        boolean silhouettes = LodTrees.available();
        for (int j = 0; j < cols; j++) {
            for (int i = 0; i < cols; i++) {
                int gi = i + B, gj = j + B;
                int x = (int) Math.floor(x0 + i * cell + off), z = (int) Math.floor(z0 + j * cell + off);
                float y = h[gj * n + gi];
                float dx = Math.abs(h[gj * n + gi + k] - h[gj * n + gi - k]) / (2f * k * cell);
                float dz = Math.abs(h[(gj + k) * n + gi] - h[(gj - k) * n + gi]) / (2f * k * cell);
                float angle = (float) Math.toDegrees(Math.atan((dx + dz) / 2));
                // the generator's rule: the slope over ±16 blocks plus 4° caps it, so small bumps on gentle ground stay soil
                if (angle > WIDE_LEEWAY) angle = Math.min(angle, wideSlope(h, n, gi, gj, cell, x, z) + WIDE_LEEWAY);
                // cells as wide as the coarse map's spacing read it: those tiles span many regions
                MapBasedCustomBiome biome = cell >= net.sevenstars.middleearth.features.generation.map.MapSampler.STEP
                        ? net.sevenstars.middleearth.features.generation.map.MapSampler.nearest(x, z) : map.getBiome(x, z);
                Biome mc = biome != null && biome.getBiomeKey() != null && registry != null ? registry.get(biome.getBiomeKey()) : null;
                String key = biome != null && biome.getBiomeKey() != null ? biome.getBiomeKey().getValue().getPath() : "";
                int c = j * cols + i;
                float blockTop = (float) Math.floor(y) + 1;
                // rivers keep their water in a channel at their own level, not the biome's: any river-bed sample in the
                // cell's span draws it as river, so a far river stays a readable line of water at least a cell wide
                // samples no further apart than the narrowest bed (about 6 blocks), along the cell's two midlines so wide
                // cells stay cheap: a river crossing the cell crosses one of them (one clipping a corner shows in the next cell)
                int riverY = Integer.MIN_VALUE;
                int half = cell / 2, step = Math.max(1, Math.min(half, 6));
                for (int s = -half; s <= half && riverY == Integer.MIN_VALUE; s += step) {
                    if (MiddleEarthHeightMap.onRiverBed(x + s, z)) riverY = MiddleEarthHeightMap.riverWaterY(x + s, z);
                    else if (s != 0 && MiddleEarthHeightMap.onRiverBed(x, z + s)) riverY = MiddleEarthHeightMap.riverWaterY(x, z + s);
                }
                int waterY = Math.max(biome != null ? MiddleEarthHeightMap.waterHeight(biome, x, z) : 0, riverY);
                if (waterY > blockTop || riverY != Integer.MIN_VALUE) {
                    water[c] = true;
                    // well under the real surface (water fills up to waterY, its top sits 8/9 up that block): only 0.14 under,
                    // the far land's own depth range could not tell the two apart where they overlap at the world's edge
                    // and the far water speckled through the real water's translucency
                    // a block and a half under: at the loaded world's edge (300-500 blocks out) the depth buffer resolves only
                    // a few tenths of a block, so at 0.6 under the two waters still fought in specks
                    top[c] = waterY - 1.6f;
                    colour[c] = tint(LodColours.texture(Identifier.ofVanilla("block/water_still")), mc != null ? mc.getWaterColor() : 0x3F76E4);
                    side[c] = colour[c];
                    continue;
                }
                Block block = surface(biome, angle, key);
                // the Harad desert's sub-biomes pick their own ground (rock and mixed sands), as the generator does
                Block harad = biome != null ? net.sevenstars.middleearth.features.generation.chunkgen.DuneSurface.farTop(biome.getBiomeKey(), x, z, angle) : null;
                if (harad != null) block = harad;
                Block gravel = null;
                if (block == Blocks.GRAVEL) block = gravel = localGravel(biome, x, z, y);
                int snow = Snowline.at(biome != null ? biome.getBiomeKey() : null, x, z, y, angle);
                block = climate(block, snow, biome);
                if (snow == 1 && blocky) block = Blocks.SNOW_BLOCK;
                top[c] = blocky ? blockTop : y;
                colour[c] = tinted(LodColours.face(block, Direction.UP), mc, x, z, false);
                side[c] = tinted(LodColours.face(block, Direction.NORTH), mc, x, z, false);
                float snowCover = 0;
                if (!blocky) {
                    // smooth rings stand for many blocks: the slope's ground blocks averaged over a span of angles, and
                    // snow as a share of white, so neighbouring vertices never flip between unlike colours
                    int r = 0, g = 0, bl = 0;
                    for (int s = -3; s <= 3; s++) {
                        Block ground = surface(biome, Math.max(0, angle + 4 * s), key);
                        if (ground == Blocks.GRAVEL) ground = gravel != null ? gravel : (gravel = localGravel(biome, x, z, y));
                        ground = climate(ground, snow, biome);
                        int f = tinted(LodColours.face(ground, Direction.UP), mc, x, z, false);
                        r += (f >> 16) & 0xFF;
                        g += (f >> 8) & 0xFF;
                        bl += f & 0xFF;
                    }
                    colour[c] = (r / 7) << 16 | (g / 7) << 8 | (bl / 7);
                    snowCover = Snowline.cover(biome != null ? biome.getBiomeKey() : null, x, z, y, angle);
                    if (snowCover > 0) colour[c] = mix(colour[c], LodColours.face(Blocks.SNOW_BLOCK, Direction.UP), snowCover);
                }
                if (snow == 2 && blocky) {
                    // snow on every ledge of a steep face reads from afar as rock streaked white
                    int white = LodColours.face(Blocks.SNOW_BLOCK, Direction.UP);
                    colour[c] = mix(colour[c], white, 0.8f);
                    side[c] = mix(side[c], white, 0.25f);
                }
                if (blocky) {
                    // a little block-to-block variation, the way textured ground never reads as one flat colour
                    float jitter = 0.9f + (mixHash(x * 73856093L ^ z * 19349663L) & 0xFF) / 255f * 0.1f;
                    colour[c] = darken(colour[c], jitter);
                    side[c] = darken(side[c], jitter);
                }
                String id = Registries.BLOCK.getId(block).getPath();
                // ME's own soils too (coarse loam and peat on the forest slopes): left out, every slope cell of a forest like
                // Mirkwood stood bare and grey between the crowns, speckling the whole canopy
                boolean soil = id.contains("grass") || id.contains("podzol") || id.contains("dirt") || id.contains("moss") || id.contains("mud")
                        || id.contains("loam") || id.contains("peat") || id.contains("soil");
                LodTrees.Mix treeMix = silhouettes && biome != null && biome.getBiomeKey() != null ? LodTrees.mix(biome.getBiomeKey().getValue()) : null;
                trees[c] = !(soil && angle < 40) ? 0 : silhouettes ? (treeMix != null ? SILHOUETTE : 0) : treeClass(key);
                if (!blocky && snowCover > 0.5f) trees[c] = 0;   // no trees standing out of the snow
                if (silhouettes && level >= 1 && level < cardLevels(key) && treeMix != null && trees[c] > 0) {
                    // cards thin out with level; the floor of a dense forest takes on its leaves instead
                    float f = Math.min(1, treeMix.perChunk() / 10f) * (1 - cardKeep(level, key)) * FOREST_FLOOR * (1 - snowCover);
                    colour[c] = mix(colour[c], darken(LodTrees.crownColour(treeMix, mc), 0.8f), f);
                }
                if (level >= (silhouettes ? cardLevels(key) : TREE_LEVELS) && trees[c] > 0) {
                    // a forest seen from afar: its canopy raised over the ground in the leaves' colour
                    float f, rise;
                    int leaf;
                    if (treeMix != null) {
                        // the canopy crown by crown: each cell takes one tree of the biome's own mix, its height and
                        // its colour, with clearings where the forest is thin, so a far forest reads lumpy and mottled
                        // stands rather than a checkerboard: species, height and glades follow smooth noise a few
                        // hundred blocks across, with only a light jitter per cell
                        long th = mixHash(x * 668265263L ^ z * 374761393L ^ 0x5EEDL);
                        float dense = Math.min(1, treeMix.perChunk() / 10f);
                        float glade = smoothNoise(x, z, 220, 0x61AD);
                        // glades fade in and out instead of cutting hard-edged dark blots out of the land
                        float open = MathHelper.clamp((glade - (0.25f + 0.65f * dense)) / 0.2f, 0, 1);
                        if (open >= 1) {
                            f = 0;
                            rise = 0;
                            leaf = 0;
                        } else {
                            float stand = smoothNoise(x, z, 300, 0x57A7) * 0.8f + ((th >>> 16) & 0xFFFF) / 65535f * 0.2f;
                            float[] sp = LodTrees.species(treeMix.pick(stand), mc, key);
                            float swell = smoothNoise(x, z, 140, 0x5E11);
                            f = 1 - open * open * (3 - 2 * open);
                            rise = sp[0] * stature(registry, biome, y) * (0.78f + 0.3f * swell + 0.06f * ((th & 0xFF) / 255f - 0.5f));
                            leaf = darken((int) sp[1], 0.92f + 0.1f * swell + ((th >>> 8) & 0xFF) / 255f * 0.04f);
                        }
                    } else {
                        f = Math.min(1, canopy(trees[c]) * grove(x, z, trees[c]) * 1.3f);
                        rise = trees[c] == 4 ? 9 : 7;
                        leaf = leaves(trees[c], mc);
                    }
                    f *= 1 - snowCover;   // forest thins out into the snow instead of ending at one vertex
                    top[c] += blocky ? Math.round(f * rise) : f * rise;
                    // the colour leans to the leaves no more than the card rings' forest floor does at the ring before,
                    // so there is no hard edge where the cards end and the raised canopy begins
                    float lean = treeMix != null ? Math.min(1, treeMix.perChunk() / 10f) * FOREST_FLOOR * f : Math.min(1, f * 1.15f);
                    colour[c] = mix(colour[c], darken(leaf, treeMix != null ? 0.8f : 0.85f), lean);
                    // a raised crown's sides are leaves too, not the ground's dirt or rock
                    if (f > 0) side[c] = mix(side[c], darken(leaf, 0.7f), Math.min(1, f * 1.15f));
                }
            }
        }

        Mesh mesh = new Mesh(level);
        mesh.horizon = horizon;
        try {
            if (blocky) blockyMesh(mesh, cell, x0, z0, cols, top, colour, side, water);
            else smoothMesh(mesh, cell, x0, z0, cols, top, colour, water);
            if (level < BUILT_LEVELS) buildings(mesh, level, cell, x0, z0);
        } catch (Throwable t) {
            MemoryUtil.memFree(mesh.buf);
            throw t;
        }
        ByteBuffer cardData = null;
        int farTrees = net.sevenstars.middleearth.client.settings.MeOptions.farTrees();
        if (silhouettes && farTrees > 0 && level < (farTrees == 1 ? CARD_LEVELS : GREAT_CARD_LEVELS)) {
            LodTreeCards.Mesh cards = new LodTreeCards.Mesh(level);
            try {
                cards(cards, mesh, level, cell, x0, z0, cols, top, trees, water, blocky, registry, map);
            } catch (Throwable t) {
                ByteBuffer partial = cards.finish();
                if (partial != null) MemoryUtil.memFree(partial);
                MemoryUtil.memFree(mesh.finish());
                throw t;
            }
            cardData = cards.finish();
        } else if (!silhouettes && level < TREE_LEVELS) {
            try {
                trees(mesh, level, cell, x0, z0, cols, top, trees, water, registry, map);
            } catch (Throwable t) {
                MemoryUtil.memFree(mesh.buf);
                throw t;
            }
        }
        ByteBuffer indices = mesh.indices();
        return new Output(mesh.finish(), indices, cardData);
    }

    static final int BUILT_LEVELS = 5;

    /** The top of the ground as the long views draw it at a block column (the y just above its top block). */
    static int groundTop(int x, int z) {
        return (int) Math.floor(DIRT_HEIGHT + MiddleEarthHeightMap.getHeight(x, z)) + 1;
    }

    // structures the client has seen, from their real built columns (LodTreeCache): block for block on the nearest
    // rings, further out grouped into squares of half a cell, each the tallest of its columns in its top block's
    // colours, so walls and towers keep their outline. A group with few columns and little height (a boulder, a cart)
    // is left out rather than grown into a block of the group's size
    private static void buildings(Mesh m, int level, int cell, int x0, int z0) {
        int size = CELLS * cell, chunks = size >> 4, cx0 = x0 >> 4, cz0 = z0 >> 4;
        int g = Math.max(1, Math.min(8, cell / 4)), per = 16 / g;
        int[] maxY = new int[per * per], block = new int[per * per], wall = new int[per * per], count = new int[per * per];
        int[] minX = new int[per * per], maxX = new int[per * per], minZ = new int[per * per], maxZ = new int[per * per];
        for (int j = 0; j < chunks; j++) {
            for (int i = 0; i < chunks; i++) {
                long[] list = LodTreeCache.built(cx0 + i, cz0 + j);
                if (list == null) continue;
                int bx0 = (cx0 + i) << 4, bz0 = (cz0 + j) << 4;
                java.util.Arrays.fill(maxY, Integer.MIN_VALUE);
                java.util.Arrays.fill(count, 0);
                java.util.Arrays.fill(minX, 16);
                java.util.Arrays.fill(minZ, 16);
                java.util.Arrays.fill(maxX, -1);
                java.util.Arrays.fill(maxZ, -1);
                for (long e : list) {
                    int ex = LodTreeCache.bx(e), ez = LodTreeCache.bz(e);
                    int k = (ez / g) * per + ex / g;
                    count[k]++;
                    minX[k] = Math.min(minX[k], ex);
                    maxX[k] = Math.max(maxX[k], ex);
                    minZ[k] = Math.min(minZ[k], ez);
                    maxZ[k] = Math.max(maxZ[k], ez);
                    if (LodTreeCache.by(e) > maxY[k]) {
                        maxY[k] = LodTreeCache.by(e);
                        block[k] = LodTreeCache.bblock(e);
                        wall[k] = LodTreeCache.bwall(e);
                    }
                }
                for (int k = 0; k < maxY.length; k++) {
                    if (count[k] == 0) continue;
                    // the box covers only the columns the group really has, so a lone pole stays a pole
                    int ax = bx0 + minX[k], az = bz0 + minZ[k], ex = bx0 + maxX[k] + 1, ez = bz0 + maxZ[k] + 1;
                    // sunk on the smooth rings, whose surface runs a little above or below the block columns
                    float base = groundTop((ax + ex) / 2, (az + ez) / 2) - 1 - (g > 1 ? g * 0.5f : 0);
                    float top = maxY[k] + 1;
                    if (g > 1 && count[k] < g * g / 8 && top - base < 12) continue;
                    // roof in its own colour, walls in theirs, each group a shade apart so a town reads as many buildings
                    Block b = Registries.BLOCK.get(block[k]), w = Registries.BLOCK.get(wall[k]);
                    int hash = (ax * 73856093) ^ (az * 19349663);
                    float jit = 0.92f + 0.16f * ((hash >>> 8) & 0xFF) / 255f;
                    m.box(ax, base, az, ex, top, ez, shadeRgb(LodColours.face(b, Direction.UP), jit), shadeRgb(LodColours.face(w, Direction.NORTH), jit * 0.92f), false);
                }
            }
        }
    }

    private static int shadeRgb(int rgb, float f) {
        int r = Math.min(255, (int) (((rgb >> 16) & 0xFF) * f)), g = Math.min(255, (int) (((rgb >> 8) & 0xFF) * f)), b = Math.min(255, (int) ((rgb & 0xFF) * f));
        return (rgb & 0xFF000000) | r << 16 | g << 8 | b;
    }

    // the share of trees a level keeps: halved each level, so a tile's cards grow only twofold per level, not fourfold
    private static float keep(int level) {
        return 1f / (1 << level);
    }

    private static void blockyMesh(Mesh m, int cell, int x0, int z0, int cols, float[] top, int[] colour, int[] side, boolean[] water) {
        float skirt = 6 + 4 * cell;
        for (int j = 0; j < CELLS; j++) {
            for (int i = 0; i < CELLS; i++) {
                int c = j * cols + i;
                float ax = x0 + i * cell, az = z0 + j * cell, bx = ax + cell, bz = az + cell, y = top[c];
                m.quad(new float[]{ax, y, az}, new float[]{ax, y, bz}, new float[]{bx, y, bz}, new float[]{bx, y, az}, colour[c], UP);
                // side faces down to the lower neighbour; at the tile's edge a skirt hides cracks against coarser tiles.
                // Water is flat and needs none, as its skirts would show through the real world's clear water
                float edgeY = water[c] ? y : y - skirt;
                float east = i + 1 < CELLS ? top[c + 1] : edgeY;
                float south = j + 1 < CELLS ? top[c + cols] : edgeY;
                float west = i > 0 ? top[c - 1] : edgeY;
                float north = j > 0 ? top[c - cols] : edgeY;
                if (east < y) m.quad(new float[]{bx, east, az}, new float[]{bx, y, az}, new float[]{bx, y, bz}, new float[]{bx, east, bz}, side[c], EW);
                if (west < y) m.quad(new float[]{ax, west, az}, new float[]{ax, west, bz}, new float[]{ax, y, bz}, new float[]{ax, y, az}, side[c], EW);
                if (south < y) m.quad(new float[]{ax, south, bz}, new float[]{bx, south, bz}, new float[]{bx, y, bz}, new float[]{ax, y, bz}, side[c], NS);
                if (north < y) m.quad(new float[]{ax, north, az}, new float[]{ax, y, az}, new float[]{bx, y, az}, new float[]{bx, north, az}, side[c], NS);
            }
        }
    }

    private static void smoothMesh(Mesh m, int cell, int x0, int z0, int cols, float[] top, int[] colour, boolean[] water) {
        float skirt = 2f * cell;
        // each grid vertex carries the mean block-face shade of the slope around it, so shading runs smoothly across
        // the mesh's triangles; the shader only adds the stair strips on top of it. Neighbouring cells share them.
        for (int j = 0; j <= CELLS; j++) {
            for (int i = 0; i <= CELLS; i++) {
                int a = j * cols + i;
                m.v(x0 + i * cell, top[a], z0 + j * cell, colour[a], stairShade(top, cols, i, j, cell));
            }
        }
        m.gridVerts = (CELLS + 1) * (CELLS + 1);
        for (int j = 0; j < CELLS; j++) {
            for (int i = 0; i < CELLS; i++) {
                int a = j * cols + i, b = a + 1, d = a + cols, e = d + 1;
                float ax = x0 + i * cell, az = z0 + j * cell, bx = ax + cell, bz = az + cell;
                // skirts carry the ground's own shade, so a sliver of one at a tile seam doesn't show as a dark line
                if (i == 0 && !(water[a] && water[d])) m.quad(new float[]{ax, top[a] - skirt, az}, new float[]{ax, top[d] - skirt, bz}, new float[]{ax, top[d], bz}, new float[]{ax, top[a], az}, colour[a], stairShade(top, cols, i, j, cell));
                if (i == CELLS - 1 && !(water[b] && water[e])) m.quad(new float[]{bx, top[b] - skirt, az}, new float[]{bx, top[b], az}, new float[]{bx, top[e], bz}, new float[]{bx, top[e] - skirt, bz}, colour[b], stairShade(top, cols, i + 1, j, cell));
                if (j == 0 && !(water[a] && water[b])) m.quad(new float[]{ax, top[a] - skirt, az}, new float[]{ax, top[a], az}, new float[]{bx, top[b], az}, new float[]{bx, top[b] - skirt, az}, colour[a], stairShade(top, cols, i, j, cell));
                if (j == CELLS - 1 && !(water[d] && water[e])) m.quad(new float[]{ax, top[d] - skirt, bz}, new float[]{bx, top[e] - skirt, bz}, new float[]{bx, top[e], bz}, new float[]{ax, top[d], bz}, colour[d], stairShade(top, cols, i, j + 1, cell));
            }
        }
    }

    // the mean shade of a slope drawn as block stairs, from central differences on the grid; the same formula as
    // me_lod.fsh, which divides it back out per triangle before drawing the strips
    private static float stairShade(float[] top, int cols, int i, int j, int cell) {
        int i0 = Math.max(0, i - 1), i1 = Math.min(cols - 1, i + 1), j0 = Math.max(0, j - 1), j1 = Math.min(cols - 1, j + 1);
        float gx = (top[j * cols + i1] - top[j * cols + i0]) / ((i1 - i0) * cell);
        float gz = (top[j1 * cols + i] - top[j0 * cols + i]) / ((j1 - j0) * cell);
        float g2 = gx * gx + gz * gz;
        float tan = (float) Math.sqrt(g2);
        float side = 0.8f - 0.2f * gx * gx / Math.max(1e-4f, g2);
        float riser = tan / (1 + tan);
        return 1 - riser * (1 - side);
    }

    private static void trees(Mesh m, int level, int cell, int x0, int z0, int cols, float[] top, int[] trees, boolean[] water,
                              Registry<Biome> registry, MiddleEarthMapRuntime map) {
        int size = tileSize(level);
        int gx0 = Math.floorDiv(x0, TREE_GRID), gz0 = Math.floorDiv(z0, TREE_GRID);
        int gx1 = Math.floorDiv(x0 + size - 1, TREE_GRID), gz1 = Math.floorDiv(z0 + size - 1, TREE_GRID);
        for (int gz = gz0; gz <= gz1; gz++) {
            for (int gx = gx0; gx <= gx1; gx++) {
                long hash = mixHash(gx * 341873128712L + gz * 132897987541L);
                int px = gx * TREE_GRID + (int) ((hash & 0xFF) * (TREE_GRID - 1) / 255);
                int pz = gz * TREE_GRID + (int) (((hash >> 8) & 0xFF) * (TREE_GRID - 1) / 255);
                if (px < x0 || pz < z0 || px >= x0 + size || pz >= z0 + size) continue;
                int i = (px - x0) / cell, j = (pz - z0) / cell, c = j * cols + i;
                int cls = trees[c];
                if (cls == 0 || water[c] || ((hash >> 16) & 0xFFFF) / 65535f > treeChance(cls) * grove(px, pz, cls) * (cls == 4 ? 1.4f : 0.8f)) continue;
                MapBasedCustomBiome biome = map.getBiome(px, pz);
                Biome mc = biome != null && biome.getBiomeKey() != null && registry != null ? registry.get(biome.getBiomeKey()) : null;
                // stand on the real ground at the tree's own column, not the coarse cell's
                float g = cell == 1 ? top[c] : (float) Math.floor(DIRT_HEIGHT + MiddleEarthHeightMap.getHeight(px, pz)) + 1;
                float grow = 0.8f + ((hash >> 32) & 0xFF) / 255f * 0.6f;
                int leaf = darken(leaves(cls, mc), 0.9f + ((hash >> 40) & 0xFF) / 255f * 0.1f);
                int log = LodColours.face(cls == 4 ? Blocks.SPRUCE_LOG : Blocks.OAK_LOG, Direction.NORTH);
                if (cls == 4) {
                    // a spruce: trunk, then tiers narrowing to a spike
                    int h = Math.round(9 * grow) + 2;
                    m.box(px, g, pz, px + 1, g + 2, pz + 1, log, false);
                    if (cell <= 2) {
                        m.box(px - 2, g + 2, pz - 2, px + 3, g + 4, pz + 3, leaf, true);
                        m.box(px - 1, g + 4, pz - 1, px + 2, g + h - 3, pz + 2, leaf, true);
                        if (h > 10) m.box(px - 2, g + h / 2f, pz, px + 3, g + h / 2f + 1, pz + 1, leaf, true);
                        if (h > 10) m.box(px, g + h / 2f, pz - 2, px + 1, g + h / 2f + 1, pz + 3, leaf, true);
                    } else {
                        m.box(px - 1, g + 2, pz - 1, px + 2, g + h - 3, pz + 2, leaf, true);
                    }
                    m.box(px, g + h - 3, pz, px + 1, g + h, pz + 1, leaf, false);
                } else {
                    // a broadleaf as the mod grows them: a bare trunk about half the tree's height, leaning a little,
                    // under a wide flattened dome of leaves with lumps standing out of it, never two alike
                    int h = Math.round(11 * grow) + 1;
                    int bare = Math.round(h * (0.4f + ((hash >> 48) & 0xF) / 15f * 0.12f));
                    int lx = (int) ((hash >>> 52) % 3) - 1, lz = (int) ((hash >>> 56) % 3) - 1;
                    float cx = px + lx + 0.5f, cz = pz + lz + 0.5f;
                    float cb = g + bare - 1, ch = h - bare + 1;
                    float r = Math.max(3, Math.round(4.6f * grow));
                    m.box(px, g, pz, px + 1, g + bare, pz + 1, log, false);
                    if (lx != 0 || lz != 0) m.box(Math.min(px, px + lx), g + bare - 2, Math.min(pz, pz + lz), Math.max(px, px + lx) + 1, g + bare, Math.max(pz, pz + lz) + 1, log, false);
                    if (cell <= 2) {
                        float l1 = cb + ch * 0.35f, l2 = cb + ch * 0.7f;
                        m.box(cx - r + 1, cb, cz - r + 1, cx + r - 1, l1, cz + r - 1, leaf, true);
                        m.box(cx - r, l1 - 0.5f, cz - r, cx + r, l2, cz + r, leaf, true);
                        m.box(cx - r + 2, l2 - 0.5f, cz - r + 2, cx + r - 2, cb + ch, cz + r - 2, leaf, false);
                        for (int k = 0; k < 3; k++) {
                            double ang = ((hash >>> (k * 9)) & 0x1FF) / 511.0 * Math.PI * 2;
                            float ox = cx + (float) Math.cos(ang) * (r - 0.5f), oz = cz + (float) Math.sin(ang) * (r - 0.5f);
                            float oy = cb + ch * (0.25f + 0.2f * k);
                            int shade = darken(leaf, 0.92f + 0.04f * k);
                            m.box(ox - 1.5f, oy, oz - 1.5f, ox + 1.5f, oy + 2.5f, oz + 1.5f, shade, true);
                        }
                    } else {
                        m.box(cx - r, cb, cz - r, cx + r, cb + ch * 0.75f, cz + r, leaf, true);
                        m.box(cx - r + 2, cb + ch * 0.75f - 0.5f, cz - r + 2, cx + r - 2, cb + ch, cz + r - 2, leaf, false);
                    }
                }
            }
        }
    }

    // our own trees as cut-out cards: the trees really standing in chunks the client has seen (LodTreeCache), else the
    // biome's own mix by chance. Each level keeps half the trees of the one inside it, and the biome estimate's
    // candidate grid widens with it, so a coarse tile costs about what a fine one does; a tree is always one card pair
    private static void cards(LodTreeCards.Mesh m, Mesh terrain, int level, int cell, int x0, int z0, int cols, float[] top, int[] trees, boolean[] water,
                              boolean blocky, Registry<Biome> registry, MiddleEarthMapRuntime map) {
        int detail = net.sevenstars.middleearth.client.settings.MeOptions.farTreeDetail();
        // on High the second ring too, so a seen tree stays itself out to where the cards take over
        boolean exact = detail >= 1 && level < (detail >= 2 ? CROWN_LEVELS + 1 : CROWN_LEVELS);
        int size = CELLS * cell, chunks = size >> 4, cx0 = x0 >> 4, cz0 = z0 >> 4;
        boolean[] known = new boolean[chunks * chunks];
        // the great forests' extra rings span tens of thousands of chunks a tile: they go by the biome estimate alone
        for (int j = 0; j < (level < CARD_LEVELS ? chunks : 0); j++) {
            for (int i = 0; i < chunks; i++) {
                long[] list = LodTreeCache.get(cx0 + i, cz0 + j);
                if (list == null) continue;
                known[j * chunks + i] = true;
                int[] crowns = exact ? LodTreeCache.crowns(cx0 + i, cz0 + j) : null;
                int co = 0;
                for (int ti = 0; ti + 1 < list.length; ti += 2) {
                    long t = list[ti], tl = list[ti + 1];
                    int px = ((cx0 + i) << 4) + LodTreeCache.x(t), pz = ((cz0 + j) << 4) + LodTreeCache.z(t);
                    // the nearest ring draws a seen tree as itself, column for column, in the terrain's own blocks and light
                    if (crowns != null && co < crowns.length) {
                        int n = crowns[co];
                        boolean drawn = n > 0 && co + n < crowns.length
                                && crown(terrain, crowns, co + 1, n, t, tl, px, pz, x0, z0, cell, cols, top, water, registry, map);
                        co += 1 + n;
                        if (drawn) continue;
                    }
                    if (LodTreeCache.height(t) < LodTrees.MIN_TREE_HEIGHT) continue;
                    long hash = mixHash(px * 341873128712L + pz * 132897987541L + 91);
                    MapBasedCustomBiome tb = map.getBiome(px, pz);
                    String tp = tb != null && tb.getBiomeKey() != null ? tb.getBiomeKey().getValue().getPath() : "";
                    if (level >= cardLevels(tp) || ((hash >>> 24) & 0xFFFF) / 65536f >= cardKeep(level, tp)) continue;
                    LodTrees.Mix tm = tb != null && tb.getBiomeKey() != null ? LodTrees.mix(tb.getBiomeKey().getValue()) : null;
                    LodTrees.View v = LodTrees.match(LodTreeCache.log(t), LodTreeCache.leaf(tl), LodTreeCache.height(t), LodTreeCache.width(t),
                            LodTreeCache.crownBase(tl), hash >>> 40, tm);
                    if (v != null) card(m, v, level, cell, x0, z0, cols, top, water, blocky, px, pz, hash, registry, map, LodTreeCache.height(t), LodTreeCache.width(t));
                }
            }
        }
        int grid = LodTrees.GRID << (level / 2);
        for (int gz = Math.floorDiv(z0, grid); gz <= Math.floorDiv(z0 + size - 1, grid); gz++) {
            for (int gx = Math.floorDiv(x0, grid); gx <= Math.floorDiv(x0 + size - 1, grid); gx++) {
                long hash = mixHash(gx * 341873128712L + gz * 132897987541L + 77);
                int px = gx * grid + (int) ((hash & 0xFF) * grid / 256);
                int pz = gz * grid + (int) (((hash >> 8) & 0xFF) * grid / 256);
                if (px < x0 || pz < z0 || px >= x0 + size || pz >= z0 + size) continue;
                if (known[((pz - z0) >> 4) * chunks + ((px - x0) >> 4)]) continue;
                int c = (pz - z0) / cell * cols + (px - x0) / cell;
                if (trees[c] == 0 || water[c]) continue;
                MapBasedCustomBiome biome = map.getBiome(px, pz);
                if (biome == null || biome.getBiomeKey() == null) continue;
                String bp = biome.getBiomeKey().getValue().getPath();
                if (level >= cardLevels(bp)) continue;
                LodTrees.Mix treeMix = LodTrees.mix(biome.getBiomeKey().getValue());
                if (treeMix == null) continue;
                if (((hash >> 16) & 0xFFFF) / 65535f > treeMix.perChunk() * grid * grid / 256f * cardKeep(level, bp)) continue;
                LodTrees.View[] views = LodTrees.views(treeMix.pick(((hash >> 32) & 0xFFFF) / 65535f));
                if (views == null) continue;
                card(m, views[(int) ((hash >>> 48) % views.length)], level, cell, x0, z0, cols, top, water, blocky, px, pz, hash, registry, map, 0, 0);
            }
        }
    }

    /** rings drawing seen trees as their real crowns (block columns): the first, 64 blocks past the real chunks (and the next on High) */
    static final int CROWN_LEVELS = 1;
    private static final java.util.Map<Integer, Integer> LEAF_TINT = new java.util.concurrent.ConcurrentHashMap<>();

    // A real tree from its cached crown columns: each column a box from its lowest leaf to its top, with only the side
    // faces its neighbours leave open, tinted as the real leaves are tinted there and shaded darker low in the crown and
    // underneath, plus its trunk up to the crown. Returns false when it cannot stand here (water, outside the tile).
    private static boolean crown(Mesh m, int[] crowns, int off, int n, long t, long tl, int px, int pz, int x0, int z0, int cell, int cols,
                                 float[] top, boolean[] water, Registry<Biome> registry, MiddleEarthMapRuntime map) {
        if (px < x0 || pz < z0 || px >= x0 + CELLS * cell || pz >= z0 + CELLS * cell) return false;
        int c = (pz - z0) / cell * cols + (px - x0) / cell;
        if (water[c]) return false;
        float g = top[c];
        int[] low = new int[17 * 17], high = new int[17 * 17];
        java.util.Arrays.fill(high, -1);
        int lowest = 255, tallest = 0;
        for (int k = 0; k < n; k++) {
            int e = crowns[off + k], q = (LodTreeCache.cdz(e) + 8) * 17 + LodTreeCache.cdx(e) + 8;
            low[q] = LodTreeCache.clow(e);
            high[q] = LodTreeCache.ctop(e);
            lowest = Math.min(lowest, low[q]);
            tallest = Math.max(tallest, high[q]);
        }
        if (tallest < 2) return false;
        MapBasedCustomBiome biome = map.getBiome(px, pz);
        Biome mc = biome != null && biome.getBiomeKey() != null && registry != null ? registry.get(biome.getBiomeKey()) : null;
        int leafRaw = LodTreeCache.leaf(tl);
        int leaf = leafColour(leafRaw, registry, map, px, pz, mc);
        int bark = shadeRgb(LodColours.face(Registries.BLOCK.get(LodTreeCache.log(t)), Direction.NORTH) & 0xFFFFFF, 0.55f);   // in the crown's shade
        m.flag = CROWN;
        // the trunk, up to where the crown begins over it
        int stem = high[8 * 17 + 8] >= 0 ? low[8 * 17 + 8] : Math.max(1, Math.min(LodTreeCache.crownBase(tl), lowest));
        m.flag = CROWN | TRUNK;
        if (stem > 0) m.box(px, g, pz, px + 1, g + stem, pz + 1, bark, bark, false);
        m.flag = CROWN;
        for (int dz = -8; dz <= 8; dz++) {
            for (int dx = -8; dx <= 8; dx++) {
                int q = (dz + 8) * 17 + dx + 8;
                if (high[q] < 0) continue;
                float x = px + dx, z = pz + dz, yl = g + low[q], yh = g + high[q] + 1;
                // shading for the crown's depth: lower and inner leaves darker, as the real crown's shadowed leaves are
                float up = tallest > lowest ? (high[q] - lowest) / (float) (tallest - lowest) : 1;
                // each column a touch lighter or darker than the next, as real leaf blocks catch the light, and a top
                // under taller neighbours in their shade, as the game's own smooth lighting darkens it
                int hq = (px + dx) * 73856093 ^ (pz + dz) * 19349663;
                hq ^= hq >>> 13;
                hq *= 0x5bd1e995;
                float tone = 0.94f + ((hq >>> 15) & 0xFF) / 255f * 0.12f;
                int taller = 0;
                for (int s4 = 0; s4 < 4; s4++) {
                    int nx = dx + (s4 == 0 ? 1 : s4 == 1 ? -1 : 0), nz = dz + (s4 == 2 ? 1 : s4 == 3 ? -1 : 0);
                    if (nx >= -8 && nx <= 8 && nz >= -8 && nz <= 8 && high[(nz + 8) * 17 + nx + 8] > high[q]) taller++;
                }
                int topC = shadeRgb(leaf, (0.84f + 0.16f * up) * tone * (1f - 0.06f * taller)), sideC = shadeRgb(leaf, (0.8f + 0.12f * up) * tone);
                m.quad(new float[]{x, yh, z}, new float[]{x, yh, z + 1}, new float[]{x + 1, yh, z + 1}, new float[]{x + 1, yh, z}, topC, UP);
                m.quad(new float[]{x, yl, z}, new float[]{x + 1, yl, z}, new float[]{x + 1, yl, z + 1}, new float[]{x, yl, z + 1}, shadeRgb(leaf, 0.75f), DOWN);
                for (int side = 0; side < 4; side++) {
                    int sx = side == 0 ? 1 : side == 1 ? -1 : 0, sz = side == 2 ? 1 : side == 3 ? -1 : 0;
                    int nx = dx + sx, nz = dz + sz;
                    int nq = nx < -8 || nx > 8 || nz < -8 || nz > 8 ? -1 : (nz + 8) * 17 + nx + 8;
                    float nl = nq >= 0 && high[nq] >= 0 ? g + low[nq] : Float.MAX_VALUE, nh = nq >= 0 && high[nq] >= 0 ? g + high[nq] + 1 : Float.MAX_VALUE;
                    // the open parts of this side: under the neighbour's bottom and over its top
                    if (nl == Float.MAX_VALUE) side(m, x, z, side, yl, yh, sideC);
                    else {
                        if (nl > yl) side(m, x, z, side, yl, Math.min(nl, yh), sideC);
                        if (nh < yh) side(m, x, z, side, Math.max(nh, yl), yh, sideC);
                    }
                }
            }
        }
        m.flag = 0;
        return true;
    }

    private static final int CROWN = 32, TRUNK = 64;

    private static void side(Mesh m, float x, float z, int side, float y0, float y1, int rgb) {
        if (y1 <= y0) return;
        switch (side) {
            case 0 -> m.quad(new float[]{x + 1, y0, z}, new float[]{x + 1, y1, z}, new float[]{x + 1, y1, z + 1}, new float[]{x + 1, y0, z + 1}, rgb, EW);
            case 1 -> m.quad(new float[]{x, y0, z}, new float[]{x, y0, z + 1}, new float[]{x, y1, z + 1}, new float[]{x, y1, z}, rgb, EW);
            case 2 -> m.quad(new float[]{x, y0, z + 1}, new float[]{x + 1, y0, z + 1}, new float[]{x + 1, y1, z + 1}, new float[]{x, y1, z + 1}, rgb, NS);
            default -> m.quad(new float[]{x, y0, z}, new float[]{x, y1, z}, new float[]{x + 1, y1, z}, new float[]{x + 1, y0, z}, rgb, NS);
        }
    }

    // a leaf block's colour as the real leaves show it: its own fixed tint (spruce, birch), or the biome foliage
    // blended around the tree
    private static int leafColour(int leafRaw, Registry<Biome> registry, MiddleEarthMapRuntime map, int px, int pz, Biome mc) {
        Block block = Registries.BLOCK.get(leafRaw);
        int face = LodColours.face(block, Direction.UP);
        if ((face & LodColours.TINTED) == 0) return face & 0xFFFFFF;
        int fixed = LEAF_TINT.computeIfAbsent(leafRaw, k -> {
            try {
                int t = net.minecraft.client.MinecraftClient.getInstance().getBlockColors().getColor(block.getDefaultState(), null, null, 0);
                return t == -1 || t == net.minecraft.world.biome.FoliageColors.DEFAULT ? -1 : t & 0xFFFFFF;
            } catch (Throwable e) {
                return -1;
            }
        });
        return tint(face & 0xFFFFFF, fixed != -1 ? fixed : foliage(registry, map, px, pz, mc));
    }

    // one tree on the ground as this tile draws it: its cell's block top, or on the smooth rings the surface between
    // the four corners (sunk half a block so a slope never shows daylight under the trunk). A tree seen in a loaded
    // chunk keeps its own height (realHeight); an estimated one is stunted by altitude as the generator stunts it.
    private static void card(LodTreeCards.Mesh m, LodTrees.View v, int level, int cell, int x0, int z0, int cols, float[] top, boolean[] water,
                             boolean blocky, int px, int pz, long hash, Registry<Biome> registry, MiddleEarthMapRuntime map, int realHeight, int realWidth) {
        float g;
        if (blocky) {
            int c = (pz - z0) / cell * cols + (px - x0) / cell;
            if (water[c]) return;
            g = top[c];
        } else {
            float fx = (px + 0.5f - x0) / cell, fz = (pz + 0.5f - z0) / cell;
            int i = Math.min(CELLS - 1, (int) fx), j = Math.min(CELLS - 1, (int) fz);
            float tx = fx - i, tz = fz - j;
            if (water[(j + Math.round(tz)) * cols + i + Math.round(tx)]) return;
            int a = j * cols + i;
            g = MathHelper.lerp(tz, MathHelper.lerp(tx, top[a], top[a + 1]), MathHelper.lerp(tx, top[a + cols], top[a + cols + 1])) - 0.5f;
        }
        MapBasedCustomBiome biome = map.getBiome(px, pz);
        Biome mc = biome != null && biome.getBiomeKey() != null && registry != null ? registry.get(biome.getBiomeKey()) : null;
        int foliage = foliage(registry, map, px, pz, mc);
        float jitter = 0.88f + ((hash >> 40) & 0xFF) / 255f * 0.12f;
        // a tree seen in a loaded chunk keeps its own height; an estimated one is stunted by altitude and varies ±10%
        float scale = realHeight > 0 ? MathHelper.clamp(realHeight / (float) Math.max(1, v.y0() + v.h()), 0.3f, 1.5f)
                : stature(registry, biome, g) * (0.9f + ((hash >>> 20) & 0xFF) / 255f * 0.2f);
        // and its own crown width: the matched view stretched or narrowed to it (within reason, the view is the same kind)
        float spread = realWidth > 0 ? MathHelper.clamp(realWidth / (float) Math.max(1, Math.max(v.w(), v.d())), 0.6f, 1.5f) : scale;
        float yaw = ((hash >>> 52) & 0xFFF) / 4096f * MathHelper.TAU;
        m.tree(v, px, g, pz, foliage, jitter, scale, spread, yaw);
    }

    // The foliage colour blended over the biomes around the tree, as the real leaves blend it, rather than one per biome
    private static int foliage(Registry<Biome> registry, MiddleEarthMapRuntime map, int px, int pz, Biome here) {
        int r = 0, g = 0, b = 0, n = 0;
        for (int k = 0; k < 5; k++) {
            int x = px + (k == 1 ? 8 : k == 2 ? -8 : 0), z = pz + (k == 3 ? 8 : k == 4 ? -8 : 0);
            Biome mc = here;
            if (k > 0) {
                MapBasedCustomBiome biome = map.getBiome(x, z);
                mc = biome != null && biome.getBiomeKey() != null && registry != null ? registry.get(biome.getBiomeKey()) : null;
            }
            int c = mc != null ? mc.getFoliageColor() : 0x59AE30;
            r += (c >> 16) & 0xFF;
            g += (c >> 8) & 0xFF;
            b += c & 0xFF;
            n++;
        }
        return (r / n) << 16 | (g / n) << 8 | (b / n);
    }

    // How much of its full height a tree reaches at this ground height: the generator's own rule (TreeAltitude), with the
    // biome's highland or elder curve; never above 1, since the baked views are already full-grown
    static float stature(Registry<Biome> registry, MapBasedCustomBiome biome, float groundY) {
        TreeAltitude curve = TreeAltitude.DEFAULT;
        if (registry != null && biome != null && biome.getBiomeKey() != null) {
            var entry = registry.getOptional(biome.getBiomeKey()).orElse(null);
            if (entry != null && entry.isIn(TreeAltitude.HIGHLAND_BIOMES)) curve = TreeAltitude.HIGHLAND;
            if (entry != null && entry.isIn(TreeAltitude.ELDER_FORESTS)) curve = TreeAltitude.ELDER;
        }
        return Math.min(1f, curve.factor(Math.round(groundY)));
    }

    // trees gather in groves with clearings between, the way the generator's patches fall; deep forests stay mostly closed
    private static float grove(int x, int z, int cls) {
        float v = 0.65f * valueNoise(x / 61f, z / 61f, 17) + 0.35f * valueNoise(x / 23f, z / 23f, 29);
        float f = MathHelper.clamp((v - 0.3f) / 0.4f, 0, 1);
        f = f * f * (3 - 2 * f);
        return cls == 3 ? 0.55f + 0.45f * f : f;
    }

    private static float valueNoise(float x, float z, int seed) {
        int x0 = MathHelper.floor(x), z0 = MathHelper.floor(z);
        float fx = x - x0, fz = z - z0;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        float a = lattice(x0, z0, seed), b = lattice(x0 + 1, z0, seed), c = lattice(x0, z0 + 1, seed), d = lattice(x0 + 1, z0 + 1, seed);
        return MathHelper.lerp(fz, MathHelper.lerp(fx, a, b), MathHelper.lerp(fx, c, d));
    }

    private static float lattice(int x, int z, int seed) {
        return (mixHash(x * 0x9E3779B97F4A7C15L + z * 0xC2B2AE3D27D4EB4FL + seed) & 0xFFFF) / 65535f;
    }

    private static int leaves(int cls, Biome mc) {
        if (cls == 4) return tint(LodColours.face(Blocks.SPRUCE_LEAVES, Direction.UP), 0x619961);
        return tint(LodColours.face(Blocks.OAK_LEAVES, Direction.UP), mc != null ? mc.getFoliageColor() : 0x59AE30);
    }

    // A river, lake or pond biome's dry banks draw as grass: the map's water biomes reach a little past the water, and
    // their sand came and went cell by cell along every bank. Rock on steep banks stays.
    // slope over ±16 blocks: from the tile's grid when it reaches that far, else straight from the height map
    private static float wideSlope(float[] h, int n, int gi, int gj, int cell, int x, int z) {
        int kw = Math.max(1, WIDE / cell);
        float dx, dz;
        if (kw <= B) {
            dx = Math.abs(h[gj * n + gi + kw] - h[gj * n + gi - kw]) / (2f * kw * cell);
            dz = Math.abs(h[(gj + kw) * n + gi] - h[(gj - kw) * n + gi]) / (2f * kw * cell);
        } else {
            dx = Math.abs(MiddleEarthHeightMap.getHeight(x + WIDE, z) - MiddleEarthHeightMap.getHeight(x - WIDE, z)) / (2f * WIDE);
            dz = Math.abs(MiddleEarthHeightMap.getHeight(x, z + WIDE) - MiddleEarthHeightMap.getHeight(x, z - WIDE)) / (2f * WIDE);
        }
        return (float) Math.toDegrees(Math.atan((dx + dz) / 2));
    }

    private static Block surface(MapBasedCustomBiome biome, float angle, String key) {
        Block block = surface(biome, angle);
        if ((key.contains("river") || key.contains("lake") || key.contains("pond"))) {
            String id = Registries.BLOCK.getId(block).getPath();
            if (id.contains("sand") || id.contains("gravel") || id.contains("clay") || id.contains("mud")) return Blocks.GRASS_BLOCK;
        }
        return block;
    }

    // the generator's gravel for this spot, from the rock under it (see LocalGravel)
    private static Block localGravel(MapBasedCustomBiome biome, int x, int z, float y) {
        if (biome == null || biome.getBiome() == null) return Blocks.GRAVEL;
        return LocalGravel.at(x, z, MiddleEarthHeightMap.getSeed(), biome.getBiome().getBlocksLayering(), y - DIRT_HEIGHT);
    }

    // the generator's rule: snow painted by the biome's slopes melts where the climate is too mild for it (Snowline 0 bare,
    // 4 warm), and snowy grass shows only where the climate puts it (3)
    private static Block climate(Block block, int snow, MapBasedCustomBiome biome) {
        if (snow == 3 && (block == Blocks.GRASS_BLOCK || block == Blocks.SNOW_BLOCK)) return net.sevenstars.middleearth.block.registration.BlockRegistryME.SNOWY_GRASS_BLOCK;
        if (snow != 0 && snow != 4) return block;
        if (block == net.sevenstars.middleearth.block.registration.BlockRegistryME.SNOWY_GRASS_BLOCK) return Blocks.GRASS_BLOCK;
        if (block != Blocks.SNOW_BLOCK && block != Blocks.POWDER_SNOW) return block;
        if (biome == null || biome.getBiome() == null) return Blocks.STONE;
        var layers = biome.getBiome().getBlocksLayering().layers;
        return Snowline.thawed(biome.getBiome().getSlopeMap(), layers.isEmpty() ? Blocks.STONE : layers.getLast().block);
    }

    private static Block surface(MapBasedCustomBiome biome, float angle) {
        if (biome == null || biome.getBiome() == null) return Blocks.GRASS_BLOCK;
        List<SlopeMap.SlopeData> slopes = biome.getBiome().getSlopeMap().slopeDatas;
        if (slopes.isEmpty()) return Blocks.GRASS_BLOCK;
        return biome.getBiome().getSlopeMap().getBlockAtAngle(Math.min(angle, slopes.getLast().angle));
    }

    private static int tinted(int face, Biome mc, int x, int z, boolean foliage) {
        if ((face & LodColours.TINTED) == 0) return face & 0xFFFFFF;
        int t = mc == null ? 0x79C05A : foliage ? mc.getFoliageColor() : mc.getGrassColorAt(x, z);
        return tint(face, t);
    }

    static int tint(int a, int b) {
        int r = ((a >> 16) & 0xFF) * ((b >> 16) & 0xFF) / 255;
        int g = ((a >> 8) & 0xFF) * ((b >> 8) & 0xFF) / 255;
        int bl = (a & 0xFF) * (b & 0xFF) / 255;
        return r << 16 | g << 8 | bl;
    }

    // a coarse vertex stands for the whole cell around it: sampled on a 4x4 grid across it and leaning to the highest,
    // so a summit anywhere in the cell keeps its height and ridgelines keep their edge instead of rounding off
    private static float highest(int x, int z, int cell) {
        float max = -1e9f, sum = 0;
        float step = cell / 4f;
        for (int j = 0; j < 4; j++) {
            for (int i = 0; i < 4; i++) {
                float h = MiddleEarthHeightMap.getHeight((int) (x - cell / 2f + (i + 0.5f) * step), (int) (z - cell / 2f + (j + 0.5f) * step));
                max = Math.max(max, h);
                sum += h;
            }
        }
        return 0.7f * max + 0.3f * sum / 16f;
    }

    private static Registry<Biome> registry() {
        ClientWorld world = MinecraftClient.getInstance().world;
        return world == null ? null : world.getRegistryManager().getOptional(RegistryKeys.BIOME).orElse(null);
    }

    private static long mixHash(long v) {
        v = (v ^ (v >>> 33)) * 0xff51afd7ed558ccdL;
        v = (v ^ (v >>> 33)) * 0xc4ceb9fe1a85ec53L;
        return v ^ (v >>> 33);
    }

    /** smooth value noise in 0..1 over world blocks, features about `scale` blocks across */
    static float smoothNoise(int x, int z, int scale, int seed) {
        float fx = (float) x / scale, fz = (float) z / scale;
        int ix = (int) Math.floor(fx), iz = (int) Math.floor(fz);
        float tx = fx - ix, tz = fz - iz;
        tx = tx * tx * (3 - 2 * tx);
        tz = tz * tz * (3 - 2 * tz);
        float a = cornerNoise(ix, iz, seed), b = cornerNoise(ix + 1, iz, seed);
        float c = cornerNoise(ix, iz + 1, seed), d = cornerNoise(ix + 1, iz + 1, seed);
        return (a + (b - a) * tx) + ((c + (d - c) * tx) - (a + (b - a) * tx)) * tz;
    }

    private static float cornerNoise(int x, int z, int seed) {
        return (mixHash(x * 341873128712L ^ z * 132897987541L ^ seed) >>> 40 & 0xFFFF) / 65535f;
    }

    private static int darken(int c, float f) {
        return mix(0, c, f);
    }

    private static int mix(int a, int b, float t) {
        int r = (int) MathHelper.lerp(t, (a >> 16) & 0xFF, (b >> 16) & 0xFF);
        int g = (int) MathHelper.lerp(t, (a >> 8) & 0xFF, (b >> 8) & 0xFF);
        int bl = (int) MathHelper.lerp(t, a & 0xFF, b & 0xFF);
        return (r << 16) | (g << 8) | bl;
    }
}
