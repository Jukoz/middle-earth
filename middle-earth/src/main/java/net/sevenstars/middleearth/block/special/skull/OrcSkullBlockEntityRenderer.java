package net.sevenstars.middleearth.block.special.skull;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockState;
import net.minecraft.block.SkullBlock;
import net.minecraft.client.model.*;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationPropertyHelper;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.entity.EntityModelLayersME;
import org.jetbrains.annotations.Nullable;

// a goblin skull: one 7-pixel cranium, smaller than a man's, round sockets and small pointed teeth
@Environment(EnvType.CLIENT)
public class OrcSkullBlockEntityRenderer implements BlockEntityRenderer<OrcSkullBlockEntity, OldSkullBlockEntityRenderer.State> {
    private static final RenderLayer RENDER_LAYER = RenderLayers.entityCutout(Identifier.of(MiddleEarth.MOD_ID, "textures/model/orc_skull.png"));
    private final ModelPart skull;

    // the goblin skull is 7 pixels to a man's 8
    private static final float GOBLIN_HELM_SCALE = 7F / 8F;
    private final net.sevenstars.middleearth.client.renderer.remains.RemainsGearRenderer gear;

    public OrcSkullBlockEntityRenderer(BlockEntityRendererFactory.Context ctx) {
        this.skull = ctx.getLayerModelPart(EntityModelLayersME.ORC_SKULL).getChild("skull");
        this.gear = new net.sevenstars.middleearth.client.renderer.remains.RemainsGearRenderer(ctx);
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData modelData = new ModelData();
        modelData.getRoot().addChild("skull", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-11.5F, -7.0F, 4.5F, 7.0F, 7.0F, 7.0F), ModelTransform.origin(8.0F, 24.0F, -8.0F));
        return TexturedModelData.of(modelData, 64, 64);
    }

    @Override
    public OldSkullBlockEntityRenderer.State createRenderState() {
        return new OldSkullBlockEntityRenderer.State();
    }

    @Override
    public void updateRenderState(OrcSkullBlockEntity entity, OldSkullBlockEntityRenderer.State state, float tickProgress, Vec3d cameraPos,
                                  ModelCommandRenderer.@Nullable CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(entity, state, tickProgress, cameraPos, crumblingOverlay);
        BlockState blockState = entity.getCachedState();
        state.facing = null;
        state.yaw = RotationPropertyHelper.toDegrees(blockState.get(SkullBlock.ROTATION));
        gear.update(entity, state.gear, entity.getWorld(), (int) net.minecraft.util.math.MathHelper.hashCode(entity.getPos()));
    }

    @Override
    public void render(OldSkullBlockEntityRenderer.State state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        OldSkullBlockEntityRenderer.renderSkull(state.facing, state.yaw, matrices, queue, state.lightmapCoordinates, skull, RENDER_LAYER);
        OldSkullBlockEntityRenderer.renderHelm(gear, state, matrices, queue, GOBLIN_HELM_SCALE);
    }
}
