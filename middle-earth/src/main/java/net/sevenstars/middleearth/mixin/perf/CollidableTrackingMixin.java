package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.entity.Entity;
import net.sevenstars.middleearth.perf.CollidableEntities;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Keeps CollidableEntities in step with the entities the world's lookups can see
@Mixin(targets = "net.minecraft.server.world.ServerWorld$ServerEntityHandler")
public abstract class CollidableTrackingMixin {
    @Inject(method = "startTracking(Lnet/minecraft/entity/Entity;)V", at = @At("TAIL"))
    private void middleearth$track(Entity entity, CallbackInfo ci) {
        CollidableEntities.track(entity);
    }

    @Inject(method = "stopTracking(Lnet/minecraft/entity/Entity;)V", at = @At("HEAD"))
    private void middleearth$untrack(Entity entity, CallbackInfo ci) {
        CollidableEntities.untrack(entity);
    }
}
