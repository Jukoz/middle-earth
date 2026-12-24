package net.sevenstars.middleearth.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.fluid.FlowableFluid;
import net.minecraft.fluid.WaterFluid;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.features.generation.chunkgen.map.GeneratedWater;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Natural water never makes new source blocks above the level the world filled it to, so water spilling down a
// river's step can't raise the reach below and flood out over its banks. Elsewhere water behaves as in vanilla.
@Mixin(FlowableFluid.class)
public abstract class RiverSourceMixin {
    @ModifyExpressionValue(method = "getUpdatedState", at = @At(value = "INVOKE", target = "Lnet/minecraft/fluid/FlowableFluid;isInfinite(Lnet/minecraft/server/world/ServerWorld;)Z"))
    private boolean middleearth$notAboveGeneratedWater(boolean infinite, @Local(argsOnly = true) ServerWorld world, @Local(argsOnly = true) BlockPos pos) {
        if (!infinite || !((Object) this instanceof WaterFluid) || !DimensionRegistryME.isInMiddleEarth(world)) return infinite;
        int level = GeneratedWater.levelAround(pos.getX(), pos.getZ());
        return level == Integer.MIN_VALUE || pos.getY() <= level;
    }
}
