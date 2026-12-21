package net.sevenstars.middleearth.features.cooking.bowl;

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
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.features.cooking.block.plate.PlateFoodModels;
import org.jetbrains.annotations.Nullable;

/**
 * Draws a set-down bowl with the plates' 3D bowl models. A dish with no bowl model of its own (another mod's soup)
 * is drawn as the empty bowl with the dish's sprite lying small in it.
 */
@Environment(EnvType.CLIENT)
public class SetBowlRenderer implements BlockEntityRenderer<SetBowlBlockEntity, SetBowlRenderer.State> {
    private final ItemModelManager models;

    public SetBowlRenderer(BlockEntityRendererFactory.Context context) {
        this.models = context.itemModelManager();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(SetBowlBlockEntity entity, State state, float tickProgress, Vec3d cameraPos,
                                  ModelCommandRenderer.@Nullable CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(entity, state, tickProgress, cameraPos, crumblingOverlay);
        state.yaw = entity.getCachedState().get(SetBowlBlock.FACING).getPositiveHorizontalDegrees();
        state.bowl.clear();
        state.food.clear();
        ItemStack stack = entity.getStack();
        if (stack.isEmpty()) return;

        Identifier own = stack.get(DataComponentTypes.ITEM_MODEL);
        Identifier bowlModel = PlateFoodModels.getPlateIdentifier(own);
        ItemStack shown = stack.copy();
        if (bowlModel != own) {
            shown.set(DataComponentTypes.ITEM_MODEL, bowlModel);
        } else {
            shown = new ItemStack(Items.BOWL);
            shown.set(DataComponentTypes.ITEM_MODEL, PlateFoodModels.getPlateIdentifier(Items.BOWL.getDefaultStack().get(DataComponentTypes.ITEM_MODEL)));
            models.clearAndUpdate(state.food, stack, ItemDisplayContext.FIXED, entity.getWorld(), null, 1);
        }
        models.clearAndUpdate(state.bowl, shown, ItemDisplayContext.FIXED, entity.getWorld(), null, 0);
    }

    @Override
    public void render(State state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        if (state.bowl.isEmpty()) return;
        matrices.push();
        matrices.translate(0.5F, 0.5F, 0.5F);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-state.yaw));
        state.bowl.render(matrices, queue, state.lightmapCoordinates, OverlayTexture.DEFAULT_UV, 0);
        if (!state.food.isEmpty()) {
            // lying flat just under the rim
            matrices.translate(0F, 2.2F / 16 - 0.5F, 0F);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90));
            matrices.scale(0.35F, 0.35F, 0.35F);
            state.food.render(matrices, queue, state.lightmapCoordinates, OverlayTexture.DEFAULT_UV, 0);
        }
        matrices.pop();
    }

    public static class State extends BlockEntityRenderState {
        public final ItemRenderState bowl = new ItemRenderState();
        public final ItemRenderState food = new ItemRenderState();
        public float yaw;
    }
}
