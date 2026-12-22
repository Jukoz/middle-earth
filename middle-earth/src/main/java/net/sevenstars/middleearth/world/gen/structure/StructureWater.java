package net.sevenstars.middleearth.world.gen.structure;

import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.math.BlockBox;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.gen.noise.NoiseConfig;
import net.sevenstars.middleearth.world.chunkgen.MiddleEarthChunkGenerator;

public final class StructureWater {
    private static final int BURIED_DEPTH = 4;

    private StructureWater() {}

    // Any water under any piece
    public static boolean isFlooded(StructureStart start, MiddleEarthChunkGenerator generator, HeightLimitView world, NoiseConfig noiseConfig) {
        for(StructurePiece piece : start.getChildren()) {
            if(isFlooded(piece.getBoundingBox(), generator, world, noiseConfig))
                return true;
        }
        return false;
    }

    private static boolean isFlooded(BlockBox box, MiddleEarthChunkGenerator generator, HeightLimitView world, NoiseConfig noiseConfig) {
        for(int x = box.getMinX(); x <= box.getMaxX(); x++) {
            for(int z = box.getMinZ(); z <= box.getMaxZ(); z++) {
                int ground = generator.getHeight(x, z, Heightmap.Type.OCEAN_FLOOR_WG, world, noiseConfig);
                // Water fills up to sea level
                if(ground <= generator.getSeaLevel() && box.getMaxY() >= ground - BURIED_DEPTH)
                    return true;
            }
        }
        return false;
    }
}
