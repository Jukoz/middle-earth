package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import net.sevenstars.middleearth.perf.ActivationRange;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Idle mobs far from players skip most ticks (see ActivationRange); their age still counts every tick. */
@Mixin(ServerWorld.class)
public abstract class ActivationRangeMixin {
    @Inject(method = "tickEntity", at = @At("HEAD"), cancellable = true)
    private void middleearth$skipIdleFar(Entity entity, CallbackInfo ci) {
        if (ActivationRange.ENABLED && ActivationRange.skip((ServerWorld) (Object) this, entity)) {
            entity.age++;
            ci.cancel();
        }
    }
}
