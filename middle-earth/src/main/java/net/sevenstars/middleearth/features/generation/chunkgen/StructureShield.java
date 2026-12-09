package net.sevenstars.middleearth.features.generation.chunkgen;

import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.structure.Structure;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Drops feature writes inside structure pieces, so a neighbour chunk decorated later can't change a placed structure
public class StructureShield {
    private static final int TOP_LAYER = GenerationStep.Feature.TOP_LAYER_MODIFICATION.ordinal();

    // worldgen runs on worker threads
    private static final ThreadLocal<List<BlockBox>> CHUNK = new ThreadLocal<>();
    private static final ThreadLocal<List<BlockBox>> ACTIVE = new ThreadLocal<>();

    public static void around(StructureWorldAccess world, ChunkPos center, Runnable decorate) {
        CHUNK.set(pieceBoxes(world, center));
        try {
            decorate.run();
        } finally {
            CHUNK.remove();
            ACTIVE.remove();
        }
    }

    public static void setStep(int step) {
        ACTIVE.set(step < TOP_LAYER ? CHUNK.get() : null);
    }

    public static boolean blocks(BlockPos pos) {
        List<BlockBox> boxes = ACTIVE.get();
        return boxes != null && boxes.stream().anyMatch(box -> box.contains(pos));
    }

    // features reach the 3x3 around the chunk
    private static List<BlockBox> pieceBoxes(StructureWorldAccess world, ChunkPos center) {
        Set<StructureStart> starts = Collections.newSetFromMap(new IdentityHashMap<>());
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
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
        return starts.stream().flatMap(start -> start.getChildren().stream()).map(StructurePiece::getBoundingBox).toList();
    }
}
