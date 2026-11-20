package net.sevenstars.middleearth.client.renderer.refinery;

import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.sevenstars.middleearth.block.registration.BlockEntityRegistryME;
import net.sevenstars.middleearth.block.registration.DecorativeBlockRegistryME;
import net.sevenstars.middleearth.particles.ParticleTypeRegistryME;
import net.sevenstars.middleearth.block.special.refinery.RefineryHearthBlock;
import net.sevenstars.middleearth.block.special.refinery.RefineryLayout;
import net.sevenstars.middleearth.block.special.refinery.RefineryTheme;

/**
 * Ghost preview of a refinery build: outlines of every missing part around each Hearth the player toggled on, drawn in
 * the shape of the block that belongs there. Cleared when the Hearth forms, goes away, or the player leaves the world.
 * Also registers the renderer for a formed refinery's moving pieces.
 */
@Environment(EnvType.CLIENT)
public final class RefineryPreview {
    private static final double SHOW_WITHIN = 48;
    private static final int PART_COLOR = 0xD0F0B070;
    private static final int MOUTH_COLOR = 0xD0E05040;
    private static final float LINE_WIDTH = 2.0F;
    private static final Set<BlockPos> ACTIVE = new HashSet<>();

    private RefineryPreview() {
    }

    public static void register() {
        RefineryHearthBlock.previewToggle = RefineryPreview::toggle;
        WorldRenderEvents.AFTER_ENTITIES.register(RefineryPreview::render);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ACTIVE.clear());
        BlockEntityRendererFactories.register(BlockEntityRegistryME.REFINERY_HEARTH, RefineryRenderer::new);
        // bars, the elven arch and the fire have see-through texels
        BlockRenderLayerMap.putBlock(DecorativeBlockRegistryME.REFINERY_PART, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(DecorativeBlockRegistryME.REFINERY_HEARTH, BlockRenderLayer.CUTOUT);
        ParticleFactoryRegistry.getInstance().register(ParticleTypeRegistryME.MOLTEN_SPARK, MoltenSparkParticle.Factory::new);
    }

    private static void toggle(BlockPos pos) {
        if (!ACTIVE.remove(pos)) {
            ACTIVE.add(pos);
        }
    }

    private static void render(WorldRenderContext context) {
        if (ACTIVE.isEmpty()) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        ClientWorld world = client.world;
        MatrixStack matrices = context.matrices();
        VertexConsumerProvider consumers = context.consumers();
        if (world == null || matrices == null || consumers == null) {
            return;
        }
        Vec3d camera = client.gameRenderer.getCamera().getCameraPos();
        VertexConsumer lines = consumers.getBuffer(RenderLayers.lines());
        for (Iterator<BlockPos> it = ACTIVE.iterator(); it.hasNext(); ) {
            BlockPos hearth = it.next();
            if (!world.isPosLoaded(hearth)) {
                continue;
            }
            BlockState state = world.getBlockState(hearth);
            if (!(state.getBlock() instanceof RefineryHearthBlock) || state.get(RefineryHearthBlock.FORMED)) {
                it.remove();
                continue;
            }
            if (hearth.toCenterPos().squaredDistanceTo(camera) > SHOW_WITHIN * SHOW_WITHIN) {
                continue;
            }
            Direction front = state.get(RefineryHearthBlock.FACING);
            RefineryTheme theme = RefineryLayout.theme(world, hearth, front);
            List<RefineryLayout.Part> missing = RefineryLayout.missing(world, hearth, front, theme);
            for (RefineryLayout.Part part : missing) {
                BlockPos at = RefineryLayout.at(hearth, front, part);
                BlockState wanted = RefineryLayout.wanted(part, theme, front);
                VoxelShape shape = wanted == null ? VoxelShapes.fullCube() : wanted.getOutlineShape(world, at);
                if (shape.isEmpty()) {
                    shape = VoxelShapes.fullCube();
                }
                VertexRendering.drawOutline(matrices, lines, shape, at.getX() - camera.x, at.getY() - camera.y, at.getZ() - camera.z,
                    wanted == null ? MOUTH_COLOR : PART_COLOR, LINE_WIDTH);
            }
        }
    }
}
