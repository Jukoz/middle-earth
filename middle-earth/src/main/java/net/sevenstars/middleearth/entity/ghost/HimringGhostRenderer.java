package net.sevenstars.middleearth.entity.ghost;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;

// The ghost on the player body, see-through and glowing faintly whatever the light; fainter still while it only
// drifts about its spot
@Environment(EnvType.CLIENT)
public class HimringGhostRenderer extends BipedEntityRenderer<HimringGhostEntity, HimringGhostRenderState, BipedEntityModel<HimringGhostRenderState>> {
    private static final Identifier ROUSED = MiddleEarth.id("textures/entities/himring_ghost/ghost.png");
    private static final Identifier FADED = MiddleEarth.id("textures/entities/himring_ghost/ghost_faded.png");
    private static final float SCALE = 1.05f;

    public HimringGhostRenderer(EntityRendererFactory.Context context) {
        super(context, new BipedEntityModel<>(context.getPart(EntityModelLayers.PLAYER)), 0.0f);
    }

    @Override
    public HimringGhostRenderState createRenderState() {
        return new HimringGhostRenderState();
    }

    @Override
    public void updateRenderState(HimringGhostEntity ghost, HimringGhostRenderState state, float tickProgress) {
        super.updateRenderState(ghost, state, tickProgress);
        state.roused = ghost.isRoused();
    }

    @Override
    public Identifier getTexture(HimringGhostRenderState state) {
        return state.roused ? ROUSED : FADED;
    }

    @Override
    protected RenderLayer getRenderLayer(HimringGhostRenderState state, boolean showBody, boolean translucent, boolean showOutline) {
        return RenderLayers.entityTranslucentEmissive(getTexture(state));
    }

    @Override
    protected void scale(HimringGhostRenderState state, MatrixStack matrices) {
        matrices.scale(SCALE, SCALE, SCALE);
    }
}
