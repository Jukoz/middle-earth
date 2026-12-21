package net.sevenstars.middleearth.mixin.perf;

import net.sevenstars.middleearth.perf.ChunkDistanceLimit;

import net.minecraft.server.world.ChunkPosDistanceLevelPropagator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Stops a capped tracker from spreading distances past its limit; others are untouched.
@Mixin(ChunkPosDistanceLevelPropagator.class)
public abstract class ChunkPosDistanceLevelPropagatorMixin implements ChunkDistanceLimit.Spreader {
    @Shadow protected abstract void propagateLevel(long id, int level, boolean decrease);

    @Inject(method = "propagateLevel(JIZ)V", at = @At("HEAD"), cancellable = true)
    private void middleearth$capDistance(long id, int level, boolean decrease, CallbackInfo ci) {
        if (decrease && this instanceof ChunkDistanceLimit limited && level >= limited.middleearth$limit()) {
            ci.cancel();
        }
    }

    @Override
    public void middleearth$spread(long chunkPos, int level) {
        propagateLevel(chunkPos, level, true);
    }
}
