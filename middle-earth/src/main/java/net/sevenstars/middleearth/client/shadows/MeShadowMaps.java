package net.sevenstars.middleearth.client.shadows;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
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
import net.minecraft.client.gl.DynamicUniforms;
import net.minecraft.client.gl.MappableRingBuffer;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.client.render.BuiltChunkStorage;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.chunk.AbstractChunkRenderData;
import net.minecraft.client.render.chunk.Buffers;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.client.render.CompactTerrain;
import net.sevenstars.middleearth.client.render.SectionDraws;
import net.sevenstars.middleearth.mixin.perf.ShadowChunkStorageAccessor;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * The sun's shadow maps: up to three nested cascades round the camera, each a depth image of the built sections seen
 * from the sun. They are cached: a cascade redraws only when the sun has moved far enough, the camera has walked off
 * its middle, or a section inside it got new geometry, and only one cascade works per frame. Each builds (the far two over
 * several frames) into a spare image, then fades in over the old one, so a redraw never lands as a jump. Entities go into
 * a per-frame copy of the near cascade as rounded proxies.
 */
@Environment(EnvType.CLIENT)
public final class MeShadowMaps {
    static final int MAX_CASCADES = 3;
    static final int UBO_SIZE = (64 * MAX_CASCADES + 16 * MAX_CASCADES + 16) + 64 * MAX_CASCADES + 16;
    // a redraw fades in over the image it replaces: slowly where the sun moved, quickly where only blocks or the
    // camera did. No cascade starts another redraw until its fade is done, as the old image is the build target
    private static final long[] SUN_FADE_MS = {1000, 1500, 2000};
    private static final long QUICK_FADE_MS = 500;
    private static final int MAX_ENTITIES = 64;
    private static final int ENTITY_UBO = 64 + MAX_ENTITIES * 32;
    private static final float SUN_SPREAD = 0.02f;   // the penumbra's growth per block between caster and receiver

    private static final RenderPipeline CASTER_SOLID = caster("me_shadow_caster_solid", false, false);
    private static final RenderPipeline CASTER_CUTOUT = caster("me_shadow_caster_cutout", true, false);
    private static final RenderPipeline CASTER_SOLID_COMPACT = caster("me_shadow_caster_solid_compact", false, true);
    private static final RenderPipeline CASTER_CUTOUT_COMPACT = caster("me_shadow_caster_cutout_compact", true, true);
    private static final RenderPipeline ENTITY = entityPipeline("me_shadow_entity");

    static RenderPipeline entityPipeline(String name) {
        return RenderPipeline.builder()
                .withLocation(Identifier.of(MiddleEarth.MOD_ID, "pipeline/" + name))
                .withVertexShader(Identifier.of(MiddleEarth.MOD_ID, "core/me_shadow_entity"))
                .withFragmentShader(Identifier.of(MiddleEarth.MOD_ID, "core/me_shadow_caster"))
                .withUniform("MeShadowEntities", UniformType.UNIFORM_BUFFER)
                .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                .withDepthWrite(true)
                .withColorWrite(false)
                .withCull(false)
                .withVertexFormat(VertexFormats.POSITION, VertexFormat.DrawMode.TRIANGLES)
                .build();
    }

    static RenderPipeline caster(String name, boolean cutout, boolean compact) {
        RenderPipeline.Builder b = RenderPipeline.builder()
                .withLocation(Identifier.of(MiddleEarth.MOD_ID, "pipeline/" + name))
                .withVertexShader(Identifier.of(MiddleEarth.MOD_ID, compact ? "core/me_shadow_caster_compact" : "core/me_shadow_caster"))
                .withFragmentShader(Identifier.of(MiddleEarth.MOD_ID, "core/me_shadow_caster"))
                .withUniform("ChunkSection", UniformType.UNIFORM_BUFFER)
                .withUniform("MeShadowCaster", UniformType.UNIFORM_BUFFER)
                .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                .withDepthWrite(true)
                .withColorWrite(false)
                .withCull(false)
                .withDepthBias(1.5f, 0f)
                .withVertexFormat(compact ? CompactTerrain.FORMAT : BlockRenderLayer.SOLID.getPipeline().getVertexFormat(), VertexFormat.DrawMode.QUADS);
        if (cutout) b.withShaderDefine("ALPHA_CUTOUT", 0.5f).withSampler("Sampler0");
        return b.build();
    }

    private static final ConcurrentLinkedQueue<Long> changed = new ConcurrentLinkedQueue<>();
    private static final java.util.concurrent.atomic.AtomicInteger queued = new java.util.concurrent.atomic.AtomicInteger();
    private static volatile boolean overflow;
    private static ClientWorld lastWorld;
    private static final Cascade[] cascades = new Cascade[MAX_CASCADES];
    private static int count, configuredLevel = -1, configuredRadius = -1;
    private static int frame, sectionBudget, taps, entityLimit;
    private static MappableRingBuffer casterUbo, entityUbo;
    static GpuBuffer sphereVertices, sphereIndices;
    static int sphereIndexCount;
    private static final List<GpuTexture> colorTargets = new ArrayList<>();
    private static final List<GpuTextureView> colorViews = new ArrayList<>();

    private MeShadowMaps() {
    }

    /** A section's geometry changed (any thread). */
    public static void sectionChanged(long sectionPos) {
        MeLightShadows.sectionChanged(sectionPos);
        if (count == 0) return;
        if (queued.incrementAndGet() > 4096) {
            queued.decrementAndGet();
            overflow = true;
        } else changed.add(sectionPos);
    }

    static boolean active() {
        for (int i = 0; i < count; i++) if (cascades[i].valid) return true;
        return false;
    }

    static int taps() {
        return taps;
    }

    // slices are capped by measured GPU cost per index rather than section count: a forest section can cost ten
    // times a plains one. GPU timings come back GPU_LAG frames late, so each frame's index count waits in a ring
    static final int GPU_LAG = 4;
    private static final int[] drawnRing = new int[8];
    private static int updates;
    private static double msPerIndex = -1, baseMs = 0.05;
    private static final int FIRST_SLICE_INDICES = 60_000;

    private static final int[] cascadeRing = new int[8];
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("ME shadows");
    private static long nextSpikeLog;

    static void gpuFeedback(double ms) {
        if (ms < 0 || updates < GPU_LAG) return;
        int drawn = drawnRing[(updates - GPU_LAG) & 7];
        if (ms > 8 && System.nanoTime() > nextSpikeLog) {
            nextSpikeLog = System.nanoTime() + 5_000_000_000L;
            LOG.info("GPU maps spike {} ms: cascade {}, {} indices drawn, estimate {} ms per 100k, base {} ms",
                    String.format("%.1f", ms), cascadeRing[(updates - GPU_LAG) & 7], drawn,
                    String.format("%.3f", msPerIndex * 100_000), String.format("%.3f", baseMs));
        }
        if (drawn == 0) {
            baseMs += (ms - baseMs) * 0.1;
            return;
        }
        if (drawn < 4_000) return;
        double k = Math.max(ms - baseMs, 0.0) / drawn;
        // one stall (shader compile, driver hitch) may at most double the estimate
        if (msPerIndex > 0) k = Math.min(k, msPerIndex * 2);
        msPerIndex = msPerIndex < 0 ? k : msPerIndex + (k - msPerIndex) * (k > msPerIndex ? 0.5 : 0.15);
    }

    private static int indexBudget(boolean nearCascade) {
        if (msPerIndex <= 0) return FIRST_SLICE_INDICES;
        double ms = (configuredLevel >= 4 ? 1.5 : configuredLevel >= 3 ? 1.2 : 0.8) * (nearCascade ? 1.5 : 1.0);
        return (int) Math.max(ms / msPerIndex, 8_000);
    }

    /**
     * Brings the cascades up to date for this frame: at most one of them redraws (or takes its next slice of sections),
     * then the near one gets this frame's entities. {@code light} points toward the sun or moon, in world space.
     */
    static void update(MinecraftClient client, ClientWorld world, int level, Vector3f light, float tickProgress) {
        drawnRing[++updates & 7] = 0;
        cascadeRing[updates & 7] = -1;
        int renderRadius = client.options.getClampedViewDistance() * 16;
        if (world != lastWorld) {
            close();
            lastWorld = world;
        }
        if (level != configuredLevel || renderRadius != configuredRadius) configure(level, renderRadius);
        if (count == 0) return;
        frame++;
        Vec3d cam = client.gameRenderer.getCamera().getCameraPos();
        BuiltChunkStorage storage = storage(client);
        if (storage == null || storage.chunks == null) return;

        // sections with new geometry mark the cascades they fall in
        if (overflow) {
            overflow = false;
            for (int i = 0; i < count; i++) cascades[i].dirty = true;
        }
        for (Long pos; (pos = changed.poll()) != null; ) {
            queued.decrementAndGet();
            double sx = ChunkSectionPos.unpackX(pos) * 16 + 8, sy = ChunkSectionPos.unpackY(pos) * 16 + 8, sz = ChunkSectionPos.unpackZ(pos) * 16 + 8;
            for (int i = 0; i < count; i++) cascades[i].noteChange(sx, sy, sz);
        }

        Cascade near = cascades[0];
        Cascade work = null;
        Cascade underway = null;
        for (int i = 1; i < count; i++) if (cascades[i].building) underway = cascades[i];
        // the near cascade goes first, but every other frame at most while a far one is mid-build
        if (near.wants(cam, light, frame) && (underway == null || !near.valid || frame - near.lastBuild >= 2)) work = near;
        else {
            work = underway;
            if (work == null) {
                Cascade best = null;
                for (int i = 1; i < count; i++) if (cascades[i].wants(cam, light, frame) && (best == null || cascades[i].lastBuild < best.lastBuild)) best = cascades[i];
                work = best;
            }
        }
        if (work != null) {
            if (!work.building) work.start(storage, cam, light, frame);
            // the near map also goes in slices: its slab runs far toward the sun, hundreds of sections in a forest
            cascadeRing[updates & 7] = work.index;
            drawnRing[updates & 7] = work.drawSlice(client, sectionBudget, indexBudget(work == near));
        }
        if (near.valid) near.liveEntities(world, cam, tickProgress);
    }

    /** Writes the MeShadowMaps block: per cascade the view-space to shadow-map matrix and its scales. */
    static void writeUniforms(ByteBuffer target, Matrix4f view, Vec3d cam, float reach) {
        Matrix4f invView = new Matrix4f(view).invert();
        Std140Builder b = Std140Builder.intoBuffer(target);
        for (int i = 0; i < MAX_CASCADES; i++) {
            Cascade c = i < count ? cascades[i] : null;
            if (c == null || !c.valid) {
                b.putMat4f(new Matrix4f());
                continue;
            }
            Matrix4f m = new Matrix4f(c.lightMat)
                    .translate((float) (cam.x - c.ax), (float) (cam.y - c.ay), (float) (cam.z - c.az))
                    .mul(invView);
            b.putMat4f(m);
        }
        for (int i = 0; i < MAX_CASCADES; i++) {
            Cascade c = i < count ? cascades[i] : null;
            if (c == null || !c.valid) b.putVec4(1, 1, 1, 0);
            else b.putVec4(c.radius * 2, c.depthRange, c.radius * 2 / c.size, 1);
        }
        b.putVec4(active() ? count : 0, SUN_SPREAD, taps, reach);
        // the images being faded out, and per cascade how far the new one has come in (1: no fade)
        long now = System.nanoTime();
        float[] fade = new float[MAX_CASCADES];
        for (int i = 0; i < MAX_CASCADES; i++) {
            Cascade c = i < count ? cascades[i] : null;
            fade[i] = c == null || !c.valid ? 1 : c.fade(now);
            if (fade[i] >= 1) {
                b.putMat4f(new Matrix4f());
                continue;
            }
            b.putMat4f(new Matrix4f(c.oLightMat)
                    .translate((float) (cam.x - c.oax), (float) (cam.y - c.oay), (float) (cam.z - c.oaz))
                    .mul(invView));
        }
        b.putVec4(fade[0], fade[1], fade[2], 0);
    }

    /** How far from the camera the outermost cascade still reaches. */
    static float reach() {
        for (int i = count - 1; i >= 0; i--) if (cascades[i].valid) return cascades[i].radius * 1.42f;
        return 0;
    }

    static void bind(RenderPass pass, GpuTextureView fallback) {
        var nearest = RenderSystem.getSamplerCache().get(FilterMode.NEAREST);
        for (int i = 0; i < MAX_CASCADES; i++) {
            GpuTextureView v = i < count && cascades[i].valid ? cascades[i].sampled() : fallback;
            pass.bindTexture("Shadow" + i, v, nearest);
            GpuTextureView o = i < count && cascades[i].valid && cascades[i].oldSampled() != null ? cascades[i].oldSampled() : fallback;
            pass.bindTexture("ShadowOld" + i, o, nearest);
        }
    }

    static void forgetWorld() {
        lastWorld = null;
    }

    static void close() {
        for (int i = 0; i < MAX_CASCADES; i++) {
            if (cascades[i] != null) cascades[i].release();
            cascades[i] = null;
        }
        colorViews.forEach(GpuTextureView::close);
        colorTargets.forEach(GpuTexture::close);
        colorViews.clear();
        colorTargets.clear();
        count = 0;
        configuredLevel = configuredRadius = -1;
        changed.clear();
        queued.set(0);
        overflow = false;
    }

    private static void configure(int level, int renderRadius) {
        close();
        configuredLevel = level;
        configuredRadius = renderRadius;
        // Low: contact shadows only; Medium: near and mid; High and Ultra add the far cascade
        if (level < 2) return;
        boolean ultra = level >= 4;
        int nearSize = level >= 3 ? 2048 : 1024, midSize = ultra ? 2048 : level >= 3 ? 1536 : 1024, farSize = ultra ? 2048 : 1536;
        cascades[0] = new Cascade(0, ultra ? 28 : 24, nearSize, true, 0.003f, 250);
        cascades[1] = new Cascade(1, ultra ? 80 : 72, midSize, false, 0.006f, 1500);
        count = 2;
        int far = Math.min(renderRadius, ultra ? 256 : 192);
        if (level >= 3 && far >= 120) {
            cascades[2] = new Cascade(2, far, farSize, false, 0.012f, 3000);
            count = 3;
        }
        sectionBudget = ultra ? 900 : level >= 3 ? 600 : 400;
        taps = ultra ? 16 : level >= 3 ? 12 : 8;
        entityLimit = ultra ? MAX_ENTITIES : level >= 3 ? 48 : 24;
    }

    static BuiltChunkStorage storage(MinecraftClient client) {
        try {
            return ((ShadowChunkStorageAccessor) client.worldRenderer).middleearth$chunks();
        } catch (ClassCastException e) {
            return null;
        }
    }

    private static GpuTextureView colorTarget(int size) {
        for (int i = 0; i < colorTargets.size(); i++) if (colorTargets.get(i).getWidth(0) == size) return colorViews.get(i);
        // render passes need a colour attachment; the shadow passes never write it
        GpuTexture t = RenderSystem.getDevice().createTexture(() -> "ME shadow map colour", GpuTexture.USAGE_RENDER_ATTACHMENT,
                TextureFormat.RED8, size, size, 1, 1);
        GpuTextureView v = RenderSystem.getDevice().createTextureView(t);
        colorTargets.add(t);
        colorViews.add(v);
        return v;
    }

    private static final class Cascade {
        final float radius;
        final int size;
        final boolean near;
        final float turn;          // 1 - cos of the sun's travel that redraws it
        final long changeWait;     // ms a redraw for changed sections waits after the last one
        final int index;
        GpuTexture front, back, live, liveOld;
        GpuTextureView frontView, backView, liveView, liveOldView;
        // the image before the front one, still in the back texture while it fades out
        final Matrix4f oLightMat = new Matrix4f();
        int oax, oay, oaz;
        boolean hasOld, liveOldFilled, bSunMoved;
        long fadeStart, fadeLen = 1, lastSunFinish;
        // what the front image was drawn with
        final Matrix4f lightMat = new Matrix4f();
        final Matrix4f rot = new Matrix4f();
        final Vector3f lightDir = new Vector3f();
        int ax, ay, az;
        float cx, cy, cz, depthRange;
        boolean valid, dirty, liveFilled;
        int lastBuild = -100000;
        long lastBuildTime;
        // the build under way
        final Matrix4f bLightMat = new Matrix4f(), bRot = new Matrix4f();
        final Vector3f bLightDir = new Vector3f();
        int bax, bay, baz;
        float bcx, bcy, bcz, bDepthRange;
        boolean building, buildDirty;
        final List<ChunkBuilder.BuiltChunk> todo = new ArrayList<>();
        int next;

        Cascade(int index, float radius, int size, boolean near, float turnRadians, long changeWaitMs) {
            this.index = index;
            this.radius = radius;
            this.size = size;
            this.near = near;
            this.turn = turnRadians * turnRadians * 0.5f;
            this.changeWait = changeWaitMs * 1_000_000L;
        }

        GpuTextureView sampled() {
            return near && liveFilled ? liveView : frontView;
        }

        GpuTextureView oldSampled() {
            if (!hasOld) return null;
            return near && liveOldFilled ? liveOldView : backView;
        }

        /** How far the front image has faded in over the old one, 1 when done. */
        float fade(long now) {
            if (!hasOld) return 1;
            float t = (now - fadeStart) / (float) fadeLen;
            if (t >= 1) {
                hasOld = false;
                return 1;
            }
            return Math.max(t, 0);
        }

        void noteChange(double x, double y, double z) {
            if (valid && covers(rot, lightDir, ax, ay, az, cx, cy, x, y, z)) dirty = true;
            if (building && covers(bRot, bLightDir, bax, bay, baz, bcx, bcy, x, y, z)) buildDirty = true;
        }

        private boolean covers(Matrix4f r, Vector3f dir, int ox, int oy, int oz, float centerX, float centerY, double x, double y, double z) {
            Vector3f p = r.transformPosition(new Vector3f((float) (x - ox), (float) (y - oy), (float) (z - oz)));
            return Math.abs(p.x - centerX) < radius + 14 && Math.abs(p.y - centerY) < radius + 14;
        }

        boolean wants(Vec3d cam, Vector3f light, int frame) {
            if (building) return true;
            if (!valid) return true;
            Vector3f c = rot.transformPosition(new Vector3f((float) (cam.x - ax), (float) (cam.y - ay), (float) (cam.z - az)));
            float t = fade(System.nanoTime());
            if (t < 1) {
                // the old image is still showing: walking off the middle cuts the fade short once it is mostly done,
                // a jump far off it (a teleport) at once
                float off = Math.max(Math.abs(c.x - cx), Math.abs(c.y - cy)) / radius;
                boolean walked = off > 0.2f || Math.abs(c.z - cz) > depthRange * 0.2f;
                if (!(off > 0.5f || Math.abs(c.z - cz) > depthRange * 0.4f || walked && t > 0.75f)) return false;
                hasOld = false;
                return true;
            }
            if (1f - lightDir.dot(light) > turn) return true;
            if (Math.abs(c.x - cx) > radius * 0.2f || Math.abs(c.y - cy) > radius * 0.2f || Math.abs(c.z - cz) > depthRange * 0.2f) return true;
            return dirty && System.nanoTime() - lastBuildTime >= changeWait;
        }

        void start(BuiltChunkStorage storage, Vec3d cam, Vector3f light, int frame) {
            ensureTextures();
            hasOld = false;
            bSunMoved = valid && 1f - lightDir.dot(light) > turn * 0.25f;
            bax =(int) Math.floor(cam.x / 256) * 256;
            bay = (int) Math.floor(cam.y / 256) * 256;
            baz = (int) Math.floor(cam.z / 256) * 256;
            bLightDir.set(light);
            // the sun's path runs east-west through the zenith, so north never lines up with it
            bRot.setLookAlong(-light.x, -light.y, -light.z, 0, 0, 1);
            Vector3f c = bRot.transformPosition(new Vector3f((float) (cam.x - bax), (float) (cam.y - bay), (float) (cam.z - baz)));
            // the window moves in whole texels, so a redraw after walking doesn't make the edges crawl
            float texel = radius * 2 / size;
            bcx = (float) Math.floor(c.x / texel) * texel;
            bcy = (float) Math.floor(c.y / texel) * texel;
            bcz = c.z;
            // the slab reaches further toward the sun than away from it, for ridges that throw long low-sun shadows
            float depth = radius + 400, sunward = radius * 2 + 600;
            bDepthRange = depth + sunward;
            bLightMat.setOrtho(bcx - radius, bcx + radius, bcy - radius, bcy + radius, -(bcz + sunward), -(bcz - depth)).mul(bRot);

            todo.clear();
            next = 0;
            Vector3f p = new Vector3f();
            // only the sections in the world box round the cascade's slab, not every loaded one: the slab is thin across
            // the sun's path (north-south), so this is a small share of the view
            float lo = Float.MAX_VALUE;
            float[] min = {lo, lo, lo}, max = {-lo, -lo, -lo};
            Matrix4f back = new Matrix4f(bRot).transpose3x3();
            for (int k = 0; k < 8; k++) {
                back.transformPosition(p.set((k & 1) == 0 ? bcx - radius - 14 : bcx + radius + 14,
                        (k & 2) == 0 ? bcy - radius - 14 : bcy + radius + 14, (k & 4) == 0 ? bcz - depth : bcz + sunward));
                min[0] = Math.min(min[0], p.x); min[1] = Math.min(min[1], p.y); min[2] = Math.min(min[2], p.z);
                max[0] = Math.max(max[0], p.x); max[1] = Math.max(max[1], p.y); max[2] = Math.max(max[2], p.z);
            }
            var heights = storage.getWorld();
            int vd = storage.getViewDistance(), sx = vd * 2 + 1, sy = heights.countVerticalSections(), bottom = heights.getBottomSectionCoord();
            var centre = storage.getSectionPos();
            ChunkBuilder.BuiltChunk[] all = storage.chunks;
            if (centre != null && all.length == sx * sy * sx) {
                int x0 = Math.max(centre.getSectionX() - vd, Math.floorDiv((int) Math.floor(min[0]) + bax, 16)), x1 = Math.min(centre.getSectionX() + vd, Math.floorDiv((int) Math.ceil(max[0]) + bax, 16));
                int y0 = Math.max(bottom, Math.floorDiv((int) Math.floor(min[1]) + bay, 16)), y1 = Math.min(bottom + sy - 1, Math.floorDiv((int) Math.ceil(max[1]) + bay, 16));
                int z0 = Math.max(centre.getSectionZ() - vd, Math.floorDiv((int) Math.floor(min[2]) + baz, 16)), z1 = Math.min(centre.getSectionZ() + vd, Math.floorDiv((int) Math.ceil(max[2]) + baz, 16));
                // the slab runs slantwise through the box, so per column only the rows it crosses are visited
                float half = radius + 14;
                float[] range = new float[2];
                for (int z = z0; z <= z1; z++) {
                    for (int x = x0; x <= x1; x++) {
                        float wx = x * 16 + 8 - bax, wz = z * 16 + 8 - baz;
                        range[0] = -Float.MAX_VALUE;
                        range[1] = Float.MAX_VALUE;
                        if (!rows(bRot.m10(), bRot.m00() * wx + bRot.m20() * wz + bRot.m30(), bcx, half, range)) continue;
                        if (!rows(bRot.m11(), bRot.m01() * wx + bRot.m21() * wz + bRot.m31(), bcy, half, range)) continue;
                        if (!rows(bRot.m12(), bRot.m02() * wx + bRot.m22() * wz + bRot.m32(), bcz + (sunward - depth) * 0.5f, (sunward + depth) * 0.5f, range)) continue;
                        int ya = Math.max(y0, (int) Math.ceil((range[0] + bay - 8) / 16f));
                        int yb = Math.min(y1, (int) Math.floor((range[1] + bay - 8) / 16f));
                        for (int y = ya; y <= yb; y++) {
                            ChunkBuilder.BuiltChunk chunk = all[(Math.floorMod(z, sx) * sy + (y - bottom)) * sx + Math.floorMod(x, sx)];
                            if (chunk != null) consider(chunk, p, x, y, z, depth, sunward);
                        }
                    }
                }
            } else {
                for (ChunkBuilder.BuiltChunk chunk : all) if (chunk != null) consider(chunk, p, Integer.MIN_VALUE, 0, 0, depth, sunward);
            }
            building = true;
            buildDirty = false;
            lastBuild = frame;
            lastBuildTime = System.nanoTime();
        }

        // narrows [range] to the heights where |base + slope * y - centre| < half; false once nothing is left
        private static boolean rows(float slope, float base, float centre, float half, float[] range) {
            if (Math.abs(slope) < 1e-5f) return Math.abs(base - centre) < half;
            float u = (centre - half - base) / slope, v = (centre + half - base) / slope;
            range[0] = Math.max(range[0], Math.min(u, v));
            range[1] = Math.min(range[1], Math.max(u, v));
            return range[0] <= range[1];
        }

        // a section into the build if it has geometry and lies in the slab (sx: its section x, or MIN_VALUE when unknown)
        private void consider(ChunkBuilder.BuiltChunk chunk, Vector3f p, int sx, int sy, int sz, float depth, float sunward) {
            BlockPos o = chunk.getOrigin();
            if (sx != Integer.MIN_VALUE && (o.getX() >> 4 != sx || o.getY() >> 4 != sy || o.getZ() >> 4 != sz)) return;
            AbstractChunkRenderData data = chunk.getCurrentRenderData();
            if (data == null || !data.hasData()) return;
            bRot.transformPosition(p.set(o.getX() + 8 - bax, o.getY() + 8 - bay, o.getZ() + 8 - baz));
            if (Math.abs(p.x - bcx) < radius + 14 && Math.abs(p.y - bcy) < radius + 14 && p.z - bcz < sunward && bcz - p.z < depth) todo.add(chunk);
        }

        /** Draws the next sections of this build, up to either cap (at least one), and returns the indices drawn. */
        int drawSlice(MinecraftClient client, int maxSections, int maxIndices) {
            int end = (int) Math.min((long) next + maxSections, todo.size());
            int drawn = 0;
            // solid, cutout, then the same two for sections packed into the compact vertex format
            List<List<RenderPass.RenderObject<GpuBufferSlice[]>>> lists = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
            List<DynamicUniforms.ChunkSectionsValue> sections = new ArrayList<>();
            GpuTextureView atlas = client.getTextureManager().getTexture(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE).getGlTextureView();
            int atlasW = atlas.getWidth(0), atlasH = atlas.getHeight(0);
            Matrix4f identity = new Matrix4f();
            int quadIndexCount = 0;
            for (int i = next; i < end; i++) {
                if (drawn >= maxIndices) {
                    end = i;
                    break;
                }
                ChunkBuilder.BuiltChunk chunk = todo.get(i);
                AbstractChunkRenderData data = chunk.getCurrentRenderData();
                if (data == null || !data.hasData()) continue;
                for (BlockRenderLayer layer : new BlockRenderLayer[]{BlockRenderLayer.SOLID, BlockRenderLayer.CUTOUT}) {
                    Buffers buffers = data.getBuffersForLayer(layer);
                    if (buffers == null || buffers.getIndexCount() == 0) continue;
                    int slot = sections.size();
                    BlockPos o = SectionDraws.drawOrigin(chunk, layer);
                    sections.add(new DynamicUniforms.ChunkSectionsValue(identity, o.getX(), o.getY(), o.getZ(), 1f, atlasW, atlasH));
                    drawn += buffers.getIndexCount();
                    if (buffers.getIndexBuffer() == null) quadIndexCount = Math.max(quadIndexCount, buffers.getIndexCount());
                    int list = (layer == BlockRenderLayer.SOLID ? 0 : 1) + (SectionDraws.isCompact(buffers) ? 2 : 0);
                    lists.get(list).add(new RenderPass.RenderObject<>(0, buffers.getVertexBuffer(),
                            buffers.getIndexBuffer(), buffers.getIndexBuffer() == null ? null : buffers.getIndexType(), 0, buffers.getIndexCount(),
                            (slices, uploader) -> uploader.upload("ChunkSection", slices[slot])));
                }
            }
            boolean first = next == 0;
            next = end;

            GpuBufferSlice[] slices = RenderSystem.getDynamicUniforms().writeChunkSections(sections.toArray(new DynamicUniforms.ChunkSectionsValue[0]));
            if (casterUbo == null) casterUbo = new MappableRingBuffer(() -> "ME shadow caster UBO", 130, 64 + 16);
            CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
            try (var mapped = encoder.mapBuffer(casterUbo.getBlocking(), false, true)) {
                Std140Builder.intoBuffer(mapped.data()).putMat4f(bLightMat).putIVec4(bax, bay, baz, near ? 1 : 0);
            }
            RenderSystem.ShapeIndexBuffer quads = RenderSystem.getSequentialBuffer(VertexFormat.DrawMode.QUADS);
            GpuBuffer quadIndices = quads.getIndexBuffer(Math.max(quadIndexCount, 6));
            GpuTextureView target = backView;
            try (RenderPass pass = encoder.createRenderPass(() -> "ME shadow cascade", colorTarget(size), OptionalInt.empty(),
                    target, first ? OptionalDouble.of(1.0) : OptionalDouble.empty())) {
                RenderPipeline[] pipelines = {CASTER_SOLID, CASTER_CUTOUT, CASTER_SOLID_COMPACT, CASTER_CUTOUT_COMPACT};
                for (int l = 0; l < 4; l++) {
                    if (lists.get(l).isEmpty()) continue;
                    pass.setPipeline(pipelines[l]);
                    pass.setUniform("MeShadowCaster", casterUbo.getBlocking());
                    if ((l & 1) == 1) pass.bindTexture("Sampler0", atlas, RenderSystem.getSamplerCache().get(FilterMode.NEAREST));
                    pass.drawMultipleIndexed(lists.get(l), quadIndices, quads.getIndexType(), List.of("ChunkSection"), slices);
                }
            }
            casterUbo.rotate();
            if (next >= todo.size()) finish();
            return drawn;
        }

        private void finish() {
            building = false;
            todo.clear();
            GpuTexture t = front;
            front = back;
            back = t;
            GpuTextureView v = frontView;
            frontView = backView;
            backView = v;
            long now = System.nanoTime();
            // no fade across the switch between moon and sun
            if (valid && lightDir.dot(bLightDir) > 0) {
                oLightMat.set(lightMat);
                oax = ax;
                oay = ay;
                oaz = az;
                hasOld = true;
                liveOldFilled = false;
                fadeStart = now;
                // a sun-driven fade fills most of the time since the last one, up to its cap, so the next redraw is
                // rarely held back and the shadows glide rather than step
                long sunFade = Math.min(SUN_FADE_MS[index] * 1_000_000L, (long) ((now - lastSunFinish) * 0.8));
                fadeLen = Math.max(bSunMoved ? sunFade : 0, QUICK_FADE_MS * 1_000_000L);
            }
            if (bSunMoved) lastSunFinish = now;
            lightMat.set(bLightMat);
            rot.set(bRot);
            lightDir.set(bLightDir);
            ax = bax;
            ay = bay;
            az = baz;
            cx = bcx;
            cy = bcy;
            cz = bcz;
            depthRange = bDepthRange;
            valid = true;
            dirty = buildDirty;
        }

        void liveEntities(ClientWorld world, Vec3d cam, float tickProgress) {
            double[] ents = new double[MAX_ENTITIES * 5];
            int n = 0;
            float reach = radius * 0.9f;
            for (Entity e : world.getEntities()) {
                if (n >= entityLimit) break;
                if (e.isInvisible() || e.isSpectator()) continue;
                float w = e.getWidth(), h = e.getHeight();
                if (w * h < 0.12f) continue;
                Vec3d p = e.getLerpedPos(tickProgress);
                double dx = p.x - cam.x, dy = p.y - cam.y, dz = p.z - cam.z;
                if (dx * dx + dz * dz > reach * reach || Math.abs(dy) > 64) continue;
                int o = n * 5;
                ents[o] = p.x;
                ents[o + 1] = p.y + h * 0.5;
                ents[o + 2] = p.z;
                ents[o + 3] = w;
                ents[o + 4] = h;
                n++;
            }
            liveFilled = n > 0 && drawEntities(front, live, liveView, lightMat, ax, ay, az, ents, n);
            // while the old image fades out it carries them too, or they would fade in with the new one
            liveOldFilled = n > 0 && fade(System.nanoTime()) < 1 && drawEntities(back, liveOld, liveOldView, oLightMat, oax, oay, oaz, ents, n);
        }

        private boolean drawEntities(GpuTexture source, GpuTexture target, GpuTextureView targetView, Matrix4f mat, int ox, int oy, int oz, double[] ents, int n) {
            CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
            if (entityUbo == null) entityUbo = new MappableRingBuffer(() -> "ME shadow entity UBO", 130, ENTITY_UBO);
            try (var mapped = encoder.mapBuffer(entityUbo.getBlocking(), false, true)) {
                ByteBuffer data = mapped.data().order(ByteOrder.nativeOrder());
                Std140Builder.intoBuffer(data).putMat4f(mat);
                for (int i = 0; i < n; i++) {
                    int o = 64 + i * 32, s = i * 5;
                    float w = (float) ents[s + 3], h = (float) ents[s + 4];
                    data.putFloat(o, (float) (ents[s] - ox));
                    data.putFloat(o + 4, (float) (ents[s + 1] - oy));
                    data.putFloat(o + 8, (float) (ents[s + 2] - oz));
                    data.putFloat(o + 12, 0);
                    data.putFloat(o + 16, w * 0.45f);
                    data.putFloat(o + 20, h * 0.5f);
                    data.putFloat(o + 24, w * 0.45f);
                    data.putFloat(o + 28, 0);
                }
            }
            ensureSphere();
            encoder.copyTextureToTexture(source, target, 0, 0, 0, 0, 0, size, size);
            try (RenderPass pass = encoder.createRenderPass(() -> "ME shadow entities", colorTarget(size), OptionalInt.empty(), targetView, OptionalDouble.empty())) {
                pass.setPipeline(ENTITY);
                pass.setUniform("MeShadowEntities", entityUbo.getBlocking());
                pass.setVertexBuffer(0, sphereVertices);
                pass.setIndexBuffer(sphereIndices, VertexFormat.IndexType.SHORT);
                pass.drawIndexed(0, 0, sphereIndexCount, n);
            }
            entityUbo.rotate();
            return true;
        }

        private void ensureTextures() {
            if (front != null) return;
            var device = RenderSystem.getDevice();
            int usage = GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_SRC;
            front = device.createTexture(() -> "ME shadow cascade", usage, TextureFormat.DEPTH32, size, size, 1, 1);
            frontView = device.createTextureView(front);
            back = device.createTexture(() -> "ME shadow cascade build", usage, TextureFormat.DEPTH32, size, size, 1, 1);
            backView = device.createTextureView(back);
            if (near) {
                live = device.createTexture(() -> "ME shadow cascade live", usage | GpuTexture.USAGE_COPY_DST, TextureFormat.DEPTH32, size, size, 1, 1);
                liveView = device.createTextureView(live);
                liveOld = device.createTexture(() -> "ME shadow cascade live old", usage | GpuTexture.USAGE_COPY_DST, TextureFormat.DEPTH32, size, size, 1, 1);
                liveOldView = device.createTextureView(liveOld);
            }
        }

        void release() {
            for (GpuTextureView v : new GpuTextureView[]{frontView, backView, liveView, liveOldView}) if (v != null) v.close();
            for (GpuTexture t : new GpuTexture[]{front, back, live, liveOld}) if (t != null) t.close();
            front = back = live = liveOld = null;
            frontView = backView = liveView = liveOldView = null;
            valid = building = liveFilled = liveOldFilled = hasOld = false;
            todo.clear();
        }
    }

    // a low sphere, stretched per entity into the ellipsoid round its box
    static void ensureSphere() {
        if (sphereVertices != null) return;
        int lat = 6, lon = 10;
        ByteBuffer v = ByteBuffer.allocateDirect((lat + 1) * (lon + 1) * 12).order(ByteOrder.nativeOrder());
        for (int i = 0; i <= lat; i++) {
            double t = Math.PI * i / lat;
            for (int j = 0; j <= lon; j++) {
                double p = 2 * Math.PI * j / lon;
                v.putFloat((float) (Math.sin(t) * Math.cos(p))).putFloat((float) Math.cos(t)).putFloat((float) (Math.sin(t) * Math.sin(p)));
            }
        }
        v.flip();
        sphereIndexCount = lat * lon * 6;
        ByteBuffer idx = ByteBuffer.allocateDirect(sphereIndexCount * 2).order(ByteOrder.nativeOrder());
        for (int i = 0; i < lat; i++) {
            for (int j = 0; j < lon; j++) {
                short a = (short) (i * (lon + 1) + j), b = (short) (a + lon + 1);
                idx.putShort(a).putShort(b).putShort((short) (a + 1)).putShort((short) (a + 1)).putShort(b).putShort((short) (b + 1));
            }
        }
        idx.flip();
        var device = RenderSystem.getDevice();
        sphereVertices = device.createBuffer(() -> "ME shadow entity sphere", GpuBuffer.USAGE_VERTEX, v);
        sphereIndices = device.createBuffer(() -> "ME shadow entity sphere indices", GpuBuffer.USAGE_INDEX, idx);
    }
}
