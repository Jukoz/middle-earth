package net.sevenstars.middleearth.features.generation.biomes.caves;

import net.minecraft.registry.RegistryKey;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME;
import net.sevenstars.middleearth.features.generation.noise.BlendedNoise;

// which deep biome a column belongs to, biome source and chunk generation both ask, so they agree. Regions have no
// walls between them: within BLEND of a border both regions' caves run into each other
public final class DeepThemes {
    public enum Theme {
        WET(BiomeKeyRegistryME.NAMELESS_DEEPS),
        GNAWED(BiomeKeyRegistryME.GNAWED_TUNNELS),
        GROTTO(BiomeKeyRegistryME.GLOWWORM_GROTTO);

        public final RegistryKey<Biome> biome;

        Theme(RegistryKey<Biome> biome) {
            this.biome = biome;
        }
    }

    // thresholds of noise that is evenly spread between -1 and 1: the top tenth is grotto, a third of the rest gnawed
    private static final double REGION_SCALE = 420;
    private static final double GROTTO_SCALE = 260;
    private static final double GROTTO_FROM = 0.42;
    private static final double GNAWED_FROM = 0.125;
    private static final long GROTTO_OFFSET = 71003;
    private static final long REGION_OFFSET = 9000;
    public static final float BLEND = 16;
    private static final float FAR = BLEND + 1;
    private static final float BORDER = 3; // kept clear by lakes and their rivers
    private static final int SLOPE_STEP = 2;

    private static final double ISLAND_SCALE = 22;
    private static final double ISLAND_FROM = 0.35;
    private static final long ISLAND_OFFSET = 12907;

    private DeepThemes() {
    }

    public static Theme at(int x, int z, long seed) {
        if(BlendedNoise.noise((x + seed + GROTTO_OFFSET) / GROTTO_SCALE, (z + seed + GROTTO_OFFSET) / GROTTO_SCALE) > GROTTO_FROM) return Theme.GROTTO;
        if(BlendedNoise.noise((x + seed + REGION_OFFSET) / REGION_SCALE, (z + seed + REGION_OFFSET) / REGION_SCALE) > GNAWED_FROM) return Theme.GNAWED;
        return Theme.WET;
    }

    // a passage of this radius centred here stays clear of the border walls
    public static boolean clear(int x, int z, long seed, float radius) {
        return borderDistance(x, z, seed) >= BORDER + radius;
    }

    public static boolean border(int x, int z, long seed) {
        return borderDistance(x, z, seed) < BORDER;
    }

    // the region across the nearest border, or the column's own when none lies within BLEND
    public static Theme across(int x, int z, long seed) {
        Theme own = at(x, z, seed);
        for (float r = BLEND / 2; r <= BLEND; r += BLEND / 2) {
            for (int i = 0; i < 8; i++) {
                double angle = i * Math.PI / 4;
                Theme other = at(x + (int) Math.round(Math.cos(angle) * r), z + (int) Math.round(Math.sin(angle) * r), seed);
                if (other != own) return other;
            }
        }
        return own;
    }

    // blocks to the nearest border, from each field's distance to its threshold over its slope; capped past BLEND
    public static float borderDistance(int x, int z, long seed) {
        float grotto = grottoDistance(x, z, seed);
        if (field(x, z, seed, GROTTO_OFFSET, GROTTO_SCALE) > GROTTO_FROM) return grotto;
        return Math.min(grotto, distanceTo(x, z, seed, REGION_OFFSET, REGION_SCALE, GNAWED_FROM));
    }

    public static float grottoDistance(int x, int z, long seed) {
        return distanceTo(x, z, seed, GROTTO_OFFSET, GROTTO_SCALE, GROTTO_FROM);
    }

    private static double field(int x, int z, long seed, long offset, double scale) {
        return BlendedNoise.noise((x + seed + offset) / scale, (z + seed + offset) / scale);
    }

    private static float distanceTo(int x, int z, long seed, long offset, double scale, double from) {
        double gx = (field(x + SLOPE_STEP, z, seed, offset, scale) - field(x - SLOPE_STEP, z, seed, offset, scale)) / (2 * SLOPE_STEP);
        double gz = (field(x, z + SLOPE_STEP, seed, offset, scale) - field(x, z - SLOPE_STEP, seed, offset, scale)) / (2 * SLOPE_STEP);
        double slope = Math.sqrt(gx * gx + gz * gz);
        double over = Math.abs(field(x, z, seed, offset, scale) - from);
        return slope < 1e-7 ? FAR : (float) Math.min(FAR, over / slope);
    }

    // stone showing through the shallow water of the grotto
    public static boolean island(int x, int z, long seed) {
        return BlendedNoise.noise((x + seed + ISLAND_OFFSET) / ISLAND_SCALE, (z + seed + ISLAND_OFFSET) / ISLAND_SCALE) > ISLAND_FROM;
    }
}
