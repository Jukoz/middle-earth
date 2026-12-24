package net.sevenstars.middleearth.features.generation.chunkgen;

/**
 * A code-built structure piece that sculpts the terrain round it with its own profile (a hill under a fortress, say),
 * so the ground keeps the biome's own surface and everything after the noise treats it as land. The piece's bounding
 * box has to cover the shaped area, so the chunks there hold a reference to it.
 */
public interface ShapedGround {
    /** The ground height at x, z, relative to DIRT_HEIGHT as the height map gives it, from the height there so far. */
    float shapeGround(int x, int z, float height);
}
