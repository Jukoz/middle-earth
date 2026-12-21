package net.sevenstars.middleearth.client.render;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.color.world.BiomeColors;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.ColorResolver;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.client.settings.MeOptions;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedCustomBiome;
import net.sevenstars.middleearth.features.generation.biomes.surface.RiverStyles;
import net.sevenstars.middleearth.features.water.RiverFlow;
import net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME;
import net.sevenstars.middleearth.features.generation.biomes.surface.Coasts;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapRuntime;

import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Wide, soft biome tints. At 20 m a block vanilla's 15-block blend leaves hard seams between regions, so the colour is
 * vanilla's local blend (sub-biomes, glades and fields keep their look) shifted by how far the wide map average W
 * differs from the map biome P under the block: final = local + W - P. W and P come from the world map, not from the
 * loaded chunks, so the result never changes as chunks load and leaves no seams. W is a smooth-kernel average of map
 * biomes within the lever's radius, kept on a 4-block lattice per thread and bilinearly interpolated.
 * Rivers, ponds, lakes and seas take no part in grass and foliage, so banks wear the land's colour. Water near a
 * painted river is coloured as one river (see riverColor) instead of splitting at every biome it touches.
 */
@Environment(EnvType.CLIENT)
public final class WideBiomeBlend {
    private static final int[] RADII = {0, 32, 48, 64};
    private static final int LATTICE = 4;
    private static final int SAMPLE_STEP = 8;
    private static final Pattern WATER = Pattern.compile(".*(river|stream|pond|ocean|ocean_coast|lake|lake_shores|_sea|sea_of_rhun|rapids|delta|oasis|nen_hithoel|lake_evendim)$");

    private static final Pattern STILL_WATER = Pattern.compile(".*(ocean|ocean_coast|lake|lake_shores|_sea|sea_of_rhun|delta|nen_hithoel|shores|beach|shingle|coasts|lake_evendim)$");
    private static final int RIVER_CELL = 8;
    private static final int SIZE = 1 << 14;
    private static final ThreadLocal<Table> TABLES = ThreadLocal.withInitial(Table::new);
    private static volatile Palette palette;

    private static int appliedLevel = -1;
    private static int appliedFlow = -1;

    private WideBiomeBlend() {
    }

    /** Re-tints and re-meshes the loaded world when the colour or river lever moves (called on any lever change). */
    public static void settingChanged() {
        int level = MeOptions.colourBlend();
        int flow = MeOptions.riverFlowLook();
        if (appliedLevel == -1) appliedLevel = level;
        if (appliedFlow == -1) appliedFlow = flow;
        if (level == appliedLevel && flow == appliedFlow) return;
        appliedLevel = level;
        appliedFlow = flow;
        MinecraftClient client = MinecraftClient.getInstance();
        client.execute(() -> {
            if (client.world == null) return;
            client.world.reloadColor();
            client.worldRenderer.reload();
        });
    }

    /** The blended colour, or null to let vanilla run (lever at Vanilla, a resolver we leave alone, or no map). */
    public static Integer color(ClientWorld world, BlockPos pos, ColorResolver resolver) {
        int level = MeOptions.colourBlend();
        if (appliedLevel == -1) appliedLevel = level;
        if (appliedFlow == -1) appliedFlow = MeOptions.riverFlowLook();
        if (level <= 0) return null;
        int kind = resolver == BiomeColors.GRASS_COLOR ? 0 : resolver == BiomeColors.FOLIAGE_COLOR ? 1 : resolver == BiomeColors.WATER_COLOR ? 2 : -1;
        if (kind < 0) return null;
        RegistryEntry<Biome> here = BiomeCellCache.biome(world, pos);
        if (!here.getKey().map(k -> k.getValue().getNamespace().equals(MiddleEarth.MOD_ID)).orElse(false)) return null;
        Palette p = palette(world);
        if (p == null) return null;
        MiddleEarthMapRuntime map;
        try {
            map = MiddleEarthMapRuntime.getInstance();
        } catch (RuntimeException e) {
            return null;
        }

        boolean landOnly = kind != 2;
        int x = pos.getX(), z = pos.getZ();
        if (kind == 2 && !isStillWater(here) && RiverStyles.nearRiver(map, x, z)) {
            int river = riverColor(map, p, x, z);
            if (river != Integer.MIN_VALUE) return river;
        }
        RegistryKey<Biome> sea = kind == 2 ? Coasts.seaAt(map, x, z) : null;
        int foam = sea != null && MeOptions.riverFlowLook() > 0 ? FOAM[Math.max(0, RiverFlow.shoreDistance(x, z))] : 0;
        // the sea, its flooded fringe and its shores are coloured from the sea alone: the land's water colours stay
        // out of it, or a coast took the colour of the country behind it
        if (sea != null && (isSea(map.getBiome(x, z)) || isSeaOrShore(here))) {
            int c = wideAt(map, p, 3, level, x, z);
            if (c == Integer.MIN_VALUE) c = p.water(sea);
            if (c != Integer.MIN_VALUE) return foam > 0 ? toward(c, FOAM_COLOR, foam) : c;
        }
        int wide = wideAt(map, p, kind, level, x, z);
        if (wide == Integer.MIN_VALUE) return null;
        MapBasedCustomBiome under = map.getBiome(x, z);
        if (landOnly && p.isWater(under)) return wide & 0xFFFFFF;
        int point = p.color(under, kind);
        if (point == Integer.MIN_VALUE) return wide & 0xFFFFFF;
        int local = localBlend(world, pos, resolver, landOnly);
        int out = add(local, wide, point);
        return foam > 0 ? toward(out, FOAM_COLOR, foam) : out;
    }

    // vanilla's square blend over the Biome Blend setting, minus water biomes for grass and foliage
    private static int localBlend(ClientWorld world, BlockPos pos, ColorResolver resolver, boolean landOnly) {
        int radius = MinecraftClient.getInstance().options.getBiomeBlendRadius().getValue();
        BlockPos.Mutable at = new BlockPos.Mutable();
        int r = 0, g = 0, b = 0, n = 0, wr = 0, wg = 0, wb = 0, wn = 0;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                at.set(pos.getX() + dx, pos.getY(), pos.getZ() + dz);
                RegistryEntry<Biome> biome = BiomeCellCache.biome(world, at);
                int c = resolver.getColor(biome.value(), at.getX(), at.getZ());
                if (landOnly && isWaterKey(biome)) {
                    wr += c >> 16 & 255; wg += c >> 8 & 255; wb += c & 255; wn++;
                } else {
                    r += c >> 16 & 255; g += c >> 8 & 255; b += c & 255; n++;
                }
            }
        }
        if (n == 0) return (wr / wn) << 16 | (wg / wn) << 8 | wb / wn;
        return (r / n) << 16 | (g / n) << 8 | b / n;
    }

    private static int wideAt(MiddleEarthMapRuntime map, Palette p, int kind, int level, int x, int z) {
        int lx = Math.floorDiv(x, LATTICE), lz = Math.floorDiv(z, LATTICE);
        float fx = (x - lx * LATTICE) / (float) LATTICE, fz = (z - lz * LATTICE) / (float) LATTICE;
        int c00 = lattice(map, p, kind, level, lx, lz), c10 = lattice(map, p, kind, level, lx + 1, lz);
        int c01 = lattice(map, p, kind, level, lx, lz + 1), c11 = lattice(map, p, kind, level, lx + 1, lz + 1);
        if (c00 == Integer.MIN_VALUE || c10 == Integer.MIN_VALUE || c01 == Integer.MIN_VALUE || c11 == Integer.MIN_VALUE) return Integer.MIN_VALUE;
        int out = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            float top = (c00 >> shift & 255) * (1 - fx) + (c10 >> shift & 255) * fx;
            float bottom = (c01 >> shift & 255) * (1 - fx) + (c11 >> shift & 255) * fx;
            out |= Math.round(top * (1 - fz) + bottom * fz) << shift;
        }
        return out;
    }

    private static int lattice(MiddleEarthMapRuntime map, Palette p, int kind, int level, int lx, int lz) {
        Table t = TABLES.get();
        if (t.palette != p) t.reset(p);
        long key = (lx & 0x3FFFFFL) | (lz & 0x3FFFFFL) << 22 | (long) kind << 44 | (long) level << 46;
        int slot = (int) (mix(key) & (SIZE - 1));
        if (t.keys[slot] == key) return t.values[slot];
        int value = average(map, p, kind, RADII[level], lx * LATTICE, lz * LATTICE);
        t.keys[slot] = key;
        t.values[slot] = value;
        return value;
    }

    // smooth (1 - d^2/R^2)^2 kernel over map biomes on an 8-block grid
    private static int average(MiddleEarthMapRuntime map, Palette p, int kind, int radius, int cx, int cz) {
        float r = 0, g = 0, b = 0, w = 0, wr = 0, wg = 0, wb = 0, ww = 0;
        float r2 = radius * (float) radius;
        int bx = Math.floorDiv(cx, SAMPLE_STEP) * SAMPLE_STEP, bz = Math.floorDiv(cz, SAMPLE_STEP) * SAMPLE_STEP;
        for (int sx = bx - radius; sx <= bx + radius + SAMPLE_STEP; sx += SAMPLE_STEP) {
            for (int sz = bz - radius; sz <= bz + radius + SAMPLE_STEP; sz += SAMPLE_STEP) {
                float dx = sx - cx, dz = sz - cz, d2 = dx * dx + dz * dz;
                if (d2 >= r2) continue;
                float k = 1 - d2 / r2;
                k *= k;
                MapBasedCustomBiome biome = map.getBiome(sx, sz);
                if (kind == 3 && !isSea(biome)) continue;
                int c = p.color(biome, Math.min(kind, 2));
                if (c == Integer.MIN_VALUE) continue;
                if (kind < 2 && p.isWater(biome)) {
                    wr += k * (c >> 16 & 255); wg += k * (c >> 8 & 255); wb += k * (c & 255); ww += k;
                } else {
                    r += k * (c >> 16 & 255); g += k * (c >> 8 & 255); b += k * (c & 255); w += k;
                }
            }
        }
        if (w == 0) {
            if (ww == 0) return Integer.MIN_VALUE;
            r = wr; g = wg; b = wb; w = ww;
        }
        return Math.round(r / w) << 16 | Math.round(g / w) << 8 | Math.round(b / w);
    }

    // the sea paled towards white within a few blocks of a shore, where the waves break; indexed by blocks to land
    private static final int[] FOAM = {0, 0, 34, 0, 18, 0, 8, 0, 0};
    private static final int FOAM_COLOR = 0xDCE8EA;

    private static int toward(int from, int to, int percent) {
        int out = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int a = from >> shift & 255, b = to >> shift & 255;
            out |= (a + (b - a) * percent / 100) << shift;
        }
        return out;
    }

    private static int add(int local, int wide, int point) {
        int out = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int v = (local >> shift & 255) + (wide >> shift & 255) - (point >> shift & 255);
            out |= Math.max(0, Math.min(255, v)) << shift;
        }
        return out;
    }

    // A river's water takes one colour across its width: the water colour of the land it runs through, blended along
    // its course between 8-block cells so it shifts gradually where that land changes.
    private static int riverColor(MiddleEarthMapRuntime map, Palette p, int x, int z) {
        int cx = Math.floorDiv(x, RIVER_CELL), cz = Math.floorDiv(z, RIVER_CELL);
        float fx = (x - cx * RIVER_CELL) / (float) RIVER_CELL, fz = (z - cz * RIVER_CELL) / (float) RIVER_CELL;
        int c00 = p.water(RiverStyles.bankLand(map, cx * RIVER_CELL, cz * RIVER_CELL));
        int c10 = p.water(RiverStyles.bankLand(map, (cx + 1) * RIVER_CELL, cz * RIVER_CELL));
        int c01 = p.water(RiverStyles.bankLand(map, cx * RIVER_CELL, (cz + 1) * RIVER_CELL));
        int c11 = p.water(RiverStyles.bankLand(map, (cx + 1) * RIVER_CELL, (cz + 1) * RIVER_CELL));
        if (c00 == Integer.MIN_VALUE || c10 == Integer.MIN_VALUE || c01 == Integer.MIN_VALUE || c11 == Integer.MIN_VALUE) return Integer.MIN_VALUE;
        int out = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            float top = (c00 >> shift & 255) * (1 - fx) + (c10 >> shift & 255) * fx;
            float bottom = (c01 >> shift & 255) * (1 - fx) + (c11 >> shift & 255) * fx;
            out |= Math.round(top * (1 - fz) + bottom * fz) << shift;
        }
        return out;
    }

    private static boolean isSea(MapBasedCustomBiome biome) {
        RegistryKey<Biome> k = biome == null ? null : biome.getBiomeKey();
        return k == BiomeKeyRegistryME.OCEAN || k == BiomeKeyRegistryME.OCEAN_COAST || k == BiomeKeyRegistryME.FROZEN_OCEAN;
    }

    private static boolean isSeaOrShore(RegistryEntry<Biome> biome) {
        RegistryKey<Biome> k = biome.getKey().orElse(null);
        if (k == null) return false;
        if (k == BiomeKeyRegistryME.OCEAN || k == BiomeKeyRegistryME.OCEAN_COAST || k == BiomeKeyRegistryME.FROZEN_OCEAN) return true;
        for (Coasts.Shore shore : Coasts.Shore.values()) if (shore.biome == k) return true;
        return false;
    }

    // lakes, seas and coasts keep their own colour even where a river meets them
    private static boolean isStillWater(RegistryEntry<Biome> biome) {
        return biome.getKey().map(k -> STILL_WATER_CACHE.computeIfAbsent(k, key -> STILL_WATER.matcher(key.getValue().getPath()).matches())).orElse(false);
    }

    private static boolean isWaterKey(RegistryEntry<Biome> biome) {
        return biome.getKey().map(WideBiomeBlend::isWaterKey).orElse(false);
    }

    private static boolean isWaterKey(RegistryKey<Biome> key) {
        return WATER_CACHE.computeIfAbsent(key, k -> WATER.matcher(k.getValue().getPath()).matches());
    }

    // the names are matched once per biome: matching per block lookup was the largest cost of meshing a chunk
    private static final java.util.Map<RegistryKey<Biome>, Boolean> WATER_CACHE = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<RegistryKey<Biome>, Boolean> STILL_WATER_CACHE = new java.util.concurrent.ConcurrentHashMap<>();

    private static Palette palette(ClientWorld world) {
        Registry<Biome> registry = world.getRegistryManager().getOptional(RegistryKeys.BIOME).orElse(null);
        if (registry == null) return null;
        Palette p = palette;
        if (p == null || p.registry != registry) palette = p = new Palette(registry);
        return p;
    }

    /** Tint colours of map biomes per resolver, read once per biome registry (so a datapack reload picks up new ones). */
    private static final class Palette {
        final Registry<Biome> registry;
        final Map<MapBasedCustomBiome, int[]> colors = java.util.Collections.synchronizedMap(new IdentityHashMap<>());

        Palette(Registry<Biome> registry) {
            this.registry = registry;
        }

        int color(MapBasedCustomBiome biome, int kind) {
            if (biome == null || biome.getBiomeKey() == null) return Integer.MIN_VALUE;
            int[] c = colors.get(biome);
            if (c == null) {
                Biome mc = registry.get(biome.getBiomeKey());
                c = mc == null ? new int[]{Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE, 0}
                        : new int[]{mc.getGrassColorAt(0, 0), mc.getFoliageColor(), mc.getWaterColor(), isWaterKey(biome.getBiomeKey()) ? 1 : 0};
                colors.put(biome, c);
            }
            return c[kind];
        }

        final Map<RegistryKey<Biome>, Integer> waters = new java.util.concurrent.ConcurrentHashMap<>();

        int water(RegistryKey<Biome> key) {
            if (key == null) return Integer.MIN_VALUE;
            return waters.computeIfAbsent(key, k -> {
                Biome mc = registry.get(k);
                return mc == null ? Integer.MIN_VALUE : mc.getWaterColor();
            });
        }

        boolean isWater(MapBasedCustomBiome biome) {
            if (biome == null || biome.getBiomeKey() == null) return false;
            color(biome, 0);
            return colors.get(biome)[3] == 1;
        }
    }

    private static final class Table {
        final long[] keys = new long[SIZE];
        final int[] values = new int[SIZE];
        Palette palette;

        void reset(Palette p) {
            palette = p;
            Arrays.fill(keys, Long.MIN_VALUE);
        }
    }

    private static long mix(long v) {
        v = (v ^ (v >>> 33)) * 0xff51afd7ed558ccdL;
        v = (v ^ (v >>> 33)) * 0xc4ceb9fe1a85ec53L;
        return v ^ (v >>> 33);
    }
}
