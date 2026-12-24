package net.sevenstars.middleearth.mixin.perf;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.util.math.Direction;
import net.sevenstars.middleearth.client.render.LeafDepth;
import net.sevenstars.middleearth.client.trees.LeafDetail;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// A leaf face against another leaf is left out when both leaves are buried inside the canopy (see LeafDepth)
// Applied after LeafFaceMixin, so faces the distance rule already drops skip the depth test
@Mixin(value = LeavesBlock.class, priority = 1100)
public abstract class LeafDepthFaceMixin {
    @ModifyReturnValue(method = "isSideInvisible", at = @At("RETURN"))
    private boolean middleearth$hideBuriedFaces(boolean invisible, @Local(argsOnly = true, ordinal = 1) BlockState stateFrom,
                                                @Local(argsOnly = true) Direction side) {
        if (invisible || !(stateFrom.getBlock() instanceof LeavesBlock)) return invisible;
        LeafDetail.Build build = LeafDetail.current();
        return build != null && LeafDepth.buriedFace(build.block(), side);
    }
}
