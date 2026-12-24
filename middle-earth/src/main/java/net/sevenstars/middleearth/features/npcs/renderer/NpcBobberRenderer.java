package net.sevenstars.middleearth.features.npcs.renderer;

import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.FishingBobberEntityRenderer;
import net.minecraft.client.render.entity.state.FishingBobberEntityState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.features.npcs.NpcBobberEntity;
import net.sevenstars.middleearth.features.npcs.NpcEntity;

// Vanilla draws the bobber and the line, this only says where the rod is
public class NpcBobberRenderer extends EntityRenderer<NpcBobberEntity, FishingBobberEntityState> {
    private final FishingBobberEntityRenderer vanilla;

    public NpcBobberRenderer(EntityRendererFactory.Context context) {
        super(context);
        vanilla = new FishingBobberEntityRenderer(context);
    }

    @Override
    public FishingBobberEntityState createRenderState() {
        return new FishingBobberEntityState();
    }

    // The line reaches out of the bobber's own box
    @Override
    protected boolean canBeCulled(NpcBobberEntity bobber) {
        return false;
    }

    @Override
    public void updateRenderState(NpcBobberEntity bobber, FishingBobberEntityState state, float tickProgress) {
        super.updateRenderState(bobber, state, tickProgress);
        state.pos = bobber.getOwner() instanceof NpcEntity npc ? rod(npc, tickProgress).subtract(bobber.getLerpedPos(tickProgress).add(0, 0.25, 0)) : Vec3d.ZERO;
    }

    // As vanilla's for a player seen from outside
    private static Vec3d rod(NpcEntity npc, float tickProgress) {
        float yaw = MathHelper.lerpAngleDegrees(tickProgress, npc.lastBodyYaw, npc.bodyYaw) * MathHelper.RADIANS_PER_DEGREE;
        double sin = MathHelper.sin(yaw), cos = MathHelper.cos(yaw), scale = npc.getScale();
        double side = (npc.getMainArm() == Arm.RIGHT ? 0.35 : -0.35) * scale, ahead = 0.8 * scale;
        return npc.getCameraPosVec(tickProgress).add(-cos * side - sin * ahead, -0.45 * scale, -sin * side + cos * ahead);
    }

    @Override
    public void render(FishingBobberEntityState state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState camera) {
        vanilla.render(state, matrices, queue, camera);
    }
}
