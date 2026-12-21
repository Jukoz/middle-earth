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
import net.sevenstars.middleearth.features.smithing.client.TongsGrip;
import net.sevenstars.middleearth.item.items.rings.SetDownPieceEntity;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * A set-down piece lying flat on the ground face up, turned the way it was dropped, with no spin or bob. It is laid
 * centred on the entity, and casts a shadow SHADOW times as wide as its pixels' spread about that middle.
 */
@Environment(EnvType.CLIENT)
public class SetDownPieceRenderer extends EntityRenderer<SetDownPieceEntity, SetDownPieceRenderer.State> {
    private final ItemModelManager itemModelManager;

    public SetDownPieceRenderer(EntityRendererFactory.Context context) {
        super(context);
        this.itemModelManager = context.getItemModelManager();
    }

    private static final float SHADOW = 1.3F;

    public static class State extends EntityRenderState {
        public final ItemRenderState item = new ItemRenderState();
        public float yaw, shadow;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(SetDownPieceEntity entity, State state, float tickProgress) {
        itemModelManager.updateForNonLivingEntity(state.item, entity.getPiece(), ItemDisplayContext.GROUND, entity);
        state.yaw = entity.getYaw();
        state.shadow = SHADOW * TongsGrip.spread(state.item);
        super.updateRenderState(entity, state, tickProgress);
    }

    @Override
    protected float getShadowRadius(State state) {
        return state.shadow;
    }

    /** Where the piece's render state is drawn from the entity: flat, face up, turned by yaw, its centroid on the entity. */
    public static Matrix4f laid(float yaw, ItemRenderState item) {
        Vector3f middle = TongsGrip.centroid(item);
        return new Matrix4f().translate(0F, 0.02F, 0F).rotateY((float) Math.toRadians(-yaw)).rotateX((float) Math.toRadians(-90))
            .translate(-middle.x, -middle.y, -middle.z);
    }

    @Override
    public void render(State state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        if (!state.item.isEmpty()) {
            matrices.push();
            matrices.multiplyPositionMatrix(laid(state.yaw, state.item));
            state.item.render(matrices, queue, state.light, OverlayTexture.DEFAULT_UV, state.outlineColor);
            matrices.pop();
        }
        super.render(state, matrices, queue, cameraState);
    }
}
