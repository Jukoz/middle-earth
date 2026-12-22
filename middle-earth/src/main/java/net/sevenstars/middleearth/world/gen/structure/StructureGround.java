package net.sevenstars.middleearth.world.gen.structure;

import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.gen.StructureTerrainAdaptation;
import net.sevenstars.middleearth.utils.noises.BlendedNoise;
import net.sevenstars.middleearth.world.chunkgen.MiddleEarthChunkGenerator;

import java.util.List;

public final class StructureGround {
    // Shallower water gets filled in under the pieces instead
    private static final int MAX_DEPTH = 3;
    // Raising the ground more than this leaves the building on a mound
    private static final int MAX_DROP = 4;
    // Pieces whose top is deeper than this don't touch the surface
    private static final int BURIED_DEPTH = 4;
    private static final int SLOPE_WIDTH = 10;
    private static final int BANK_WIDTH = 4;
    // Just reaches the blocks touching a corner
    private static final double MIN_BANK = 1.5;
    private static final double MAX_BANK = 3.5;
    private static final double BANK_NOISE_STRETCH = 5;

    private StructureGround() {}

    // Deep water under any piece, or a big drop under a building
    public static boolean isUnsuitable(StructureStart start) {
        for(StructurePiece piece : start.getChildren()) {
            BlockBox box = piece.getBoundingBox();
            boolean grounded = isGrounded(start, piece);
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

    public static float groundHeight(List<StructureStart> starts, int x, int z, float ground, int waterHeight) {
        boolean underWater = (int) ground < waterHeight;
        int slopeWidth = underWater ? BANK_WIDTH : SLOPE_WIDTH;
        float height = ground;
        float bestInfluence = 0;
        float nearest = Float.MAX_VALUE;
        for(StructureStart start : starts) {
            for(StructurePiece piece : start.getChildren()) {
                BlockBox box = piece.getBoundingBox();
                int dx = Math.max(0, Math.max(box.getMinX() - x, x - box.getMaxX()));
                int dz = Math.max(0, Math.max(box.getMinZ() - z, z - box.getMaxZ()));
                float distance = (float) Math.sqrt(dx * dx + dz * dz);
                if(!isBuried(box, (int) ground + 1))
                    nearest = Math.min(nearest, distance);

                float influence = 1 - distance / slopeWidth;
                if(influence <= bestInfluence || !isGrounded(start, piece) || !isNearSurface(box, (int) ground))
                    continue;
                boolean levelled = start.getStructure().getTerrainAdaptation() == StructureTerrainAdaptation.BEARD_BOX;
                // Ground levelled below the water would fill up
                float target = levelled ? Math.max(box.getMinY(), waterHeight) : box.getMinY() - 1;
                // The others are only filled under, never dug out
                if(!levelled && target <= ground)
                    continue;
                bestInfluence = influence;
                height = MathHelper.lerp(influence, ground, target);
            }
        }
        return underWater ? Math.max(height, bankHeight(nearest, x, z, ground, waterHeight)) : height;
    }

    // Dry up to an uneven edge, then down to the bed
    private static float bankHeight(float distance, int x, int z, float bed, int waterHeight) {
        double noise = BlendedNoise.noise(x / BANK_NOISE_STRETCH, z / BANK_NOISE_STRETCH);
        double edge = MathHelper.clamp((MIN_BANK + MAX_BANK) / 2 + 2 * noise, MIN_BANK, MAX_BANK);
        return (float) MathHelper.clampedMap(distance, edge, BANK_WIDTH, waterHeight, bed);
    }

    private static boolean isGrounded(StructureStart start, StructurePiece piece) {
        return start.getStructure().getTerrainAdaptation() != StructureTerrainAdaptation.NONE
                && piece instanceof PoolStructurePiece poolPiece
                && poolPiece.getPoolElement().getProjection() == StructurePool.Projection.RIGID;
    }

    private static boolean isNearSurface(BlockBox box, int surface) {
        return surface >= box.getMinY() - SLOPE_WIDTH - 1 && surface <= box.getMaxY() + SLOPE_WIDTH + 1;
    }

    private static boolean isBuried(BlockBox box, int ground) {
        return box.getMaxY() < ground - BURIED_DEPTH;
    }
}
