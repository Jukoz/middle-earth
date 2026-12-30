package net.sevenstars.middleearth.mixin;

import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ChunkRegion;
import net.sevenstars.middleearth.world.chunkgen.ShieldedRegion;
import net.sevenstars.middleearth.world.chunkgen.StructureShield;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(ChunkRegion.class)
public class ChunkRegionMixin implements ShieldedRegion {
    @Unique
    private List<StructureShield.Piece> pieces = List.of();
    @Unique
    private List<BlockBox> shielded = List.of();

    @Override
    public void middleEarth$setPieces(List<StructureShield.Piece> pieces) {
        this.pieces = pieces;
    }

    @Override
    public List<StructureShield.Piece> middleEarth$getPieces() {
        return pieces;
    }

    @Override
    public void middleEarth$setShielded(List<BlockBox> boxes) {
        this.shielded = boxes;
    }

    // setBlockState and the ores ask this before writing
    @Inject(method = "isValidForSetBlock", at = @At("HEAD"), cancellable = true)
    private void shieldStructures(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        for (BlockBox box : shielded) {
            if (box.contains(pos)) {
                cir.setReturnValue(false);
                return;
            }
        }
    }
}
