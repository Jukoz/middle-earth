package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.block.Block;
import net.minecraft.util.function.BooleanBiFunction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.sevenstars.middleearth.perf.FaceCullCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

// Vanilla's per-thread face-cull memo holds 256 shape pairs, far fewer than Middle-earth's blocks produce, so meshing
// kept recomputing (and allocating for) the same shape comparisons. Misses now fall through to a larger memo first.
@Mixin(Block.class)
public abstract class FaceCullCacheMixin {
    @WrapOperation(method = "shouldDrawSide", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/shape/VoxelShapes;matchesAnywhere(Lnet/minecraft/util/shape/VoxelShape;Lnet/minecraft/util/shape/VoxelShape;Lnet/minecraft/util/function/BooleanBiFunction;)Z"))
    private static boolean middleearth$memoMatch(VoxelShape own, VoxelShape neighbour, BooleanBiFunction function, Operation<Boolean> original) {
        return FaceCullCache.matches(own, neighbour, function);
    }
}
