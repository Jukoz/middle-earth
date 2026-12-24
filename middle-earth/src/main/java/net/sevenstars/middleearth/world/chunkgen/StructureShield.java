package net.sevenstars.middleearth.world.chunkgen;

import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.PlacedFeature;
import net.minecraft.world.gen.structure.Structure;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Drops feature writes inside structure pieces, so a neighbour chunk decorated later can't change a placed structure
public class StructureShield {
    private static final int TOP_LAYER = GenerationStep.Feature.TOP_LAYER_MODIFICATION.ordinal();

    // chunks round the centre that features can write in, one more than vanilla with ChunkGenerationStepMixin
    private static final int REACH = 2;

    // decoration is the placed_feature tag <structure namespace>:structure_decoration/<structure path>
    public record Piece(BlockBox box, TagKey<PlacedFeature> decoration) {}

    public static List<BlockBox> shielded(StructureWorldAccess world, List<Piece> pieces, PlacedFeature feature, int step) {
        if (pieces.isEmpty() || step >= TOP_LAYER) {
            return List.of();
        }
        RegistryEntry<PlacedFeature> entry = world.getRegistryManager().getOrThrow(RegistryKeys.PLACED_FEATURE).getEntry(feature);
        return pieces.stream().filter(piece -> !entry.isIn(piece.decoration())).map(Piece::box).toList();
    }

    public static List<Piece> pieces(StructureWorldAccess world, ChunkPos center) {
        Set<StructureStart> starts = Collections.newSetFromMap(new IdentityHashMap<>());
        for (int dx = -REACH; dx <= REACH; dx++) {
            for (int dz = -REACH; dz <= REACH; dz++) {
                for (Map.Entry<Structure, LongSet> refs : world.getChunk(center.x + dx, center.z + dz).getStructureReferences().entrySet()) {
                    for (long ref : refs.getValue()) {
                        int x = ChunkPos.getPackedX(ref), z = ChunkPos.getPackedZ(ref);
                        // a neighbour's start can lie past the region's reach, where getChunk throws
                        if (!world.isChunkLoaded(x, z)) {
                            continue;
                        }
                        StructureStart start = world.getChunk(x, z, ChunkStatus.STRUCTURE_STARTS).getStructureStart(refs.getKey());
                        if (start != null && start.hasChildren()) {
                            starts.add(start);
                        }
                    }
                }
            }
        }
        int minX = ChunkSectionPos.getBlockCoord(center.x - REACH), maxX = ChunkSectionPos.getOffsetPos(center.x + REACH, 15);
        int minZ = ChunkSectionPos.getBlockCoord(center.z - REACH), maxZ = ChunkSectionPos.getOffsetPos(center.z + REACH, 15);
        Registry<Structure> structures = world.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE);
        return starts.stream().flatMap(start -> {
            TagKey<PlacedFeature> decoration = TagKey.of(RegistryKeys.PLACED_FEATURE,
                    structures.getId(start.getStructure()).withPrefixedPath("structure_decoration/"));
            return start.getChildren().stream()
                    .filter(piece -> piece.getBoundingBox().intersectsXZ(minX, minZ, maxX, maxZ))
                    .map(piece -> new Piece(box(world, piece, minX, minZ, maxX, maxZ), decoration));
        }).toList();
    }

    // Roads follow the ground, their own box stays flat
    private static BlockBox box(StructureWorldAccess world, StructurePiece piece, int minX, int minZ, int maxX, int maxZ) {
        BlockBox box = piece.getBoundingBox();
        if (!(piece instanceof PoolStructurePiece pool) || pool.getPoolElement().getProjection() != StructurePool.Projection.TERRAIN_MATCHING) {
            return box;
        }
        int lowest = box.getMinY(), highest = box.getMaxY();
        for (int x = Math.max(minX, box.getMinX()); x <= Math.min(maxX, box.getMaxX()); x++) {
            for (int z = Math.max(minZ, box.getMinZ()); z <= Math.min(maxZ, box.getMaxZ()); z++) {
                int ground = world.getTopY(Heightmap.Type.WORLD_SURFACE_WG, x, z) - 1;
                lowest = Math.min(lowest, ground);
                highest = Math.max(highest, ground + box.getBlockCountY());
            }
        }
        return new BlockBox(box.getMinX(), lowest, box.getMinZ(), box.getMaxX(), highest, box.getMaxZ());
    }
}
