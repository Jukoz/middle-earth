package net.sevenstars.middleearth.client.renderer.light;

import java.util.Iterator;
import java.util.Map;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Util;
import net.minecraft.util.Arm;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.light.BeamLights;
import net.sevenstars.middleearth.light.BeamLitBlock;
import net.sevenstars.middleearth.light.HeldLight;
import net.sevenstars.middleearth.light.HeldLights;
import net.sevenstars.middleearth.mixin.client.GameRendererFovInvoker;
import net.sevenstars.middleearth.resources.datas.held_lights.HeldLightData;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Client side of beam lights: draws the beams of held and placed lamps and lets {@link BeamLitBlock}s react. */
@Environment(EnvType.CLIENT)
public final class LampBeams {
    public record Beam(Vec3d from, Vec3d to, int color) {
    }

    private record Seen(Beam beam, long time) {
    }

    private static final int SIDES = 8;
    private static final int SEGMENTS = 12;
    private static final double FADE_SHARE = 0.75;
    private static final double HELD_FADE = 5;
    private static final double SHINE_THROUGH = 1;
    private static final double FIRST_PERSON_AHEAD = 0.8;
    private static final double FIRST_PERSON_SIDE = 0.56;
    private static final double FIRST_PERSON_DOWN = -0.58;
    private static final double SHOULDER = 1.375;
    private static final double SHOULDER_SNEAKING = 1.08;
    private static final double SHOULDER_OUT = 0.33;
    private static final double ARM_TO_FIST = 0.625;
    private static final double ARM_TO_ITEM = 0.125;
    private static final double RAISED_DROP = 4 / 16.0;
    private static final long FIRST_PERSON_FRESH_MS = 200;
    private static final float START_RADIUS = 0.09F;
    private static final float SPREAD = 0.1F;
    private static final int START_ALPHA = 26;
    private static final int GLEAM_SAMPLES = 6;

    private static final Long2ObjectOpenHashMap<Seen> LAMPS = new Long2ObjectOpenHashMap<>();
    private static final Random RANDOM = Random.create();
    private static final Vector3f firstPersonLens = new Vector3f();
    private static long firstPersonNoted;

    private LampBeams() {
    }

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(LampBeams::renderHeld);
        ClientTickEvents.END_CLIENT_TICK.register(LampBeams::tick);
    }

    public static void notePlaced(BlockPos pos, Beam beam, long time) {
        LAMPS.put(pos.asLong(), new Seen(beam, time));
    }

    public static void noteFirstPerson(ItemStack stack, boolean leftHand, Matrix4f matrix) {
        HeldLightData data = HeldLights.data(true, stack);
        if (data == null || !(HeldLights.active(true, stack) instanceof HeldLight.Beam)) {
            return;
        }
        HeldLightData.Display display = data.display();
        Vector3f at = data.lens();
        float x = display.firstScale() * (at.x() / 16 - 0.5F);
        float y = display.firstY() / 16 + display.firstScale() * (at.y() / 16 - 0.5F);
        float z = display.firstScale() * (at.z() / 16 - 0.5F);
        Vector3f lens = matrix.transformPosition(new Vector3f(x, y, z));
        Quaternionf toView = new Quaternionf(MinecraftClient.getInstance().gameRenderer.getCamera().getRotation()).conjugate();
        firstPersonLens.set(toView.transform(lens));
        firstPersonNoted = Util.getMeasuringTimeMs();
    }

    public static Beam held(PlayerEntity player, HeldLight.Beam light, float tickProgress) {
        Vec3d look = player.getRotationVec(tickProgress);
        Vec3d from = lens(player, look, tickProgress);
        return new Beam(from, BeamLights.beamEnd(player.getEntityWorld(), from, look, light.range()), light.color());
    }

    /** Lens position: from the drawn first-person hand if fresh, else estimated from the raised arm. */
    private static Vec3d lens(PlayerEntity player, Vec3d look, float tickProgress) {
        double side = player.getMainArm() == Arm.RIGHT ? -1 : 1;
        float yaw = player.getYaw(tickProgress) * MathHelper.RADIANS_PER_DEGREE;
        Vec3d right = new Vec3d(-MathHelper.cos(yaw), 0, -MathHelper.sin(yaw));
        Vec3d up = right.crossProduct(look).normalize();
        Vec3d from;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.getCameraEntity() == player && client.options.getPerspective().isFirstPerson()) {
            from = firstPersonFrom(client, tickProgress);
            if (from == null) {
                from = player.getCameraPosVec(tickProgress).add(look.multiply(FIRST_PERSON_AHEAD))
                    .add(right.multiply(side * FIRST_PERSON_SIDE)).add(up.multiply(FIRST_PERSON_DOWN));
            }
        } else {
            double size = player.getScale();
            float bodyYaw = MathHelper.lerpAngleDegrees(tickProgress, player.lastBodyYaw, player.bodyYaw)
                * MathHelper.RADIANS_PER_DEGREE;
            Vec3d bodyRight = new Vec3d(-MathHelper.cos(bodyYaw), 0, -MathHelper.sin(bodyYaw));
            Vec3d shoulder = player.getLerpedPos(tickProgress)
                .add(0, size * (player.isInSneakingPose() ? SHOULDER_SNEAKING : SHOULDER), 0)
                .add(bodyRight.multiply(side * size * SHOULDER_OUT));
            double lensUp = ARM_TO_ITEM - RAISED_DROP;
            double lensAhead = ARM_TO_FIST;
            double lensSide = 0;
            HeldLightData data = HeldLights.data(true, player.getOffHandStack());
            if (data != null) {
                double scale = data.display().thirdScale();
                lensUp += scale * (data.lens().y() / 16 - 0.5);
                lensAhead += scale * (0.5 - data.lens().z() / 16);
                lensSide = scale * (data.lens().x() / 16 - 0.5);
            }
            from = shoulder.add(look.multiply(size * lensAhead)).add(up.multiply(size * lensUp))
                .add(right.multiply(size * lensSide));
        }
        return from;
    }

    private static @Nullable Vec3d firstPersonFrom(MinecraftClient client, float tickProgress) {
        if (Util.getMeasuringTimeMs() - firstPersonNoted > FIRST_PERSON_FRESH_MS) {
            return null;
        }
        return handToWorld(client, firstPersonLens, tickProgress);
    }

    /** Maps a hand-space point into the world, correcting for the hand's separate field of view. */
    public static Vec3d handToWorld(MinecraftClient client, Vector3f handView, float tickProgress) {
        Camera camera = client.gameRenderer.getCamera();
        GameRendererFovInvoker fov = (GameRendererFovInvoker) client.gameRenderer;
        double world = Math.tan(fov.middleearth$getFov(camera, tickProgress, true) * MathHelper.RADIANS_PER_DEGREE / 2);
        double hand = Math.tan(fov.middleearth$getFov(camera, tickProgress, false) * MathHelper.RADIANS_PER_DEGREE / 2);
        float scale = (float) (world / hand);
        Vector3f view = new Vector3f(handView.x * scale, handView.y * scale, handView.z);
        Vector3f offset = new Quaternionf(camera.getRotation()).transform(view);
        return camera.getCameraPos().add(offset.x, offset.y, offset.z);
    }

    /** A point of the world-turned hand matrix back into view space. */
    public static Vector3f handView(Matrix4f matrix, Vector3f local) {
        Vector3f lens = matrix.transformPosition(new Vector3f(local));
        Quaternionf toView = new Quaternionf(MinecraftClient.getInstance().gameRenderer.getCamera().getRotation()).conjugate();
        return toView.transform(lens);
    }

    private static void renderHeld(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientWorld world = client.world;
        MatrixStack matrices = context.matrices();
        VertexConsumerProvider consumers = context.consumers();
        if (world == null || matrices == null || consumers == null) {
            return;
        }
        float tickProgress = client.getRenderTickCounter().getTickProgress(true);
        Vec3d camera = client.gameRenderer.getCamera().getCameraPos();
        for (AbstractClientPlayerEntity player : world.getPlayers()) {
            if (!(HeldLights.held(player) instanceof HeldLight.Beam light)) {
                continue;
            }
            if (client.getCameraEntity() == player && client.options.getPerspective().isFirstPerson()) {
                Vec3d look = player.getRotationVec(tickProgress);
                Vec3d from = lens(player, look, tickProgress);
                draw(matrices.peek().getPositionMatrix(), consumers.getBuffer(OVERLAY_LAYER),
                    from.subtract(camera), from.add(look.multiply(HELD_FADE)).subtract(camera), light.color(), HELD_FADE);
            } else {
                Beam beam = held(player, light, tickProgress);
                draw(matrices.peek().getPositionMatrix(), consumers.getBuffer(layer()),
                    beam.from().subtract(camera), beam.to().subtract(camera), beam.color(), HELD_FADE);
            }
        }
    }

    public static RenderLayer layer() {
        return RenderLayers.dragonRays();
    }

    private static final RenderLayer OVERLAY_LAYER = RenderLayer.of(MiddleEarth.MOD_ID + "_held_beam", RenderSetup.builder(
        RenderPipelines.register(RenderPipeline.builder(RenderPipelines.TRANSFORMS_PROJECTION_FOG_SNIPPET)
            .withLocation(MiddleEarth.id("pipeline/held_beam"))
            .withVertexShader("core/rendertype_lightning")
            .withFragmentShader("core/rendertype_lightning")
            .withDepthWrite(false)
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .withBlend(BlendFunction.LIGHTNING)
            .withVertexFormat(VertexFormats.POSITION_COLOR, VertexFormat.DrawMode.TRIANGLES)
            .build())).expectedBufferSize(1536).build());

    public static double fadeLength(int range) {
        return range * FADE_SHARE;
    }

    public static void draw(Matrix4f matrix, VertexConsumer buffer, Vec3d from, Vec3d to, int rgb, double fadeLength) {
        Vec3d axis = to.subtract(from);
        double length = Math.min(fadeLength, axis.length() + SHINE_THROUGH);
        if (length < 1.0E-2) {
            return;
        }
        Vec3d dir = axis.normalize();
        for (int i = 0; i < SEGMENTS; i++) {
            double d1 = length * i / SEGMENTS;
            double d2 = length * (i + 1) / SEGMENTS;
            cone(matrix, buffer, from.add(dir.multiply(d1)), from.add(dir.multiply(d2)), rgb,
                radius(d1), radius(d2), alpha(d1, fadeLength), alpha(d2, fadeLength));
        }
    }

    private static float radius(double distance) {
        return START_RADIUS + SPREAD * (float) distance;
    }

    /** Cubic falloff from the lens to zero at the fade length. */
    private static int alpha(double distance, double fadeLength) {
        double left = MathHelper.clamp(1 - distance / fadeLength, 0, 1);
        return (int) Math.round(START_ALPHA * left * left * left);
    }

    private static void cone(Matrix4f matrix, VertexConsumer buffer, Vec3d from, Vec3d to, int rgb,
                             float startRadius, float endRadius, int startAlpha, int endAlpha) {
        Vec3d axis = to.subtract(from);
        if (axis.lengthSquared() < 1.0E-4) {
            return;
        }
        Vec3d dir = axis.normalize();
        Vec3d up = Math.abs(dir.y) > 0.95 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0);
        Vec3d u = dir.crossProduct(up).normalize();
        Vec3d v = dir.crossProduct(u).normalize();
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        for (int i = 0; i < SIDES; i++) {
            double a1 = MathHelper.TAU * i / SIDES;
            double a2 = MathHelper.TAU * (i + 1) / SIDES;
            Vec3d o1 = u.multiply(Math.cos(a1)).add(v.multiply(Math.sin(a1)));
            Vec3d o2 = u.multiply(Math.cos(a2)).add(v.multiply(Math.sin(a2)));
            Vec3d s1 = from.add(o1.multiply(startRadius));
            Vec3d s2 = from.add(o2.multiply(startRadius));
            Vec3d e1 = to.add(o1.multiply(endRadius));
            Vec3d e2 = to.add(o2.multiply(endRadius));
            vertex(matrix, buffer, s1, r, g, b, startAlpha);
            vertex(matrix, buffer, s2, r, g, b, startAlpha);
            vertex(matrix, buffer, e2, r, g, b, endAlpha);
            vertex(matrix, buffer, s1, r, g, b, startAlpha);
            vertex(matrix, buffer, e2, r, g, b, endAlpha);
            vertex(matrix, buffer, e1, r, g, b, endAlpha);
            vertex(matrix, buffer, e2, r, g, b, endAlpha);
            vertex(matrix, buffer, s2, r, g, b, startAlpha);
            vertex(matrix, buffer, s1, r, g, b, startAlpha);
            vertex(matrix, buffer, e1, r, g, b, endAlpha);
            vertex(matrix, buffer, e2, r, g, b, endAlpha);
            vertex(matrix, buffer, s1, r, g, b, startAlpha);
        }
    }

    private static void vertex(Matrix4f matrix, VertexConsumer buffer, Vec3d at, int r, int g, int b, int a) {
        buffer.vertex(matrix, (float) at.x, (float) at.y, (float) at.z).color(r, g, b, a);
    }

    private static void tick(MinecraftClient client) {
        ClientWorld world = client.world;
        if (world == null || client.isPaused()) {
            return;
        }
        for (AbstractClientPlayerEntity player : world.getPlayers()) {
            if (HeldLights.held(player) instanceof HeldLight.Beam light) {
                gleam(world, held(player, light, 1.0F));
            }
        }
        long now = world.getTime();
        Iterator<Map.Entry<Long, Seen>> it = LAMPS.entrySet().iterator();
        while (it.hasNext()) {
            Seen seen = it.next().getValue();
            if (now - seen.time() > 5 || now < seen.time()) {
                it.remove();
            } else {
                gleam(world, seen.beam());
            }
        }
    }

    /** Samples random points in the beam's cone for beam-lit blocks, plus the block it lands on. */
    private static void gleam(ClientWorld world, Beam beam) {
        Vec3d axis = beam.to().subtract(beam.from());
        double length = axis.length();
        if (length < 0.5) {
            return;
        }
        Vec3d dir = axis.multiply(1 / length);
        Vec3d up = Math.abs(dir.y) > 0.95 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0);
        Vec3d u = dir.crossProduct(up).normalize();
        Vec3d v = dir.crossProduct(u).normalize();
        for (int i = 0; i <= GLEAM_SAMPLES; i++) {
            Vec3d at;
            if (i == GLEAM_SAMPLES) {
                at = beam.to().add(dir.multiply(0.3));
            } else {
                double t = 0.3 + 0.7 * RANDOM.nextDouble();
                double radius = (0.4 + 1.6 * t) * Math.sqrt(RANDOM.nextDouble());
                double angle = RANDOM.nextDouble() * MathHelper.TAU;
                at = beam.from().add(axis.multiply(t))
                    .add(u.multiply(Math.cos(angle) * radius)).add(v.multiply(Math.sin(angle) * radius));
            }
            BlockPos pos = BlockPos.ofFloored(at);
            BlockState state = world.getBlockState(pos);
            if (state.getBlock() instanceof BeamLitBlock lit) {
                lit.onBeamLit(world, pos, state, RANDOM);
            }
        }
    }
}
