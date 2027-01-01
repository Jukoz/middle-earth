package net.sevenstars.middleearth.entity.projectile.boulder;

import net.minecraft.block.Blocks;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.state.FallingBlockEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;

public class BoulderEntityRenderer extends EntityRenderer<BoulderEntity, FallingBlockEntityRenderState> {
    public BoulderEntityRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.5F;
    }

    @Override
    public void render(FallingBlockEntityRenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        matrices.push();
        matrices.translate(-0.5, 0.0, -0.5);
        queue.submitMovingBlock(matrices, state.movingBlockRenderState);
        matrices.pop();
        super.render(state, matrices, queue, cameraState);
    }

    @Override
    public FallingBlockEntityRenderState createRenderState() {
        return new FallingBlockEntityRenderState();
    }

    @Override
    public void updateRenderState(BoulderEntity boulder, FallingBlockEntityRenderState state, float tickProgress) {
        super.updateRenderState(boulder, state, tickProgress);
        BlockPos pos = BlockPos.ofFloored(boulder.getX(), boulder.getBoundingBox().maxY, boulder.getZ());
        // Fixed, as the texture's random rotation depends on it
        state.movingBlockRenderState.fallingBlockPos = BlockPos.ORIGIN;
        state.movingBlockRenderState.entityBlockPos = pos;
        state.movingBlockRenderState.blockState = Blocks.STONE.getDefaultState();
        state.movingBlockRenderState.biome = boulder.getEntityWorld().getBiome(pos);
        state.movingBlockRenderState.world = boulder.getEntityWorld();
    }
}
