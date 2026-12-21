package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.WorldRenderer;
import net.sevenstars.middleearth.client.light.MeLightPath;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A world renderer reload is when Iris switches shader packs (and everything re-meshes anyway): re-check the light path. */
@Mixin(WorldRenderer.class)
public abstract class LightPathReloadMixin {
    @Inject(method = "reload()V", at = @At("HEAD"))
    private void middleearth$recheckLightPath(CallbackInfo ci) {
        MeLightPath.recheck();
    }
}
