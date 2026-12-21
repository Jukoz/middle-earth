package net.sevenstars.middleearth.mixin.climate;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldView;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.common.weather.WeatherSetup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Live freezing in Middle-earth is the water ice ticker's alone; worldgen's frozen top layer (no water check) is untouched
@Mixin(Biome.class)
public abstract class WaterIceRouteMixin {
    @Inject(method = "canSetIce(Lnet/minecraft/world/WorldView;Lnet/minecraft/util/math/BlockPos;Z)Z", at = @At("HEAD"), cancellable = true)
    private void middleearth$ownIce(WorldView world, BlockPos pos, boolean doWaterCheck, CallbackInfoReturnable<Boolean> cir) {
        if (doWaterCheck && world instanceof ServerWorld && WeatherSetup.ME_BIOMES.contains((Biome) (Object) this)) cir.setReturnValue(false);
    }
}
