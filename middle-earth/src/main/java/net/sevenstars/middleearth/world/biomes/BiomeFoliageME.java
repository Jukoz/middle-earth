package net.sevenstars.middleearth.world.biomes;

import net.minecraft.world.biome.Biome;

public class BiomeFoliageME {
    private static final int DEFAULT_FOLIAGE = 5875248;

    public static int getColor(Biome biome) {
        int color = biome.getFoliageColor();
        // Dedicated servers have no foliage colour map and read 0
        return color == 0 ? DEFAULT_FOLIAGE : color;
    }
}
