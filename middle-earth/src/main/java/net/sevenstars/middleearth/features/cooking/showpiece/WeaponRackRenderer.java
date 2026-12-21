package net.sevenstars.middleearth.features.cooking.showpiece;

import net.minecraft.block.HorizontalFacingBlock;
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
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * Racked weapons stand point-up: a held-item sprite runs corner to corner, so it is turned 45 degrees (against the fixed display's half turn) and its lower
 * corner set on the rack's base, half way through the rack's depth.
 */
public class WeaponRackRenderer implements BlockEntityRenderer<WeaponRackBlockEntity, WeaponRackRenderer.State> {
    private static final float HALF_DIAGONAL = (float) Math.sqrt(0.5);
    private final ItemModelManager itemModelManager;

    public WeaponRackRenderer(BlockEntityRendererFactory.Context context) {
        itemModelManager = context.itemModelManager();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(WeaponRackBlockEntity rack, State state, float tickProgress, Vec3d cameraPos,
                                  ModelCommandRenderer.@Nullable CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(rack, state, tickProgress, cameraPos, crumblingOverlay);
        World world = rack.getWorld();
        state.light = world == null ? 0xF000F0 : WorldRenderer.getLightmapCoordinates(world, rack.getPos());
        state.yaw = switch (rack.getCachedState().get(HorizontalFacingBlock.FACING)) {
            case EAST -> 90;
            case SOUTH -> 180;
            case WEST -> 270;
            default -> 0;
        };
        WeaponRackBlock block = rack.getCachedState().getBlock() instanceof WeaponRackBlock b ? b : null;
        state.slots = block == null ? new float[0] : block.slots();
        state.scale = block == null ? 1 : block.weaponScale();
        if (state.weapons.length != rack.size()) {
            state.weapons = new ItemRenderState[rack.size()];
            for (int i = 0; i < state.weapons.length; i++) state.weapons[i] = new ItemRenderState();
        }
        for (int i = 0; i < rack.size(); i++)
            itemModelManager.clearAndUpdate(state.weapons[i], rack.weapon(i), ItemDisplayContext.FIXED, world, null, (int) rack.getPos().asLong() + i);
    }

    // weapons on the long rack reach past the core block
    @Override
    public boolean rendersOutsideBoundingBox() {
        return true;
    }

    @Override
    public void render(State state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        matrices.push();
        // turn with the block (the model is drawn facing north)
        matrices.translate(0.5, 0, 0.5);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-state.yaw));
        matrices.translate(-0.5, 0, -0.5);
        for (int i = 0; i < state.weapons.length && i < state.slots.length; i++) {
            if (state.weapons[i].isEmpty()) continue;
            matrices.push();
            matrices.translate(state.slots[i] / 16, 1F / 16 + HALF_DIAGONAL * state.scale, 0.5);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-45));
            matrices.scale(state.scale, state.scale, state.scale);
            state.weapons[i].render(matrices, queue, state.light, OverlayTexture.DEFAULT_UV, 0);
            matrices.pop();
        }
        matrices.pop();
    }

    public static class State extends BlockEntityRenderState {
        ItemRenderState[] weapons = new ItemRenderState[0];
        float[] slots = new float[0];
        float yaw, scale = 1;
        int light;
    }
}
