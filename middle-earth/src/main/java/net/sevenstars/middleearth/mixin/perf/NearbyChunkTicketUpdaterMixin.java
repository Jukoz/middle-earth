package net.sevenstars.middleearth.mixin.perf;

import net.sevenstars.middleearth.perf.ChunkDistanceLimit;

import it.unimi.dsi.fastutil.longs.Long2ByteMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla spreads each player's chunk distance 32 chunks out (65x65 chunks) and redoes it whenever a player crosses a
 * chunk border, but only distances up to the view distance decide which chunks load. Here they stop one past the view
 * distance: distances inside stay exact, as the shortest way to a near chunk never runs through a farther one.
 * With 50 moving players this was the largest cost on the server thread.
 */
@Mixin(targets = "net.minecraft.server.world.ChunkLevelManager$NearbyChunkTicketUpdater")
public abstract class NearbyChunkTicketUpdaterMixin implements ChunkDistanceLimit {
    @Shadow private int watchDistance;
    @Unique private int middleearth$oldLimit;

    @Override
    public int middleearth$limit() {
        return watchDistance + 1;
    }

    @Inject(method = "setWatchDistance", at = @At("HEAD"))
    private void middleearth$rememberLimit(int distance, CallbackInfo ci) {
        middleearth$oldLimit = middleearth$limit();
    }

    // a larger view distance spreads on from the old edge
    @Inject(method = "setWatchDistance", at = @At("TAIL"))
    private void middleearth$widen(int distance, CallbackInfo ci) {
        if (middleearth$limit() <= middleearth$oldLimit) return;
        Long2ByteMap distances = ((ChunkDistanceLimit.Distances) this).middleearth$distances();
        LongArrayList edge = new LongArrayList();
        for (Long2ByteMap.Entry entry : distances.long2ByteEntrySet()) {
            if (entry.getByteValue() >= middleearth$oldLimit) edge.add(entry.getLongKey());
        }
        for (int i = 0; i < edge.size(); i++) {
            long pos = edge.getLong(i);
            ((ChunkDistanceLimit.Spreader) this).middleearth$spread(pos, distances.get(pos));
        }
    }
}
