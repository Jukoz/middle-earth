package net.sevenstars.middleearth.entity.beasts.cave_troll.feature;

import net.minecraft.block.Blocks;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.util.math.MatrixStack;
import net.sevenstars.middleearth.entity.beasts.cave_troll.CaveTrollEntityModel;
import net.sevenstars.middleearth.entity.beasts.cave_troll.CaveTrollEntityRenderState;

// Vanilla's chest on the third rider's seat, or against the back without a saddle
public class CaveTrollChestFeatureRenderer extends FeatureRenderer<CaveTrollEntityRenderState, CaveTrollEntityModel> {
    private static final float SCALE = 0.75f;

    public CaveTrollChestFeatureRenderer(FeatureRendererContext<CaveTrollEntityRenderState, CaveTrollEntityModel> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, CaveTrollEntityRenderState state, float limbAngle, float limbDistance) {
        if(!state.hasChest) {
            return;
        }

        matrices.push();
        this.getContextModel().applyBodyTransform(matrices);
        // Pixels from body_no_limbs to the middle of the chest's underside
        if(state.saddle.isEmpty()) {
            // Back of "body" plus half the chest's depth
            translatePixels(matrices, 0.5f, -26.0f, 8.0f + 7.0f * SCALE);
        }
        else {
            // On the floor of "platform" in CaveTrollSaddleModel
            translatePixels(matrices, 13.5f, -38.0f, 16.0f);
        }
        // Entity models are upside down
        matrices.scale(-SCALE, -SCALE, SCALE);
        matrices.translate(-0.5f, 0.0f, -0.5f);
        queue.submitBlock(matrices, Blocks.CHEST.getDefaultState(), light, OverlayTexture.DEFAULT_UV, state.outlineColor);
        matrices.pop();
    }

    private static void translatePixels(MatrixStack matrices, float x, float y, float z) {
        matrices.translate(x / 16.0f, y / 16.0f, z / 16.0f);
    }
}
