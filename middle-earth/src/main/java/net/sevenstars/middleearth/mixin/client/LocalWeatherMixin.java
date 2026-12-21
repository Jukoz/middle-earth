package net.sevenstars.middleearth.mixin.client;

import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;
import net.sevenstars.middleearth.client.clouds.LocalWeather;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// On the client, rain and thunder are LocalWeather's slowed blend of the global weather and the front overhead
@Mixin(World.class)
public abstract class LocalWeatherMixin {
    @Inject(method = "getRainGradient", at = @At("RETURN"), cancellable = true)
    private void middleearth$localRain(float delta, CallbackInfoReturnable<Float> cir) {
        if (!((Object) this instanceof ClientWorld world) || LocalWeather.raw()) return;
        LocalWeather.tick(world);
        if (LocalWeather.active()) cir.setReturnValue(LocalWeather.rain());
    }

    @Inject(method = "getThunderGradient", at = @At("RETURN"), cancellable = true)
    private void middleearth$localThunder(float delta, CallbackInfoReturnable<Float> cir) {
        if (!((Object) this instanceof ClientWorld world) || LocalWeather.raw()) return;
        LocalWeather.tick(world);
        // vanilla's thunder is a share of its rain, so the rain follows too
        if (LocalWeather.active()) cir.setReturnValue(LocalWeather.thunder());
    }
}
