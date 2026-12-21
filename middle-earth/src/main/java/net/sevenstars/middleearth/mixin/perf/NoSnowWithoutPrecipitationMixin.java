package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldView;
import net.minecraft.world.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// a biome where nothing falls from the sky never gathers snow or ice, however high it climbs (Mordor, Orodruin)
@Mixin(Biome.class)
public abstract class NoSnowWithoutPrecipitationMixin {
    @Inject(method = "canSetSnow", at = @At("HEAD"), cancellable = true)
    private void middleearth$noSnow(WorldView world, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!((Biome) (Object) this).hasPrecipitation()) cir.setReturnValue(false);
    }

    @Inject(method = "canSetIce(Lnet/minecraft/world/WorldView;Lnet/minecraft/util/math/BlockPos;Z)Z", at = @At("HEAD"), cancellable = true)
    private void middleearth$noIce(WorldView world, BlockPos pos, boolean doWaterCheck, CallbackInfoReturnable<Boolean> cir) {
        if (!((Biome) (Object) this).hasPrecipitation()) cir.setReturnValue(false);
    }
}
