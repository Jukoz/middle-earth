package net.sevenstars.middleearth.client.render;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/**
 * How a region-relative section mesh is laid out: its quads sorted into facing groups, in {@link #ORDER}, with each
 * axis group's outermost face plane (section-local) so a whole group can be skipped when the camera is behind all of
 * it. A mesh that carries this is region-relative; one without it is vanilla section-relative.
 */
@Environment(EnvType.CLIENT)
public final class MeshGroups {
    public static final int UNALIGNED = 0, UP = 1, EAST = 2, SOUTH = 3, WEST = 4, NORTH = 5, DOWN = 6, COUNT = 7;

    /** Quads per group, in group order. */
    public final int[] quads = new int[COUNT];
    /**
     * Per axis group: the lowest face plane for groups facing a positive axis, the highest for negative ones.
     * Index by group; unused for {@link #UNALIGNED}.
     */
    public final float[] planes = new float[COUNT];
    /** True when the mesh is packed in {@link CompactTerrain#FORMAT} instead of the 32-byte block format. */
    public boolean compact;

    /** True when the camera (section-local) is in front of at least one face of the group. */
    public boolean faces(int group, double x, double y, double z) {
        // the drawn eye sits up to ~0.1 block off the camera (view bobbing) and swaying faces move ~0.08
        final double eps = 0.125;
        return switch (group) {
            case UP -> y > planes[UP] - eps;
            case DOWN -> y < planes[DOWN] + eps;
            case EAST -> x > planes[EAST] - eps;
            case WEST -> x < planes[WEST] + eps;
            case SOUTH -> z > planes[SOUTH] - eps;
            case NORTH -> z < planes[NORTH] + eps;
            default -> true;
        };
    }

    public int totalQuads() {
        int n = 0;
        for (int q : quads) n += q;
        return n;
    }

    /** Carried by built buffers and section buffers that hold a region-relative mesh. */
    public interface Holder {
        MeshGroups middleearth$groups();

        void middleearth$setGroups(MeshGroups groups);
    }
}
