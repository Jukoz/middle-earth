package net.sevenstars.middleearth.mixin.climate;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.chunk.WorldChunk;
import net.sevenstars.middleearth.features.water.ice.RiverIceTicker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Each ticking chunk takes its share of the water ice budget alongside vanilla's ice and snow pass
@Mixin(ServerWorld.class)
public abstract class WaterIceTickMixin {
    @Inject(method = "tickChunk", at = @At("HEAD"))
    private void middleearth$waterIce(WorldChunk chunk, int randomTickSpeed, CallbackInfo ci) {
        RiverIceTicker.onChunkTick((ServerWorld) (Object) this, chunk, randomTickSpeed);
    }
}
