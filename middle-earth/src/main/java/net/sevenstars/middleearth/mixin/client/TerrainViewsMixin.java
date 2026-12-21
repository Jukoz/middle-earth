package net.sevenstars.middleearth.mixin.client;

import net.minecraft.client.MinecraftClient;
import net.sevenstars.middleearth.dev.TerrainViews;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Hooks the terrain viewpoint command in without touching the shared client entrypoint.
@Mixin(MinecraftClient.class)
public class TerrainViewsMixin {
    @Inject(method = "<init>", at = @At("TAIL"))
    private void middleearth$terrainViews(CallbackInfo ci) {
        TerrainViews.register();
    }
}
