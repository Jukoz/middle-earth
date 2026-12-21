package net.sevenstars.middleearth.mixin.trees.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.sevenstars.middleearth.client.trees.LeafDetail;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Further out, a leaf face touching other leaves is dropped (see LeafDetail for the fade).
// A return-value hook, not a cancellable inject: this runs per leaf face and must not allocate.
@Mixin(LeavesBlock.class)
public abstract class LeafFaceMixin {
    @ModifyReturnValue(method = "isSideInvisible", at = @At("RETURN"))
    private boolean middleearth$hideInnerLeafFaces(boolean invisible, @Local(argsOnly = true, ordinal = 1) BlockState stateFrom) {
        if (invisible || !(stateFrom.getBlock() instanceof LeavesBlock)) return invisible;
        LeafDetail.Build build = LeafDetail.current();
        return build != null && LeafDetail.hidesInnerFaces(build, build.block());
    }
}
