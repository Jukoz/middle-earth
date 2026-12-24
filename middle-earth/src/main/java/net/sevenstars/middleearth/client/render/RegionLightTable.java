package net.sevenstars.middleearth.client.render;

import com.mojang.blaze3d.opengl.GlStateManager;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.util.math.ChunkSectionPos;
import net.sevenstars.middleearth.client.light.LightBrickAtlas;
import net.sevenstars.middleearth.client.light.MeLightPath;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.system.MemoryUtil;

import java.nio.IntBuffer;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Lets batched terrain read its light from the light bricks. Each drawn region within the brick radius gets a row of
 * an integer texture holding LightBrickAtlas.lookup for its 8 x 4 x 8 sections and the ring of sections around them
 * (10 x 6 x 10), so a face on the region's rim reads its neighbour's brick. me_terrain_vertex.glsl finds the row
 * through MeLightRow (row + 1; 0 keeps the vertex's own light).
 * <p>
 * The brick atlas and this texture sit on texture units Blaze3D never binds. Uniforms are plain GL ones Blaze3D
 * ignores, set on the terrain program around each region's multi-draw and cleared after, so vanilla's own draws with
 * the same program keep vanilla light. Rows refill when the light engine reports a section's lookup changed.
 * Render thread only.
 */
@Environment(EnvType.CLIENT)
public final class RegionLightTable {
    public static final boolean ENABLED = SectionDraws.active()
            && Boolean.parseBoolean(System.getProperty("middleearth.terrainBricks", "true"));

    private static final int WIDTH = 10 * 6 * 10;
    // texture units Blaze3D never binds; constants, so the link-time hook can read them without loading this class
    public static final int UNIT_BRICKS = 14, UNIT_ROWS = 15;
    // rows not drawn for this many frames go back to the pool
    private static final int KEEP_FRAMES = 120;
    // rows filled a frame: changed ones first, then new ones; past it, changed rows read vertex light until filled.
    // Just after everything went stale, more new rows a frame shorten the spell of vertex light
    private static final int DIRTY_ROWS_PER_FRAME = 64, NEW_ROWS_PER_FRAME = 48, NEW_ROWS_AFTER_CLEAR = 192;
    // frames of terrain drawn only by programs without the brick code before the light engine is told to stop
    private static final int MISSING_FRAMES = 60;

    private static final Long2IntOpenHashMap ROW = new Long2IntOpenHashMap();
    private static final LongOpenHashSet DIRTY = new LongOpenHashSet();
    private static final LongOpenHashSet UNFILLED = new LongOpenHashSet();
    private static final IntArrayList FREE = new IntArrayList();
    // sized when the texture is made: every region column within the brick radius fits, so near regions never starve
    private static int rows;
    private static long[] rowRegion = new long[0];
    private static int[] lastUsed = new int[0];
    // per program object, so programs rebuilt on a resource reload are looked up afresh
    private static final Map<ShaderProgram, int[]> LOCATIONS = new WeakHashMap<>();

    private static int texture;
    private static IntBuffer staging;
    private static boolean live;
    private static boolean consumerSent;
    private static boolean drewWithBricks, drewWithout, boost;
    private static int missingFrames;
    private static int frame;
    private static int rewrites, rewritesLastSecond;
    private static long secondStart;

    static {
        ROW.defaultReturnValue(-1);
    }

    private RegionLightTable() {
    }

    // ---- light engine hooks ----

    /** A section's brick lookup changed: every row that covers it refills before its next draw. */
    public static void sectionChanged(long sectionPos) {
        if (ROW.isEmpty()) return;
        int sx = ChunkSectionPos.unpackX(sectionPos), sy = ChunkSectionPos.unpackY(sectionPos), sz = ChunkSectionPos.unpackZ(sectionPos);
        int rx = Math.floorDiv(sx, SectionDraws.REGION_X), ry = Math.floorDiv(sy, SectionDraws.REGION_Y), rz = Math.floorDiv(sz, SectionDraws.REGION_Z);
        int lx = sx - rx * SectionDraws.REGION_X, ly = sy - ry * SectionDraws.REGION_Y, lz = sz - rz * SectionDraws.REGION_Z;
        int x0 = lx == 0 ? -1 : 0, x1 = lx == SectionDraws.REGION_X - 1 ? 1 : 0;
        int y0 = ly == 0 ? -1 : 0, y1 = ly == SectionDraws.REGION_Y - 1 ? 1 : 0;
        int z0 = lz == 0 ? -1 : 0, z1 = lz == SectionDraws.REGION_Z - 1 ? 1 : 0;
        for (int dx = x0; dx <= x1; dx++)
            for (int dy = y0; dy <= y1; dy++)
                for (int dz = z0; dz <= z1; dz++) {
                    long key = key(rx + dx, ry + dy, rz + dz);
                    if (ROW.containsKey(key)) DIRTY.add(key);
                }
    }

    /** Every lookup is stale (a new world, or the atlas was cleared). */
    public static void clearAll() {
        for (long key : ROW.keySet()) UNFILLED.add(key);
        DIRTY.clear();
        boost = true;
    }

    // ---- per frame ----

    /**
     * Called before the opaque terrain pass: refills changed rows, fills a share of new ones, and binds the atlas and
     * the table. Afterwards row() is good for this frame.
     */
    static void beginFrame() {
        frame++;
        checkConsumer();
        boolean was = live;
        live = ENABLED && MeLightPath.active() && LightBrickAtlas.texture() != 0;
        // lookups may have moved on while the path was off
        if (live && !was) clearAll();
        long now = System.nanoTime();
        if (now - secondStart > 1_000_000_000L) {
            rewritesLastSecond = rewrites;
            rewrites = 0;
            secondStart = now;
        }
        if (!live) return;
        if (texture == 0) create();
        if (texture == 0) {
            live = false;
            return;
        }
        // release rows not drawn lately
        for (int r = 0; r < rows; r++) {
            long region = rowRegion[r];
            if (region != Long.MIN_VALUE && frame - lastUsed[r] > KEEP_FRAMES) {
                ROW.remove(region);
                DIRTY.remove(region);
                UNFILLED.remove(region);
                rowRegion[r] = Long.MIN_VALUE;
                FREE.add(r);
            }
        }
        if (DIRTY.isEmpty() && UNFILLED.isEmpty()) {
            bind();
            return;
        }
        onUnit(UNIT_ROWS);
        GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, texture);
        unpackDefaults();
        int dirty = 0;
        for (long key : DIRTY) {
            if (UNFILLED.contains(key)) continue;
            if (dirty++ < DIRTY_ROWS_PER_FRAME) fill(key);
            else UNFILLED.add(key);
        }
        DIRTY.clear();
        int filled = 0, cap = boost ? NEW_ROWS_AFTER_CLEAR : NEW_ROWS_PER_FRAME;
        boost = false;
        LongArrayList done = new LongArrayList();
        for (long key : UNFILLED) {
            if (filled++ >= cap) break;
            fill(key);
            done.add(key);
        }
        for (int i = 0; i < done.size(); i++) UNFILLED.remove(done.getLong(i));
        GL33C.glActiveTexture(GL33C.GL_TEXTURE0);
        bind();
    }

    /**
     * The row a region (by its block origin) reads this frame, or -1 to keep vertex light: outside the brick radius,
     * not filled yet, or the pool is full.
     */
    static int row(int originX, int originY, int originZ) {
        if (!live) return -1;
        int rx = originX >> 4, ry = originY >> 4, rz = originZ >> 4;
        if (!nearCamera(rx, rz)) return -1;
        long key = key(Math.floorDiv(rx, SectionDraws.REGION_X), Math.floorDiv(ry, SectionDraws.REGION_Y), Math.floorDiv(rz, SectionDraws.REGION_Z));
        int row = ROW.get(key);
        if (row < 0) {
            if (FREE.isEmpty()) return -1;
            row = FREE.removeInt(FREE.size() - 1);
            ROW.put(key, row);
            rowRegion[row] = key;
            UNFILLED.add(key);
        }
        lastUsed[row] = frame;
        return UNFILLED.contains(key) ? -1 : row;
    }

    /**
     * Sets the region's row (row + 1, or 0 for vertex light) on the bound terrain program; false when the program has no
     * brick code. The first program that has it tells the light engine terrain is ready for bricks.
     */
    public static boolean apply(ShaderProgram program, int row) {
        int[] loc = LOCATIONS.computeIfAbsent(program, p -> locate(p.getGlRef()));
        if (loc[0] < 0) {
            drewWithout = true;
            return false;
        }
        drewWithBricks = true;
        if (!consumerSent) {
            consumerSent = true;
            LightBrickAtlas.setConsumerReady(true);
        }
        if (row >= 0 && loc[1] >= 0 && loc[2] != frame) {
            GL33C.glUniform3i(loc[1], LightBrickAtlas.gridX(), LightBrickAtlas.gridY(), LightBrickAtlas.gridZ());
            loc[2] = frame;
        }
        GL33C.glUniform1i(loc[0], row + 1);
        return true;
    }

    /** Clears the row after a region's draw, so vanilla's draws with the same program keep their own light. */
    public static void clear(ShaderProgram program) {
        int[] loc = LOCATIONS.get(program);
        if (loc != null && loc[0] >= 0) GL33C.glUniform1i(loc[0], 0);
    }

    /** Debug-screen line, or null when off. */
    public static String line() {
        if (!ENABLED) return null;
        if (!live) return "ME light rows: off";
        return "ME light rows: " + ROW.size() + " regions, " + rewritesLastSecond + " refilled/s";
    }

    // ---- internals ----

    private static int[] locate(int program) {
        return new int[]{
                GL33C.glGetUniformLocation(program, "MeLightRow"),
                GL33C.glGetUniformLocation(program, "MeLightGrid"),
                Integer.MIN_VALUE};
    }

    // the light engine only builds bricks while terrain can read them: a reload that left the terrain programs without
    // the brick code (a failed compile, a resource pack's own terrain shader) tells it to stop, and to start again later
    private static void checkConsumer() {
        if (drewWithBricks) missingFrames = 0;
        else if (drewWithout) missingFrames++;
        drewWithBricks = drewWithout = false;
        if (consumerSent && missingFrames > MISSING_FRAMES) {
            consumerSent = false;
            LightBrickAtlas.setConsumerReady(false);
        }
    }

    private static boolean nearCamera(int sectionX, int sectionZ) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.gameRenderer == null) return false;
        var camera = client.gameRenderer.getCamera().getBlockPos();
        int cx = camera.getX() >> 4, cz = camera.getZ() >> 4;
        int reach = LightBrickAtlas.RADIUS + 1;
        // the region's nearest column to the camera
        int nx = Math.clamp(cx, sectionX, sectionX + SectionDraws.REGION_X - 1);
        int nz = Math.clamp(cz, sectionZ, sectionZ + SectionDraws.REGION_Z - 1);
        return Math.abs(nx - cx) <= reach && Math.abs(nz - cz) <= reach;
    }

    private static long key(int rx, int ry, int rz) {
        return ChunkSectionPos.asLong(rx, ry, rz);
    }

    private static void fill(long key) {
        int row = ROW.get(key);
        if (row < 0) return;
        int bx = ChunkSectionPos.unpackX(key) * SectionDraws.REGION_X - 1;
        int by = ChunkSectionPos.unpackY(key) * SectionDraws.REGION_Y - 1;
        int bz = ChunkSectionPos.unpackZ(key) * SectionDraws.REGION_Z - 1;
        staging.clear();
        for (int y = 0; y < 6; y++)
            for (int z = 0; z < 10; z++)
                for (int x = 0; x < 10; x++)
                    staging.put(LightBrickAtlas.lookup(ChunkSectionPos.asLong(bx + x, by + y, bz + z)));
        staging.flip();
        GL33C.glTexSubImage2D(GL33C.GL_TEXTURE_2D, 0, 0, row, WIDTH, 1, GL33C.GL_RED_INTEGER, GL33C.GL_INT, staging);
        rewrites++;
    }

    private static void create() {
        staging = MemoryUtil.memAllocInt(WIDTH);
        rows = rowsNeeded();
        rowRegion = new long[rows];
        lastUsed = new int[rows];
        FREE.clear();
        for (int r = rows - 1; r >= 0; r--) {
            FREE.add(r);
            rowRegion[r] = Long.MIN_VALUE;
        }
        int id = GL33C.glGenTextures();
        onUnit(UNIT_ROWS);
        GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, id);
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_MIN_FILTER, GL33C.GL_NEAREST);
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_MAG_FILTER, GL33C.GL_NEAREST);
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_MAX_LEVEL, 0);
        unpackDefaults();
        GL33C.glTexImage2D(GL33C.GL_TEXTURE_2D, 0, GL33C.GL_R32I, WIDTH, rows, 0, GL33C.GL_RED_INTEGER, GL33C.GL_INT, (IntBuffer) null);
        GL33C.glActiveTexture(GL33C.GL_TEXTURE0);
        texture = id;
    }

    // region columns within the brick radius (plus the margin row() allows), times the regions up a column; at least
    // the tallest Middle-earth world, and no more than GL 3.3 promises a texture side can be
    private static int rowsNeeded() {
        int span = 2 * (LightBrickAtlas.RADIUS + 1) + 1;
        int across = (span + SectionDraws.REGION_X - 1) / SectionDraws.REGION_X + 1;
        var world = MinecraftClient.getInstance().world;
        int sections = Math.max(world == null ? 0 : world.countVerticalSections(), 76);
        int up = (sections + SectionDraws.REGION_Y - 1) / SectionDraws.REGION_Y + 1;
        int limit = Math.min(1024, GL33C.glGetInteger(GL33C.GL_MAX_TEXTURE_SIZE));
        return Math.clamp((long) across * across * up, 64, limit);
    }

    private static void unpackDefaults() {
        GlStateManager._glBindBuffer(GL33C.GL_PIXEL_UNPACK_BUFFER, 0);
        GlStateManager._pixelStore(GL33C.GL_UNPACK_ROW_LENGTH, 0);
        GlStateManager._pixelStore(GL33C.GL_UNPACK_SKIP_ROWS, 0);
        GlStateManager._pixelStore(GL33C.GL_UNPACK_SKIP_PIXELS, 0);
        GlStateManager._pixelStore(GL33C.GL_UNPACK_ALIGNMENT, 4);
    }

    private static void bind() {
        onUnit(UNIT_BRICKS);
        GL33C.glBindTexture(GL33C.GL_TEXTURE_3D, LightBrickAtlas.texture());
        GL33C.glActiveTexture(GL33C.GL_TEXTURE0 + UNIT_ROWS);
        GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, texture);
        GL33C.glActiveTexture(GL33C.GL_TEXTURE0);
    }

    // Blaze3D tracks units 0-11 only, so ours are switched to by hand: its tracked unit is set to 0 first, and every
    // caller switches back to unit 0 when done, leaving GL where Blaze3D thinks it is
    private static void onUnit(int unit) {
        GlStateManager._activeTexture(GL33C.GL_TEXTURE0);
        GL33C.glActiveTexture(GL33C.GL_TEXTURE0 + unit);
    }
}
