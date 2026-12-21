package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.render.CloudRenderer;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.client.clouds.MeCloudRenderer;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Middle-earth draws its own clouds; other dimensions keep vanilla's
@Mixin(CloudRenderer.class)
public abstract class MeCloudsMixin {
    @Inject(method = "renderClouds", at = @At("HEAD"), cancellable = true)
    private void middleearth$meClouds(int color, CloudRenderMode mode, float cloudHeight, Vec3d cameraPos, long time, float tickProgress, CallbackInfo ci) {
        if (!MeCloudRenderer.ENABLED || (net.sevenstars.middleearth.client.clouds.CloudDebug.offMask & 32) != 0) return;
        // vanilla visuals: vanilla's own clouds draw instead of ours
        if (net.sevenstars.middleearth.client.settings.MeOptions.vanillaVisuals()) return;
        var world = MinecraftClient.getInstance().world;
        if (world == null || !DimensionRegistryME.isInMiddleEarth(world)) return;
        net.sevenstars.middleearth.client.settings.PassTimer.begin("me clouds");
        boolean drawn;
        try {
            drawn = MeCloudRenderer.render(mode, cameraPos, time, tickProgress);
        } finally {
            net.sevenstars.middleearth.client.settings.PassTimer.end("me clouds");
        }
        if (drawn) ci.cancel();
    }
}
