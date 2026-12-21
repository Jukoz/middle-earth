package net.sevenstars.middleearth.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.world.ServerWorld;
import net.sevenstars.middleearth.common.weather.WeatherClock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Snow settles by the weather clock, not vanilla's instant raining flag: none until the fall is under way
// in the sky the players see, then faster the heavier it falls
@Mixin(ServerWorld.class)
public abstract class SnowSettleMixin {
    @WrapOperation(method = "tickIceAndSnow", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/world/ServerWorld;isRaining()Z"))
    private boolean middleearth$settleByClock(ServerWorld world, Operation<Boolean> original) {
        if (!original.call(world)) return false;
        WeatherClock c = WeatherClock.server();
        if (c == null) return true;
        return world.random.nextFloat() < c.at(world.getTime()).settle();
    }

}
