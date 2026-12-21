package net.sevenstars.middleearth.features.generation.biomes.surface;

import net.minecraft.registry.RegistryKey;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapRuntime;

import java.util.EnumMap;
import java.util.Map;

/**
 * A painted river takes the character of the land it runs through: the map only says "river", and this picks the
 * river biome (water colour, bed, banks' plants) from the land biomes found in rings round it. The Great River,
 * the Morgulduin and Nurn's waters are painted as their own and keep it. Picks are remembered per 8-block cell.
 */
public final class RiverStyles {
    public enum Style {
        LOWLAND(BiomeKeyRegistryME.RIVER),
        MOUNTAIN(BiomeKeyRegistryME.MOUNTAIN_STREAM),
        WOODLAND(BiomeKeyRegistryME.WOODLAND_RIVER),
        MIRKWOOD(BiomeKeyRegistryME.MIRKWOOD_RIVER),
        MARSH(BiomeKeyRegistryME.MARSH_RIVER),
        SOUTH(BiomeKeyRegistryME.SOUTHERN_RIVER),
        COLD(BiomeKeyRegistryME.COLD_RIVER),
        BLIGHTED(BiomeKeyRegistryME.BLIGHTED_RIVER),
        NURN(BiomeKeyRegistryME.NURN_RIVER),
        MORGUL(BiomeKeyRegistryME.MORGUL_RIVER);

        public final RegistryKey<Biome> biome;

        Style(RegistryKey<Biome> biome) {
            this.biome = biome;
        }
    }

    private static final int[] RADII = {32, 64, 128, 192};
    private static final int DIRECTIONS = 8;
    private static final int CELL_SHIFT = 3;
    private static final int CACHE = 1 << 10;
    private static final ThreadLocal<long[]> KEYS = ThreadLocal.withInitial(() -> {
        long[] k = new long[CACHE];
        java.util.Arrays.fill(k, Long.MIN_VALUE);
        return k;
    });
    private static final ThreadLocal<Pick[]> VALUES = ThreadLocal.withInitial(() -> new Pick[CACHE]);

    private record Pick(Style style, RegistryKey<Biome> land) {
    }

    private RiverStyles() {
    }

    public static boolean styled(RegistryKey<Biome> painted) {
        return painted == BiomeKeyRegistryME.RIVER || painted == BiomeKeyRegistryME.MIRKWOOD_RIVER;
    }

    /** Rivers cut as a channel of their own width (RiverChannels): the plain rivers, and the Great River's painted band. */
    public static boolean channelled(RegistryKey<Biome> painted) {
        return styled(painted) || painted == BiomeKeyRegistryME.GREAT_RIVER;
    }

    /** The river biome for a column painted as a plain river; any other biome is returned as is. */
    public static RegistryKey<Biome> styleAt(MiddleEarthMapRuntime map, int x, int z, RegistryKey<Biome> painted) {
        if (!styled(painted)) return painted;
        return pick(map, x, z, painted).style.biome;
    }

    /** The land a painted river's dry ground belongs to now that its channel is narrow (see RiverChannels). */
    public static RegistryKey<Biome> landAt(MiddleEarthMapRuntime map, int x, int z, RegistryKey<Biome> painted) {
        RegistryKey<Biome> land = pick(map, x, z, painted).land;
        return land != null ? land : painted;
    }

    private static final int[] NEAR_RADII = {8, 16, 24};
    private static final ThreadLocal<long[]> NEAR_KEYS = ThreadLocal.withInitial(() -> {
        long[] k = new long[CACHE];
        java.util.Arrays.fill(k, Long.MIN_VALUE);
        return k;
    });
    private static final ThreadLocal<byte[]> NEAR_VALUES = ThreadLocal.withInitial(() -> new byte[CACHE]);

    /** Whether a painted river lies within 24 blocks, remembered per 8-block cell. */
    public static boolean nearRiver(MiddleEarthMapRuntime map, int x, int z) {
        int cx = x >> CELL_SHIFT, cz = z >> CELL_SHIFT;
        long key = ((long) cx << 32) | (cz & 0xFFFFFFFFL);
        int slot = (int) ((key * 0x9E3779B97F4A7C15L) >>> 54) & (CACHE - 1);
        long[] keys = NEAR_KEYS.get();
        byte[] values = NEAR_VALUES.get();
        if (keys[slot] != key) {
            keys[slot] = key;
            values[slot] = (byte) (searchNear(map, (cx << CELL_SHIFT) + 4, (cz << CELL_SHIFT) + 4) ? 1 : 0);
        }
        return values[slot] != 0;
    }

    /** The land a river runs through at a point: the commonest land biome around it. */
    public static RegistryKey<Biome> bankLand(MiddleEarthMapRuntime map, int x, int z) {
        return pick(map, x, z, BiomeKeyRegistryME.RIVER).land;
    }

    private static boolean searchNear(MiddleEarthMapRuntime map, int x, int z) {
        MapBasedCustomBiome here = map.getBiome(x, z);
        if (here != null && styled(here.getBiomeKey())) return true;
        for (int radius : NEAR_RADII) {
            for (int d = 0; d < DIRECTIONS; d++) {
                double angle = d * (Math.PI * 2 / DIRECTIONS);
                MapBasedCustomBiome found = map.getBiome(x + (int) Math.round(Math.cos(angle) * radius), z + (int) Math.round(Math.sin(angle) * radius));
                if (found != null && styled(found.getBiomeKey())) return true;
            }
        }
        return false;
    }

    private static Pick pick(MiddleEarthMapRuntime map, int x, int z, RegistryKey<Biome> painted) {
        int cx = x >> CELL_SHIFT, cz = z >> CELL_SHIFT;
        long key = ((long) cx << 32) | (cz & 0xFFFFFFFFL);
        int slot = (int) ((key * 0x9E3779B97F4A7C15L) >>> 54) & (CACHE - 1);
        long[] keys = KEYS.get();
        Pick[] values = VALUES.get();
        if (keys[slot] != key) {
            keys[slot] = key;
            values[slot] = search(map, (cx << CELL_SHIFT) + 4, (cz << CELL_SHIFT) + 4, painted);
        }
        return values[slot];
    }

    // the commonest style among land in the nearest ring that has any
    private static Pick search(MiddleEarthMapRuntime map, int x, int z, RegistryKey<Biome> painted) {
        Map<Style, Integer> votes = new EnumMap<>(Style.class);
        Map<RegistryKey<Biome>, Integer> lands = new java.util.HashMap<>();
        for (int radius : RADII) {
            for (int d = 0; d < DIRECTIONS; d++) {
                double angle = d * (Math.PI * 2 / DIRECTIONS);
                MapBasedCustomBiome found = map.getBiome(x + (int) Math.round(Math.cos(angle) * radius), z + (int) Math.round(Math.sin(angle) * radius));
                if (found == null || found.getBiomeKey() == null) continue;
                RegistryKey<Biome> land = found.getBiomeKey();
                if (wet().contains(land)) continue;
                votes.merge(of(land), 1, Integer::sum);
                lands.merge(land, 1, Integer::sum);
            }
            if (!votes.isEmpty()) break;
        }
        Style best = painted == BiomeKeyRegistryME.MIRKWOOD_RIVER ? Style.MIRKWOOD : Style.LOWLAND;
        int most = 0;
        for (Map.Entry<Style, Integer> vote : votes.entrySet()) {
            if (vote.getValue() > most) {
                most = vote.getValue();
                best = vote.getKey();
            }
        }
        RegistryKey<Biome> land = null;
        most = 0;
        for (Map.Entry<RegistryKey<Biome>, Integer> vote : lands.entrySet()) {
            if (vote.getValue() > most) {
                most = vote.getValue();
                land = vote.getKey();
            }
        }
        return new Pick(best, land);
    }

    private static final java.util.concurrent.ConcurrentHashMap<RegistryKey<Biome>, Style> STYLE_OF = new java.util.concurrent.ConcurrentHashMap<>();
    private static volatile java.util.Set<RegistryKey<Biome>> wet;

    // the pool's water and river lists, as a set, made once they are filled
    private static java.util.Set<RegistryKey<Biome>> wet() {
        java.util.Set<RegistryKey<Biome>> w = wet;
        if (w == null) {
            w = new java.util.HashSet<>(MapBasedBiomePool.waterBiomes);
            w.addAll(MapBasedBiomePool.riverbiomes);
            w.add(BiomeKeyRegistryME.GREAT_RIVER);
            wet = w;
        }
        return w;
    }

    public static Style of(RegistryKey<Biome> land) {
        return STYLE_OF.computeIfAbsent(land, RiverStyles::classify);
    }

    private static Style classify(RegistryKey<Biome> land) {
        String n = land.getValue().getPath();
        if (n.startsWith("morgul")) return Style.MORGUL;
        if (n.contains("nurn")) return Style.NURN;
        if (n.startsWith("mordor") || n.startsWith("gorgoroth") || n.startsWith("udun") || n.startsWith("ered_lithui") || n.startsWith("ephel_duath")
                || n.startsWith("mount_doom") || n.startsWith("torogwaith") || n.startsWith("brown_lands") || n.startsWith("dagorlad")
                || n.startsWith("desolated") || n.startsWith("ithilien_wastes") || n.startsWith("dead_marshes")) return Style.BLIGHTED;
        if (n.contains("woodland")) return Style.WOODLAND;
        if (n.contains("mirkwood") || n.startsWith("webbed") || n.startsWith("taur_nu_fuin") || n.startsWith("dol_guldur")
                || n.startsWith("fangorn") || n.startsWith("the_old_forest")) return Style.MIRKWOOD;
        if (n.contains("marsh") || n.contains("swamp") || n.startsWith("nindalf") || n.startsWith("ethir") || n.startsWith("trollshaws")) return Style.MARSH;
        if (n.startsWith("harad") || n.startsWith("khand") || n.startsWith("umbar") || n.startsWith("harondor") || n.startsWith("corsair")) return Style.SOUTH;
        if (n.contains("forod") || n.contains("forochel") || n.startsWith("northern_wastelands") || n.startsWith("old_angmar")
                || n.startsWith("withered_heath") || n.startsWith("gundabad_")) return Style.COLD;
        if (n.contains("mountain") || n.contains("peaks") || n.startsWith("caradhras") || n.startsWith("celebdil") || n.startsWith("fanuidhol")
                || n.startsWith("iron_hills") || n.startsWith("iron_foothills") || n.startsWith("mount_gundabad") || n.startsWith("hills_of_evendim")
                || n.startsWith("emyn_muil")) return Style.MOUNTAIN;
        return Style.LOWLAND;
    }
}
