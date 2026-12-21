package net.sevenstars.middleearth.mixin.perf;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.world.chunk.ChunkNibbleArray;
import net.minecraft.world.chunk.ChunkToNibbleArrayMap;
import net.sevenstars.middleearth.perf.LayeredLightMap;
import net.sevenstars.middleearth.perf.LightLayers;
import net.sevenstars.middleearth.perf.LightSnapshotSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Records which light sections the light thread changed, so each published snapshot only carries those
 * (see LayeredLightMap). All changes to a light map go through put, removeChunk and replaceWithCopy, and only
 * the light thread makes them and publishes, so no locking is needed.
 */
@Mixin(ChunkToNibbleArrayMap.class)
public abstract class ChunkToNibbleArrayMapMixin implements LightSnapshotSource {
    @org.spongepowered.asm.mixin.Shadow
    public abstract void clearCache();

    // rebuild the full copy once the changes reach 1/32 of the map, so a publish never costs more than that
    @Unique private static final int MIN_CHANGES_BEFORE_REBUILD = 1024;

    @Unique private final LongOpenHashSet middleearth$changed = new LongOpenHashSet();
    @Unique private LayeredLightMap middleearth$published;

    @Inject(method = "put", at = @At("TAIL"))
    private void middleearth$trackPut(long pos, ChunkNibbleArray data, CallbackInfo ci) {
        middleearth$changed.add(pos);
    }

    @Inject(method = "removeChunk", at = @At("TAIL"))
    private void middleearth$trackRemove(long pos, CallbackInfoReturnable<ChunkNibbleArray> cir) {
        middleearth$changed.add(pos);
    }

    @Inject(method = "replaceWithCopy", at = @At("TAIL"))
    private void middleearth$trackReplace(long pos, CallbackInfoReturnable<ChunkNibbleArray> cir) {
        middleearth$changed.add(pos);
    }

    @Override
    public Long2ObjectOpenHashMap<ChunkNibbleArray> middleearth$snapshot(Long2ObjectOpenHashMap<ChunkNibbleArray> live) {
        // sections changed since the last publish are frozen from here on (the next write copies them), so they can
        // be swapped for their compact form; the lookup cache may still hold the old arrays
        if (LightLayers.ENABLED) {
            boolean swapped = false;
            for (LongIterator it = middleearth$changed.iterator(); it.hasNext(); ) {
                long pos = it.nextLong();
                ChunkNibbleArray array = live.get(pos);
                if (array == null) continue;
                ChunkNibbleArray compact = LightLayers.compact(array);
                if (compact != array) {
                    live.put(pos, compact);
                    swapped = true;
                }
            }
            if (swapped) clearCache();
        }
        LayeredLightMap last = middleearth$published;
        int limit = Math.max(MIN_CHANGES_BEFORE_REBUILD, live.size() >> 5);
        LayeredLightMap next;
        if (last == null || last.changes.size() + middleearth$changed.size() > limit) {
            next = new LayeredLightMap(live.clone(), new Long2ObjectOpenHashMap<>());
        } else {
            Long2ObjectOpenHashMap<ChunkNibbleArray> changes = last.changes.clone();
            for (LongIterator it = middleearth$changed.iterator(); it.hasNext(); ) {
                long pos = it.nextLong();
                ChunkNibbleArray array = live.get(pos);
                changes.put(pos, array != null ? array : LayeredLightMap.REMOVED);
            }
            next = new LayeredLightMap(last.base, changes);
        }
        middleearth$changed.clear();
        middleearth$published = next;
        return next;
    }
}
