package net.sevenstars.middleearth.features.cooking.brew.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.features.cooking.brew.SetDrinksBlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Draws each set-down vessel from its own item model at three-quarter size, centred in its quarter of the block and
 * turned a little by position so a row of tables doesn't look stamped.
 */
@Environment(EnvType.CLIENT)
public class SetDrinksRenderer implements BlockEntityRenderer<SetDrinksBlockEntity, SetDrinksRenderer.State> {
    private static final float SCALE = 0.75F;
    private final ItemModelManager itemModelManager;

    public SetDrinksRenderer(BlockEntityRendererFactory.Context context) {
        this.itemModelManager = context.itemModelManager();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(SetDrinksBlockEntity entity, State state, float tickProgress, Vec3d cameraPos,
                                  ModelCommandRenderer.@Nullable CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(entity, state, tickProgress, cameraPos, crumblingOverlay);
        for (int i = 0; i < 4; i++) {
            ItemStack stack = entity.get(i);
            if (stack.isEmpty()) state.items[i].clear();
            else itemModelManager.clearAndUpdate(state.items[i], stack, ItemDisplayContext.NONE, entity.getWorld(), null, i);
        }
    }

    @Override
    public void render(State state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        long seed = MathHelper.hashCode(state.pos.getX(), state.pos.getY(), state.pos.getZ());
        for (int i = 0; i < 4; i++) {
            if (state.items[i].isEmpty()) continue;
            matrices.push();
            matrices.translate(i % 2 == 0 ? 0.27 : 0.73, SCALE * 0.5, i < 2 ? 0.27 : 0.73);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(((seed >> (i * 5)) & 31) * 11.25F));
            matrices.scale(SCALE, SCALE, SCALE);
            state.items[i].render(matrices, queue, state.lightmapCoordinates, OverlayTexture.DEFAULT_UV, 0);
            matrices.pop();
        }
    }

    public static class State extends BlockEntityRenderState {
        public final ItemRenderState[] items = {new ItemRenderState(), new ItemRenderState(), new ItemRenderState(), new ItemRenderState()};
    }
}
