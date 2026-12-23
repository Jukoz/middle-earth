package net.sevenstars.middleearth.features.structureedit.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.block.JigsawBlock;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(JigsawBlock.class)
public abstract class JigsawBlockMixin {
    // Every jigsaw placed by hand faces the player, like a piston. Vanilla faces it away from the clicked block
    @ModifyExpressionValue(method = "getPlacementState", at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemPlacementContext;getSide()Lnet/minecraft/util/math/Direction;"))
    private Direction middleEarth$faceTheBuilder(Direction side, ItemPlacementContext ctx) {
        return ctx.getPlayer() == null ? side : ctx.getPlayerLookDirection().getOpposite();
    }
}
