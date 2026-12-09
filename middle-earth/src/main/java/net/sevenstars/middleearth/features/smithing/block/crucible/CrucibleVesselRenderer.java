package net.sevenstars.middleearth.features.smithing.block.crucible;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.texture.SpriteHolder;
import net.minecraft.client.util.SpriteIdentifier;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.features.smithing.block.castingbench.CastingBenchRenderer;
import net.sevenstars.middleearth.features.smithing.SmithingBlocks;
import net.sevenstars.middleearth.features.smithing.client.CrucibleTongsRenderer;
import net.sevenstars.middleearth.features.smithing.item.CrucibleLoad;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A standing Crucible's load: molten metal glowing at its level with the Foundry's pot glow over the walls while it is
 * hot, or the cooled metal in its own colour once it has gone cold. Forge hearths draw a crucible set in them with
 * {@link #pot} and {@link #load}. Metal poured in from tongs streams down into it.
 */
@Environment(EnvType.CLIENT)
public class CrucibleVesselRenderer implements BlockEntityRenderer<CrucibleVesselBlockEntity, CrucibleVesselRenderer.State> {
    private static final SpriteIdentifier MOLTEN = block("block/foundry_molten"), COOLED = block("block/crucible_cooled"),
        STREAM = block("block/crucible_pour_stream");
    private static final int FULL_BRIGHT = LightmapTextureManager.MAX_LIGHT_COORDINATE;
    // inside the pot, in its pixels: floor, rim and inner walls
    private static final float FLOOR = 4, RIM = 12, IN0 = 5, IN1 = 11;

    private final SpriteHolder sprites;

    public CrucibleVesselRenderer(BlockEntityRendererFactory.Context context) {
        this.sprites = context.spriteHolder();
    }

    private static SpriteIdentifier block(String path) {
        return new SpriteIdentifier(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE, MiddleEarth.id(path));
    }

    /** What a crucible's load shows at a moment: how full of metal, how hot, its metal's colour and its glow. */
    public record Look(float metal, float heat, int tint, @Nullable FoundryGlow glow) {
        public static final Look NONE = new Look(0, 0, 0xFFFFFFFF, null);

        public static Look of(CrucibleLoad load, long now) {
            float heat = load.heatAt(now);
            MetalTypes metal = MetalTypes.fromValue(load.metal());
            int tint = 0xFF000000 | (metal == null || metal == MetalTypes.EMPTY ? 0xFFFFFF : metal.getColor());
            return new Look(Math.min(1, (float) load.storage() / CrucibleLoad.FULL), heat, tint,
                heat > 0 ? CrucibleTongsRenderer.glow(heat, load.fill()) : null);
        }
    }

    public static class State extends BlockEntityRenderState {
        Look look = Look.NONE;
        // metal poured in from tongs (CastingBenchRenderer.streams)
        final List<float[]> streams = new ArrayList<>();
        float time;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(CrucibleVesselBlockEntity vessel, State state, float tickProgress, Vec3d cameraPos,
                                  ModelCommandRenderer.@Nullable CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(vessel, state, tickProgress, cameraPos, crumblingOverlay);
        World world = vessel.getWorld();
        state.look = world == null ? Look.NONE : Look.of(vessel.load(), world.getTime());
        state.streams.clear();
        if (world == null) return;
        CastingBenchRenderer.streams(world, vessel.getPos(), tickProgress, state.streams);
        state.time = world.getTime() + tickProgress;
    }

    @Override
    public boolean rendersOutsideBoundingBox() {
        return true;
    }

    @Override
    public void render(State state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState camera) {
        load(matrices, queue, sprites, state.look, state.lightmapCoordinates);
        if (state.streams.isEmpty()) return;
        matrices.push();
        matrices.scale(1 / 16F, 1 / 16F, 1 / 16F);
        Sprite pour = sprites.getSprite(STREAM);
        queue.submitCustom(matrices, RenderLayers.beaconBeam(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE, false), (entry, buffer) -> {
            for (float[] s : state.streams) CastingBenchRenderer.stream(buffer, entry, pour, s, state.time);
        });
        matrices.pop();
    }

    /** The Crucible block's own model, in block units at the current origin. */
    public static void pot(MatrixStack matrices, OrderedRenderCommandQueue queue, int light) {
        queue.submitBlockStateModel(matrices, RenderLayers.entityCutoutNoCull(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE),
            MinecraftClient.getInstance().getBlockRenderManager().getModel(SmithingBlocks.CRUCIBLE.getDefaultState()),
            1F, 1F, 1F, light, OverlayTexture.DEFAULT_UV, 0);
    }

    /** The load's surface and the pot's glow, for a pot at the current origin in block units. */
    public static void load(MatrixStack matrices, OrderedRenderCommandQueue queue, SpriteHolder sprites, Look look, int light) {
        matrices.push();
        matrices.scale(1 / 16F, 1 / 16F, 1 / 16F);
        if (look.metal() > 0) {
            boolean hot = look.heat() > 0;
            Sprite sprite = sprites.getSprite(hot ? MOLTEN : COOLED);
            int color = hot ? 0xFFFFFFFF : look.tint(), lit = hot ? FULL_BRIGHT : light;
            float y = Math.max(FLOOR + 0.15F, FLOOR + (RIM - FLOOR) * look.metal() - 0.3F);
            queue.submitCustom(matrices, hot ? RenderLayers.beaconBeam(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE, false)
                    : RenderLayers.entitySolid(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE),
                (entry, buffer) -> surface(buffer, entry, sprite, y, color, lit));
        }
        // in a later batch: the glow writes no depth, so anything drawn after it would cover it
        if (look.glow() != null) {
            FoundryGlow glow = look.glow();
            queue.getBatchingQueue(1).submitCustom(matrices, RenderLayers.beaconBeam(glow.id, true),
                (entry, buffer) -> CrucibleRenderer.potFaces(buffer, entry, 0, true));
        }
        matrices.pop();
    }

    private static void surface(VertexConsumer buffer, MatrixStack.Entry entry, Sprite sprite, float y, int color, int light) {
        float u0 = sprite.getFrameU(IN0 / 16), u1 = sprite.getFrameU(IN1 / 16), v0 = sprite.getFrameV(IN0 / 16), v1 = sprite.getFrameV(IN1 / 16);
        vertex(buffer, entry, IN0, y, IN0, u0, v0, color, light);
        vertex(buffer, entry, IN0, y, IN1, u0, v1, color, light);
        vertex(buffer, entry, IN1, y, IN1, u1, v1, color, light);
        vertex(buffer, entry, IN1, y, IN0, u1, v0, color, light);
    }

    private static void vertex(VertexConsumer buffer, MatrixStack.Entry entry, float x, float y, float z, float u, float v, int color, int light) {
        buffer.vertex(entry, x, y, z).color(color).texture(u, v).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, 1, 0);
    }
}
