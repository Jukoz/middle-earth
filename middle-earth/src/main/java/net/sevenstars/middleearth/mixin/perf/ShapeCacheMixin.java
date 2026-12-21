package net.sevenstars.middleearth.mixin.perf;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.util.shape.VoxelShape;
import net.sevenstars.middleearth.perf.ShapeInterner;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// each block state's shape cache keeps a shared collision shape and a shared solid-sides array
@Mixin(targets = "net.minecraft.block.AbstractBlock$AbstractBlockState$ShapeCache")
public abstract class ShapeCacheMixin {
    @Shadow @Final @Mutable private boolean[] solidSides;

    @ModifyExpressionValue(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/block/Block;getCollisionShape(Lnet/minecraft/block/BlockState;Lnet/minecraft/world/BlockView;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/ShapeContext;)Lnet/minecraft/util/shape/VoxelShape;"))
    private VoxelShape middleearth$sharedCollision(VoxelShape shape) {
        return ShapeInterner.intern(shape);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void middleearth$sharedSides(CallbackInfo ci) {
        solidSides = ShapeInterner.intern(solidSides);
    }
}
