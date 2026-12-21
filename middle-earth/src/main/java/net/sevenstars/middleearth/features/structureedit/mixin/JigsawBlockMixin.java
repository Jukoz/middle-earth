package net.sevenstars.middleearth.features.structureedit.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.block.JigsawBlock;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(JigsawBlock.class)
public abstract class JigsawBlockMixin {
    // Face the builder, like a piston. Vanilla faces it away from the clicked block
    @WrapOperation(method = "getPlacementState", at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemPlacementContext;getSide()Lnet/minecraft/util/math/Direction;"))
    private Direction middleEarth$faceTheBuilder(ItemPlacementContext ctx, Operation<Direction> original) {
        return ctx.getPlayer() != null && ctx.getPlayer().isCreativeLevelTwoOp() ? ctx.getPlayerLookDirection().getOpposite() : original.call(ctx);
    }
}
