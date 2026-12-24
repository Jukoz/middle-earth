package net.sevenstars.middleearth.perf;

import net.minecraft.util.collection.EmptyPaletteStorage;
import net.minecraft.world.chunk.PaletteType;
import net.minecraft.world.chunk.PalettedContainer;
import net.minecraft.world.chunk.SingularPalette;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Most block and biome containers in a 960-block world hold one value for the whole section (all air, all stone, one
 * biome). Their data (an empty storage and a one-entry palette) never changes in place: a write of another value
 * resizes the container onto new data. So every such container shares one copy per value; only a client reading a
 * chunk packet writes into a one-entry palette, and PalettedContainerMixin gives that container its own copy first and
 * shares the result again once the read is done.
 */
public final class SharedSlices {
    private record Key(PaletteType type, int size, Object value) {
    }

    private static final ConcurrentHashMap<Key, PalettedContainer.Data<?>> SHARED = new ConcurrentHashMap<>();

    private SharedSlices() {
    }

    @SuppressWarnings("unchecked")
    public static <T> PalettedContainer.Data<T> share(PalettedContainer.Data<T> data) {
        if (!(data.storage() instanceof EmptyPaletteStorage storage) || !(data.palette() instanceof SingularPalette<T> palette)) return data;
        T value;
        try {
            value = palette.get(0);
        } catch (IllegalStateException uninitialized) {
            return data;
        }
        return (PalettedContainer.Data<T>) SHARED.computeIfAbsent(new Key(data.configuration(), storage.getSize(), value), key -> data);
    }

    public static boolean isShared(PalettedContainer.Data<?> data) {
        if (!(data.storage() instanceof EmptyPaletteStorage storage) || !(data.palette() instanceof SingularPalette<?> palette)) return false;
        try {
            return SHARED.get(new Key(data.configuration(), storage.getSize(), palette.get(0))) == data;
        } catch (IllegalStateException uninitialized) {
            return false;
        }
    }

    /** A private copy of shared data, for a container about to write into its palette. */
    public static <T> PalettedContainer.Data<T> own(PalettedContainer.Data<T> data) {
        return new PalettedContainer.Data<>(data.configuration(), data.storage(), new SingularPalette<>(List.of(data.palette().get(0))));
    }
}
