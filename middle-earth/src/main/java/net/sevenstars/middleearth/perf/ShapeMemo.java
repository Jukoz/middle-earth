package net.sevenstars.middleearth.perf;

import net.minecraft.block.BlockState;
import net.minecraft.util.shape.VoxelShape;

import java.util.concurrent.ConcurrentHashMap;

// a block's shape per state, built on first use; shape getters run on several threads, so reads take no lock
public final class ShapeMemo {
    private final ConcurrentHashMap<BlockState, VoxelShape> shapes = new ConcurrentHashMap<>();

    public VoxelShape get(BlockState state) {
        return shapes.get(state);
    }

    public VoxelShape put(BlockState state, VoxelShape shape) {
        VoxelShape known = shapes.putIfAbsent(state, ShapeInterner.intern(shape));
        return known != null ? known : shapes.get(state);
    }
}
