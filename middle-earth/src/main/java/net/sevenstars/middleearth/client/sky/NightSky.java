package net.sevenstars.middleearth.client.sky;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.MappableRingBuffer;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;
import org.joml.Matrix4f;

import java.util.OptionalDouble;
import java.util.OptionalInt;

/**
 * Middle-earth's night sky: a painted star field laid over the sky before the world draws, turning with the night.
 * The flat painting is wrapped round the sky on the six faces of a cube, each face blending into the next, so it never
 * stretches; vanilla's stars are hidden in Middle-earth. Drawn additively so the moon still shows through.
 */
@Environment(EnvType.CLIENT)
public final class NightSky {
    public static final boolean ENABLED = !"false".equals(System.getProperty("middleearth.nightSky"));
    private static final Identifier TEXTURE = Identifier.of(MiddleEarth.MOD_ID, "textures/environment/night_stars.png");
    private static final int UBO_SIZE = 64 + 16;

    public static final RenderPipeline PIPELINE = RenderPipeline.builder()
            .withLocation(Identifier.of(MiddleEarth.MOD_ID, "pipeline/me_night_sky"))
            .withVertexShader(Identifier.of(MiddleEarth.MOD_ID, "core/me_night_sky"))
            .withFragmentShader(Identifier.of(MiddleEarth.MOD_ID, "core/me_night_sky"))
            .withUniform("MeNightSky", UniformType.UNIFORM_BUFFER)
            .withSampler("StarSampler")
            .withBlend(BlendFunction.ADDITIVE)
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .withDepthWrite(false)
            .withCull(false)
            .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
            .build();

    private static final Matrix4f VIEW = new Matrix4f();
    private static final Matrix4f PROJECTION = new Matrix4f();
    private static boolean registered;
    private static Boolean hasPainting;
    private static MappableRingBuffer ubo;

    private NightSky() {
    }

    public static void captureMatrices(Matrix4f view, Matrix4f projection) {
        VIEW.set(view);
        PROJECTION.set(projection);
        if (!registered && ENABLED) {
            registered = true;
            WorldRenderEvents.START_MAIN.register(context -> {
                net.sevenstars.middleearth.client.settings.PassTimer.begin("night sky");
                try {
                    draw();
                } finally {
                    net.sevenstars.middleearth.client.settings.PassTimer.end("night sky");
                }
            });
        }
    }

    /** True where Middle-earth's own stars replace vanilla's; a shader pack keeps its own sky unless asked not to. */
    public static boolean active() {
        ClientWorld world = MinecraftClient.getInstance().world;
        if (!ENABLED || world == null || !DimensionRegistryME.isInMiddleEarth(world)) return false;
        if (!net.sevenstars.middleearth.client.settings.MeOptions.ourSkyActive()) return false;
        // without the painting in the resources, vanilla's stars stay
        if (hasPainting == null) hasPainting = MinecraftClient.getInstance().getResourceManager().getResource(TEXTURE).isPresent();
        return hasPainting;
    }

    /** in-game days for the stars to come round once: they hold their places through a night and drift with the seasons */
    private static final double YEAR_DAYS = 96;

    private static float season(ClientWorld world, float tick) {
        return (float) (MathHelper.fractionalPart((world.getTimeOfDay() + tick) / (24000.0 * YEAR_DAYS)) * MathHelper.TAU);
    }

    private static void draw() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!active()) return;
        ClientWorld world = client.world;
        float tick = client.getRenderTickCounter().getTickProgress(false);
        double d = MathHelper.fractionalPart((world.getTimeOfDay() + tick) / 24000.0 - 0.25);
        float angle = (float) (d * 2.0 + (0.5 - Math.cos(d * Math.PI) / 2.0)) / 3.0f;
        float sunY = MathHelper.cos(angle * MathHelper.TAU);
        float night = MathHelper.clamp(-sunY * 2.5f + 0.25f, 0, 1) * (1 - world.getRainGradient(tick));
        // Earendil shows through twilight too, before the rest of the stars
        float earendil = MathHelper.clamp(-sunY * 5f + 0.55f, 0, 1) * (1 - world.getRainGradient(tick));
        if (night <= 0.003f && earendil <= 0.003f) return;
        AbstractTexture texture = client.getTextureManager().getTexture(TEXTURE);
        if (texture == null || texture.getGlTextureView() == null) return;

        if (ubo == null) ubo = new MappableRingBuffer(() -> "ME night sky UBO", 130, UBO_SIZE);
        // view rotation only: the sky sits at infinity
        Matrix4f rot = new Matrix4f(VIEW).setTranslation(0, 0, 0);
        Matrix4f inverse = new Matrix4f(PROJECTION).mul(rot).invert();
        try (var mapped = RenderSystem.getDevice().createCommandEncoder().mapBuffer(ubo.getBlocking(), false, true)) {
            Std140Builder.intoBuffer(mapped.data())
                    .putMat4f(inverse)
                    .putVec4(angle * MathHelper.TAU, night, earendil, season(world, tick));
        }
        Framebuffer main = client.getFramebuffer();
        var sampler = RenderSystem.getSamplerCache().get(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, false);
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder()
                .createRenderPass(() -> "ME night sky", main.getColorAttachmentView(), OptionalInt.empty(), null, OptionalDouble.empty())) {
            pass.setPipeline(PIPELINE);
            pass.setUniform("MeNightSky", ubo.getBlocking());
            pass.bindTexture("StarSampler", texture.getGlTextureView(), sampler);
            pass.draw(0, 3);
        }
        ubo.rotate();
    }
}
