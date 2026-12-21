package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.SkyRendering;
import net.minecraft.client.util.math.MatrixStack;
import net.sevenstars.middleearth.client.sky.NightSky;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Middle-earth's painted night sky replaces vanilla's stars there
@Mixin(SkyRendering.class)
public abstract class NightSkyStarsMixin {
    @Inject(method = "renderStars", at = @At("HEAD"), cancellable = true)
    private void middleearth$hideStars(float brightness, MatrixStack matrices, CallbackInfo ci) {
        if (NightSky.active()) ci.cancel();
    }
}
