package net.sevenstars.middleearth.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.block.FluidRenderer;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockRenderView;
import net.minecraft.world.BlockView;
import net.sevenstars.middleearth.client.settings.MeOptions;
import net.sevenstars.middleearth.features.water.RiverFlow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// With the River flow lever off, river water draws still again; the push on swimmers is untouched.
// At Full, sea water carries its distance to the shore in each vertex's alpha (below 1; terrain.fsh reads it back and
// draws the shore waves from it): 254/255 at the waterline, one step less per quarter block out.
@Mixin(FluidRenderer.class)
public abstract class FluidRendererFlowMixin {
    private static final ThreadLocal<int[]> middleEarth$section = new ThreadLocal<>();

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/fluid/FluidState;getVelocity(Lnet/minecraft/world/BlockView;Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/util/math/Vec3d;"))
    private Vec3d middleEarth$flowLever(FluidState state, BlockView view, BlockPos pos, Operation<Vec3d> original) {
        if (MeOptions.riverFlowLook() > 0) return original.call(state, view, pos);
        RiverFlow.SKIP.set(true);
        try {
            return original.call(state, view, pos);
        } finally {
            RiverFlow.SKIP.set(false);
        }
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void middleEarth$waveStart(BlockRenderView world, BlockPos pos, VertexConsumer consumer, BlockState block, FluidState fluid, CallbackInfo ci) {
        boolean waves = RiverFlow.clientInMiddleEarth && MeOptions.riverFlowLook() >= 2 && fluid.isIn(FluidTags.WATER) && RiverFlow.seaWater(pos.getX(), pos.getZ());
        middleEarth$section.set(waves ? new int[]{pos.getX() & ~15, pos.getZ() & ~15} : null);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void middleEarth$waveEnd(BlockRenderView world, BlockPos pos, VertexConsumer consumer, BlockState block, FluidState fluid, CallbackInfo ci) {
        middleEarth$section.remove();
    }

    @WrapOperation(method = "vertex", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/VertexConsumer;color(FFFF)Lnet/minecraft/client/render/VertexConsumer;"))
    private VertexConsumer middleEarth$shoreDistance(VertexConsumer consumer, float r, float g, float b, float a, Operation<VertexConsumer> original,
                                                     @Local(argsOnly = true, ordinal = 0) float x, @Local(argsOnly = true, ordinal = 2) float z) {
        int[] section = middleEarth$section.get();
        if (section != null) {
            float d = Math.min(RiverFlow.WAVE_REACH, RiverFlow.shoreField(section[0] + x, section[1] + z));
            a = (254 - Math.round(d * 4)) / 255f;
        }
        return original.call(consumer, r, g, b, a);
    }
}
