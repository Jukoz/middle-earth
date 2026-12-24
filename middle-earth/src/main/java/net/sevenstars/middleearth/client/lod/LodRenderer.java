package net.sevenstars.middleearth.client.lod;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.MappableRingBuffer;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import net.sevenstars.middleearth.features.generation.chunkgen.map.MiddleEarthHeightMap;
import net.minecraft.client.texture.NativeImage;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.minecraft.client.render.chunk.ChunkRenderData;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.ChunkStatus;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Long views: far terrain drawn from the map's own height function in nested rings of tiles, each ring twice as
 * coarse as the one inside it, between the sky and the world. It draws with its own far projection into a cleared
 * depth buffer, then clears depth again so the real world always lands on top. Singleplayer only for now.
 * -Dmiddleearth.lod=false turns it off, -Dmiddleearth.lodRange sets the reach in blocks (default 24000, about Erebor to the Misty Mountains).
 * It stays off beside Distant Horizons or Voxy, and steps aside while a shader pack draws the world.
 */
@Environment(EnvType.CLIENT)
public final class LodRenderer {
    public static final boolean ENABLED = !"false".equals(System.getProperty("middleearth.lod"))
            && !net.sevenstars.middleearth.compat.ModCompat.DISTANT_LOD;
    // the far view's reach past the real world, from the video settings (the Target FPS governor may lower it a while)
    static int range() {
        return net.sevenstars.middleearth.client.settings.MeOptions.farViewDistance();
    }
    private static final int UBO_SIZE = 64 + 4 * 16;
    private static final int MAX_UPLOADS_PER_FRAME = 6;
    private static final int WORKERS = Math.max(1, Math.min(3, Runtime.getRuntime().availableProcessors() / 3));
    private static final int KEEP_FRAMES = 900;
    // frames the far view may sit unused (shader pack, outside Middle-earth, far distance 0) before its tiles are freed
    private static final int IDLE_FRAMES = 300;
    // far tiles held in video memory at most; the farthest unused ones go first and rebuild when needed
    private static final long TILE_BUDGET = 384L << 20;

    public static final RenderPipeline PIPELINE = RenderPipeline.builder()
            .withLocation(Identifier.of(MiddleEarth.MOD_ID, "pipeline/me_lod"))
            .withVertexShader(Identifier.of(MiddleEarth.MOD_ID, "core/me_lod"))
            .withFragmentShader(Identifier.of(MiddleEarth.MOD_ID, "core/me_lod"))
            .withUniform("MeLod", UniformType.UNIFORM_BUFFER)
            .withUniform("MeFade", UniformType.UNIFORM_BUFFER)
            .withUniform("Fog", UniformType.UNIFORM_BUFFER)
            .withSampler("LightSampler")
            .withSampler("MaskSampler")
            .withSampler("LeafSampler")
            // the sun over the baked skyline each vertex carries (TerrainHorizons, in the light attribute)
            .withUniform("MeHorizonSun", UniformType.UNIFORM_BUFFER)
            .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
            .withDepthWrite(true)
            .withCull(false)
            .withVertexFormat(VertexFormats.POSITION_COLOR_LIGHT, VertexFormat.DrawMode.QUADS)
            .build();

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("ME long views");
    private static final Matrix4f VIEW = new Matrix4f();
    private static final Matrix4f PROJECTION = new Matrix4f();
    private static final Vector4f FOG = new Vector4f(0.75f, 0.83f, 0.95f, 1);
    private static boolean registered;

    private static final Map<Long, Tile> tiles = new HashMap<>();
    private static final Set<Long> pending = new HashSet<>();
    private static final ConcurrentLinkedQueue<Built> ready = new ConcurrentLinkedQueue<>();
    private static final AtomicInteger inFlight = new AtomicInteger();
    private static ExecutorService workers;
    // the far land keeps its own depth so the real world still draws over it, and the clouds can stop at it
    private static GpuTexture depth;
    private static GpuTextureView depthView;
    private static final Matrix4f INV_VIEW_PROJ = new Matrix4f();
    private static boolean drewThisFrame;
    private static final it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<float[]> coverCache = new it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<>();
    private static float realReach;
    private static volatile float fadeOuter;   // the real chunks thin out to nothing at this horizontal distance (0: off)
    static final float FADE_BAND = 64;
    // which chunks around the camera the world has actually drawn this moment; the far land stays under the outer ring
    private static final int MASK = 80;
    private static final boolean[] maskDrawn = new boolean[MASK * MASK];
    private static long maskHash;
    private static int maskHashX, maskHashZ, maskHashSection = Integer.MIN_VALUE;
    private static NativeImage maskImage;
    private static GpuTexture maskTexture;
    private static GpuTextureView maskView;
    private static int maskX, maskZ;
    private static final LongOpenHashSet drawnSections = new LongOpenHashSet();
    private static int maskSection = Integer.MIN_VALUE;
    private static MappableRingBuffer ubo;
    // tiles dissolve in and out rather than popping: each draw gets its own dither threshold and direction
    private static final double FADE_SECONDS = 0.9;
    private static final int MAX_DRAWS = 4096;
    private static MappableRingBuffer fadeUbo;
    private static int fadeStride;
    private static final int FADE_BYTES = 48;   // MeFade: Fade, Quad, Rect
    // quad: per-quarter dissolve thresholds for a coarse stand-in (null: the whole tile uses threshold)
    private record Draw(Tile tile, float threshold, float outgoing, float[] quad) {
        Draw(Tile tile, float threshold, float outgoing) {
            this(tile, threshold, outgoing, null);
        }
    }
    private static final java.util.Map<Tile, Double> leaving = new java.util.HashMap<>();
    private static java.util.Set<Tile> lastDrawn = new java.util.HashSet<>();
    private static final int[] boundX0 = new int[12], boundZ0 = new int[12], boundX1 = new int[12], boundZ1 = new int[12];
    private static ClientWorld lastWorld;
    private static int idleFrames;
    private static long tileBytes;
    private static long frame;

    // bumped by clear(): a tile still building from before it (old settings, old world) is dropped when it lands
    private static volatile int generation;

    private record Built(long key, int gen, ByteBuffer data, ByteBuffer indices, ByteBuffer trees) {
    }

    private static final class Tile {
        final GpuBuffer vertices;
        final GpuBuffer indices;   // the tile's own triangles (smooth tiles), or null for plain quads
        final VertexFormat.IndexType indexType;
        final int indexCount;
        final GpuBuffer treeVertices;   // tree cards, or null
        final int level;
        final int treeQuads;
        final int x0, z0, size;
        long lastUsed;
        double shownAt = -1;

        float alpha(double now) {
            return shownAt < 0 ? 0 : (float) Math.min(1, (now - shownAt) / FADE_SECONDS);
        }

        Tile(GpuBuffer vertices, GpuBuffer indices, VertexFormat.IndexType indexType, int indexCount, GpuBuffer treeVertices, int treeQuads, int level, int x0, int z0, int size) {
            this.vertices = vertices;
            this.indices = indices;
            this.indexType = indexType;
            this.indexCount = indexCount;
            this.treeVertices = treeVertices;
            this.treeQuads = treeQuads;
            this.level = level;
            this.x0 = x0;
            this.z0 = z0;
            this.size = size;
        }

        long bytes() {
            return vertices.size() + (indices != null ? indices.size() : 0) + (treeVertices != null ? treeVertices.size() : 0);
        }

        void close() {
            tileBytes -= bytes();
            vertices.close();
            if (indices != null) indices.close();
            if (treeVertices != null) treeVertices.close();
        }
    }

    // tiles whose tree cards changed (real trees read from newly loaded chunks), rebuilt a few a second
    private static final it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue stale = new it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue();
    private static final LongOpenHashSet staleKeys = new LongOpenHashSet();
    private static final float STALE_PER_SECOND = 4;
    private static double staleTokens, staleAt;

    private LodRenderer() {
    }

    /** Called with the frame's matrices; the first call hooks the draw in. */
    public static void captureMatrices(Matrix4f view, Matrix4f projection) {
        VIEW.set(view);
        PROJECTION.set(projection);
        if (!registered && ENABLED) {
            registered = true;
            WorldRenderEvents.START_MAIN.register(context -> {
                net.sevenstars.middleearth.client.settings.PassTimer.begin("far view");
                try {
                    draw();
                } finally {
                    net.sevenstars.middleearth.client.settings.PassTimer.end("far view");
                }
            });
            LodTreeCache.register();
            // leaving a world frees the far land at once instead of holding it until the next world draws
            net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                    client.execute(() -> {
                        clear();
                        lastWorld = null;
                    }));
        }
    }

    /** The far land's depth this frame and the matrix that turns it back into camera-relative positions, or null. */
    public static GpuTextureView depthThisFrame() {
        return drewThisFrame ? depthView : null;
    }

    public static Matrix4f inverseViewProjection() {
        return INV_VIEW_PROJ;
    }

    public static void captureFogColor(Vector4f color) {
        FOG.set(color);
    }

    /** How far the vanilla render-distance fog should be pushed while long views are on, or -1 to leave it. */
    /** a section's fade-in with the edge band's outer radius packed in (2 x radius + fade), read by terrain.fsh */
    public static float packChunkFade(float fade) {
        float r = fadeOuter;
        // the far land drawn but no edge band this frame (short render distances, where the band would sit inside
        // the disc the far land never enters): still no fade-in, with the band's edge set far beyond the world
        if (r <= FADE_BAND && drewThisFrame) r = 100000;
        return r <= FADE_BAND ? fade : 2 * (float) Math.floor(r) + Math.min(1, Math.max(0, fade));
    }

    public static float fogPush() {
        return active() ? MinecraftClient.getInstance().options.getClampedViewDistance() * 16 + range() : -1;
    }

    private static boolean active() {
        MinecraftClient client = MinecraftClient.getInstance();
        return ENABLED && range() > 0 && client.world != null && client.isIntegratedServerRunning() && DimensionRegistryME.isInMiddleEarth(client.world)
                && net.sevenstars.middleearth.client.settings.MeOptions.ourSkyActive();
    }

    private static long key(int level, int tx, int tz) {
        return ((long) level << 58) | (((long) tx & 0x1FFFFFFFL) << 29) | ((long) tz & 0x1FFFFFFFL);
    }


    private static int lastTreeSettings = -1;

    private static void draw() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world != lastWorld) {
            clear();
            LodColours.clear();
            lastWorld = client.world;
        }
        // tree settings and the skyline bake are baked into the tiles: a change rebuilds them
        int treeSettings = net.sevenstars.middleearth.client.settings.MeOptions.farTrees() * 8 + net.sevenstars.middleearth.client.settings.MeOptions.farTreeDetail()
                + net.sevenstars.middleearth.client.shadows.TerrainHorizons.bakeKey() * 64
                + net.sevenstars.middleearth.common.weather.ClimateData.version() * 4096;
        if (treeSettings != lastTreeSettings) {
            if (lastTreeSettings >= 0) clear();
            lastTreeSettings = treeSettings;
        }
        drewThisFrame = false;
        coverCache.clear();
        fadeOuter = 0;
        if (client.world != null) LodTreeCache.tick(client.world);
        if (!active()) {
            if (++idleFrames == IDLE_FRAMES) clear();
            return;
        }
        idleFrames = 0;
        frame++;
        Vec3d cam = client.gameRenderer.getCamera().getCameraPos();

        uploadReady();
        rebuildStale();
        List<Tile> visible = new ArrayList<>();
        List<long[]> missing = new ArrayList<>();
        // rings start at the edge of the real chunks and double outward: 1-block cells for the first 64 blocks past
        // it, 2-block for the next 128, then 4, 8 ... so detail falls away gradually from what the world itself draws
        // the world draws its sections within a sphere of the render distance, so high up the ground below falls out of
        // it: the real land reaches only as far as the sphere still meets the ground at this height
        int viewRadius = client.options.getClampedViewDistance() * 16;
        float ground = 66 + MiddleEarthHeightMap.getHeight((int) cam.x, (int) cam.z);
        double above = Math.max(0, cam.y - ground - 24);
        int radius = (int) Math.sqrt(Math.max(0, (double) viewRadius * viewRadius - above * above));
        // well inside that the far land never shows (after a teleport the world loads in its own way); further out it
        // fills every chunk the world has not drawn, read from the world itself, so no sky shows at the seam
        realReach = Math.max(0, radius * 0.75f - 16);
        // high up, lower ground nearby may already lie past the world's vertical reach: the disc shrinks away between
        // 0.4 and 0.5 of the view distance up and leaves it all to the mask
        realReach *= (float) Math.max(0, Math.min(1, (viewRadius * 0.5 - above) / (viewRadius * 0.1)));
        updateMask(client, cam, viewRadius);
        int fx0 = 0, fz0 = 0, fx1 = 0, fz1 = 0;
        double now = Util.getMeasuringTimeNano() / 1e9;
        List<Draw> draws = new ArrayList<>();
        java.util.Set<Tile> covered = new java.util.HashSet<>();
        java.util.Set<Tile> incoming = new java.util.HashSet<>();
        for (int level = 0; level < 12; level++) {
            int size = LodTiles.tileSize(level);
            int reach = radius + 64 * ((2 << level) - 1);
            int tx0 = Math.floorDiv((int) cam.x - reach, size), tx1 = Math.floorDiv((int) cam.x + reach, size);
            int tz0 = Math.floorDiv((int) cam.z - reach, size), tz1 = Math.floorDiv((int) cam.z + reach, size);
            for (int tz = tz0; tz <= tz1; tz++) {
                for (int tx = tx0; tx <= tx1; tx++) {
                    int x0 = tx * size, z0 = tz * size;
                    // under the finer ring, well inside the real world's reach, or every chunk of it loaded: nothing to add,
                    // except that a coarse tile stays (dissolving away) until the finer tiles over it have faded in
                    float under = 0;
                    if (level > 0 && x0 >= fx0 && x0 + size <= fx1 && z0 >= fz0 && z0 + size <= fz1) {
                        float[] quad = quadCover(level, tx, tz, cam, radius, now);
                        under = Math.min(Math.min(quad[0], quad[1]), Math.min(quad[2], quad[3]));
                        long hk = key(level, tx, tz);
                        Tile held = tiles.get(hk);
                        // the finer tiles not all in yet (a fast mount or a teleport outran their builds): the coarse
                        // tile fills the hole at once rather than leave sky under the world's fading edge
                        if (under < 1 && held != null && held.shownAt < 0) held.shownAt = now - FADE_SECONDS;
                        if (under < 1 && held == null && !pending.contains(hk) && farthest(cam, x0, z0, size) >= realReach)
                            missing.add(new long[]{hk, level, tx, tz, (long) nearest(cam, x0, z0, size)});
                        if (under >= 1 || held == null || held.shownAt < 0) {
                            if (held != null) {
                                covered.add(held);
                                held.shownAt = -1;   // shown again later, it dissolves back in
                            }
                            continue;
                        }
                        held.lastUsed = frame;
                        visible.add(held);
                        draws.add(new Draw(held, under, 1, quad));
                        continue;
                    }
                    if (farthest(cam, x0, z0, size) < realReach) continue;
                    if (nearest(cam, x0, z0, size) > radius + range()) continue;
                    long k = key(level, tx, tz);
                    Tile tile = tiles.get(k);
                    if (tile != null) {
                        tile.lastUsed = frame;
                        visible.add(tile);
                        Double left = leaving.remove(tile);
                        double gone = left != null ? Math.min(1, (now - left) / FADE_SECONDS) : 1;
                        if (tile.shownAt < 0) tile.shownAt = now - (1 - gone) * FADE_SECONDS;
                        draws.add(new Draw(tile, tile.alpha(now), 0));
                        incoming.add(tile);
                    } else if (!pending.contains(k)) {
                        missing.add(new long[]{k, level, tx, tz, (long) nearest(cam, x0, z0, size)});
                    }
                }
            }
            fx0 = tx0 * size; fx1 = (tx1 + 1) * size;
            fz0 = tz0 * size; fz1 = (tz1 + 1) * size;
            boundX0[level] = fx0; boundX1[level] = fx1; boundZ0[level] = fz0; boundZ1[level] = fz1;
            if (reach >= radius + range()) break;
        }
        request(missing);
        // tiles that dropped out dissolve away: in step with the coarser tile replacing them once it shows, else on a timer
        java.util.Set<Tile> drawnNow = new java.util.HashSet<>(visible);
        for (Tile t : lastDrawn) {
            if (!drawnNow.contains(t) && !covered.contains(t) && !leaving.containsKey(t)) {
                leaving.put(t, now);
                t.shownAt = -1;
            }
        }
        var it = leaving.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            Tile t = e.getKey();
            if (t.vertices.isClosed()) {
                it.remove();
                continue;
            }
            Tile parent = t.level < 11 ? tiles.get(key(t.level + 1, Math.floorDiv(t.x0, t.size * 2), Math.floorDiv(t.z0, t.size * 2))) : null;
            double timed = (now - e.getValue()) / FADE_SECONDS;
            double gone = parent != null && incoming.contains(parent) ? parent.alpha(now) : timed;
            if (gone >= 1) {
                it.remove();
                continue;
            }
            t.lastUsed = frame;
            visible.add(t);
            draws.add(new Draw(t, (float) gone, 1));
        }
        lastDrawn = drawnNow;
        evict();
        if (visible.isEmpty()) return;
        // the last band of the real world dissolves into the far land drawn under it, so the two meet without a line
        // (only where the band lies beyond the inner disc the far land never enters, or it would open holes)
        // measured as the world draws: a sphere of the render distance round the camera, so from a peak the high land
        // further out keeps its chunks whole instead of dissolving well inside the loaded world
        fadeOuter = viewRadius - 24 - FADE_BAND >= realReach ? viewRadius - 24 : 0;

        int maxQuads = 0;
        for (Tile t : visible) maxQuads = Math.max(maxQuads, Math.max(t.indices == null ? t.indexCount / 6 : 0, t.treeQuads));
        RenderSystem.ShapeIndexBuffer quadIndices = RenderSystem.getSequentialBuffer(VertexFormat.DrawMode.QUADS);
        GpuBuffer indices = quadIndices.getIndexBuffer(maxQuads * 6);
        if (ubo == null) ubo = new MappableRingBuffer(() -> "ME LOD UBO", 130, UBO_SIZE);
        if (fadeUbo == null) {
            int align = RenderSystem.getDevice().getUniformOffsetAlignment();
            fadeStride = (FADE_BYTES + align - 1) / align * align;
            fadeUbo = new MappableRingBuffer(() -> "ME LOD fade", 130, fadeStride * MAX_DRAWS);
        }
        try (var mapped = RenderSystem.getDevice().createCommandEncoder().mapBuffer(fadeUbo.getBlocking(), false, true)) {
            ByteBuffer data = mapped.data().order(java.nio.ByteOrder.nativeOrder());
            // slot 0 is spare; draw i writes slot i + 1 (draws past the cap share the last slot)
            for (int i = 0; i < Math.min(draws.size(), MAX_DRAWS - 2); i++) {
                int o = (i + 1) * fadeStride;
                Draw d = draws.get(i);
                data.putFloat(o, d.threshold());
                data.putFloat(o + 4, d.outgoing());
                data.putFloat(o + 8, d.quad() != null ? 1 : 0);
                data.putFloat(o + 12, 0);
                for (int q = 0; q < 4; q++) data.putFloat(o + 16 + 4 * q, d.quad() != null ? d.quad()[q] : 0);
                Tile t = d.tile();
                data.putFloat(o + 32, t.x0);
                data.putFloat(o + 36, t.z0);
                data.putFloat(o + 40, t.size * 0.5f);
                data.putFloat(o + 44, 0);
            }
            data.putFloat((MAX_DRAWS - 1) * fadeStride, 1);
            data.putFloat((MAX_DRAWS - 1) * fadeStride + 4, 0);
            data.putFloat((MAX_DRAWS - 1) * fadeStride + 8, 0);
        }
        Matrix4f viewProj = farProjection(PROJECTION, 12, (client.options.getClampedViewDistance() * 16 + range()) * 1.6f).mul(VIEW);
        try (var mapped = RenderSystem.getDevice().createCommandEncoder().mapBuffer(ubo.getBlocking(), false, true)) {
            Std140Builder.intoBuffer(mapped.data())
                    .putMat4f(viewProj)
                    .putVec4((float) cam.x, (float) cam.y, (float) cam.z, 0)
                    .putVec4(0, 0, 0, client.options.getClampedViewDistance() * 16 + range())
                    .putVec4(realReach, maskX * 16f, maskZ * 16f, MASK * 16f)
                    .putVec4(Math.max(0, fadeOuter - FADE_BAND), net.sevenstars.middleearth.client.settings.MeOptions.farTreeDetail() >= 2 ? 1 : 0, 0, 0);
        }

        Framebuffer main = client.getFramebuffer();
        if (depth == null || depth.getWidth(0) != main.textureWidth || depth.getHeight(0) != main.textureHeight) {
            if (depthView != null) depthView.close();
            if (depth != null) depth.close();
            depth = RenderSystem.getDevice().createTexture(() -> "ME long view depth", GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING,
                    TextureFormat.DEPTH32, main.textureWidth, main.textureHeight, 1, 1);
            depthView = RenderSystem.getDevice().createTextureView(depth);
        }
        INV_VIEW_PROJ.set(viewProj).invert();
        drewThisFrame = true;
        var samplers = RenderSystem.getSamplerCache();
        GpuTextureView treeAtlas = LodTreeCards.atlas();
        // uploaded before the pass opens: no texture writes while a render pass is open
        GpuTextureView leaf = leafPattern();
        GpuBuffer horizonSun = net.sevenstars.middleearth.client.shadows.TerrainHorizons.sunUbo();
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        try (RenderPass pass = encoder.createRenderPass(() -> "ME long views", main.getColorAttachmentView(), OptionalInt.empty(),
                depthView, OptionalDouble.of(1.0))) {
            pass.setPipeline(PIPELINE);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("MeLod", ubo.getBlocking());
            pass.setUniform("MeHorizonSun", horizonSun);
            pass.bindTexture("LightSampler", client.gameRenderer.getLightmapTextureManager().getGlTextureView(), samplers.get(FilterMode.LINEAR));
            if (maskView != null) pass.bindTexture("MaskSampler", maskView, samplers.get(FilterMode.NEAREST));
            // always bound (a declared sampler left unbound fails the draw): the mask stands in until the pattern exists
            GpuTextureView leafOr = leaf != null ? leaf : maskView;
            if (leafOr != null) pass.bindTexture("LeafSampler", leafOr, samplers.get(FilterMode.NEAREST));
            pass.setIndexBuffer(indices, quadIndices.getIndexType());
            for (int i = 0; i < draws.size(); i++) {
                Draw d = draws.get(i);
                if (!(d.outgoing() == 0 && d.threshold() <= 0)) {
                    pass.setUniform("MeFade", fadeUbo.getBlocking().slice((long) Math.min(i + 1, MAX_DRAWS - 1) * fadeStride, FADE_BYTES));
                    pass.setVertexBuffer(0, d.tile().vertices);
                    if (d.tile().indices != null) pass.setIndexBuffer(d.tile().indices, d.tile().indexType);
                    else pass.setIndexBuffer(indices, quadIndices.getIndexType());
                    pass.drawIndexed(0, 0, d.tile().indexCount, 1);
                }
            }
            // the tree cards after all the land, each with its tile's own fade
            // (the atlas is fetched before the pass: its one-time upload cannot run inside an open render pass)
            if (treeAtlas != null) {
                pass.setPipeline(LodTreeCards.PIPELINE);
                pass.bindTexture("TreeAtlas", treeAtlas, samplers.get(FilterMode.NEAREST, true));
                pass.setIndexBuffer(indices, quadIndices.getIndexType());
                for (int i = 0; i < draws.size(); i++) {
                    Draw d = draws.get(i);
                    if (d.tile().treeVertices == null || (d.outgoing() == 0 && d.threshold() <= 0)) continue;
                    pass.setUniform("MeFade", fadeUbo.getBlocking().slice((long) Math.min(i + 1, MAX_DRAWS - 1) * fadeStride, FADE_BYTES));
                    pass.setVertexBuffer(0, d.tile().treeVertices);
                    pass.drawIndexed(0, 0, d.tile().treeQuads * 6, 1);
                }
            }
        }
        ubo.rotate();
        fadeUbo.rotate();
    }

    private static GpuTextureView leafView;
    private static boolean leafTried;

    // the real crowns' block pattern on High: oak leaves' shading (red, around 0.5 for its mean) and holes (alpha), and
    // oak bark's shading (green); the crown's own colour stays its vertex colour
    private static GpuTextureView leafPattern() {
        if (leafView != null || leafTried) return leafView;
        leafTried = true;
        try {
            NativeImage leaves = read(Identifier.ofVanilla("textures/block/oak_leaves.png")), bark = read(Identifier.ofVanilla("textures/block/oak_log.png"));
            if (leaves == null || bark == null) return null;
            NativeImage out = new NativeImage(16, 16, false);
            float leafMean = mean(leaves), barkMean = mean(bark);
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    int l = leaves.getColorArgb(x * leaves.getWidth() / 16, y * leaves.getHeight() / 16);
                    int b = bark.getColorArgb(x * bark.getWidth() / 16, y * bark.getHeight() / 16);
                    int lr = Math.min(255, Math.round(luma(l) / leafMean * 127)), br = Math.min(255, Math.round(luma(b) / barkMean * 127));
                    out.setColorArgb(x, y, ((l >>> 24) > 127 ? 0xFF : 0) << 24 | lr << 16 | br << 8);
                }
            }
            leaves.close();
            bark.close();
            // coarser copies (8, 4, 2 texels a block) for farther crowns, each keeping the full pattern's contrast so a
            // crown stays leafy as it shrinks instead of fading to one flat colour
            NativeImage[] mips = new NativeImage[LEAF_MIPS];
            mips[0] = out;
            for (int l = 1; l < LEAF_MIPS; l++) mips[l] = halve(mips[l - 1]);
            GpuTexture tex = RenderSystem.getDevice().createTexture(() -> "ME long view leaf pattern", GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST,
                    TextureFormat.RGBA8, 16, 16, 1, LEAF_MIPS);
            var encoder = RenderSystem.getDevice().createCommandEncoder();
            for (int l = 0; l < LEAF_MIPS; l++) {
                encoder.writeToTexture(tex, mips[l], l, 0, 0, 0, 16 >> l, 16 >> l, 0, 0);
                mips[l].close();
            }
            leafView = RenderSystem.getDevice().createTextureView(tex);
        } catch (Exception e) {
            LOG.warn("Long view leaf pattern failed", e);
        }
        return leafView;
    }

    static final int LEAF_MIPS = 4;

    // half size: red and green (leaf and bark shading, 127 their mean) averaged then stretched back to the parent's
    // spread about the mean; alpha kept where half or more of the four were leaf
    private static NativeImage halve(NativeImage src) {
        int w = src.getWidth() / 2;
        NativeImage dst = new NativeImage(w, w, false);
        float[] spread = new float[2];
        for (int ch = 0; ch < 2; ch++) spread[ch] = deviation(src, ch == 0 ? 16 : 8);
        float[][] avg = new float[2][w * w];
        int[] alpha = new int[w * w];
        for (int y = 0; y < w; y++) {
            for (int x = 0; x < w; x++) {
                int n = 0;
                for (int k = 0; k < 4; k++) {
                    int c = src.getColorArgb(x * 2 + (k & 1), y * 2 + (k >> 1));
                    avg[0][y * w + x] += ((c >> 16) & 0xFF) / 4f;
                    avg[1][y * w + x] += ((c >> 8) & 0xFF) / 4f;
                    if ((c >>> 24) > 127) n++;
                }
                alpha[y * w + x] = n >= 2 ? 0xFF : 0;
            }
        }
        float[] gain = new float[2];
        for (int ch = 0; ch < 2; ch++) {
            float sum = 0;
            for (float v : avg[ch]) sum += (v - 127) * (v - 127);
            float now = (float) Math.sqrt(sum / avg[ch].length);
            gain[ch] = now > 1 ? Math.min(3f, spread[ch] / now) : 1;
        }
        for (int i = 0; i < w * w; i++) {
            int r = Math.clamp(Math.round(127 + (avg[0][i] - 127) * gain[0]), 0, 255), g = Math.clamp(Math.round(127 + (avg[1][i] - 127) * gain[1]), 0, 255);
            dst.setColorArgb(i % w, i / w, alpha[i] << 24 | r << 16 | g << 8);
        }
        return dst;
    }

    private static float deviation(NativeImage img, int shift) {
        float sum = 0;
        int n = img.getWidth() * img.getHeight();
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                float v = (img.getColorArgb(x, y) >> shift) & 0xFF;
                sum += (v - 127) * (v - 127);
            }
        }
        return (float) Math.sqrt(sum / n);
    }

    private static NativeImage read(Identifier id) throws java.io.IOException {
        var res = MinecraftClient.getInstance().getResourceManager().getResource(id);
        if (res.isEmpty()) return null;
        try (var in = res.get().getInputStream()) {
            return NativeImage.read(in);
        }
    }

    private static float luma(int argb) {
        return 0.3f * ((argb >> 16) & 0xFF) + 0.59f * ((argb >> 8) & 0xFF) + 0.11f * (argb & 0xFF);
    }

    // over the opaque texels of the first 16x16 frame
    private static float mean(NativeImage img) {
        float sum = 0;
        int n = 0;
        for (int y = 0; y < Math.min(16, img.getHeight()); y++) {
            for (int x = 0; x < Math.min(16, img.getWidth()); x++) {
                int c = img.getColorArgb(x, y);
                if ((c >>> 24) < 128) continue;
                sum += luma(c);
                n++;
            }
        }
        return n == 0 ? 128 : Math.max(1, sum / n);
    }

    private static void updateMask(MinecraftClient client, Vec3d cam, int viewRadius) {
        if (maskTexture == null) {
            maskImage = new NativeImage(MASK, MASK, false);
            maskTexture = RenderSystem.getDevice().createTexture(() -> "ME long view mask", GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST,
                    TextureFormat.RGBA8, MASK, MASK, 1, 1);
            maskView = RenderSystem.getDevice().createTextureView(maskTexture);
        }
        int mx = Math.floorDiv((int) cam.x, 16) - MASK / 2, mz = Math.floorDiv((int) cam.z, 16) - MASK / 2;
        int camSection = Math.floorDiv((int) Math.floor(cam.y), 16);
        // the mask changes only as sections finish or the camera crosses a chunk: redone every fourth frame, or at once
        // when the camera moves into another chunk or section
        if (mx == maskX && mz == maskZ && camSection == maskSection && (frame & 3) != 0) return;
        maskX = mx;
        maskZ = mz;
        maskSection = camSection;
        // what the game is actually drawing this frame (sections show at once, terrain.fsh): a section that drops out of its list for a
        // moment (rebuilt, unloaded, culled at the edge of the view) at once has the far land back under it
        // a chunk wholly inside the disc the far land never enters is never read from the mask (the shader discards
        // there first, and in the edge band it skips the mask): its sections and ground are not looked at
        double skip = Math.max(0, realReach - 2);
        drawnSections.clear();
        long hash = 0;
        for (ChunkBuilder.BuiltChunk built : client.worldRenderer.getBuiltChunks()) {
            long sp = built.getSectionPos();
            if (skip > 0 && farthest(cam, ChunkSectionPos.unpackX(sp) << 4, ChunkSectionPos.unpackZ(sp) << 4, 16) < skip) continue;
            if (built.getCurrentRenderData() == ChunkRenderData.HIDDEN) continue;
            drawnSections.add(sp);
            hash += it.unimi.dsi.fastutil.HashCommon.mix(sp);
        }
        // the same sections drawn and the camera in the same chunk and section: the mask is as it was, so the ground
        // reads and the upload are skipped (standing still this is nearly every refresh)
        hash = hash * 31 + drawnSections.size();
        hash = hash * 31 + Math.round(skip / 16);
        if (hash == maskHash && mx == maskHashX && mz == maskHashZ && camSection == maskHashSection) return;
        maskHash = hash;
        maskHashX = mx;
        maskHashZ = mz;
        maskHashSection = camSection;
        var chunks = client.world.getChunkManager();
        boolean[] drawn = maskDrawn;
        java.util.Arrays.fill(drawn, false);
        for (int j = 0; j < MASK; j++) {
            for (int i = 0; i < MASK; i++) {
                int cx = maskX + i, cz = maskZ + j;
                if (skip > 0 && farthest(cam, cx << 4, cz << 4, 16) < skip) {
                    drawn[j * MASK + i] = true;
                    continue;
                }
                var chunk = chunks.getChunk(cx, cz, ChunkStatus.FULL, false);
                if (chunk == null) continue;
                // the chunk's highest and lowest ground (centre and corners): a steep chunk spans several sections, and
                // from high up its low side can fall past the world's vertical reach while its centre is still drawn
                int top = Integer.MIN_VALUE, low = Integer.MAX_VALUE;
                for (int k = 0; k < 5; k++) {
                    int hx = k == 0 ? 8 : (k & 1) == 1 ? 1 : 14, hz = k == 0 ? 8 : k < 3 ? 1 : 14;
                    int h = chunk.sampleHeightmap(Heightmap.Type.WORLD_SURFACE, hx, hz);
                    top = Math.max(top, h);
                    low = Math.min(low, h);
                }
                int sy = Math.floorDiv(top, 16), syLow = Math.floorDiv(low - 6, 16);
                // the world skips built sections too far above or below the camera
                // (ChunkRenderingDataPreparer: more than the view distance in sections from the camera's section), so
                // from high up the ground under you is not drawn and the far land must cover it
                int camSy = Math.floorDiv((int) Math.floor(cam.y), 16), reach = viewRadius / 16 - 1;   // a section to spare
                boolean ok = true;
                for (int y = syLow; ok && y <= sy; y++) {
                    ok = Math.abs(camSy - y) <= reach && drawnSections.contains(ChunkSectionPos.asLong(cx, y, cz));
                }
                drawn[j * MASK + i] = ok;
            }
        }
        // a chunk counts only with all eight neighbours drawn too, so the far land stays under the world's last ring
        for (int j = 0; j < MASK; j++) {
            for (int i = 0; i < MASK; i++) {
                boolean inner = i > 0 && j > 0 && i < MASK - 1 && j < MASK - 1;
                for (int dz = -1; inner && dz <= 1; dz++)
                    for (int dx = -1; inner && dx <= 1; dx++)
                        inner = drawn[(j + dz) * MASK + i + dx];
                // blue: two rings in, where far trees give way wholly to the real ones; the two drawn rings outside it
                // are the band they dissolve over, both standing there at once
                boolean deep = i > 1 && j > 1 && i < MASK - 2 && j < MASK - 2;
                for (int dz = -2; deep && dz <= 2; dz++)
                    for (int dx = -2; deep && dx <= 2; dx++)
                        deep = drawn[(j + dz) * MASK + i + dx];
                // red: hidden under the real chunks; green: the real chunk itself is drawn (real crowns stand there)
                maskImage.setColorArgb(i, j, 0xFF000000 | (inner ? 0xFF0000 : 0) | (drawn[j * MASK + i] ? 0x00FF00 : 0) | (deep ? 0xFF : 0));
            }
        }
        RenderSystem.getDevice().createCommandEncoder().writeToTexture(maskTexture, maskImage);
    }

    // the frame's projection (bob and hurt tilt included) with its near and far planes moved out for distant land
    static Matrix4f farProjection(Matrix4f p, float near, float far) {
        float a = (far + near) / (far - near), b = -2 * far * near / (far - near);
        Matrix4f m = new Matrix4f(p);
        m.m02(a * p.m03()).m12(a * p.m13()).m22(a * p.m23()).m32(a * p.m33() + b);
        return m;
    }


    private static float nearest(Vec3d cam, int x0, int z0, int size) {
        double dx = Math.max(0, Math.max(x0 - cam.x, cam.x - (x0 + size)));
        double dz = Math.max(0, Math.max(z0 - cam.z, cam.z - (z0 + size)));
        return (float) Math.sqrt(dx * dx + dz * dz);
    }

    private static float farthest(Vec3d cam, int x0, int z0, int size) {
        double dx = Math.max(Math.abs(x0 - cam.x), Math.abs(x0 + size - cam.x));
        double dz = Math.max(Math.abs(z0 - cam.z), Math.abs(z0 + size - cam.z));
        return (float) Math.sqrt(dx * dx + dz * dz);
    }

    private static void request(List<long[]> missing) {
        if (missing.isEmpty()) return;
        missing.sort((a, b) -> Long.compare(a[4], b[4]));
        for (long[] m : missing) {
            if (inFlight.get() >= WORKERS * 2) break;
            submit(m[0]);
        }
    }

    private static void submit(long k) {
        if (workers == null) {
            AtomicInteger n = new AtomicInteger();
            workers = net.sevenstars.middleearth.perf.cpu.CoreBudget.LOD.wrap(Executors.newFixedThreadPool(WORKERS, r -> {
                Thread t = new Thread(r, "ME long views " + n.incrementAndGet());
                t.setDaemon(true);
                t.setPriority(Thread.MIN_PRIORITY);
                return t;
            }));
        }
        int level = (int) (k >>> 58);
        int tx = (int) ((k >>> 29) & 0x1FFFFFFFL) << 3 >> 3, tz = (int) (k & 0x1FFFFFFFL) << 3 >> 3;
        pending.add(k);
        inFlight.incrementAndGet();
        int gen = generation;
        workers.execute(() -> {
            try {
                LodTiles.Output out = LodTiles.build(level, tx, tz);
                ready.add(new Built(k, gen, out.terrain(), out.indices(), out.trees()));
            } catch (Throwable t) {
                LOG.warn("Long view tile {} {} {} failed", level, tx, tz, t);
                ready.add(new Built(k, gen, null, null, null));
            } finally {
                inFlight.decrementAndGet();
            }
        });
    }

    // chunks whose real trees changed mark the tiles over them (on the card levels) for a rebuild; the old tile stays
    // drawn until its replacement uploads, and only a few rebuild each second
    private static void rebuildStale() {
        Long changed;
        int polled = 0;
        while (polled++ < 256 && (changed = LodTreeCache.pollChanged()) != null) {
            int bx = ChunkPos.getPackedX(changed) << 4, bz = ChunkPos.getPackedZ(changed) << 4;
            for (int level = 0; level < LodTiles.GREAT_CARD_LEVELS; level++) {
                int size = LodTiles.tileSize(level);
                long k = key(level, Math.floorDiv(bx, size), Math.floorDiv(bz, size));
                // a tile still building may have read the cache before this change: it is rebuilt once it lands
                if ((tiles.containsKey(k) || pending.contains(k)) && staleKeys.add(k)) stale.enqueue(k);
            }
        }
        double now = Util.getMeasuringTimeNano() / 1e9;
        staleTokens = Math.min(STALE_PER_SECOND, staleTokens + (now - staleAt) * STALE_PER_SECOND);
        staleAt = now;
        for (int n = stale.size(); n > 0 && staleTokens >= 1 && inFlight.get() < WORKERS * 2; n--) {
            long k = stale.dequeueLong();
            if (pending.contains(k)) {
                stale.enqueue(k);   // still building: kept for after it uploads
                continue;
            }
            staleKeys.remove(k);
            if (!tiles.containsKey(k)) continue;
            staleTokens -= 1;
            submit(k);
        }
    }

    private static void uploadReady() {
        GpuDevice device = RenderSystem.getDevice();
        for (int i = 0; i < MAX_UPLOADS_PER_FRAME; i++) {
            Built b = ready.poll();
            if (b == null) return;
            boolean current = b.gen == generation;
            // a stale build leaves pending alone: the same key may already be building again under the new settings
            if (current) pending.remove(b.key);
            if (!current || b.data == null || !b.data.hasRemaining()) {
                if (b.data != null) MemoryUtil.memFree(b.data);
                if (b.indices != null) MemoryUtil.memFree(b.indices);
                if (b.trees != null) MemoryUtil.memFree(b.trees);
                continue;
            }
            GpuBuffer buffer = device.createBuffer(() -> "ME long view tile", GpuBuffer.USAGE_VERTEX, b.data);
            GpuBuffer trees = b.trees != null ? device.createBuffer(() -> "ME long view trees", GpuBuffer.USAGE_VERTEX, b.trees) : null;
            boolean wide = b.indices != null && b.data.limit() / LodTiles.VERTEX_BYTES > 0xFFFF;
            GpuBuffer triangles = b.indices != null ? device.createBuffer(() -> "ME long view tile indices", GpuBuffer.USAGE_INDEX, b.indices) : null;
            int indexCount = b.indices != null ? b.indices.limit() / (wide ? 4 : 2) : b.data.limit() / LodTiles.VERTEX_BYTES / 4 * 6;
            int level = (int) (b.key >>> 58);
            int size = LodTiles.tileSize(level);
            int tx = (int) ((b.key >>> 29) & 0x1FFFFFFFL) << 3 >> 3, tz = (int) (b.key & 0x1FFFFFFFL) << 3 >> 3;
            Tile tile = new Tile(buffer, triangles, wide ? VertexFormat.IndexType.INT : VertexFormat.IndexType.SHORT, indexCount,
                    trees, b.trees != null ? b.trees.limit() / LodTreeCards.VERTEX_BYTES / 4 : 0, level, tx * size, tz * size, size);
            tileBytes += tile.bytes();
            Tile old = tiles.put(b.key, tile);
            MemoryUtil.memFree(b.data);
            if (b.indices != null) MemoryUtil.memFree(b.indices);
            if (b.trees != null) MemoryUtil.memFree(b.trees);
            tile.lastUsed = frame;
            if (old != null) {
                // a rebuilt tile takes the old one's place as it stands, without dissolving in again
                tile.shownAt = old.shownAt;
                if (lastDrawn.remove(old)) lastDrawn.add(tile);
                old.close();
            }
        }
    }

    private static void evict() {
        tiles.entrySet().removeIf(e -> {
            if (frame - e.getValue().lastUsed < KEEP_FRAMES) return false;
            e.getValue().close();
            return true;
        });
        if (tileBytes <= TILE_BUDGET) return;
        // over budget: tiles not drawn this frame go, longest unused first, then coarsest
        List<Map.Entry<Long, Tile>> idle = new ArrayList<>();
        for (Map.Entry<Long, Tile> e : tiles.entrySet()) if (e.getValue().lastUsed < frame) idle.add(e);
        idle.sort((a, b) -> a.getValue().lastUsed != b.getValue().lastUsed
                ? Long.compare(a.getValue().lastUsed, b.getValue().lastUsed)
                : Integer.compare(b.getValue().level, a.getValue().level));
        for (Map.Entry<Long, Tile> e : idle) {
            if (tileBytes <= TILE_BUDGET) break;
            Tile t = tiles.remove(e.getKey());
            lastDrawn.remove(t);
            leaving.remove(t);
            t.close();
        }
    }

    /** how far the finer tiles over a tile have faded in (0..1, the least of them); skipped or culled ones count as in */
    private static float childCover(int level, int tx, int tz, Vec3d cam, int radius, double now) {
        float[] q = quadCover(level, tx, tz, cam, radius, now);
        return Math.min(Math.min(q[0], q[1]), Math.min(q[2], q[3]));
    }

    // how far each quarter of a tile (x bit + 2 z bit) is covered by finer land: the finer tile's fade, or 1 where one
    // of its own is drawn there as a stand-in, so a coarse tile only ever shows over the holes, never over finer land
    private static float[] quadCover(int level, int tx, int tz, Vec3d cam, int radius, double now) {
        // the same nodes are asked again and again down the held-tile recursion: each answered once a frame
        long ck = key(level, tx, tz);
        float[] seen = coverCache.get(ck);
        if (seen != null) return seen;
        float[] q = {1, 1, 1, 1};
        int cl = level - 1, cs = LodTiles.tileSize(cl);
        for (int i = 0; i < 4; i++) {
            int cx = tx * 2 + (i & 1), cz = tz * 2 + (i >> 1), x0 = cx * cs, z0 = cz * cs;
            if (cl > 0 && x0 >= boundX0[cl - 1] && x0 + cs <= boundX1[cl - 1] && z0 >= boundZ0[cl - 1] && z0 + cs <= boundZ1[cl - 1]) {
                q[i] = tiles.containsKey(key(cl, cx, cz)) ? 1 : childCover(cl, cx, cz, cam, radius, now);
                continue;
            }
            if (farthest(cam, x0, z0, cs) < realReach || nearest(cam, x0, z0, cs) > radius + range()) continue;
            Tile t = tiles.get(key(cl, cx, cz));
            q[i] = t == null ? 0 : t.alpha(now);
        }
        coverCache.put(ck, q);
        return q;
    }

    private static void clear() {
        generation++;
        leaving.clear();
        lastDrawn = new java.util.HashSet<>();
        for (Tile t : tiles.values()) t.close();
        tiles.clear();
        tileBytes = 0;
        pending.clear();
        stale.clear();
        staleKeys.clear();
        Built b;
        while ((b = ready.poll()) != null) {
            if (b.data != null) MemoryUtil.memFree(b.data);
            if (b.indices != null) MemoryUtil.memFree(b.indices);
            if (b.trees != null) MemoryUtil.memFree(b.trees);
        }
    }

}
