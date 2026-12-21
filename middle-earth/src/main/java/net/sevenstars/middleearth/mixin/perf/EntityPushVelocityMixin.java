package net.sevenstars.middleearth.mixin.perf;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Crowd pushing marks a mob's velocity dirty every tick, and a dirty velocity makes the entity tracker skip its update
 * interval and resend position, velocity and head turn to every watcher each tick. Pushing alone no longer counts;
 * pushed mobs still sync on the normal interval, and players keep the vanilla behaviour.
 */
@Mixin(Entity.class)
public abstract class EntityPushVelocityMixin {
    @WrapOperation(method = "pushAwayFrom", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;addVelocity(DDD)V"))
    private void middleearth$quietPush(Entity target, double x, double y, double z, Operation<Void> original) {
        boolean dirty = target.velocityDirty;
        original.call(target, x, y, z);
        if (!(target instanceof PlayerEntity)) target.velocityDirty = dirty;
    }
}
