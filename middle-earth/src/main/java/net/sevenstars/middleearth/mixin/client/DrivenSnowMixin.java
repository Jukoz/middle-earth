package net.sevenstars.middleearth.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.WeatherRendering;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import net.sevenstars.middleearth.client.clouds.Blizzard;
import net.sevenstars.middleearth.client.clouds.LocalWeather;

// In a blizzard the snow strips scroll sideways with the wind across the view and fall faster, so the snow
// streaks almost level instead of drifting down. Locals of createSnowPiece: 9 the time, 10 the u offset, 12 the v offset
@Environment(EnvType.CLIENT)
@Mixin(WeatherRendering.class)
public abstract class DrivenSnowMixin {
    @ModifyVariable(method = "createSnowPiece", at = @At(value = "STORE"), index = 10)
    private float middleearth$sideways(float u, @Local(index = 9) float t) {
        float b = Blizzard.strength();
        if (b <= 0.01f) return u;
        // the wind's sideways share across the view: the strips face the camera, so u runs along the camera's right
        return u + t * 0.05f * b * (0.6f + 0.4f * Blizzard.gust()) * middleearth$across();
    }

    // rain slants with the wind: its strips scroll sideways as well as down, so the streaks run on a slant, harder in gusts
    @ModifyArg(method = "createRainPiece", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/WeatherRendering$Piece;<init>(IIIIFFI)V"), index = 4)
    private float middleearth$slant(float u, @Local(argsOnly = true) float t) {
        float k = LocalWeather.windUp();
        if (k <= 0.01f) return u;
        return u + t * 0.02f * k * (0.5f + 0.5f * Blizzard.gust()) * middleearth$across();
    }

    @ModifyVariable(method = "createSnowPiece", at = @At(value = "STORE"), index = 12)
    private float middleearth$faster(float v) {
        return v * (1 + 1.5f * Blizzard.strength());
    }

    @org.spongepowered.asm.mixin.Unique
    private static float middleearth$across() {
        float yaw = (float) Math.toRadians(MinecraftClient.getInstance().gameRenderer.getCamera().getYaw());
        return -Blizzard.windX() * (float) Math.cos(yaw) - Blizzard.windZ() * (float) Math.sin(yaw);
    }
}
