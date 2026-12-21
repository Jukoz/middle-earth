package net.sevenstars.middleearth.mixin.trees.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.client.render.BlockRenderLayers;
import net.sevenstars.middleearth.client.trees.LeafDetail;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Far leaves draw solid; only while a section is being meshed.
// A return-value hook, not a cancellable inject: this runs for every block meshed and must not allocate.
@Mixin(BlockRenderLayers.class)
public abstract class LeafLayerMixin {
    @ModifyReturnValue(method = "getBlockLayer", at = @At("RETURN"))
    private static BlockRenderLayer middleearth$leafLayerByDistance(BlockRenderLayer layer, @Local(argsOnly = true) BlockState state) {
        if (!(state.getBlock() instanceof LeavesBlock)) return layer;
        LeafDetail.Build build = LeafDetail.current();
        return build != null ? LeafDetail.leafLayer(build, build.block()) : layer;
    }
}
