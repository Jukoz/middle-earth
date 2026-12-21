package net.sevenstars.middleearth.client.renderer.remains;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.block.special.SkeletonBlock;
import net.sevenstars.middleearth.block.special.remains.RemainsBlockEntity;
import org.jetbrains.annotations.Nullable;

// the gear on skeleton blocks, placed by the pose's anchors (RemainsAnchors); the bones are the block model
@Environment(EnvType.CLIENT)
public class SkeletonRemainsRenderer implements BlockEntityRenderer<RemainsBlockEntity, SkeletonRemainsRenderer.State> {
    private final RemainsGearRenderer gear;

    public SkeletonRemainsRenderer(BlockEntityRendererFactory.Context ctx) {
        this.gear = new RemainsGearRenderer(ctx);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(RemainsBlockEntity entity, State state, float tickProgress, Vec3d cameraPos,
                                  ModelCommandRenderer.@Nullable CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(entity, state, tickProgress, cameraPos, crumblingOverlay);
        BlockState blockState = entity.getCachedState();
        if (!(blockState.getBlock() instanceof SkeletonBlock)) {
            state.block = Blocks.AIR;
            return;
        }
        state.block = blockState.getBlock();
        state.pose = blockState.get(SkeletonBlock.POSE);
        state.facing = blockState.get(SkeletonBlock.HORIZONTAL_FACING);
        gear.update(entity, state.gear, entity.getWorld(), (int) MathHelper.hashCode(entity.getPos()));
    }

    @Override
    public void render(State state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        RemainsAnchors.Pose pose = RemainsAnchors.get(state.block, state.pose);
        if (pose == null) return;
        int light = state.lightmapCoordinates;
        matrices.push();
        // the blockstate turns the north-facing model clockwise seen from above
        matrices.translate(0.5F, 0F, 0.5F);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180F - state.facing.getPositiveHorizontalDegrees()));
        matrices.translate(-0.5F, 0F, -0.5F);
        for (int i = 0; i < Math.min(pose.heads().size(), RemainsBlockEntity.MAX_HELMS); i++) {
            if (!state.gear.has(i)) continue;
            matrices.push();
            pose.heads().get(i).apply(matrices);
            gear.helm(matrices, queue, light, state.gear, i);
            matrices.pop();
        }
        if (pose.chest() != null && state.gear.has(RemainsBlockEntity.CHEST)) {
            matrices.push();
            pose.chest().anchor().apply(matrices);
            gear.chest(matrices, queue, light, state.gear, pose.chest());
            matrices.pop();
        }
        for (int i = 0; i < Math.min(pose.props().size(), 2); i++) {
            gear.prop(matrices, queue, light, state.gear, RemainsBlockEntity.FIRST_PROP + i, pose.props().get(i));
        }
        matrices.pop();
    }

    public static class State extends BlockEntityRenderState {
        final RemainsGearRenderer.Gear gear = new RemainsGearRenderer.Gear();
        Block block = Blocks.AIR;
        int pose = 1;
        Direction facing = Direction.NORTH;
    }
}
