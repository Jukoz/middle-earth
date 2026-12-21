package net.sevenstars.middleearth.mixin.perf;

import net.sevenstars.middleearth.perf.ChunkDistanceLimit;

import it.unimi.dsi.fastutil.longs.Long2ByteMap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(targets = "net.minecraft.server.world.ChunkLevelManager$DistanceFromNearestPlayerTracker")
public abstract class DistanceFromNearestPlayerTrackerMixin implements ChunkDistanceLimit.Distances {
    @Shadow @Final protected Long2ByteMap distanceFromNearestPlayer;

    @Override
    public Long2ByteMap middleearth$distances() {
        return distanceFromNearestPlayer;
    }
}
