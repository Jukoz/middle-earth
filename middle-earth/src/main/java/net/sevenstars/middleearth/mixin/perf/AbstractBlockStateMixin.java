package net.sevenstars.middleearth.mixin.perf;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.block.AbstractBlock;
import net.minecraft.util.shape.VoxelShape;
import net.sevenstars.middleearth.perf.ShapeInterner;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// the culling shape and its six faces are shared too; faces of a shared shape come from that shape's own cache
@Mixin(AbstractBlock.AbstractBlockState.class)
public abstract class AbstractBlockStateMixin {
    @Shadow @Final private static VoxelShape[] EMPTY_CULLING_FACES;
    @Shadow @Final private static VoxelShape[] FULL_CULLING_FACES;
    @Shadow private VoxelShape[] cullingFaces;

    @ModifyExpressionValue(method = "initShapeCache", at = @At(value = "INVOKE", target = "Lnet/minecraft/block/Block;getCullingShape(Lnet/minecraft/block/BlockState;)Lnet/minecraft/util/shape/VoxelShape;"))
    private VoxelShape middleearth$sharedCulling(VoxelShape shape) {
        return ShapeInterner.intern(shape);
    }

    @Inject(method = "initShapeCache", at = @At("TAIL"))
    private void middleearth$sharedFaces(CallbackInfo ci) {
        if (cullingFaces != EMPTY_CULLING_FACES && cullingFaces != FULL_CULLING_FACES) cullingFaces = ShapeInterner.intern(cullingFaces);
    }
}
