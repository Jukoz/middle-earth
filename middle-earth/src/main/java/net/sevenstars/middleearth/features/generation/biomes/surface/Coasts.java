package net.sevenstars.middleearth.features.generation.biomes.surface;

import net.minecraft.registry.RegistryKey;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.features.generation.biomes.BiomeDataConfigsME;
import net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME;
import net.sevenstars.middleearth.features.generation.biomes.SlopeMap;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapRuntime;

/**
 * Where land meets the sea. Ground the height blur sinks to the water line beside the sea is salt water (coast or
 * frozen sea), never a freshwater pond; ground just above it is the region's beach. The sea is looked for in rings
 * out to 256 blocks and remembered per 8-block cell, as both the biome source and the surface writer ask.
 */
public final class Coasts {
    public static final float WATER_RISE = 1.25f;
    public static final float BEACH_RISE = 3.5f;

    private static final int[] SEARCH_RADII = {64, 160, 256};
    private static final int DIRECTIONS = 12;
    private static final int CELL_SHIFT = 3;
    private static final int CACHE = 1 << 10;
    private static final byte NONE = 0, COAST = 1, FROZEN = 2;
    private static final ThreadLocal<long[]> KEYS = ThreadLocal.withInitial(() -> {
        long[] k = new long[CACHE];
        java.util.Arrays.fill(k, Long.MIN_VALUE);
        return k;
    });
    private static final ThreadLocal<byte[]> VALUES = ThreadLocal.withInitial(() -> new byte[CACHE]);

    public enum Shore {
        GONDOR(BiomeKeyRegistryME.BELFALAS_BEACH, BiomeDataConfigsME.whiteSandShores),
        LINDON(BiomeKeyRegistryME.LINDON_SHORES, BiomeDataConfigsME.gulfOfLhunShoresLayers),
        SOUTH(BiomeKeyRegistryME.CORSAIR_COASTS, BiomeDataConfigsME.sandShores),
        WEST(BiomeKeyRegistryME.WESTERN_SHORES, BiomeDataConfigsME.westernShores),
        NORTH(BiomeKeyRegistryME.NORTHERN_SHINGLE, BiomeDataConfigsME.northernShingle);

        public final RegistryKey<Biome> biome;
        public final SlopeMap slopes;

        Shore(RegistryKey<Biome> biome, SlopeMap slopes) {
            this.biome = biome;
            this.slopes = slopes;
        }
    }

    private Coasts() {
    }

    /** The salt water biome for a sunken column by the sea, or null when its nearest open water is not the sea. */
    public static RegistryKey<Biome> seaAt(MiddleEarthMapRuntime map, int x, int z) {
        byte sea = sea(map, x, z);
        return sea == COAST ? BiomeKeyRegistryME.OCEAN_COAST : sea == FROZEN ? BiomeKeyRegistryME.FROZEN_OCEAN : null;
    }

    /** The beach a land biome turns into a little above the sea. */
    public static Shore shoreOf(RegistryKey<Biome> land) {
        String name = land.getValue().getPath();
        if (name.startsWith("lindon")) return Shore.LINDON;
        if (name.startsWith("gondor") || name.startsWith("belfalas") || name.startsWith("lebennin") || name.startsWith("lamedon")
                || name.startsWith("ethir") || name.startsWith("tolfalas") || name.startsWith("blackroot") || name.startsWith("anorien")) return Shore.GONDOR;
        if (name.startsWith("harad") || name.startsWith("khand") || name.startsWith("umbar") || name.startsWith("harondor") || name.startsWith("corsair")) return Shore.SOUTH;
        if (name.contains("shingle") || name.contains("forod") || name.contains("forochel") || name.startsWith("northern_wastelands") || name.startsWith("tol_fuin")
                || name.startsWith("old_angmar") || name.equals("tundra")) return Shore.NORTH;
        return Shore.WEST;
    }

    /**
     * The surface slopes for a column of a map biome: the sea bed's where the sea has sunk it, the beach's just
     * above, otherwise the biome's own. Water biomes keep theirs.
     */
    public static SlopeMap slopesFor(MapBasedCustomBiome mapBiome, int x, int z, float groundY, SlopeMap own) {
        if (mapBiome == null || mapBiome.getBiome() == null) return own;
        RegistryKey<Biome> key = mapBiome.getBiomeKey();
        if (MapBasedBiomePool.waterBiomes.contains(key)) return own;
        float rise = groundY - mapBiome.getWaterHeight();
        if (rise > BEACH_RISE) return own;
        MiddleEarthMapRuntime map = MiddleEarthMapRuntime.getInstance();
        if (sea(map, x, z) == NONE) return own;
        return rise <= WATER_RISE ? BiomeDataConfigsME.ocean : shoreOf(key).slopes;
    }

    private static byte sea(MiddleEarthMapRuntime map, int x, int z) {
        int cx = x >> CELL_SHIFT, cz = z >> CELL_SHIFT;
        long key = ((long) cx << 32) | (cz & 0xFFFFFFFFL);
        int slot = (int) ((key * 0x9E3779B97F4A7C15L) >>> 54) & (CACHE - 1);
        long[] keys = KEYS.get();
        byte[] values = VALUES.get();
        if (keys[slot] == key) return values[slot];
        byte found = search(map, (cx << CELL_SHIFT) + 4, (cz << CELL_SHIFT) + 4);
        keys[slot] = key;
        values[slot] = found;
        return found;
    }

    private static byte search(MiddleEarthMapRuntime map, int x, int z) {
        for (int radius : SEARCH_RADII) {
            for (int d = 0; d < DIRECTIONS; d++) {
                double angle = d * (Math.PI * 2 / DIRECTIONS);
                MapBasedCustomBiome found = map.getBiome(x + (int) Math.round(Math.cos(angle) * radius), z + (int) Math.round(Math.sin(angle) * radius));
                if (found == null) continue;
                RegistryKey<Biome> key = found.getBiomeKey();
                if (key == BiomeKeyRegistryME.FROZEN_OCEAN) return FROZEN;
                if (key == BiomeKeyRegistryME.OCEAN || key == BiomeKeyRegistryME.OCEAN_COAST) return COAST;
            }
        }
        return NONE;
    }
}
