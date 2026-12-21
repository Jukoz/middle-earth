package net.sevenstars.middleearth.client.render;

import it.unimi.dsi.fastutil.HashCommon;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeAccess;
import net.sevenstars.middleearth.mixin.perf.BiomeAccessAccessor;

/**
 * Biome tint blending asks for the biome at every block of a 5x5 window, so each block position gets its seeded
 * fuzzy-cell pick (BiomeAccess.getBiome's costly part) recomputed about 25 times. The pick depends only on the seed and
 * the position, so each meshing thread remembers it; the biome itself is still read live from the chunk.
 */
@Environment(EnvType.CLIENT)
public final class BiomeCellCache {
    private static final int SIZE = 1 << 13;
    private static final ThreadLocal<Table> TABLES = ThreadLocal.withInitial(Table::new);

    private BiomeCellCache() {
    }

    public static RegistryEntry<Biome> biome(World world, BlockPos pos) {
        Table table = TABLES.get();
        long seed = ((BiomeAccessAccessor) world.getBiomeAccess()).middleearth$seed();
        if (table.access == null || table.seed != seed) table.reset(seed);
        long key = pos.asLong();
        int slot = (int) HashCommon.mix(key) & (SIZE - 1);
        int cx, cy, cz;
        if (table.keys[slot] == key) {
            cx = table.cellX[slot];
            cy = table.cellY[slot];
            cz = table.cellZ[slot];
        } else {
            table.access.getBiome(pos); // runs vanilla's pick, which lands in the capturing storage
            cx = table.cellX[slot] = table.lastX;
            cy = table.cellY[slot] = table.lastY;
            cz = table.cellZ[slot] = table.lastZ;
            table.keys[slot] = key;
        }
        return world.getBiomeForNoiseGen(cx, cy, cz);
    }

    private static final class Table {
        final long[] keys = new long[SIZE];
        final int[] cellX = new int[SIZE];
        final int[] cellY = new int[SIZE];
        final int[] cellZ = new int[SIZE];
        BiomeAccess access;
        long seed;
        int lastX, lastY, lastZ;

        void reset(long seed) {
            this.seed = seed;
            java.util.Arrays.fill(keys, Long.MIN_VALUE); // x = -2^25, beyond any world border
            access = new BiomeAccess((x, y, z) -> {
                lastX = x;
                lastY = y;
                lastZ = z;
                return null;
            }, seed);
        }
    }
}
