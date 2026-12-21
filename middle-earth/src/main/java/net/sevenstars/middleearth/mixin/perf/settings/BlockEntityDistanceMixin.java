package net.sevenstars.middleearth.mixin.perf.settings;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.render.block.entity.BlockEntityRenderManager;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.client.settings.MeOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

// the Block entity draw distance setting; long-range beacon-style renderers (over 128) keep their own distance
@Mixin(BlockEntityRenderManager.class)
public abstract class BlockEntityDistanceMixin {
    @WrapOperation(method = "getRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/block/entity/BlockEntityRenderer;isInRenderDistance(Lnet/minecraft/block/entity/BlockEntity;Lnet/minecraft/util/math/Vec3d;)Z"))
    private boolean middleearth$capDistance(BlockEntityRenderer<BlockEntity, ?> renderer, BlockEntity entity, Vec3d camera, Operation<Boolean> original) {
        if (!original.call(renderer, entity, camera)) return false;
        if (renderer.getRenderDistance() > 128) return true;
        double cap = MeOptions.blockEntityDistance();
        var pos = entity.getPos();
        double dx = pos.getX() + 0.5 - camera.x, dy = pos.getY() + 0.5 - camera.y, dz = pos.getZ() + 0.5 - camera.z;
        return dx * dx + dy * dy + dz * dz < cap * cap;
    }
}
