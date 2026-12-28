package net.sevenstars.middleearth.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.block.BlockState;
import net.minecraft.block.FarmlandBlock;
import net.sevenstars.middleearth.block.special.dirts.TurnsToSoil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FarmlandBlock.class)
public class FarmlandBlockMixin {

    // Drying out, trampling and a block on top all end here
    @ModifyExpressionValue(method = "setToDirt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/block/Block;getDefaultState()Lnet/minecraft/block/BlockState;"))
    private static BlockState turnToOwnSoil(BlockState dirt, @Local(argsOnly = true) BlockState state) {
        return state.getBlock() instanceof TurnsToSoil block ? block.getSoil().getDefaultState() : dirt;
    }
}
