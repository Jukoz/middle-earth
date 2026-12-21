package net.sevenstars.middleearth.perf;

import net.minecraft.util.function.BooleanBiFunction;
import net.minecraft.util.math.Box;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Keeps one instance of each block shape and of the small per-state arrays built from shapes. Shapes are matched by
 * exact geometry, so every caller sees the same collisions, outlines and faces as before; only duplicates go away.
 * Most of the duplicates are walls: every wall block used to build its own copy of the same 324 shapes.
 * Used while blocks and their states are created, so the locking costs nothing in play.
 */
public final class ShapeInterner {
    private static final Map<List<Box>, List<VoxelShape>> SHAPES = new HashMap<>();
    private static final Map<Integer, boolean[]> SIDE_FLAGS = new HashMap<>();
    private static final Map<List<VoxelShape>, VoxelShape[]> FACE_ARRAYS = new HashMap<>();

    private ShapeInterner() {
    }

    public static synchronized VoxelShape intern(VoxelShape shape) {
        if (shape == null) return null;
        if (shape == VoxelShapes.fullCube() || shape == VoxelShapes.empty()) return shape;
        if (shape.isEmpty()) return VoxelShapes.empty();
        List<Box> boxes = shape.getBoundingBoxes();
        // geometrically a full block: the shared full cube, which code may compare by identity
        if (boxes.size() == 1 && boxes.getFirst().equals(VoxelShapes.fullCube().getBoundingBox())) return VoxelShapes.fullCube();
        List<VoxelShape> bucket = SHAPES.computeIfAbsent(boxes, key -> new ArrayList<>(1));
        for (VoxelShape known : bucket) {
            if (known == shape || !VoxelShapes.matchesAnywhere(known, shape, BooleanBiFunction.NOT_SAME)) return known;
        }
        bucket.add(shape);
        return shape;
    }

    // the 18 solid-side flags a state's shape cache keeps, as one shared array per pattern
    public static synchronized boolean[] intern(boolean[] flags) {
        if (flags.length > 31) return flags;
        int mask = 0;
        for (int i = 0; i < flags.length; i++) if (flags[i]) mask |= 1 << i;
        mask |= flags.length << 26; // arrays of other lengths never share
        boolean[] known = SIDE_FLAGS.putIfAbsent(mask, flags);
        return known != null ? known : flags;
    }

    // a state's six culling faces; faces of a shared shape are already shared, so the arrays repeat too
    public static synchronized VoxelShape[] intern(VoxelShape[] faces) {
        if (faces == null) return null;
        List<VoxelShape> key = Arrays.asList(faces); // VoxelShape keeps identity equality
        VoxelShape[] known = FACE_ARRAYS.putIfAbsent(key, faces);
        return known != null ? known : faces;
    }

    public static synchronized int uniqueShapes() {
        int n = 0;
        for (List<VoxelShape> bucket : SHAPES.values()) n += bucket.size();
        return n;
    }
}
