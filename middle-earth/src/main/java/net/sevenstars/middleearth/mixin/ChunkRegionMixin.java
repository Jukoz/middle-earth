package net.sevenstars.middleearth.mixin;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ChunkRegion;
import net.sevenstars.middleearth.features.generation.chunkgen.StructureShield;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkRegion.class)
public class ChunkRegionMixin implements StructureShield.Holder {
    // set while this region's chunk is decorated, see StructureShield.around
    @Unique private StructureShield.State middleearth$shield;

    @Override
    public StructureShield.State middleearth$getShield() {
        return middleearth$shield;
    }

    @Override
    public void middleearth$setShield(StructureShield.State state) {
        middleearth$shield = state;
    }

    // setBlockState and the ores ask this before writing
    @Inject(method = "isValidForSetBlock", at = @At("HEAD"), cancellable = true)
    private void shieldStructures(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (StructureShield.blocks(middleearth$shield, pos)) {
            cir.setReturnValue(false);
        }
    }
}
