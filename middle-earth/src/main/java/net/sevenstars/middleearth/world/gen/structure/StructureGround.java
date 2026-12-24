package net.sevenstars.middleearth.world.gen.structure;

import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.gen.StructureTerrainAdaptation;
import net.sevenstars.middleearth.utils.noises.BlendedNoise;
import net.sevenstars.middleearth.world.chunkgen.MiddleEarthChunkGenerator;

import java.util.ArrayList;
import java.util.List;

public final class StructureGround {
    // Shallower water gets filled in under the pieces instead
    private static final int MAX_DEPTH = 3;
    // Raising the ground more than this leaves the building on a mound
    private static final int MAX_DROP = 4;
    // Pieces whose top is deeper than this don't touch the surface
    private static final int BURIED_DEPTH = 4;
    // Pieces further above or below the ground than this don't shape it
    private static final int MAX_GAP = 9;
    // Vanilla doesn't look for structures further from a chunk than this
    private static final int MAX_REACH = 12;
    private static final int CORNER_RADIUS = 6;
    // What the bulge leaves of the reach
    private static final int SLOPE_WIDTH = (int) (MAX_REACH + CORNER_RADIUS - CORNER_RADIUS * MathHelper.SQUARE_ROOT_OF_TWO);
    private static final int BANK_WIDTH = 4;
    // Just reaches the blocks touching a corner
    private static final double MIN_EDGE = 1.5;
    private static final double MAX_EDGE = 3.5;
    private static final double EDGE_NOISE_STRETCH = 5;

    private record Pad(BlockBox box, int height, boolean fillOnly) {}

    private final List<BlockBox> boxes = new ArrayList<>();
    private final List<Pad> pads = new ArrayList<>();

    public StructureGround(ChunkPos chunk, List<StructureStart> starts) {
        for(StructureStart start : starts) {
            StructureTerrainAdaptation adaptation = start.getStructure().getTerrainAdaptation();
            if(adaptation == StructureTerrainAdaptation.NONE)
                continue;
            boolean levelled = adaptation == StructureTerrainAdaptation.BEARD_BOX;
            for(StructurePiece piece : start.getChildren()) {
                BlockBox box = piece.getBoundingBox();
                if(!box.intersectsXZ(chunk.getStartX() - MAX_REACH, chunk.getStartZ() - MAX_REACH,
                        chunk.getEndX() + MAX_REACH, chunk.getEndZ() + MAX_REACH))
                    continue;
                boxes.add(box);
                if(isRigid(piece))
                    pads.add(new Pad(box, levelled ? box.getMinY() : box.getMinY() - 1, !levelled));
            }
        }
    }

    // Deep water under any piece, or a big drop under a building
    public static boolean isUnsuitable(StructureStart start) {
        for(StructurePiece piece : start.getChildren()) {
            BlockBox box = piece.getBoundingBox();
            boolean grounded = isRigid(piece) && start.getStructure().getTerrainAdaptation() != StructureTerrainAdaptation.NONE;
            for(int x = box.getMinX(); x <= box.getMaxX(); x++) {
                for(int z = box.getMinZ(); z <= box.getMaxZ(); z++) {
                    int floor = MiddleEarthChunkGenerator.getFloorHeight(x, z);
                    int surface = Math.max(floor, MiddleEarthChunkGenerator.WATER_HEIGHT + 1);
                    if(surface - floor > MAX_DEPTH && !isBuried(box, floor))
                        return true;
                    if(grounded && box.getMinY() - surface > MAX_DROP)
                        return true;
                }
            }
        }
        return false;
    }

    public float getHeight(int x, int z, float ground, int waterHeight) {
        if(boxes.isEmpty())
            return ground;
        double edge = unevenEdge(x, z);
        float height = padHeight(x, z, ground, waterHeight, edge);
        return (int) ground < waterHeight ? Math.max(height, bankHeight(x, z, ground, waterHeight, edge)) : height;
    }

    private float padHeight(int x, int z, float ground, int waterHeight, double edge) {
        int width = (int) ground < waterHeight ? BANK_WIDTH : SLOPE_WIDTH;
        double influence = 0;
        double heights = 0;
        double weights = 0;
        for(Pad pad : pads) {
            if(!isNearSurface(pad.box, (int) ground))
                continue;
            // Never dug out
            if(pad.fillOnly && pad.height <= ground)
                continue;
            // Ground levelled below the water would fill up
            int height = Math.max(pad.height, waterHeight);
            double distance = distance(pad.box, x, z, 0);
            if(distance == 0)
                return height;
            double slope = slope(pad.box, x, z, edge, width);
            influence = Math.max(influence, slope);
            // Between two buildings the closer one counts most
            double weight = slope / (distance * distance);
            heights += weight * height;
            weights += weight;
        }
        return weights == 0 ? ground : (float) MathHelper.lerp(influence, ground, heights / weights);
    }

    // Keeps the water off every piece, roads too
    private float bankHeight(int x, int z, float bed, int waterHeight, double edge) {
        double influence = 0;
        for(BlockBox box : boxes) {
            if(!isBuried(box, (int) bed + 1))
                influence = Math.max(influence, slope(box, x, z, edge, BANK_WIDTH));
        }
        return (float) MathHelper.lerp(influence, bed, waterHeight);
    }

    // 1 up to the edge, then down to 0
    private static double slope(BlockBox box, int x, int z, double edge, int width) {
        return MathHelper.clampedMap(roundedDistance(box, x, z), edge, width, 1, 0);
    }

    private static double unevenEdge(int x, int z) {
        double noise = BlendedNoise.noise(x / EDGE_NOISE_STRETCH, z / EDGE_NOISE_STRETCH);
        return MathHelper.clamp((MIN_EDGE + MAX_EDGE) / 2 + 2 * noise, MIN_EDGE, MAX_EDGE);
    }

    // Bulges out along the sides so the corners don't stick out
    private static double roundedDistance(BlockBox box, int x, int z) {
        int radius = Math.min(CORNER_RADIUS, Math.min(box.getBlockCountX(), box.getBlockCountZ()) / 2);
        return Math.max(0, distance(box, x, z, radius) - radius * MathHelper.SQUARE_ROOT_OF_TWO);
    }

    private static double distance(BlockBox box, int x, int z, int inset) {
        double dx = Math.max(0, Math.max(box.getMinX() + inset - x, x - box.getMaxX() + inset));
        double dz = Math.max(0, Math.max(box.getMinZ() + inset - z, z - box.getMaxZ() + inset));
        return MathHelper.hypot(dx, dz);
    }

    private static boolean isRigid(StructurePiece piece) {
        return piece instanceof PoolStructurePiece poolPiece
                && poolPiece.getPoolElement().getProjection() == StructurePool.Projection.RIGID;
    }

    private static boolean isNearSurface(BlockBox box, int surface) {
        return surface >= box.getMinY() - MAX_GAP - 1 && surface <= box.getMaxY() + MAX_GAP + 1;
    }

    private static boolean isBuried(BlockBox box, int ground) {
        return box.getMaxY() < ground - BURIED_DEPTH;
    }
}
