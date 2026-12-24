package net.sevenstars.middleearth.client.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.client.settings.MeOptions;
import net.sevenstars.middleearth.client.settings.ShaderPacks;
import net.sevenstars.middleearth.compat.ModCompat;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import net.minecraft.util.math.ChunkSectionPos;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.OptionalDouble;
import java.util.OptionalInt;

/**
 * Hi-Z occlusion culling. Right after opaque terrain is drawn, its depth is shrunk on the GPU to a small image in which
 * each texel keeps the farthest depth it covers, then copied back without a stall: the copy is read a frame or two
 * later, once its fence has passed. On the CPU that image becomes a mip chain, kept with the camera it was drawn from.
 * <p>
 * A box is projected with that frame's camera, not the current one, and is hidden only when its nearest point lies
 * behind the farthest terrain over the texels it covers. Boxes grow by how far the camera has moved since, plus a
 * block, and once the camera has moved their screen rect also widens by how far the nearest terrain over it can have
 * slid sideways (a second image keeps each texel's nearest depth for that). The test stands down after a teleport or
 * a fast move, when the image is too old, and while the camera is inside an opaque block. Anything off screen or
 * crossing the near plane in that frame counts as visible.
 * <p>
 * Only terrain occludes: the image is taken before entities, water, clouds and the hand. Render thread only.
 */
@Environment(EnvType.CLIENT)
public final class HiZ {
    public static final int W = 256, H = 144;
    private static final int LEVELS = 9; // 256x144 down to 1x1
    private static final int MAX_AGE = 4;
    private static final double MAX_MOVE = 8.0;
    private static final Boolean FORCED = System.getProperty("middleearth.hiZ") == null ? null : Boolean.getBoolean("middleearth.hiZ");

    private static final RenderPipeline PIPELINE = RenderPipeline.builder()
            .withLocation(Identifier.of(MiddleEarth.MOD_ID, "pipeline/me_hiz"))
            .withVertexShader(Identifier.of(MiddleEarth.MOD_ID, "core/me_hiz"))
            .withFragmentShader(Identifier.of(MiddleEarth.MOD_ID, "core/me_hiz"))
            .withSampler("DepthSampler")
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .withDepthWrite(false)
            .withCull(false)
            .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
            .build();

    // a frame's image in flight or done; three, so a new copy never waits for an old one to be read
    private static final class Slot {
        GpuBuffer buffer;
        boolean busy;
        int frame;
        float m00, m11, m22, m32;
        double camX, camY, camZ;
        final Matrix4f viewProj = new Matrix4f();
    }

    private static final Slot[] SLOTS = {new Slot(), new Slot(), new Slot()};
    // per level: the farthest depth each texel covers (what hides), and the nearest (how close the occluders are)
    private static final float[][] MIPS = new float[LEVELS][];
    private static final float[][] NEAREST = new float[LEVELS][];
    private static final float[] READ = new float[W * H], READ_NEAREST = new float[W * H];
    private static final int[] MIP_W = new int[LEVELS], MIP_H = new int[LEVELS];
    private static final Matrix4f VIEW = new Matrix4f(), PROJECTION = new Matrix4f();
    private static final Vector4f CORNER = new Vector4f();
    // regions tested this frame (1 seen, 2 hidden), and the last section asked about: each is asked once per layer
    private static final Long2ByteOpenHashMap REGIONS = new Long2ByteOpenHashMap();
    private static long lastSection = Long.MIN_VALUE;
    private static boolean lastSectionSeen;

    // the image boxes are tested against
    private static final Matrix4f TEST_VIEW_PROJ = new Matrix4f();
    private static double testX, testY, testZ;
    private static float testM00, testM11, testM22, testM32;
    private static int testFrame = Integer.MIN_VALUE;
    private static int generation;
    private static Object world;

    private static GpuTexture target;
    private static GpuTextureView targetView;
    private static int frame;
    private static boolean on, testing;
    private static double grow, moved;
    private static int sections, regions, entities, blockEntities;
    private static String lastLine;

    static {
        int w = W, h = H;
        for (int l = 0; l < LEVELS; l++) {
            MIP_W[l] = w;
            MIP_H[l] = h;
            MIPS[l] = new float[w * h];
            NEAREST[l] = new float[w * h];
            w = Math.max(1, (w + 1) / 2);
            h = Math.max(1, (h + 1) / 2);
        }
    }

    private HiZ() {
    }

    /** The switch: the engine option, or -Dmiddleearth.hiZ; never under Sodium or a shader pack. */
    public static boolean enabled() {
        if (ModCompat.SODIUM || ShaderPacks.inUse()) return false;
        return FORCED != null ? FORCED : MeOptions.ENGINE_HIZ.getValue();
    }

    /** Start of a world frame: the frame's camera, and whether boxes can be tested this frame. */
    public static void beginFrame(Matrix4f view, Matrix4f projection) {
        frame++;
        VIEW.set(view);
        PROJECTION.set(projection);
        lastLine = describe();
        sections = regions = entities = blockEntities = 0;
        REGIONS.clear();
        lastSection = Long.MIN_VALUE;
        on = enabled();
        testing = false;
        MinecraftClient client = MinecraftClient.getInstance();
        // a new world (or none): the old image no longer applies, and copies still in flight are dropped
        if (client.world != world) {
            world = client.world;
            testFrame = Integer.MIN_VALUE;
            generation++;
            for (Slot s : SLOTS) s.busy = false;
            if (world == null) release();
        }
        if (!on || frame - testFrame > MAX_AGE) return;
        if (client.world == null || client.gameRenderer == null) return;
        Vec3d cam = client.gameRenderer.getCamera().getCameraPos();
        moved = Math.sqrt((cam.x - testX) * (cam.x - testX) + (cam.y - testY) * (cam.y - testY) + (cam.z - testZ) * (cam.z - testZ));
        if (moved > MAX_MOVE || cameraInOpaque(client, cam)) return;
        grow = moved + 1.0;
        testing = true;
    }

    /** After opaque terrain: shrinks this frame's depth and starts its copy back. */
    public static void capture() {
        if (!on) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.gameRenderer == null) return;
        Vec3d cam = client.gameRenderer.getCamera().getCameraPos();
        if (cameraInOpaque(client, cam)) return;
        Slot slot = null;
        for (Slot s : SLOTS) if (!s.busy) {
            slot = s;
            break;
        }
        if (slot == null) return;
        var device = RenderSystem.getDevice();
        if (target == null) {
            target = device.createTexture(() -> "ME hi-z", GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_COPY_SRC, TextureFormat.RGBA8, W * 2, H, 1, 1);
            targetView = device.createTextureView(target);
        }
        if (slot.buffer == null) slot.buffer = device.createBuffer(() -> "ME hi-z readback", GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_MAP_READ, (long) W * 2 * H * 4);
        Framebuffer main = client.getFramebuffer();
        CommandEncoder encoder = device.createCommandEncoder();
        try (RenderPass pass = encoder.createRenderPass(() -> "ME hi-z", targetView, OptionalInt.empty(), null, OptionalDouble.empty())) {
            pass.setPipeline(PIPELINE);
            pass.bindTexture("DepthSampler", main.getDepthAttachmentView(), RenderSystem.getSamplerCache().get(FilterMode.NEAREST));
            pass.draw(0, 3);
        }
        slot.busy = true;
        slot.frame = frame;
        slot.camX = cam.x;
        slot.camY = cam.y;
        slot.camZ = cam.z;
        slot.viewProj.set(PROJECTION).mul(VIEW);
        slot.m00 = PROJECTION.m00();
        slot.m11 = PROJECTION.m11();
        slot.m22 = PROJECTION.m22();
        slot.m32 = PROJECTION.m32();
        Slot done = slot;
        int gen = generation;
        encoder.copyTextureToBuffer(target, slot.buffer, 0, () -> read(done, gen), 0);
    }

    // a copy has landed: it becomes the image boxes are tested against, if it is newer than the one in use
    private static void read(Slot slot, int gen) {
        if (gen != generation) return;
        slot.busy = false;
        if (slot.buffer == null || slot.buffer.isClosed() || slot.frame <= testFrame) return;
        boolean any = false;
        try (GpuBuffer.MappedView view = RenderSystem.getDevice().createCommandEncoder().mapBuffer(slot.buffer, true, false)) {
            ByteBuffer data = view.data().order(ByteOrder.LITTLE_ENDIAN);
            for (int y = 0; y < H; y++)
                for (int x = 0; x < W; x++) {
                    int row = y * W * 2;
                    float far = Float.intBitsToFloat(data.getInt((row + x) * 4));
                    float near = Float.intBitsToFloat(data.getInt((row + W + x) * 4));
                    // a depth outside 0..1 means the image is not what it should be: drop it
                    if (!(far >= 0f && far <= 1f && near >= 0f && near <= far)) return;
                    READ[y * W + x] = far;
                    READ_NEAREST[y * W + x] = near;
                    any |= far > 0f;
                }
        }
        if (!any) return;
        System.arraycopy(READ, 0, MIPS[0], 0, W * H);
        System.arraycopy(READ_NEAREST, 0, NEAREST[0], 0, W * H);
        for (int l = 1; l < LEVELS; l++) {
            float[] src = MIPS[l - 1], dst = MIPS[l], nsrc = NEAREST[l - 1], ndst = NEAREST[l];
            int sw = MIP_W[l - 1], sh = MIP_H[l - 1], dw = MIP_W[l], dh = MIP_H[l];
            for (int y = 0; y < dh; y++) {
                int y0 = y * 2, y1 = Math.min(y0 + 1, sh - 1);
                for (int x = 0; x < dw; x++) {
                    int x0 = x * 2, x1 = Math.min(x0 + 1, sw - 1);
                    dst[y * dw + x] = Math.max(Math.max(src[y0 * sw + x0], src[y0 * sw + x1]), Math.max(src[y1 * sw + x0], src[y1 * sw + x1]));
                    ndst[y * dw + x] = Math.min(Math.min(nsrc[y0 * sw + x0], nsrc[y0 * sw + x1]), Math.min(nsrc[y1 * sw + x0], nsrc[y1 * sw + x1]));
                }
            }
        }
        TEST_VIEW_PROJ.set(slot.viewProj);
        testX = slot.camX;
        testY = slot.camY;
        testZ = slot.camZ;
        testM00 = slot.m00;
        testM11 = slot.m11;
        testM22 = slot.m22;
        testM32 = slot.m32;
        testFrame = slot.frame;
    }

    // ---- tests ----

    /**
     * Whether a section might be seen; false only when terrain hides it. Its region is tested first, once a frame, so
     * the sections of a hidden region cost one test between them.
     */
    public static boolean sectionVisible(BlockPos origin) {
        if (!testing) return true;
        long key = ChunkSectionPos.asLong(origin.getX() >> 4, origin.getY() >> 4, origin.getZ() >> 4);
        if (key == lastSection) return lastSectionSeen;
        lastSection = key;
        lastSectionSeen = regionSeen(origin) && sectionSeen(origin);
        return lastSectionSeen;
    }

    private static boolean regionSeen(BlockPos origin) {
        int sx = SectionDraws.REGION_X * 16, sy = SectionDraws.REGION_Y * 16, sz = SectionDraws.REGION_Z * 16;
        int x = Math.floorDiv(origin.getX(), sx) * sx, y = Math.floorDiv(origin.getY(), sy) * sy, z = Math.floorDiv(origin.getZ(), sz) * sz;
        long key = ChunkSectionPos.asLong(x >> 4, y >> 4, z >> 4);
        byte known = REGIONS.get(key);
        if (known != 0) return known == 1;
        boolean seen = visible(x, y, z, x + sx, y + sy, z + sz);
        if (!seen) regions++;
        REGIONS.put(key, (byte) (seen ? 1 : 2));
        return seen;
    }

    private static boolean sectionSeen(BlockPos origin) {
        if (visible(origin.getX(), origin.getY(), origin.getZ(), origin.getX() + 16, origin.getY() + 16, origin.getZ() + 16)) return true;
        sections++;
        return false;
    }

    public static boolean entityVisible(Box box) {
        if (!testing) return true;
        if (visible(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ)) return true;
        entities++;
        return false;
    }

    public static boolean blockEntityVisible(BlockPos pos) {
        if (!testing) return true;
        // a block entity may draw a little past its block (chests' lids, signs' text, banners)
        if (visible(pos.getX() - 1, pos.getY() - 1, pos.getZ() - 1, pos.getX() + 2, pos.getY() + 2, pos.getZ() + 2)) return true;
        blockEntities++;
        return false;
    }

    public static boolean testing() {
        return testing;
    }

    private static boolean visible(double x0, double y0, double z0, double x1, double y1, double z1) {
        x0 -= grow + testX;
        y0 -= grow + testY;
        z0 -= grow + testZ;
        x1 += grow - testX;
        y1 += grow - testY;
        z1 += grow - testZ;
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE, near = Float.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            CORNER.set((float) ((i & 1) == 0 ? x0 : x1), (float) ((i & 2) == 0 ? y0 : y1), (float) ((i & 4) == 0 ? z0 : z1), 1f);
            TEST_VIEW_PROJ.transform(CORNER);
            // behind or at the near plane: can't be judged from a flat image
            if (CORNER.w < 0.05f) return true;
            float nx = CORNER.x / CORNER.w, ny = CORNER.y / CORNER.w, nz = CORNER.z / CORNER.w;
            minX = Math.min(minX, nx);
            maxX = Math.max(maxX, nx);
            minY = Math.min(minY, ny);
            maxY = Math.max(maxY, ny);
            near = Math.min(near, nz);
        }
        // partly off screen in that frame: what lies beyond its edge was never in the image
        if (minX < -1f || maxX > 1f || minY < -1f || maxY > 1f) return true;
        float depth = near * 0.5f + 0.5f;
        float px0 = (minX * 0.5f + 0.5f) * W, px1 = (maxX * 0.5f + 0.5f) * W;
        float py0 = (minY * 0.5f + 0.5f) * H, py1 = (maxY * 0.5f + 0.5f) * H;
        // Moving sideways shifts near occluders across the screen more than far ones: past a doorframe a block away,
        // what it hid may already show. The rect widens by how far its nearest occluder can have slid since
        if (moved > 0.25) {
            float closest = rectMin(px0, px1, py0, py1);
            if (closest < 1f) {
                float distance = testM32 / (closest * 2f - 1f + testM22);
                if (!(distance > 0.1f)) return true;
                float slide = (float) moved / distance;
                float dx = Math.abs(testM00) * slide * 0.5f * W, dy = Math.abs(testM11) * slide * 0.5f * H;
                px0 -= dx;
                px1 += dx;
                py0 -= dy;
                py1 += dy;
                if (px0 < 0f || py0 < 0f || px1 > W || py1 > H) return true;
            }
        }
        int level = levelFor(px0, px1, py0, py1);
        int scale = 1 << level, mw = MIP_W[level], mh = MIP_H[level];
        int tx0 = Math.clamp((int) Math.floor(px0) / scale, 0, mw - 1), tx1 = Math.clamp((int) Math.floor(px1) / scale, 0, mw - 1);
        int ty0 = Math.clamp((int) Math.floor(py0) / scale, 0, mh - 1), ty1 = Math.clamp((int) Math.floor(py1) / scale, 0, mh - 1);
        float[] mip = MIPS[level];
        for (int ty = ty0; ty <= ty1; ty++)
            for (int tx = tx0; tx <= tx1; tx++)
                if (depth <= mip[ty * mw + tx]) return true;
        return false;
    }

    // the level at which a pixel rect spans at most three texels each way
    private static int levelFor(float px0, float px1, float py0, float py1) {
        float span = Math.max(px1 - px0, py1 - py0);
        return span <= 2f ? 0 : Math.min(LEVELS - 1, 32 - Integer.numberOfLeadingZeros((int) Math.ceil(span / 2f) - 1));
    }

    // the nearest depth anywhere over a pixel rect
    private static float rectMin(float px0, float px1, float py0, float py1) {
        int level = levelFor(px0, px1, py0, py1);
        int scale = 1 << level, mw = MIP_W[level], mh = MIP_H[level];
        int tx0 = Math.clamp((int) Math.floor(px0) / scale, 0, mw - 1), tx1 = Math.clamp((int) Math.floor(px1) / scale, 0, mw - 1);
        int ty0 = Math.clamp((int) Math.floor(py0) / scale, 0, mh - 1), ty1 = Math.clamp((int) Math.floor(py1) / scale, 0, mh - 1);
        float[] mip = NEAREST[level];
        float closest = 1f;
        for (int ty = ty0; ty <= ty1; ty++)
            for (int tx = tx0; tx <= tx1; tx++) closest = Math.min(closest, mip[ty * mw + tx]);
        return closest;
    }

    // leaving a world: the GPU image and the copy buffers go; they are made again on the next capture
    private static void release() {
        if (targetView != null) targetView.close();
        if (target != null) target.close();
        targetView = null;
        target = null;
        for (Slot s : SLOTS) {
            if (s.buffer != null) s.buffer.close();
            s.buffer = null;
            s.busy = false;
        }
    }

    private static boolean cameraInOpaque(MinecraftClient client, Vec3d cam) {
        BlockPos pos = BlockPos.ofFloored(cam);
        return client.world.getBlockState(pos).isOpaqueFullCube();
    }

    /** Debug-screen line: what the last frame hid, or null when off. */
    public static String line() {
        return lastLine;
    }

    private static String describe() {
        if (!on) return null;
        if (!testing) return "ME occlusion: waiting";
        return "ME occlusion: " + regions + " regions, " + sections + " sections, " + entities + " entities, " + blockEntities
                + " block entities hidden; depth " + (frame - testFrame) + " frames old";
    }
}
