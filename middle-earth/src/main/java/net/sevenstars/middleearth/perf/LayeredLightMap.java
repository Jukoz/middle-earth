package net.sevenstars.middleearth.perf;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.world.chunk.ChunkNibbleArray;

/**
 * Read-only light snapshot published by the light thread: a frozen full copy plus a small map of the sections that
 * changed since it was taken. Vanilla instead copies every loaded section on each publish (millions of entries with
 * many players about), which was about 45% of all server allocation. Readers only ever call get on a snapshot.
 */
public final class LayeredLightMap extends Long2ObjectOpenHashMap<ChunkNibbleArray> {
    // marks a section removed since the full copy
    public static final ChunkNibbleArray REMOVED = new ChunkNibbleArray();

    public final Long2ObjectOpenHashMap<ChunkNibbleArray> base;
    public final Long2ObjectOpenHashMap<ChunkNibbleArray> changes;

    public LayeredLightMap(Long2ObjectOpenHashMap<ChunkNibbleArray> base, Long2ObjectOpenHashMap<ChunkNibbleArray> changes) {
        super(0);
        this.base = base;
        this.changes = changes;
    }

    @Override
    public ChunkNibbleArray get(long pos) {
        ChunkNibbleArray changed = changes.get(pos);
        if (changed != null) return changed == REMOVED ? null : changed;
        return base.get(pos);
    }

    @Override
    public boolean containsKey(long pos) {
        return get(pos) != null;
    }

    @Override
    public ChunkNibbleArray getOrDefault(long pos, ChunkNibbleArray fallback) {
        ChunkNibbleArray array = get(pos);
        return array != null ? array : fallback;
    }

    // a copy of a snapshot is a plain map again
    @Override
    public Long2ObjectOpenHashMap<ChunkNibbleArray> clone() {
        Long2ObjectOpenHashMap<ChunkNibbleArray> flat = base.clone();
        changes.long2ObjectEntrySet().fastForEach(e -> {
            if (e.getValue() == REMOVED) flat.remove(e.getLongKey());
            else flat.put(e.getLongKey(), e.getValue());
        });
        return flat;
    }

    @Override
    public ChunkNibbleArray put(long pos, ChunkNibbleArray array) {
        throw new UnsupportedOperationException("light snapshots are read-only");
    }

    @Override
    public ChunkNibbleArray remove(long pos) {
        throw new UnsupportedOperationException("light snapshots are read-only");
    }
}
