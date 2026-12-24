package net.sevenstars.middleearth.features.generation.gen.structure;

import com.mojang.datafixers.util.Either;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructurePiecesCollector;
import net.minecraft.util.math.BlockBox;
import net.minecraft.world.Heightmap;
import net.minecraft.world.gen.structure.Structure;
import net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator;
import net.sevenstars.middleearth.features.generation.chunkgen.ShapedGround;
import net.sevenstars.middleearth.features.generation.chunkgen.map.MiddleEarthHeightMap;

import java.util.Optional;

// Keeps every structure on Middle-earth ground off water: the sea, lakes, and rivers standing above sea level
public final class StructureWater {
    // Small pieces of water are fine
    private static final int MAXIMUM_WATER_DEPTH = 2;
    // a stream a few blocks wide slips between wider samples
    private static final int SAMPLE_STEP = 4;
    private static final int BURIED_DEPTH = 4;

    private StructureWater() {}

    public static Optional<Structure.StructurePosition> keepOffWater(Structure.Context context, Optional<Structure.StructurePosition> planned) {
        if(planned.isEmpty() || !(context.chunkGenerator() instanceof MiddleEarthChunkGenerator))
            return planned;
        // Assembled here and handed on
        StructurePiecesCollector pieces = planned.get().generate();
        // ground shapers reach out over the land round a structure on purpose, shore included
        boolean flooded = pieces.toList().pieces().stream().filter(piece -> !(piece instanceof ShapedGround))
                .map(StructurePiece::getBoundingBox).anyMatch(box -> isFlooded(context, box));
        return flooded ? Optional.empty()
                : Optional.of(new Structure.StructurePosition(planned.get().position(), Either.right(pieces)));
    }

    private static boolean isFlooded(Structure.Context context, BlockBox box) {
        for(int x = box.getMinX(); x < box.getMaxX() + SAMPLE_STEP; x += SAMPLE_STEP) {
            for(int z = box.getMinZ(); z < box.getMaxZ() + SAMPLE_STEP; z += SAMPLE_STEP) {
                if(isFlooded(context, box, Math.min(x, box.getMaxX()), Math.min(z, box.getMaxZ())))
                    return true;
            }
        }
        return false;
    }

    // the same water level the chunk generator fills a column to
    private static boolean isFlooded(Structure.Context context, BlockBox box, int x, int z) {
        int ground = context.chunkGenerator().getHeight(x, z, Heightmap.Type.OCEAN_FLOOR_WG, context.world(), context.noiseConfig());
        if(box.getMaxY() < ground - BURIED_DEPTH)
            return false;
        int water = Math.max(MiddleEarthHeightMap.waterHeight(MiddleEarthHeightMap.getBiomeFromMap(x, z), x, z), MiddleEarthHeightMap.riverWaterY(x, z));
        return water + 1 - ground > MAXIMUM_WATER_DEPTH;
    }
}
