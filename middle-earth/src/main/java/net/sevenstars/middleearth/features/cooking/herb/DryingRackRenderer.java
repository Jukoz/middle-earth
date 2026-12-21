package net.sevenstars.middleearth.features.cooking.herb;

import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The bunches on a drying rack, hung stems-up from the pole: each is the herb's sprite at its drying stage, turned so
 * the stem end (sprite pixel 3,14) sits just inside the underside of the pole. Neighbours hang in two planes 0.8 px apart.
 */
public class DryingRackRenderer implements BlockEntityRenderer<DryingRackBlockEntity, DryingRackRenderer.State> {
    private static final float STEM_X = (3 + 0.5F) / 16 - 0.5F, STEM_Y = 0.5F - (14 + 0.5F) / 16;
    private static final float TURN = 90F - (float) Math.toDegrees(Math.atan2(STEM_Y, STEM_X));
    private static final float SCALE = 0.29F, POLE_UNDERSIDE = 12.25F / 16;
    private final ItemModelManager itemModelManager;

    public DryingRackRenderer(BlockEntityRendererFactory.Context context) {
        itemModelManager = context.itemModelManager();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(DryingRackBlockEntity rack, State state, float tickProgress, Vec3d cameraPos,
                                  ModelCommandRenderer.@Nullable CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(rack, state, tickProgress, cameraPos, crumblingOverlay);
        World world = rack.getWorld();
        state.light = world == null ? 0xF000F0 : WorldRenderer.getLightmapCoordinates(world, rack.getPos());
        state.yaw = switch (rack.getCachedState().get(DryingRackBlock.FACING)) {
            case EAST -> 90;
            case SOUTH -> 180;
            case WEST -> 270;
            default -> 0;
        };
        state.hanging = rack.getCachedState().get(DryingRackBlock.HANGING);
        for (int i = 0; i < DryingRackBlockEntity.SLOTS; i++) {
            ItemStack bunch = rack.bunch(i);
            String look = bunch.isEmpty() ? null : Drying.look(bunch.getItem());
            ItemStack shown = ItemStack.EMPTY;
            if (look != null) {
                String stage = Drying.driedStage(bunch.getItem());
                shown = new ItemStack(HerbItems.HUNG_HERB_DISPLAY);
                shown.set(DataComponentTypes.CUSTOM_MODEL_DATA, new CustomModelDataComponent(List.of(), List.of(),
                        List.of(look, stage != null ? stage : String.valueOf(rack.stage(i))), List.of()));
            }
            itemModelManager.clearAndUpdate(state.bunches[i], shown, ItemDisplayContext.FIXED, world, null, (int) rack.getPos().asLong() + i);
        }
    }

    @Override
    public void render(State state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        float pole = state.hanging ? 8F / 16 : 12F / 16;
        matrices.push();
        // turn with the block (the model is drawn facing north)
        matrices.translate(0.5, 0, 0.5);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-state.yaw));
        matrices.translate(-0.5, 0, -0.5);
        for (int i = 0; i < DryingRackBlockEntity.SLOTS; i++) {
            if (state.bunches[i].isEmpty()) continue;
            matrices.push();
            matrices.translate(DryingRackBlockEntity.slotX(i), POLE_UNDERSIDE, pole + (i % 2 == 0 ? -0.4F : 0.4F) / 16);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(TURN));
            matrices.scale(SCALE, SCALE, SCALE);
            matrices.translate(-STEM_X, -STEM_Y, 0);
            state.bunches[i].render(matrices, queue, state.light, OverlayTexture.DEFAULT_UV, 0);
            matrices.pop();
        }
        matrices.pop();
    }

    public static class State extends BlockEntityRenderState {
        final ItemRenderState[] bunches = {new ItemRenderState(), new ItemRenderState(), new ItemRenderState(), new ItemRenderState()};
        float yaw;
        boolean hanging;
        int light;
    }
}
