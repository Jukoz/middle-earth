package net.sevenstars.middleearth.client.light;

import it.unimi.dsi.fastutil.ints.IntArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ShortOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.sevenstars.middleearth.MiddleEarth;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.ShortBuffer;

/**
 * The GPU side of the light bricks: one raw-GL 3D texture holding a grid of 18³ bricks,
 * a slot per section whose light varies, and the per-frame upload of what the light thread published. Blaze3D has no
 * 3D textures, so this one is bound and filled by hand, leaving Blaze3D's tracked state as it was.
 * <p>
 * Created lazily on the render thread. The startup probe tries GL_RGBA4, then GL_RGBA8 at half the slots; if neither
 * works the light path stays off. The path only turns on once a consumer is ready: the terrain shader, or
 * -Dmiddleearth.lightBricksDebug=true for the debug view and timings.
 * <p>
 * The budgets follow the Light Quality setting (read from options.txt at startup); each -D flag overrides its value.
 * A slot is about 11.7 KB as RGBA4.
 */
public final class LightBrickAtlas {
    public static final int UNKNOWN = Integer.MIN_VALUE;
    private static final int SIDE = LightBricks.SIDE;
    private static final boolean DEBUG = Boolean.getBoolean("middleearth.lightBricksDebug");
    // Low, Medium, High
    private static final int QUALITY = Math.clamp(net.sevenstars.middleearth.client.settings.OptionsFile.level(
            net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir(), "me_light_quality", 2), 0, 2);
    private static final int WANTED_SLOTS = Integer.getInteger("middleearth.lightBricks", new int[]{2048, 3072, 4096}[QUALITY]);
    private static final long BUDGET_BYTES = Integer.getInteger("middleearth.lightUploadKb", new int[]{1024, 1536, 2048}[QUALITY]) * 1024L;
    /** Time the light thread may spend recolouring per run. */
    static final long COLOUR_BUDGET_NANOS = Integer.getInteger("middleearth.lightColourMicros", new int[]{1000, 1500, 2000}[QUALITY]) * 1000L;

    /** Bricks are kept for sections within this many chunks of the camera, across x and z. */
    public static final int RADIUS = Integer.getInteger("middleearth.lightBrickRadius", new int[]{5, 6, 8}[QUALITY]);
    private static long lastCamera = Long.MIN_VALUE;
    private static boolean probed;
    private static boolean ok;
    private static boolean rgba8;
    private static int texture;
    private static int gridX, gridY, gridZ, capacity;
    private static boolean consumer = DEBUG;
    private static volatile boolean resetPending;

    private static final Long2IntOpenHashMap SLOTS = new Long2IntOpenHashMap();
    private static final Long2ShortOpenHashMap CONSTANTS = new Long2ShortOpenHashMap();
    private static final IntArrayFIFOQueue FREE = new IntArrayFIFOQueue();
    private static ShortBuffer staging4;
    private static ByteBuffer staging8;

    static {
        SLOTS.defaultReturnValue(-1);
    }

    private LightBrickAtlas() {
    }

    /** Called when the terrain shader can draw from the bricks, or false to stop. */
    public static void setConsumerReady(boolean ready) {
        consumer = ready || DEBUG;
        if (probed) MeLightPath.setGpuReady(ok && consumer);
    }

    /** A new client world: every slot is stale. */
    static void reset() {
        resetPending = true;
    }

    // ---- lookups for the renderer (render thread) ----

    /** The section's slot (0 or more), its constant as -1 - value (value in the low 16 bits), or UNKNOWN. */
    public static int lookup(long sectionPos) {
        int slot = SLOTS.get(sectionPos);
        if (slot >= 0) return slot;
        if (CONSTANTS.containsKey(sectionPos)) return -1 - (CONSTANTS.get(sectionPos) & 0xFFFF);
        return UNKNOWN;
    }

    public static int texture() {
        return texture;
    }

    /** Bricks along x, y and z of the texture; a slot sits at (slot % x, slot / x % y, slot / (x * y)). */
    public static int gridX() {
        return gridX;
    }

    public static int gridY() {
        return gridY;
    }

    public static int gridZ() {
        return gridZ;
    }

    public static int used() {
        return SLOTS.size();
    }

    public static int capacity() {
        return capacity;
    }

    public static int constants() {
        return CONSTANTS.size();
    }

    // ---- per frame (render thread) ----

    /** Uploads what the light thread published, within the frame's budget. Called once a frame on the render thread. */
    static void frame(long camera) {
        // no texture is made until something will draw from it
        if (!consumer) return;
        if (!probed) probe();
        if (resetPending) {
            resetPending = false;
            clear();
        }
        if (!ok || !MeLightPath.active()) return;
        int cx = ChunkPos.getPackedX(camera), cz = ChunkPos.getPackedZ(camera);
        if (camera != lastCamera) {
            lastCamera = camera;
            dropFar(cx, cz);
        }
        long start = System.nanoTime();
        long spent = 0;
        int bricks = 0;
        LightBricks.Update update;
        while (spent < BUDGET_BYTES && (update = LightBricks.poll()) != null) {
            switch (update) {
                case LightBricks.Brick brick -> {
                    CONSTANTS.remove(brick.sectionPos());
                    if (!near(brick.sectionPos(), cx, cz, 0)) {
                        free(brick.sectionPos());
                        continue;
                    }
                    int slot = SLOTS.get(brick.sectionPos());
                    if (slot < 0) slot = allocate(brick.sectionPos());
                    if (slot < 0) continue;
                    if (bricks == 0) beginUploads();
                    upload(slot, brick.texels());
                    spent += rgba8 ? LightBricks.TEXELS * 4L : LightBricks.TEXELS * 2L;
                    bricks++;
                }
                case LightBricks.Constant constant -> {
                    free(constant.sectionPos());
                    if (near(constant.sectionPos(), cx, cz, 0)) CONSTANTS.put(constant.sectionPos(), constant.value());
                    else CONSTANTS.remove(constant.sectionPos());
                }
                case LightBricks.DropColumn drop -> dropColumn(drop.chunkX(), drop.chunkZ());
            }
        }
        if (bricks > 0) endUploads();
        LightStats.uploaded(bricks, spent, System.nanoTime() - start);
    }

    /** Whether a section is within the brick radius (plus margin chunks) of the camera column. */
    static boolean near(long sectionPos, int cx, int cz, int margin) {
        return Math.abs(ChunkSectionPos.unpackX(sectionPos) - cx) <= RADIUS + margin
                && Math.abs(ChunkSectionPos.unpackZ(sectionPos) - cz) <= RADIUS + margin;
    }

    // sections that left the radius stop being kept up to date, so they go back to vanilla light
    private static void dropFar(int cx, int cz) {
        for (LongIterator it = SLOTS.keySet().iterator(); it.hasNext(); ) {
            long pos = it.nextLong();
            if (!near(pos, cx, cz, 0)) {
                FREE.enqueue(SLOTS.get(pos));
                it.remove();
            }
        }
        CONSTANTS.keySet().removeIf((long pos) -> !near(pos, cx, cz, 0));
    }

    private static int allocate(long sectionPos) {
        if (FREE.isEmpty()) evictFarthest();
        if (FREE.isEmpty()) return -1;
        int slot = FREE.dequeueInt();
        SLOTS.put(sectionPos, slot);
        return slot;
    }

    private static void free(long sectionPos) {
        int slot = SLOTS.remove(sectionPos);
        if (slot >= 0) FREE.enqueue(slot);
    }

    // walks the column's own sections, not the whole map: columns unload in bursts as the camera moves
    private static void dropColumn(int x, int z) {
        var world = MinecraftClient.getInstance().world;
        if (world == null) return;
        int bottom = world.getBottomSectionCoord(), top = world.getTopSectionCoord();
        for (int y = bottom; y <= top; y++) {
            long pos = ChunkSectionPos.asLong(x, y, z);
            free(pos);
            CONSTANTS.remove(pos);
        }
    }

    // a full atlas gives up the brick farthest from the camera; that section falls back to vanilla light
    private static void evictFarthest() {
        Camera camera = MinecraftClient.getInstance().gameRenderer.getCamera();
        int cx = camera.getBlockPos().getX() >> 4, cy = camera.getBlockPos().getY() >> 4, cz = camera.getBlockPos().getZ() >> 4;
        long farthest = 0;
        long best = -1;
        for (LongIterator it = SLOTS.keySet().iterator(); it.hasNext(); ) {
            long pos = it.nextLong();
            long dx = ChunkSectionPos.unpackX(pos) - cx, dy = ChunkSectionPos.unpackY(pos) - cy, dz = ChunkSectionPos.unpackZ(pos) - cz;
            long d = dx * dx + dy * dy + dz * dz;
            if (d > best) {
                best = d;
                farthest = pos;
            }
        }
        if (best >= 0) free(farthest);
    }

    private static void clear() {
        lastCamera = Long.MIN_VALUE;
        SLOTS.clear();
        CONSTANTS.clear();
        FREE.clear();
        for (int i = 0; i < capacity; i++) FREE.enqueue(i);
    }

    // ---- GL ----

    private static void probe() {
        probed = true;
        int maxSize = GL33C.glGetInteger(GL33C.GL_MAX_3D_TEXTURE_SIZE);
        int perAxis = Math.min(maxSize / SIDE, 32);
        if (perAxis < 4) {
            fail("3D textures too small (" + maxSize + ")");
            return;
        }
        if (!create(GL33C.GL_RGBA4, GL33C.GL_UNSIGNED_SHORT_4_4_4_4, WANTED_SLOTS, perAxis)) {
            rgba8 = true;
            if (!create(GL33C.GL_RGBA8, GL33C.GL_UNSIGNED_BYTE, WANTED_SLOTS / 2, perAxis)) {
                fail("no RGBA4 or RGBA8 3D texture");
                return;
            }
        }
        ok = true;
        if (rgba8) staging8 = MemoryUtil.memAlloc(LightBricks.TEXELS * 4);
        else staging4 = MemoryUtil.memAllocShort(LightBricks.TEXELS);
        clear();
        MiddleEarth.LOGGER.logInfoMsg("ME light bricks: " + capacity + " slots (" + gridX + "x" + gridY + "x" + gridZ + "), "
                + (rgba8 ? "RGBA8" : "RGBA4") + ", " + (long) capacity * LightBricks.TEXELS * (rgba8 ? 4 : 2) / (1024 * 1024) + " MB");
        MeLightPath.setGpuReady(consumer);
    }

    private static boolean create(int internalFormat, int type, int slots, int perAxis) {
        gridX = perAxis;
        gridY = Math.min(perAxis, Math.max(1, (slots + perAxis - 1) / perAxis));
        gridZ = Math.min(perAxis, Math.max(1, (slots + gridX * gridY - 1) / (gridX * gridY)));
        capacity = gridX * gridY * gridZ;
        while (GL33C.glGetError() != GL33C.GL_NO_ERROR) {
        }
        int previous = GL33C.glGetInteger(GL33C.GL_TEXTURE_BINDING_3D);
        int id = GL33C.glGenTextures();
        GL33C.glBindTexture(GL33C.GL_TEXTURE_3D, id);
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_3D, GL33C.GL_TEXTURE_MIN_FILTER, GL33C.GL_LINEAR);
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_3D, GL33C.GL_TEXTURE_MAG_FILTER, GL33C.GL_LINEAR);
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_3D, GL33C.GL_TEXTURE_WRAP_S, GL33C.GL_CLAMP_TO_EDGE);
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_3D, GL33C.GL_TEXTURE_WRAP_T, GL33C.GL_CLAMP_TO_EDGE);
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_3D, GL33C.GL_TEXTURE_WRAP_R, GL33C.GL_CLAMP_TO_EDGE);
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_3D, GL33C.GL_TEXTURE_MAX_LEVEL, 0);
        GL33C.glTexImage3D(GL33C.GL_TEXTURE_3D, 0, internalFormat, gridX * SIDE, gridY * SIDE, gridZ * SIDE, 0, GL33C.GL_RGBA, type, (ByteBuffer) null);
        boolean good = GL33C.glGetError() == GL33C.GL_NO_ERROR
                && GL33C.glGetTexLevelParameteri(GL33C.GL_TEXTURE_3D, 0, GL33C.GL_TEXTURE_INTERNAL_FORMAT) == internalFormat;
        GL33C.glBindTexture(GL33C.GL_TEXTURE_3D, previous);
        if (good) {
            texture = id;
            return true;
        }
        GL33C.glDeleteTextures(id);
        return false;
    }

    private static void fail(String why) {
        ok = false;
        MiddleEarth.LOGGER.logInfoMsg("ME light bricks off: " + why);
        MeLightPath.setGpuReady(false);
    }

    // GL state saved before a frame's uploads and put back after, so Blaze3D finds it as it left it
    private static int savedTexture, savedUnpackBuffer, savedAlignment, savedRowLength, savedSkipRows, savedSkipPixels, savedImageHeight, savedSkipImages;

    private static void beginUploads() {
        savedTexture = GL33C.glGetInteger(GL33C.GL_TEXTURE_BINDING_3D);
        savedUnpackBuffer = GL33C.glGetInteger(GL33C.GL_PIXEL_UNPACK_BUFFER_BINDING);
        savedAlignment = GL33C.glGetInteger(GL33C.GL_UNPACK_ALIGNMENT);
        savedRowLength = GL33C.glGetInteger(GL33C.GL_UNPACK_ROW_LENGTH);
        savedSkipRows = GL33C.glGetInteger(GL33C.GL_UNPACK_SKIP_ROWS);
        savedSkipPixels = GL33C.glGetInteger(GL33C.GL_UNPACK_SKIP_PIXELS);
        savedImageHeight = GL33C.glGetInteger(GL33C.GL_UNPACK_IMAGE_HEIGHT);
        savedSkipImages = GL33C.glGetInteger(GL33C.GL_UNPACK_SKIP_IMAGES);
        if (savedUnpackBuffer != 0) GL33C.glBindBuffer(GL33C.GL_PIXEL_UNPACK_BUFFER, 0);
        GL33C.glPixelStorei(GL33C.GL_UNPACK_ALIGNMENT, rgba8 ? 4 : 2);
        GL33C.glPixelStorei(GL33C.GL_UNPACK_ROW_LENGTH, 0);
        GL33C.glPixelStorei(GL33C.GL_UNPACK_SKIP_ROWS, 0);
        GL33C.glPixelStorei(GL33C.GL_UNPACK_SKIP_PIXELS, 0);
        GL33C.glPixelStorei(GL33C.GL_UNPACK_IMAGE_HEIGHT, 0);
        GL33C.glPixelStorei(GL33C.GL_UNPACK_SKIP_IMAGES, 0);
        GL33C.glBindTexture(GL33C.GL_TEXTURE_3D, texture);
    }

    private static void endUploads() {
        GL33C.glBindTexture(GL33C.GL_TEXTURE_3D, savedTexture);
        GL33C.glPixelStorei(GL33C.GL_UNPACK_ALIGNMENT, savedAlignment);
        GL33C.glPixelStorei(GL33C.GL_UNPACK_ROW_LENGTH, savedRowLength);
        GL33C.glPixelStorei(GL33C.GL_UNPACK_SKIP_ROWS, savedSkipRows);
        GL33C.glPixelStorei(GL33C.GL_UNPACK_SKIP_PIXELS, savedSkipPixels);
        GL33C.glPixelStorei(GL33C.GL_UNPACK_IMAGE_HEIGHT, savedImageHeight);
        GL33C.glPixelStorei(GL33C.GL_UNPACK_SKIP_IMAGES, savedSkipImages);
        if (savedUnpackBuffer != 0) GL33C.glBindBuffer(GL33C.GL_PIXEL_UNPACK_BUFFER, savedUnpackBuffer);
    }

    private static void upload(int slot, short[] texels) {
        int x = slot % gridX * SIDE, y = slot / gridX % gridY * SIDE, z = slot / (gridX * gridY) * SIDE;
        if (rgba8) {
            staging8.clear();
            for (short t : texels) {
                staging8.put((byte) ((t >> 12 & 15) * 17)).put((byte) ((t >> 8 & 15) * 17))
                        .put((byte) ((t >> 4 & 15) * 17)).put((byte) ((t & 15) * 17));
            }
            staging8.flip();
            GL33C.glTexSubImage3D(GL33C.GL_TEXTURE_3D, 0, x, y, z, SIDE, SIDE, SIDE, GL33C.GL_RGBA, GL33C.GL_UNSIGNED_BYTE, staging8);
        } else {
            staging4.clear();
            staging4.put(texels).flip();
            GL33C.glTexSubImage3D(GL33C.GL_TEXTURE_3D, 0, x, y, z, SIDE, SIDE, SIDE, GL33C.GL_RGBA, GL33C.GL_UNSIGNED_SHORT_4_4_4_4, staging4);
        }
    }
}
