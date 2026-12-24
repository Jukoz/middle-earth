package net.sevenstars.middleearth.features.generation.chunkgen.map;

import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapUtils;

/**
 * The level the world generator fills natural water to in a column: its lake or river level, or a hand-drawn stream's
 * top. Read from the fixed map data only, so it is safe on any thread and the same in every world of the map.
 */
public final class GeneratedWater {
    private GeneratedWater() {
    }

    /** the top y of the column's generated water, or Integer.MIN_VALUE where none was generated or off the map */
    public static int level(int x, int z) {
        try {
            if (!MiddleEarthMapUtils.getInstance().isWorldCoordinateInBorder(x, z)) return Integer.MIN_VALUE;
            int w = Math.max(MiddleEarthHeightMap.waterHeight(MiddleEarthHeightMap.getBiomeFromMap(x, z), x, z), MiddleEarthHeightMap.riverWaterY(x, z));
            int ground = (int) (net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator.DIRT_HEIGHT + MiddleEarthHeightMap.getHeight(x, z));
            w = w > ground ? w : Integer.MIN_VALUE;
            return Math.max(w, LoreStreams.waterTop(x, z));
        } catch (RuntimeException e) {
            return Integer.MIN_VALUE;
        }
    }

    /** the highest generated level in a column or beside it (shore water spreads a level one column sideways) */
    public static int levelAround(int x, int z) {
        int w = level(x, z);
        w = Math.max(w, level(x + 1, z));
        w = Math.max(w, level(x - 1, z));
        w = Math.max(w, level(x, z + 1));
        return Math.max(w, level(x, z - 1));
    }
}
