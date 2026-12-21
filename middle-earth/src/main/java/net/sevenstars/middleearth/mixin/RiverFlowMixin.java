package net.sevenstars.middleearth.mixin;

import net.minecraft.fluid.FlowableFluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.water.RiverFlow;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Middle-earth's rivers and shores move: their flow joins vanilla's, which drives both the flowing texture and the push.
@Mixin(FlowableFluid.class)
public abstract class RiverFlowMixin {
    @Inject(method = "getVelocity", at = @At("RETURN"), cancellable = true)
    private void middleEarth$riverFlow(BlockView view, BlockPos pos, FluidState state, CallbackInfoReturnable<Vec3d> cir) {
        if (!state.isIn(FluidTags.WATER) || RiverFlow.SKIP.get()) return;
        boolean middleEarth = view instanceof World world ? world.getRegistryKey() == DimensionRegistryME.ME_WORLD_KEY : RiverFlow.clientInMiddleEarth;
        if (!middleEarth) return;
        float[] flow = RiverFlow.at(pos.getX(), pos.getZ());
        if (flow == null) return;
        cir.setReturnValue(cir.getReturnValue().add(flow[0], 0, flow[1]));
    }
}
