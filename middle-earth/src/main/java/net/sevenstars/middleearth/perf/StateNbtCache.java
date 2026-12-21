package net.sevenstars.middleearth.perf;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtOps;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Saving a chunk writes every section's block palette, and each palette entry went through the general codec machinery
 * (a result, an optional and a lambda per field, a value object per property): three quarters of the chunk saver's
 * garbage. A block state always saves to the same NBT, so it is encoded once and copied after that. Loading is
 * unchanged, and so is the saved data.
 */
public final class StateNbtCache {
    private static final ConcurrentHashMap<BlockState, NbtElement> CACHE = new ConcurrentHashMap<>();

    private StateNbtCache() {
    }

    public static Codec<BlockState> wrap(Codec<BlockState> base) {
        return new Codec<>() {
            @Override
            public <T> DataResult<Pair<BlockState, T>> decode(DynamicOps<T> ops, T input) {
                return base.decode(ops, input);
            }

            @Override
            @SuppressWarnings("unchecked")
            public <T> DataResult<T> encode(BlockState state, DynamicOps<T> ops, T prefix) {
                if (!(ops instanceof NbtOps) || prefix != ops.empty()) return base.encode(state, ops, prefix);
                NbtElement cached = CACHE.get(state);
                if (cached != null) return DataResult.success((T) cached.copy());
                DataResult<T> result = base.encode(state, ops, prefix);
                Optional<T> value = result.result();
                if (value.isPresent() && value.get() instanceof NbtElement nbt) CACHE.putIfAbsent(state, nbt.copy());
                return result;
            }

            @Override
            public String toString() {
                return "MiddleEarthCached[" + base + "]";
            }
        };
    }
}
