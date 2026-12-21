package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.fluid.Fluids;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Out of rain the only thing tickIceAndSnow can do is freeze water at the top of the column, so a column topped by
 * anything else returns before the biome lookup. -Dmiddleearth.iceSkip=false for vanilla.
 */
@Mixin(ServerWorld.class)
public abstract class IceSnowSkipMixin {
    private static final boolean ENABLED = net.sevenstars.middleearth.perf.PerfSettings.flag("iceSkip", true);

    @Inject(method = "tickIceAndSnow", at = @At("HEAD"), cancellable = true)
    private void middleearth$skipDry(BlockPos pos, CallbackInfo ci) {
        ServerWorld world = (ServerWorld) (Object) this;
        if (!ENABLED || net.sevenstars.middleearth.common.weather.WeatherClock.wet(world)) return;
        BlockPos top = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, pos);
        if (world.getFluidState(top.down()).getFluid() != Fluids.WATER) ci.cancel();
    }
}
