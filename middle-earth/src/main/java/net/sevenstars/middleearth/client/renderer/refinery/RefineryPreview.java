package net.sevenstars.middleearth.client.renderer.refinery;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.render.block.BlockModelRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.util.SpriteIdentifier;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BlockStateComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.registration.BlockEntityRegistryME;
import net.sevenstars.middleearth.block.registration.DecorativeBlockRegistryME;
import net.sevenstars.middleearth.particles.ParticleTypeRegistryME;
import net.sevenstars.middleearth.block.special.refinery.RefineryHearthBlock;
import net.sevenstars.middleearth.block.special.refinery.RefineryLayout;
import net.sevenstars.middleearth.block.special.refinery.RefineryTheme;
import net.sevenstars.middleearth.entity.EntityModelLayersME;
import net.sevenstars.middleearth.features.smithing.SmithingBlocks;
import net.sevenstars.middleearth.features.smithing.block.bellows.BellowsModel;
import net.sevenstars.middleearth.gui.ScreenHandlerRegistryME;
import org.jetbrains.annotations.Nullable;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.sevenstars.middleearth.client.renderer.handheld.SetDownPieceRenderer;
import net.sevenstars.middleearth.entity.EntitiesME;
import net.sevenstars.middleearth.gui.refinery.RefineryCrucibleScreen;
import net.sevenstars.middleearth.gui.refinery.RefineryFuelboxScreen;

/**
 * Ghost preview of a refinery build around each Hearth the player toggled on: every missing part is drawn as a faint
 * see-through copy of the block that belongs there (the mouth, which must stay empty, as a red outline), and the ghost
 * under the crosshair is named below it. Until the base blocks decide the theme, the Hearth's own theme is shown.
 * Cleared when the Hearth forms, goes away, or the player leaves the world.
 * Also registers the formed refinery's renderer, layers and particles, and the Hearth item's theme tooltip.
 */
@Environment(EnvType.CLIENT)
public final class RefineryPreview {
    private static final double SHOW_WITHIN = 48;
    private static final float GHOST_ALPHA = 0.4F;
    private static final int MOUTH_COLOR = 0xD0E05040;
    private static final float LINE_WIDTH = 2.0F;
    private static final Set<BlockPos> ACTIVE = new HashSet<>();
    private static @Nullable Text looked;
    private static @Nullable BellowsModel bellows;

    private RefineryPreview() {
    }

    public static void register() {
        RefineryHearthBlock.previewToggle = RefineryPreview::toggle;
        WorldRenderEvents.AFTER_ENTITIES.register(RefineryPreview::render);
        ClientTickEvents.END_CLIENT_TICK.register(RefineryPreview::look);
        HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, MiddleEarth.id("refinery_ghost_name"), RefineryPreview::hud);
        HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, MiddleEarth.id("refinery_melt"), RefineryMeltHud::render);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ACTIVE.clear();
            looked = null;
            bellows = null;
        });
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            if (stack.isOf(DecorativeBlockRegistryME.REFINERY_HEARTH.asItem())) {
                BlockStateComponent state = stack.get(DataComponentTypes.BLOCK_STATE);
                RefineryTheme theme = state == null ? null : state.getValue(RefineryHearthBlock.THEME);
                if (theme != null) {
                    lines.add(Math.min(1, lines.size()),
                        Text.translatable("ring_theme." + MiddleEarth.MOD_ID + "." + theme.asString()).formatted(Formatting.GRAY));
                }
            }
        });
        BlockEntityRendererFactories.register(BlockEntityRegistryME.REFINERY_HEARTH, RefineryRenderer::new);
        EntityRendererRegistry.register(EntitiesME.SET_DOWN_PIECE,
            SetDownPieceRenderer::new);
        // bars, the elven arch and the fire have see-through texels
        DecorativeBlockRegistryME.REFINERY_PARTS.forEach(part -> BlockRenderLayerMap.putBlock(part, BlockRenderLayer.CUTOUT));
        BlockRenderLayerMap.putBlock(DecorativeBlockRegistryME.REFINERY_HEARTH, BlockRenderLayer.CUTOUT);
        ParticleFactoryRegistry.getInstance().register(ParticleTypeRegistryME.MOLTEN_SPARK, MoltenSparkParticle.Factory::new);
        HandledScreens.register(ScreenHandlerRegistryME.REFINERY_FUELBOX_SCREEN_HANDLER,
            RefineryFuelboxScreen::new);
        HandledScreens.register(ScreenHandlerRegistryME.REFINERY_CRUCIBLE_SCREEN_HANDLER,
            RefineryCrucibleScreen::new);
    }

    private static void toggle(BlockPos pos) {
        if (!ACTIVE.remove(pos)) {
            ACTIVE.add(pos);
        }
    }

    /** A missing cell of a shown preview; {@code wanted} is null for the mouth, which must stay empty. */
    private record Ghost(BlockPos at, @Nullable BlockState wanted) {
    }

    /** Missing cells of every live preview near {@code from}; drops previews whose Hearth formed or is gone. */
    private static List<Ghost> ghosts(ClientWorld world, Vec3d from) {
        List<Ghost> ghosts = new ArrayList<>();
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
            if (hearth.toCenterPos().squaredDistanceTo(from) > SHOW_WITHIN * SHOW_WITHIN) {
                continue;
            }
            Direction front = state.get(RefineryHearthBlock.FACING);
            RefineryTheme found = RefineryLayout.theme(world, hearth, front);
            RefineryTheme theme = found != null ? found : state.get(RefineryHearthBlock.THEME);
            for (RefineryLayout.Part part : RefineryLayout.missing(world, hearth, front, theme)) {
                ghosts.add(new Ghost(RefineryLayout.at(hearth, front, part), RefineryLayout.wanted(part, theme, front)));
            }
        }
        return ghosts;
    }

    private static VoxelShape shape(ClientWorld world, Ghost ghost) {
        VoxelShape shape = ghost.wanted == null ? VoxelShapes.fullCube() : ghost.wanted.getOutlineShape(world, ghost.at);
        return shape.isEmpty() ? VoxelShapes.fullCube() : shape;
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
        for (Ghost ghost : ghosts(world, camera)) {
            double x = ghost.at.getX() - camera.x, y = ghost.at.getY() - camera.y, z = ghost.at.getZ() - camera.z;
            if (ghost.wanted == null) {
                VertexRendering.drawOutline(matrices, consumers.getBuffer(RenderLayers.lines()), VoxelShapes.fullCube(), x, y, z,
                    MOUTH_COLOR, LINE_WIDTH);
            } else if (ghost.wanted.isOf(SmithingBlocks.BELLOWS)) {
                renderBellows(client, matrices, consumers, ghost.wanted, x, y, z);
            } else {
                // also for blocks whose own renderer draws their model (the pot), so the world skips it
                matrices.push();
                // a hair larger than a block, so a ghost over a wrong block still shows through it
                matrices.translate(x + 0.5, y + 0.5, z + 0.5);
                matrices.scale(1.002F, 1.002F, 1.002F);
                matrices.translate(-0.5, -0.5, -0.5);
                VertexConsumer faded = new Faded(consumers.getBuffer(RenderLayers.entityTranslucent(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE)));
                BlockModelRenderer.render(matrices.peek(), faded, client.getBlockRenderManager().getModel(ghost.wanted), 1, 1, 1,
                    LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV);
                matrices.pop();
            }
        }
    }

    /** ME's bellows has no block model, only its renderer's model: drawn faded the way that renderer places it. */
    private static void renderBellows(MinecraftClient client, MatrixStack matrices, VertexConsumerProvider consumers, BlockState state,
                                      double x, double y, double z) {
        if (bellows == null) {
            bellows = new BellowsModel(client.getLoadedEntityModels().getModelPart(EntityModelLayersME.BELLOWS));
        }
        SpriteIdentifier sprite = new SpriteIdentifier(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE, MiddleEarth.id("model/bellows/bellows_0"));
        VertexConsumer buffer = sprite.getVertexConsumer(client.getAtlasManager(), consumers, RenderLayers::entityTranslucent);
        matrices.push();
        matrices.translate(x + 0.5, y + 1.5, z + 0.5);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-state.get(Properties.HORIZONTAL_FACING).getPositiveHorizontalDegrees()));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(180));
        bellows.render(matrices, buffer, LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV,
            (int) (GHOST_ALPHA * 255) << 24 | 0xFFFFFF);
        matrices.pop();
    }

    /** Finds the ghost under the crosshair, nearer than any real block being looked at. */
    private static void look(MinecraftClient client) {
        looked = null;
        PlayerEntity player = client.player;
        ClientWorld world = client.world;
        if (ACTIVE.isEmpty() || player == null || world == null) {
            return;
        }
        Vec3d eye = player.getCameraPosVec(1.0F);
        double reach = player.getBlockInteractionRange();
        if (client.crosshairTarget instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            reach = Math.min(reach, hit.getPos().distanceTo(eye));
        }
        Vec3d end = eye.add(player.getRotationVec(1.0F).multiply(reach));
        double best = Double.MAX_VALUE;
        for (Ghost ghost : ghosts(world, eye)) {
            BlockHitResult hit = shape(world, ghost).raycast(eye, end, ghost.at);
            if (hit != null) {
                double d = hit.getPos().squaredDistanceTo(eye);
                if (d < best) {
                    best = d;
                    looked = ghost.wanted == null
                        ? Text.translatable("message." + MiddleEarth.MOD_ID + ".refinery.keep_clear")
                        : ghost.wanted.getBlock().getName();
                }
            }
        }
    }

    private static void hud(DrawContext context, RenderTickCounter tickCounter) {
        Text text = looked;
        MinecraftClient client = MinecraftClient.getInstance();
        if (text == null || client.options.hudHidden) {
            return;
        }
        context.drawCenteredTextWithShadow(client.textRenderer, text, context.getScaledWindowWidth() / 2,
            context.getScaledWindowHeight() / 2 + 12, 0xFFF0D090);
    }

    /** Passes vertices through with their alpha scaled down, for the see-through ghost blocks. */
    private record Faded(VertexConsumer inner) implements VertexConsumer {
        @Override
        public VertexConsumer vertex(float x, float y, float z) {
            inner.vertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int alpha) {
            inner.color(red, green, blue, (int) (alpha * GHOST_ALPHA));
            return this;
        }

        @Override
        public VertexConsumer color(int argb) {
            int alpha = (int) ((argb >>> 24) * GHOST_ALPHA);
            inner.color(alpha << 24 | argb & 0xFFFFFF);
            return this;
        }

        @Override
        public VertexConsumer texture(float u, float v) {
            inner.texture(u, v);
            return this;
        }

        @Override
        public VertexConsumer overlay(int u, int v) {
            inner.overlay(u, v);
            return this;
        }

        @Override
        public VertexConsumer light(int u, int v) {
            inner.light(u, v);
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            inner.normal(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer lineWidth(float width) {
            inner.lineWidth(width);
            return this;
        }
    }
}
