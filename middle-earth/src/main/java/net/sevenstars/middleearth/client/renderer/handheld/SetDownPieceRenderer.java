package net.sevenstars.middleearth.client.renderer.handheld;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.util.math.RotationAxis;
import net.sevenstars.middleearth.item.items.rings.SetDownPieceEntity;

/** A set-down piece lying flat on the ground, turned the way it was dropped, with no spin or bob. */
@Environment(EnvType.CLIENT)
public class SetDownPieceRenderer extends EntityRenderer<SetDownPieceEntity, SetDownPieceRenderer.State> {
    private final ItemModelManager itemModelManager;

    public SetDownPieceRenderer(EntityRendererFactory.Context context) {
        super(context);
        this.itemModelManager = context.getItemModelManager();
        this.shadowRadius = 0.1F;
    }

    public static class State extends EntityRenderState {
        public final ItemRenderState item = new ItemRenderState();
        public float yaw;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(SetDownPieceEntity entity, State state, float tickProgress) {
        super.updateRenderState(entity, state, tickProgress);
        itemModelManager.updateForNonLivingEntity(state.item, entity.getPiece(), ItemDisplayContext.GROUND, entity);
        state.yaw = entity.getYaw();
    }

    @Override
    public void render(State state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        if (!state.item.isEmpty()) {
            matrices.push();
            matrices.translate(0, 0.02, 0);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-state.yaw));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90));
            state.item.render(matrices, queue, state.light, OverlayTexture.DEFAULT_UV, state.outlineColor);
            matrices.pop();
        }
        super.render(state, matrices, queue, cameraState);
    }
}
