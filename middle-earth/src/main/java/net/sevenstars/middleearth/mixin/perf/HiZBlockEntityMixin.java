package net.sevenstars.middleearth.mixin.perf;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.render.block.entity.BlockEntityRenderManager;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.client.render.HiZ;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Hi-Z occlusion: block entities behind terrain build no render state. Renderers that draw outside their block's
// box (beams, big multi-block models) or reach 128 blocks and more are always kept
@Mixin(BlockEntityRenderManager.class)
public abstract class HiZBlockEntityMixin {
    @WrapOperation(method = "getRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/block/entity/BlockEntityRenderer;isInRenderDistance(Lnet/minecraft/block/entity/BlockEntity;Lnet/minecraft/util/math/Vec3d;)Z"))
    private boolean middleearth$hiZ(BlockEntityRenderer<BlockEntity, ?> renderer, BlockEntity entity, Vec3d camera, Operation<Boolean> original) {
        if (!original.call(renderer, entity, camera)) return false;
        return renderer.rendersOutsideBoundingBox() || renderer.getRenderDistance() >= 128 || HiZ.blockEntityVisible(entity.getPos());
    }
}
