package net.sevenstars.middleearth.client.shadows;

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
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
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
import net.sevenstars.middleearth.client.settings.MeOptions;
import net.sevenstars.middleearth.client.settings.PassTimer;
import net.sevenstars.middleearth.client.settings.ShaderPacks;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL33C;

import java.util.OptionalDouble;
import java.util.OptionalInt;

/**
 * Sun shadows, drawn after the opaque world and entities and before water. terrain.fsh tags each opaque terrain
 * pixel with how dark full shade would leave it (only its sky light dims, so torchlight, caves and night keep vanilla
 * brightness and get only a lighter AO). A half-resolution pass works out the sun's reach and AO; a full-resolution
 * pass applies it.
 * Shadows from torches and carried lights (MeLightShadows) ride the same two passes, in any dimension.
 * Visual only: no light level changes. Steps aside for an Iris shader pack. -Dmiddleearth.shadows=false turns it off.
 */
@Environment(EnvType.CLIENT)
public final class MeShadows {
    public static final boolean ENABLED = !"false".equals(System.getProperty("middleearth.shadows"));
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("ME shadows");

    private static final RenderPipeline CONTACT = RenderPipeline.builder()
            .withLocation(Identifier.of(MiddleEarth.MOD_ID, "pipeline/me_shadow_contact"))
            .withVertexShader(Identifier.of(MiddleEarth.MOD_ID, "core/me_shadow"))
            .withFragmentShader(Identifier.of(MiddleEarth.MOD_ID, "core/me_shadow_contact"))
            .withUniform("MeShadowContact", UniformType.UNIFORM_BUFFER)
            .withSampler("DepthSampler")
            .withSampler("SceneSampler")
            .withUniform("MeShadowMaps", UniformType.UNIFORM_BUFFER)
            .withSampler("Shadow0")
            .withSampler("Shadow1")
            .withSampler("Shadow2")
            .withSampler("ShadowOld0")
            .withSampler("ShadowOld1")
            .withSampler("ShadowOld2")
            .withUniform("MeHorizonGrid", UniformType.UNIFORM_BUFFER)
            .withSampler("Skyline")
            .withSampler("SkylineOld")
            .withUniform("MeLightShadows", UniformType.UNIFORM_BUFFER)
            .withSampler("LightAtlas")
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .withDepthWrite(false)
            .withCull(false)
            .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
            .build();

    private static final RenderPipeline APPLY = RenderPipeline.builder()
            .withLocation(Identifier.of(MiddleEarth.MOD_ID, "pipeline/me_shadow_apply"))
            .withVertexShader(Identifier.of(MiddleEarth.MOD_ID, "core/me_shadow"))
            .withFragmentShader(Identifier.of(MiddleEarth.MOD_ID, "core/me_shadow_apply"))
            .withUniform("MeShadowApply", UniformType.UNIFORM_BUFFER)
            .withSampler("SceneSampler")
            .withSampler("DepthSampler")
            .withSampler("ShadowSampler")
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .withDepthWrite(false)
            .withCull(false)
            .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
            .build();

    private static final RenderPipeline CLEAR = RenderPipeline.builder()
            .withLocation(Identifier.of(MiddleEarth.MOD_ID, "pipeline/me_shadow_clear"))
            .withVertexShader(Identifier.of(MiddleEarth.MOD_ID, "core/me_shadow"))
            .withFragmentShader(Identifier.of(MiddleEarth.MOD_ID, "core/me_shadow_clear"))
            .withColorWrite(false, true)
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .withDepthWrite(false)
            .withCull(false)
            .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
            .build();

    private static final int CONTACT_UBO = 64 * 2 + 16 * 2;
    private static final int APPLY_UBO = 16;

    private static final Matrix4f VIEW = new Matrix4f();
    private static final Matrix4f PROJECTION = new Matrix4f();
    private static boolean registered;

    private static MappableRingBuffer contactUbo, applyUbo, mapsUbo, horizonUbo, lightsUbo;
    private static final GpuTiming TOTAL = new GpuTiming(""), MAPS = new GpuTiming("maps ");
    private static GpuTexture scene, half;
    private static GpuTextureView sceneView, halfView;

    private MeShadows() {
    }

    /** Called with the frame's matrices; the first call hooks the passes in. */
    public static void captureMatrices(Matrix4f view, Matrix4f projection) {
        VIEW.set(view);
        PROJECTION.set(projection);
        if (!registered && ENABLED) {
            registered = true;
            // after opaque terrain, before entities: their blob shadows and translucent layers blend into the tag
            WorldRenderEvents.BEFORE_ENTITIES.register(context -> draw());
            // leaving a world frees the maps and lets go of the old world
            ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
                close();
                MeShadowMaps.forgetWorld();
                MeLightShadows.forgetWorld();
            }));
        }
    }

    /** 0 off, 1 low, 2 medium, 3 high, 4 ultra; 0 while a shader pack draws the world. */
    public static int level() {
        if (!ENABLED || ShaderPacks.inUse() || ShaderPacks.sodium()) return 0;
        return MeOptions.shadows();
    }

    private static void draw() {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientWorld world = client.world;
        // under Sodium or a shader pack our terrain shader isn't drawing, so there is no tag to clear either
        if (world == null || !ENABLED || ShaderPacks.sodium() || ShaderPacks.inUse()) {
            close();
            return;
        }
        // the sun's shadows only where there is a sky; light-source shadows anywhere
        int level = world.getDimension().hasSkyLight() ? level() : 0;
        int lightLevel = MeLightShadows.level();
        if (level <= 0 && lightLevel <= 0) {
            clearTag(client.getFramebuffer());
            close();
            return;
        }
        float tickProgress = client.getRenderTickCounter().getTickProgress(false);

        float strength = 0;
        boolean day = true;
        Vector3f light = new Vector3f(0, 1, 0);
        if (level > 0) {
            // the sun (or the moon by night) along the same path the clouds light themselves by
            float phi = skyAngle(world.getTimeOfDay(), tickProgress) * MathHelper.TAU;
            float sunX = -MathHelper.sin(phi), sunY = MathHelper.cos(phi);
            day = sunY > -0.05f;
            float elevation = Math.abs(sunY);
            strength = (day ? 0.9f : 0.35f) * MathHelper.clamp(elevation * 5f - 0.1f, 0f, 1f);
            strength *= 1f - 0.8f * world.getRainGradient(tickProgress);
            light.set(day ? sunX : -sunX, day ? sunY : -sunY, 0).normalize();
        } else {
            MeShadowMaps.close();
            TerrainHorizons.closeGrid();
        }
        Vector3f sun = VIEW.transformDirection(new Vector3f(light)).normalize();

        int steps = level >= 4 ? 16 : level >= 2 ? 12 : 8;
        boolean ao = level >= 2;
        float reach = level >= 4 ? 1.3f : 1f;
        float fadeDistance = level >= 4 ? 160 : 96;

        Vec3d cam = client.gameRenderer.getCamera().getCameraPos();
        PassTimer.begin("light shadows");
        MeLightShadows.update(client, world, lightLevel, cam, tickProgress);
        PassTimer.end("light shadows");
        Framebuffer main = client.getFramebuffer();
        if (strength <= 0.01f && !ao && !MeLightShadows.active()) {
            clearTag(main);
            return;
        }
        int w = main.textureWidth, h = main.textureHeight;
        int hw = Math.max(1, (w + 1) / 2), hh = Math.max(1, (h + 1) / 2);
        var device = RenderSystem.getDevice();
        if (scene == null || scene.getWidth(0) != w || scene.getHeight(0) != h) {
            closeTargets();
            scene = device.createTexture(() -> "ME shadow scene", GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, TextureFormat.RGBA8, w, h, 1, 1);
            sceneView = device.createTextureView(scene);
            half = device.createTexture(() -> "ME shadow terms", GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING, TextureFormat.RGBA8, hw, hh, 1, 1);
            halfView = device.createTextureView(half);
        }
        if (contactUbo == null) {
            contactUbo = new MappableRingBuffer(() -> "ME shadow contact UBO", 130, CONTACT_UBO);
            applyUbo = new MappableRingBuffer(() -> "ME shadow apply UBO", 130, APPLY_UBO);
            mapsUbo = new MappableRingBuffer(() -> "ME shadow maps UBO", 130, MeShadowMaps.UBO_SIZE);
            horizonUbo = new MappableRingBuffer(() -> "ME shadow skyline UBO", 130, TerrainHorizons.UBO_SIZE);
            lightsUbo = new MappableRingBuffer(() -> "ME light shadows UBO", 130, MeLightShadows.UBO_SIZE);
        }

        PassTimer.begin("shadows");
        TOTAL.begin();
        if (level > 0) {
            // the baked skyline: the far view reads the sun from here, the real land past the maps reads the grid round the camera
            TerrainHorizons.frame(light, strength, level, day);
            // the grid reads Middle-earth's height map, so only there, and only where the far view would draw it too
            if (client.isIntegratedServerRunning() && net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME.isInMiddleEarth(world)) {
                TerrainHorizons.updateGrid(cam, level);
            } else TerrainHorizons.closeGrid();
        }
        // the shadow maps (Medium and up) while the sun or moon is up enough to cast
        if (level < 2) MeShadowMaps.close();
        else if (strength > 0.01f) {
            PassTimer.begin("shadow maps");
            MAPS.begin();
            MeShadowMaps.update(client, world, level, light, tickProgress);
            MAPS.end(level, w, h);
            PassTimer.end("shadow maps");
            MeShadowMaps.gpuFeedback(MAPS.takeLast());
        }
        CommandEncoder encoder = device.createCommandEncoder();
        try (var mapped = encoder.mapBuffer(mapsUbo.getBlocking(), false, true)) {
            MeShadowMaps.writeUniforms(mapped.data(), VIEW, client.gameRenderer.getCamera().getCameraPos(), MeShadowMaps.reach());
        }
        try (var mapped = encoder.mapBuffer(horizonUbo.getBlocking(), false, true)) {
            // the grid takes over where the outermost shadow map ends, or past the contact shadows without maps
            float start = MeShadowMaps.reach() > 0 ? MeShadowMaps.reach() / 1.42f : fadeDistance;
            TerrainHorizons.writeGridUniforms(mapped.data(), VIEW, cam, start);
        }
        try (var mapped = encoder.mapBuffer(lightsUbo.getBlocking(), false, true)) {
            MeLightShadows.writeUniforms(mapped.data(), VIEW, cam);
        }
        encoder.copyTextureToTexture(main.getColorAttachment(), scene, 0, 0, 0, 0, 0, w, h);
        Matrix4f inverse = new Matrix4f(PROJECTION).invert();
        try (var mapped = encoder.mapBuffer(contactUbo.getBlocking(), false, true)) {
            Std140Builder.intoBuffer(mapped.data())
                    .putMat4f(PROJECTION)
                    .putMat4f(inverse)
                    .putVec4(sun.x, sun.y, sun.z, strength > 0.01f ? steps : 0)
                    .putVec4(ao ? 1 : 0, reach, fadeDistance, 0);
        }
        try (var mapped = encoder.mapBuffer(applyUbo.getBlocking(), false, true)) {
            Std140Builder.intoBuffer(mapped.data()).putVec4(PROJECTION.m22(), PROJECTION.m32(), strength, ao ? 0.55f : 0f);
        }
        var nearest = RenderSystem.getSamplerCache().get(FilterMode.NEAREST);
        try (RenderPass pass = encoder.createRenderPass(() -> "ME shadow terms", halfView, OptionalInt.empty(), null, OptionalDouble.empty())) {
            pass.setPipeline(CONTACT);
            pass.setUniform("MeShadowContact", contactUbo.getBlocking());
            pass.bindTexture("DepthSampler", main.getDepthAttachmentView(), nearest);
            pass.setUniform("MeShadowMaps", mapsUbo.getBlocking());
            MeShadowMaps.bind(pass, main.getDepthAttachmentView());
            pass.setUniform("MeHorizonGrid", horizonUbo.getBlocking());
            TerrainHorizons.bindGrid(pass, main.getDepthAttachmentView());
            pass.setUniform("MeLightShadows", lightsUbo.getBlocking());
            MeLightShadows.bind(pass, main.getDepthAttachmentView());
            pass.bindTexture("SceneSampler", sceneView, nearest);
            pass.draw(0, 3);
        }
        try (RenderPass pass = encoder.createRenderPass(() -> "ME shadow apply", main.getColorAttachmentView(), OptionalInt.empty(), null, OptionalDouble.empty())) {
            pass.setPipeline(APPLY);
            pass.setUniform("MeShadowApply", applyUbo.getBlocking());
            pass.bindTexture("SceneSampler", sceneView, nearest);
            pass.bindTexture("DepthSampler", main.getDepthAttachmentView(), nearest);
            pass.bindTexture("ShadowSampler", halfView, nearest);
            pass.draw(0, 3);
        }
        contactUbo.rotate();
        applyUbo.rotate();
        mapsUbo.rotate();
        horizonUbo.rotate();
        lightsUbo.rotate();
        TOTAL.end(level, w, h);
        PassTimer.end("shadows");
    }

    private static void clearTag(Framebuffer main) {
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder()
                .createRenderPass(() -> "ME shadow tag clear", main.getColorAttachmentView(), OptionalInt.empty(), null, OptionalDouble.empty())) {
            pass.setPipeline(CLEAR);
            pass.draw(0, 3);
        }
    }

    private static void close() {
        MeShadowMaps.close();
        TerrainHorizons.closeGrid();
        MeLightShadows.close();
        closeTargets();
    }

    private static void closeTargets() {
        if (sceneView != null) sceneView.close();
        if (scene != null) scene.close();
        if (halfView != null) halfView.close();
        if (half != null) half.close();
        scene = half = null;
        sceneView = halfView = null;
    }

    // vanilla's sky angle curve, as the clouds use it
    private static float skyAngle(long timeOfDay, float tickProgress) {
        double d = MathHelper.fractionalPart((timeOfDay + tickProgress) / 24000.0 - 0.25);
        double e = 0.5 - Math.cos(d * Math.PI) / 2.0;
        return (float) (d * 2.0 + e) / 3.0f;
    }

    /** GPU time of the shadow passes from timestamp queries (no clash with vanilla's elapsed-time query), logged every 30 s. */
    private static final class GpuTiming {
        private static final int RING = MeShadowMaps.GPU_LAG;
        private final String name;
        private final int[] queries = new int[RING * 2];
        private final boolean[] pending = new boolean[RING];
        private int slot;
        private double sumMs, maxMs;
        private int samples;
        private long nextLog;
        private String last = "";
        private double lastMs = -1;
        private long cpuStart, cpuSum;
        private int cpuFrames;

        GpuTiming(String name) {
            this.name = name;
        }

        void begin() {
            cpuStart = System.nanoTime();
            if (queries[0] == 0) GL33C.glGenQueries(queries);
            int s = slot % RING;
            if (pending[s]) collect(s);
            GL33C.glQueryCounter(queries[s * 2], GL33C.GL_TIMESTAMP);
        }

        void end(int level, int w, int h) {
            cpuSum += System.nanoTime() - cpuStart;
            cpuFrames++;
            int s = slot % RING;
            GL33C.glQueryCounter(queries[s * 2 + 1], GL33C.GL_TIMESTAMP);
            pending[s] = true;
            slot++;
            last = "level " + level + ", " + w + "x" + h;
            long now = System.nanoTime();
            if (nextLog == 0) nextLog = now + 30_000_000_000L;
            if (now >= nextLog && samples > 0) {
                LOG.info("GPU {}{} ms average, {} ms worst over {} frames ({}; CPU {} ms average)", name, String.format("%.3f", sumMs / samples),
                        String.format("%.3f", maxMs), samples, last, String.format("%.3f", cpuSum / 1e6 / Math.max(1, cpuFrames)));
                sumMs = maxMs = 0;
                cpuSum = 0;
                cpuFrames = 0;
                samples = 0;
                nextLog = now + 30_000_000_000L;
            }
        }

        private void collect(int s) {
            pending[s] = false;
            if (GL33C.glGetQueryObjecti(queries[s * 2 + 1], GL33C.GL_QUERY_RESULT_AVAILABLE) == 0) return;
            long t0 = GL33C.glGetQueryObjecti64(queries[s * 2], GL33C.GL_QUERY_RESULT);
            long t1 = GL33C.glGetQueryObjecti64(queries[s * 2 + 1], GL33C.GL_QUERY_RESULT);
            double ms = (t1 - t0) / 1e6;
            // some drivers (integrated chips, some Mesa) answer timestamp queries with zeros: no sample, not a free pass
            if (t0 == 0 || t1 == 0 || ms <= 0 || ms > 1000) return;
            sumMs += ms;
            maxMs = Math.max(maxMs, ms);
            lastMs = ms;
            samples++;
        }

        /** The newest frame's GPU ms not yet taken, or -1. */
        double takeLast() {
            double v = lastMs;
            lastMs = -1;
            return v;
        }
    }
}
