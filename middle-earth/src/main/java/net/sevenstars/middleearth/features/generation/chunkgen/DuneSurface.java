package net.sevenstars.middleearth.features.generation.chunkgen;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.RegistryKey;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.block.registration.BlockRegistryME;
import net.sevenstars.middleearth.features.dunes.DuneBlocks;
import net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME;
import net.sevenstars.middleearth.features.generation.chunkgen.map.HaradDesert;
import net.sevenstars.middleearth.features.generation.chunkgen.map.MiddleEarthHeightMap;

/**
 * The Harad desert's ground (heights in HaradDesert). A dune is regular sand all through, with dune sand
 * only as streaks along its crest and slip face, over a few courses of sandstone and then the layered dune rock. The
 * stone badlands are that layered rock: varnished where it stands proud, cut to the strata on its cliffs, with sand
 * and dune sand drifted over the low ground and patching the flat tops.
 */
public final class DuneSurface {
    private static final int SAND_UNDER = 4, SANDSTONE_COURSES = 3, STRATA = 10, MAX_FACE = 40;
    private static final float CLIFF = 38, DUNE_ROCK = 45;
    private static final BlockState SAND = Blocks.SAND.getDefaultState();
    private static final BlockState SANDSTONE = Blocks.SANDSTONE.getDefaultState();
    private static final BlockState DUNE_SAND = DuneBlocks.DUNE_SAND.getDefaultState();
    private static final BlockState VARNISHED = DuneBlocks.VARNISHED_DUNE_SANDSTONE.getDefaultState();
    private static final BlockState WATER = Blocks.WATER.getDefaultState();

    private DuneSurface() {
    }

    /** a Harad desert column's top block; the generator and the far view both use it. dune: duneAt's answer, or null */
    public static BlockState top(RegistryKey<Biome> key, int x, int z, float slope, double[] dune) {
        if (key == BiomeKeyRegistryME.HARAD_STONE_BADLANDS) {
            if (slope > CLIFF) return VARNISHED;
            // broad drifts of either sand, their edges dithered so the two blend into each other
            double tone = HaradDesert.patch(x, z, 90, 73) + 0.35 * HaradDesert.patch(x, z, 10, 74);
            BlockState drift = tone > 0.15 ? DUNE_SAND : SAND;
            // a mesa top or bench is bare varnished rock with blown sand here and there; the low ground is all drift
            if (HaradDesert.badlandsAt(x, z) >= 4) return HaradDesert.patch(x, z, 24, 75) > 0.3 ? drift : VARNISHED;
            return drift;
        }
        if (slope > DUNE_ROCK && HaradDesert.badlandsAt(x, z) > 2) return VARNISHED;
        if (dune == null) dune = HaradDesert.duneAt(x, z);
        boolean great = key == BiomeKeyRegistryME.HARAD_GREAT_DUNES;
        double patch = HaradDesert.patch(x, z, 40, 71);
        boolean crest = dune[1] > (great ? 0.7 : 0.78) && patch > (great ? 0.0 : 0.25);
        boolean slipFace = slope > 20 && patch > (great ? 0.2 : 0.45);
        return crest || slipFace ? DUNE_SAND : SAND;
    }

    /** the far view's top block for a column the map paints Harad desert, by its sub-biome; null anywhere else */
    public static Block farTop(RegistryKey<Biome> mapKey, int x, int z, float slope) {
        if (mapKey != BiomeKeyRegistryME.HARAD_DESERT) return null;
        if (HaradDesert.inOasis(x, z)) return BlockRegistryME.SILT_GRASS_BLOCK;
        double n = HaradDesert.field(x, z);
        RegistryKey<Biome> key = n < HaradDesert.BADLANDS_BELOW ? BiomeKeyRegistryME.HARAD_STONE_BADLANDS
                : n >= HaradDesert.GREAT_FROM ? BiomeKeyRegistryME.HARAD_GREAT_DUNES : BiomeKeyRegistryME.HARAD_DESERT;
        return top(key, x, z, slope, null).getBlock();
    }

    static boolean covers(RegistryKey<Biome> key) {
        return key == BiomeKeyRegistryME.HARAD_DESERT || key == BiomeKeyRegistryME.HARAD_GREAT_DUNES || key == BiomeKeyRegistryME.HARAD_STONE_BADLANDS;
    }

    static void write(CaveSampler caves, ColumnWriter out, MiddleEarthHeightMap.ChunkHeights heights, RegistryKey<Biome> key,
                      int x, int z, int posX, int posZ, int surfaceY, float slope, long seed) {
        int phase = (int) (seed & 3);
        if (key == BiomeKeyRegistryME.HARAD_STONE_BADLANDS) {
            badlands(caves, out, heights, x, z, posX, posZ, surfaceY, slope, phase);
            return;
        }
        // where a badlands mesa edge runs into the dunes its cliff stays bare rock
        if (slope > DUNE_ROCK && HaradDesert.badlandsAt(posX, posZ) > 2) {
            cliff(caves, out, heights, x, z, posX, posZ, surfaceY, phase);
            return;
        }
        double[] dune = HaradDesert.duneAt(posX, posZ);
        int y = surfaceY;
        set(caves, out, x, y--, z, posX, posZ, top(key, posX, posZ, slope, dune));
        for (int bottom = surfaceY - SAND_UNDER - (int) Math.ceil(dune[0]); y > bottom; y--) set(caves, out, x, y, z, posX, posZ, SAND);
        for (int i = 0; i < SANDSTONE_COURSES; i++, y--) set(caves, out, x, y, z, posX, posZ, SANDSTONE);
        for (int i = 0; i < STRATA; i++, y--) set(caves, out, x, y, z, posX, posZ, stratum(y, phase));
    }

    private static void badlands(CaveSampler caves, ColumnWriter out, MiddleEarthHeightMap.ChunkHeights heights, int x, int z,
                                 int posX, int posZ, int surfaceY, float slope, int phase) {
        if (slope > CLIFF) {
            cliff(caves, out, heights, x, z, posX, posZ, surfaceY, phase);
            return;
        }
        double raised = HaradDesert.badlandsAt(posX, posZ);
        int y = surfaceY;
        set(caves, out, x, y--, z, posX, posZ, top(BiomeKeyRegistryME.HARAD_STONE_BADLANDS, posX, posZ, slope, null));
        if (raised < 4) for (int i = 0; i < 2; i++, y--) set(caves, out, x, y, z, posX, posZ, SAND);
        for (int bottom = surfaceY - (int) Math.ceil(raised) - 6; y > bottom; y--) set(caves, out, x, y, z, posX, posZ, stratum(y, phase));
    }

    // a rock face shows the strata all the way down to the ground at its foot, varnish on the top course
    private static void cliff(CaveSampler caves, ColumnWriter out, MiddleEarthHeightMap.ChunkHeights heights, int x, int z,
                              int posX, int posZ, int surfaceY, int phase) {
        float here = heights.at(x, z);
        float foot = Math.min(Math.min(heights.at(x + 4, z), heights.at(x - 4, z)), Math.min(heights.at(x, z + 4), heights.at(x, z - 4)));
        int depth = Math.min(MAX_FACE, Math.max(STRATA, (int) Math.ceil(here - foot) + 3));
        set(caves, out, x, surfaceY, z, posX, posZ, VARNISHED);
        for (int y = surfaceY - 1; y > surfaceY - depth; y--) set(caves, out, x, y, z, posX, posZ, stratum(y, phase));
    }

    private static void set(CaveSampler caves, ColumnWriter out, int x, int y, int z, int posX, int posZ, BlockState state) {
        if (out.outOfHeightLimit(y)) return;
        int r = caves.sample(posX, y, posZ);
        if (r == CaveSampler.STONE) out.set(x, y, z, state);
        else if (r == CaveSampler.WATER) out.set(x, y, z, WATER);
    }

    static BlockState stratum(int y, int phase) {
        int band = Math.floorMod(y + phase, 7);
        return band < 3 ? DuneBlocks.DUNE_SANDSTONE.getDefaultState() : band < 5 ? DuneBlocks.DUNE_SAND_SLATE.getDefaultState()
                : band == 5 ? DuneBlocks.DUNE_SANDSTONE.getDefaultState() : VARNISHED;
    }
}
