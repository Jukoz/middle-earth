package net.sevenstars.middleearth.world.chunkgen;

import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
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
import java.util.function.BooleanSupplier;

// Drops feature writes inside structure pieces, so a neighbour chunk decorated later can't change a placed structure
public class StructureShield {
    private static final int TOP_LAYER = GenerationStep.Feature.TOP_LAYER_MODIFICATION.ordinal();

    // worldgen runs on worker threads
    private static final ThreadLocal<List<Piece>> CHUNK = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> EARLY = ThreadLocal.withInitial(() -> false);
    private static final ThreadLocal<List<Piece>> ACTIVE = new ThreadLocal<>();

    // decoration is the placed_feature tag <structure namespace>:structure_decoration/<structure path>
    private record Piece(BlockBox box, TagKey<PlacedFeature> decoration) {}

    public static void around(StructureWorldAccess world, ChunkPos center, Runnable generate) {
        CHUNK.set(pieces(world, center));
        try {
            generate.run();
        } finally {
            CHUNK.remove();
            EARLY.remove();
        }
    }

    public static void setStep(int step) {
        EARLY.set(step < TOP_LAYER);
    }

    public static boolean decorate(StructureWorldAccess world, PlacedFeature feature, BooleanSupplier generate) {
        List<Piece> pieces = CHUNK.get();
        if (pieces == null || pieces.isEmpty() || !EARLY.get()) {
            return generate.getAsBoolean();
        }
        RegistryEntry<PlacedFeature> entry = world.getRegistryManager().getOrThrow(RegistryKeys.PLACED_FEATURE).getEntry(feature);
        ACTIVE.set(pieces.stream().filter(piece -> !entry.isIn(piece.decoration())).toList());
        try {
            return generate.getAsBoolean();
        } finally {
            ACTIVE.remove();
        }
    }

    public static boolean blocks(BlockPos pos) {
        List<Piece> active = ACTIVE.get();
        return active != null && active.stream().anyMatch(piece -> piece.box().contains(pos));
    }

    // features reach the 3x3 around the chunk
    private static List<Piece> pieces(StructureWorldAccess world, ChunkPos center) {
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
        Registry<Structure> structures = world.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE);
        return starts.stream().flatMap(start -> {
            TagKey<PlacedFeature> decoration = TagKey.of(RegistryKeys.PLACED_FEATURE,
                    structures.getId(start.getStructure()).withPrefixedPath("structure_decoration/"));
            return start.getChildren().stream().map(piece -> new Piece(piece.getBoundingBox(), decoration));
        }).toList();
    }
}
