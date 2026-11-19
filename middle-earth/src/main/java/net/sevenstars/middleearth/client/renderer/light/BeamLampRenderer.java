package net.sevenstars.middleearth.client.renderer.light;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.block.special.beamlamp.BeamLampBlock;
import net.sevenstars.middleearth.block.special.beamlamp.BeamLampBlockEntity;
import net.sevenstars.middleearth.light.BeamLights;
import org.jetbrains.annotations.Nullable;

/** A placed lamp's beam, from its lens to where it lands, while it is lit. The landing point is traced on update. */
@Environment(EnvType.CLIENT)
public class BeamLampRenderer implements BlockEntityRenderer<BeamLampBlockEntity, BeamLampRenderer.State> {
    public BeamLampRenderer(BlockEntityRendererFactory.Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(BeamLampBlockEntity lamp, State state, float tickProgress, Vec3d cameraPos,
                                  ModelCommandRenderer.@Nullable CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(lamp, state, tickProgress, cameraPos, crumblingOverlay);
        BlockState blockState = lamp.getCachedState();
        World world = lamp.getWorld();
        state.lit = world != null && blockState.getBlock() instanceof BeamLampBlock && blockState.get(BeamLampBlock.LIT);
        if (!state.lit) {
            return;
        }
        BeamLampBlock block = (BeamLampBlock) blockState.getBlock();
        Vec3d lens = BeamLampBlock.lens(lamp.getPos(), blockState);
        Vec3d direction = BeamLampBlock.direction(blockState);
        Vec3d end = BeamLights.beamEnd(world, lens.add(direction.multiply(0.3)), direction, block.kind().range());
        Vec3d origin = Vec3d.of(lamp.getPos());
        // From just inside the lens, so the light leaves the lamp itself rather than the air in front of it.
        state.from = lens.subtract(direction.multiply(1.5 / 16)).subtract(origin);
        state.to = end.subtract(origin);
        state.color = block.kind().color();
        state.fade = LampBeams.fadeLength(block.kind().range());
        LampBeams.notePlaced(lamp.getPos(), new LampBeams.Beam(lens, end, state.color), world.getTime());
    }

    @Override
    public void render(State state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        if (!state.lit) {
            return;
        }
        Vec3d from = state.from, to = state.to;
        int color = state.color;
        double fade = state.fade;
        queue.submitCustom(matrices, LampBeams.layer(), (entry, buffer) ->
            LampBeams.draw(entry.getPositionMatrix(), buffer, from, to, color, fade));
    }

    @Override
    public boolean rendersOutsideBoundingBox() {
        return true;
    }

    @Override
    public int getRenderDistance() {
        return 128;
    }

    public static class State extends BlockEntityRenderState {
        public boolean lit;
        public Vec3d from = Vec3d.ZERO;
        public Vec3d to = Vec3d.ZERO;
        public int color;
        public double fade;
    }
}
