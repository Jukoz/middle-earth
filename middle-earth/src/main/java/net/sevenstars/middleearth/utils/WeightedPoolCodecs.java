package net.sevenstars.middleearth.utils;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.util.collection.WeightedPool;

public class WeightedPoolCodecs {
    // Vanilla's non-empty codec lets a pool of only zero weights through, and picking from one throws
    public static <T> Codec<WeightedPool<T>> pickable(Codec<T> entry) {
        return WeightedPool.createNonEmptyCodec(entry).validate(pool -> pool.getEntries().stream().allMatch(row -> row.weight() == 0)
                ? DataResult.error(() -> "every weight is 0") : DataResult.success(pool));
    }
}
