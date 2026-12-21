package net.sevenstars.middleearth.features.cooking.spit;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.ColorHelper;
import java.util.List;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.cooking.CookingBlocks;
import org.jetbrains.annotations.Nullable;

/**
 * The spit's rod and crank, and the roast skewered on it, turning about the rod only while someone cranks it. The roast
 * is its 3D model for the roast and carving stage: raw for the first third of its roasting, seared for the next, then
 * cooked, darkened as far as it charred; a roast without one shows its item. Its angle is kept frame to frame on the
 * block entity.
 */
public class RoastingSpitRenderer implements BlockEntityRenderer<RoastingSpitBlockEntity, RoastingSpitRenderer.State> {
    // rod axis in model pixels (x, y); the roast hangs midway along the two blocks
    private static final float AXIS_X = 8 / 16F, AXIS_Y = 16 / 16F, ROAST_Z = 1F;
    private final ItemModelManager itemModelManager;

    public RoastingSpitRenderer(BlockEntityRendererFactory.Context context) {
        itemModelManager = context.itemModelManager();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(RoastingSpitBlockEntity spit, State state, float tickProgress, Vec3d cameraPos,
                                  ModelCommandRenderer.@Nullable CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(spit, state, tickProgress, cameraPos, crumblingOverlay);
        World world = spit.getWorld();
        state.light = world == null ? 0xF000F0 : WorldRenderer.getLightmapCoordinates(world, spit.getPos().up());
        state.yaw = switch (spit.getCachedState().get(RoastingSpitBlock.FACING)) {
            case EAST -> 90;
            case SOUTH -> 180;
            case WEST -> 270;
            default -> 0;
        };
        double now = world == null ? 0 : world.getTime() + tickProgress;
        // the crank turns the rod whenever it is held, lit or cold, with or without a roast
        float speed = spit.cranked() ? 14F : 0F;
        if (spit.lastFrame >= 0) spit.angle = (float) ((spit.angle + (now - spit.lastFrame) * speed) % 360);
        spit.lastFrame = now;
        state.angle = spit.angle;
        ItemStack shown = spit.roast();
        if (!spit.model().isEmpty() && !shown.isEmpty()) {
            // char darkens it
            float dark = 1 - 0.55F * spit.charred();
            int tint = ColorHelper.fromFloats(1F, dark, dark, dark);
            float progress = spit.progress();
            String stage = spit.done() ? String.valueOf(spit.stage()) : progress < 1 / 3F ? "raw" : progress < 2 / 3F ? "seared" : "0";
            shown = new ItemStack(net.sevenstars.middleearth.features.cooking.CookingItems.SPIT_ROAST_DISPLAY);
            shown.set(DataComponentTypes.CUSTOM_MODEL_DATA, new CustomModelDataComponent(List.of(), List.of(),
                List.of(spit.model(), stage), List.of(tint)));
        }
        itemModelManager.clearAndUpdate(state.roast, shown, ItemDisplayContext.FIXED, world, null, (int) spit.getPos().asLong());
    }

    @Override
    public void render(State state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        matrices.push();
        // turn with the block (the model is drawn for a spit facing north)
        matrices.translate(0.5, 0, 0.5);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-state.yaw));
        matrices.translate(-0.5, 0, -0.5);
        matrices.translate(AXIS_X, AXIS_Y, 0);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(state.angle));
        matrices.push();
        matrices.translate(-AXIS_X, -AXIS_Y, 0);
        queue.submitBlockStateModel(matrices, RenderLayers.entityCutoutNoCull(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE),
            MinecraftClient.getInstance().getBlockRenderManager().getModel(CookingBlocks.ROASTING_SPIT_ROD.getDefaultState()),
            1F, 1F, 1F, state.light, OverlayTexture.DEFAULT_UV, 0);
        matrices.pop();
        if (!state.roast.isEmpty()) {
            matrices.translate(0, 0, ROAST_Z);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90));
            matrices.scale(0.9F, 0.9F, 0.9F);
            state.roast.render(matrices, queue, state.light, OverlayTexture.DEFAULT_UV, 0);
        }
        matrices.pop();
    }

    @Override
    public boolean rendersOutsideBoundingBox() {
        return true;
    }

    public static class State extends BlockEntityRenderState {
        final ItemRenderState roast = new ItemRenderState();
        float yaw, angle;
        int light;
    }
}
