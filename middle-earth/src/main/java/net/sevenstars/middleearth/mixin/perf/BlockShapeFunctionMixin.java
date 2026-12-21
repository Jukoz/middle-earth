package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.shape.VoxelShape;
import net.sevenstars.middleearth.perf.ShapeInterner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.function.Function;

// shape tables built per block (walls, fences, panes...) hand out shared shapes, so 945 walls keep one set, not 945
@Mixin(Block.class)
public abstract class BlockShapeFunctionMixin {
    @ModifyVariable(method = {
            "createShapeFunction(Ljava/util/function/Function;)Ljava/util/function/Function;",
            "createShapeFunction(Ljava/util/function/Function;[Lnet/minecraft/state/property/Property;)Ljava/util/function/Function;"
    }, at = @At("HEAD"), argsOnly = true)
    private Function<BlockState, VoxelShape> middleearth$sharedShapes(Function<BlockState, VoxelShape> shapes) {
        return state -> ShapeInterner.intern(shapes.apply(state));
    }
}
