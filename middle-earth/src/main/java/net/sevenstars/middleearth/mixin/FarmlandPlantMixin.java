package net.sevenstars.middleearth.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.block.AttachedStemBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.PitcherCropBlock;
import net.minecraft.block.StemBlock;
import net.sevenstars.middleearth.utils.BlockTagsME;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// The vanilla farmland plants that aren't a CropBlock
@Mixin({StemBlock.class, AttachedStemBlock.class, PitcherCropBlock.class})
public class FarmlandPlantMixin {

    @ModifyReturnValue(method = "canPlantOnTop", at = @At("RETURN"))
    private boolean plantOnCustomFarmland(boolean original, BlockState floor) {
        return original || floor.isIn(BlockTagsME.FARMLANDS);
    }
}
