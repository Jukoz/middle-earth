package net.sevenstars.middleearth.mixin.climate;

import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.command.WeatherCommand;
import net.sevenstars.middleearth.common.weather.WeatherSetup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// A change asked for with /weather comes in at its own faster pace
@Mixin(WeatherCommand.class)
public abstract class WeatherCommandPaceMixin {
    @Inject(method = {"executeClear", "executeRain", "executeThunder"}, at = @At("HEAD"))
    private static void middleearth$commanded(ServerCommandSource source, int duration, CallbackInfoReturnable<Integer> cir) {
        WeatherSetup.commanded = true;
    }
}
