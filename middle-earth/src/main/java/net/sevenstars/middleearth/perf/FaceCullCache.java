package net.sevenstars.middleearth.perf;

import net.minecraft.util.function.BooleanBiFunction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;

/**
 * Per-thread, direct-mapped memo of face-cull shape comparisons, keyed by shape identity (shapes are interned, see
 * ShapeInterner). Only reached on a miss in vanilla's small cache, and allocates nothing on a hit.
 */
public final class FaceCullCache {
    private static final int SIZE = 1 << 12;
    private static final ThreadLocal<Table> TABLES = ThreadLocal.withInitial(Table::new);

    private FaceCullCache() {
    }

    public static boolean matches(VoxelShape own, VoxelShape neighbour, BooleanBiFunction function) {
        if (function != BooleanBiFunction.ONLY_FIRST) return VoxelShapes.matchesAnywhere(own, neighbour, function);
        Table table = TABLES.get();
        int slot = (System.identityHashCode(own) * 31 + System.identityHashCode(neighbour)) * 0x9E3779B9 >>> 20;
        if (table.own[slot] == own && table.neighbour[slot] == neighbour) return table.result[slot];
        boolean result = VoxelShapes.matchesAnywhere(own, neighbour, function);
        table.own[slot] = own;
        table.neighbour[slot] = neighbour;
        table.result[slot] = result;
        return result;
    }

    private static final class Table {
        final VoxelShape[] own = new VoxelShape[SIZE];
        final VoxelShape[] neighbour = new VoxelShape[SIZE];
        final boolean[] result = new boolean[SIZE];
    }
}
