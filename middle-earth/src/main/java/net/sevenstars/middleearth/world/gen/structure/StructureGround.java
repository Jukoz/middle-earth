package net.sevenstars.middleearth.world.gen.structure;

import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.StructureTerrainAdaptation;
import net.minecraft.world.gen.structure.Structure;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.utils.noises.BlendedNoise;
import net.sevenstars.middleearth.world.chunkgen.map.MiddleEarthHeightMap;

import java.util.ArrayList;
import java.util.List;
import java.util.function.LongFunction;

public final class StructureGround {
    // May stand as deep in a hillside as they like
    private static final TagKey<Structure> BUILT_INTO_HILLS = TagKey.of(RegistryKeys.STRUCTURE, Identifier.of(MiddleEarth.MOD_ID, "built_into_hills"));
    private static final int LAYOUT_TRIES = 16;
    // Shallower water gets filled in under the pieces instead
    private static final int MAX_DEPTH = 3;
    // A floor further above the ground than this leaves the building on a mound
    private static final int MAX_DROP = 5;
    // Digging the building in more than this leaves it in a pit
    private static final int MAX_CUT = 5;
    // Pieces whose top is deeper than this don't touch the surface
    private static final int BURIED_DEPTH = 3;
    // Pieces further above or below the ground than this don't shape it
    private static final int MAX_GAP = 9;
    // Vanilla doesn't look for structures further from a chunk than this
    private static final int MAX_REACH = 12;
    private static final int CORNER_RADIUS = 6;
    // 9, roundedDistance bulges the slope out by 2.5 along the sides
    private static final int SLOPE_WIDTH = (int) (MAX_REACH + CORNER_RADIUS - CORNER_RADIUS * MathHelper.SQUARE_ROOT_OF_TWO);
    private static final int BANK_WIDTH = 4;
    // Just reaches the blocks touching a corner
    private static final double MIN_EDGE = 1.5;
    private static final double MAX_EDGE = 3.5;
    private static final double EDGE_NOISE_STRETCH = 5;

    private record Pad(BlockBox box, int height, boolean fillOnly) {}

    private final List<BlockBox> boxes = new ArrayList<>();
    private final List<Pad> pads = new ArrayList<>();

    public StructureGround(StructureAccessor structures, ChunkPos chunk) {
        for(StructureStart start : structures.getStructureStarts(chunk, StructureGround::shapesGround)) {
            for(StructurePiece piece : start.getChildren()) {
                if(!piece.intersectsChunk(chunk, MAX_REACH))
                    continue;
                boxes.add(piece.getBoundingBox());
                if(!(piece instanceof PoolStructurePiece poolPiece) || !isRigid(poolPiece))
                    continue;
                if(isLevelled(poolPiece, start.getStructure()))
                    pads.add(new Pad(poolPiece.getBoundingBox(), floorLevel(poolPiece), false));
                else if(start.getStructure().getTerrainAdaptation() == StructureTerrainAdaptation.BEARD_THIN)
                    pads.add(new Pad(poolPiece.getBoundingBox(), poolPiece.getBoundingBox().getMinY() - 1, true));
            }
        }
    }

    // Another seed turns the structure and picks other pieces
    public static StructureStart findSuitable(RegistryEntry<Structure> structure, long seed, LongFunction<StructureStart> layout) {
        for(int i = 0; i < LAYOUT_TRIES; i++) {
            StructureStart start = layout.apply(seed + i);
            // Usually the wrong biome, not worth more tries
            if(i == 0 && !start.hasChildren())
                break;
            // A later one can be empty too, turning moves the spot the biome is checked at
            if(start.hasChildren() && !isUnsuitable(start, structure.isIn(BUILT_INTO_HILLS)))
                return start;
        }
        return StructureStart.DEFAULT;
    }

    // Deep water under any piece, a big drop under a building or a building deep in a hillside
    private static boolean isUnsuitable(StructureStart start, boolean builtIntoHill) {
        Structure structure = start.getStructure();
        for(StructurePiece piece : start.getChildren()) {
            BlockBox box = piece.getBoundingBox();
            int lowest = Integer.MIN_VALUE;
            int highest = Integer.MAX_VALUE;
            if(shapesGround(structure) && piece instanceof PoolStructurePiece poolPiece && isRigid(poolPiece)) {
                if(isLevelled(poolPiece, structure)) {
                    lowest = floorLevel(poolPiece) - MAX_DROP;
                    highest = floorLevel(poolPiece) + MAX_CUT;
                } else {
                    lowest = Math.min(box.getMinY(), groundLevel(poolPiece)) - MAX_DROP;
                    // From the ground in the middle, windmills are sunk into it on purpose
                    if(!builtIntoHill && structure.getTerrainAdaptation() == StructureTerrainAdaptation.BEARD_THIN)
                        highest = MiddleEarthHeightMap.getGroundHeight(box.getCenter().getX(), box.getCenter().getZ()) + MAX_CUT;
                }
            }
            for(int x = box.getMinX(); x <= box.getMaxX(); x++) {
                for(int z = box.getMinZ(); z <= box.getMaxZ(); z++) {
                    int ground = MiddleEarthHeightMap.getGroundHeight(x, z);
                    int surface = MiddleEarthHeightMap.getSurfaceHeight(x, z, ground);
                    if(surface - ground > MAX_DEPTH && !isBuried(box, ground))
                        return true;
                    if(surface < lowest || surface > highest)
                        return true;
                }
            }
        }
        return false;
    }

    // beard_box levels the ground, beard_thin only fills it up
    private static boolean shapesGround(Structure structure) {
        StructureTerrainAdaptation adaptation = structure.getTerrainAdaptation();
        return adaptation == StructureTerrainAdaptation.BEARD_BOX || adaptation == StructureTerrainAdaptation.BEARD_THIN;
    }

    public float shapeGround(int x, int z, float ground) {
        if(boxes.isEmpty())
            return ground;
        double edge = unevenEdge(x, z);
        if((int) ground >= MiddleEarthHeightMap.WATER_HEIGHT)
            return padHeight(x, z, ground, edge, SLOPE_WIDTH);
        return Math.max(padHeight(x, z, ground, edge, BANK_WIDTH), bankHeight(x, z, ground, edge));
    }

    private float padHeight(int x, int z, float ground, double edge, int width) {
        float floor = Float.MAX_VALUE;
        double influence = 0;
        double heights = 0;
        double weights = 0;
        for(Pad pad : pads) {
            if(!isNearSurface(pad.box, (int) ground))
                continue;
            double distance = distance(pad.box, x, z, 0);
            // Ground levelled below the water would fill up
            float height = Math.max(pad.height, MiddleEarthHeightMap.WATER_HEIGHT);
            // Never dug out, but the pads around it don't fill up the inside either
            if(pad.fillOnly && pad.height <= ground) {
                if(distance > 0 || pad.box.getMaxY() <= ground)
                    continue;
                height = ground;
            }
            // The lowest, pieces inside a building can be one too high
            if(distance == 0) {
                floor = Math.min(floor, height);
                continue;
            }
            double slope = slope(pad.box, x, z, edge, width);
            influence = Math.max(influence, slope);
            // Between two buildings the closer one counts most
            double weight = slope / (distance * distance);
            heights += weight * height;
            weights += weight;
        }
        if(floor != Float.MAX_VALUE)
            return floor;
        return weights == 0 ? ground : (float) MathHelper.lerp(influence, ground, heights / weights);
    }

    // Keeps the water off every piece, roads too
    private float bankHeight(int x, int z, float bed, double edge) {
        double influence = 0;
        for(BlockBox box : boxes) {
            if(!isBuried(box, (int) bed))
                influence = Math.max(influence, slope(box, x, z, edge, BANK_WIDTH));
        }
        return (float) MathHelper.lerp(influence, bed, MiddleEarthHeightMap.WATER_HEIGHT);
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

    // groundLevel can be one too high for buildings joined to a road, and some have a foundation below their floor
    private static int floorLevel(PoolStructurePiece piece) {
        int groundLevel = groundLevel(piece);
        return MathHelper.clamp(piece.getBoundingBox().getMinY(), groundLevel - 1, groundLevel);
    }

    // Of the whole building, so an upper floor or a cellar has the same as the piece between them
    private static int groundLevel(PoolStructurePiece piece) {
        return piece.getBoundingBox().getMinY() + piece.getGroundLevelDelta() - 1;
    }

    // Cellars and wells don't show, the piece above them shapes the ground
    private static boolean isLevelled(PoolStructurePiece piece, Structure structure) {
        return structure.getTerrainAdaptation() == StructureTerrainAdaptation.BEARD_BOX
                && piece.getBoundingBox().getMaxY() >= groundLevel(piece);
    }

    private static boolean isRigid(PoolStructurePiece piece) {
        return piece.getPoolElement().getProjection() == StructurePool.Projection.RIGID;
    }

    private static boolean isNearSurface(BlockBox box, int ground) {
        return ground >= box.getMinY() - MAX_GAP - 1 && ground <= box.getMaxY() + MAX_GAP + 1;
    }

    private static boolean isBuried(BlockBox box, int ground) {
        return box.getMaxY() < ground - BURIED_DEPTH;
    }
}
