package net.sevenstars.middleearth.features.generation.chunkgen;

import net.minecraft.registry.RegistryKey;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.block.registration.BlockRegistryME;
import net.sevenstars.middleearth.features.generation.biomes.SlopeMap;
import net.sevenstars.middleearth.common.weather.Climate;
import net.sevenstars.middleearth.common.weather.ClimateData;
import net.sevenstars.middleearth.config.WeatherConfigME;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedCustomBiome;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapRuntime;

import java.util.concurrent.ConcurrentHashMap;

// Where snow lies, from the climate's mean temperature at the ground (latitude, region, height), not from the biome.
// Below the snow line temperature snow lasts; between it and the patchy temperature lie patchy snow and snowy grass,
// wavering so the line never follows a contour. Steep faces keep their rock with snow on each ledge. Above freezing a
// biome's own painted snow is taken away. The dry northern and eastern ranges, where little snow falls, have their
// lasting-snow line from the climate data (snow_line, snow_lift), blended over about 1.5 km and applied to the
// range's own ground only. The ash lands never take snow.
public final class Snowline {
    public static final int NONE = Integer.MAX_VALUE;
    public static final float STEEP = 50;
    // 0 none, 1 snow cover, 2 rock with snow on the ledge, 3 snowy grass, 4 too warm for any snow
    public static final int BARE = 0, SNOW = 1, LEDGE = 2, SNOWY_GRASS = 3, WARM = 4;

    private static final int CELL = 512;
    private static final ConcurrentHashMap<Long, Float> BIAS = new ConcurrentHashMap<>();

    private Snowline() {}

    // the range lines move snow on the ranges themselves only: a plain beside a range keeps the climate's own snow,
    // so no edge is drawn across it where the range's correction fades out
    private static float temperature(RegistryKey<Biome> key, int x, int z, float y) {
        double waver = valueNoise(x / 170.0, z / 170.0) * 0.7 + valueNoise(x / 47.0, z / 47.0) * 0.3;
        float b = corrected(ClimateData.of(key)) ? bias(x, z) : 0;
        return Climate.mean(x, y, z) + b + (float) (waver * 3 - 1.5);
    }

    // a range with its own snow_line or snow_lift in the climate data
    private static boolean corrected(ClimateData.Entry e) {
        return !Float.isNaN(e.snowLine()) || e.snowLift() != null;
    }

    // degrees added to the climate's mean so its lasting line falls on the range's own, blended over 3x3 cells of 512
    private static float bias(int x, int z) {
        int cx = Math.floorDiv(x, CELL), cz = Math.floorDiv(z, CELL);
        double fx = (double) x / CELL - cx, fz = (double) z / CELL - cz;
        float a = cell(cx, cz), b = cell(cx + 1, cz), c = cell(cx, cz + 1), d = cell(cx + 1, cz + 1);
        return (float) ((a * (1 - fx) + b * fx) * (1 - fz) + (c * (1 - fx) + d * fx) * fz);
    }

    private static float cell(int cx, int cz) {
        long key = it.unimi.dsi.fastutil.HashCommon.mix(((long) cx << 32) ^ (cz & 0xFFFFFFFFL));
        Float v = BIAS.get(key);
        if (v != null) return v;
        MiddleEarthMapRuntime map = MiddleEarthMapRuntime.getInstance();
        if (map == null) return 0;
        float sum = 0;
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) {
                int x = cx * CELL + i * CELL, z = cz * CELL + j * CELL;
                MapBasedCustomBiome biome = map.getBiome(x, z);
                if (biome == null || biome.getBiomeKey() == null) continue;
                sum += sampleBias(ClimateData.of(biome.getBiomeKey()), x, z);
            }
        v = sum / 9;
        BIAS.put(key, v);
        return v;
    }

    private static float sampleBias(ClimateData.Entry e, int x, int z) {
        if (!Float.isNaN(e.snowLine())) return toLine(e.snowLine(), x, z);
        ClimateData.Lift lift = e.snowLift();
        if (lift == null) return 0;
        // the climate's own line raised by as much as the relief lifted the range, blending into a fixed line to the north
        float w = smooth((z - lift.northFromZ()) / (lift.northToZ() - lift.northFromZ()));
        return (1 - w) * toLine(lift.northLine(), x, z) + w * lift.at(z) * WeatherConfigME.HEIGHT_COOLING;
    }

    private static float toLine(float y, int x, int z) {
        return WeatherConfigME.SNOW_LINE_TEMP + (y - Climate.SEA_Y) * WeatherConfigME.HEIGHT_COOLING - Climate.mean(x, Climate.SEA_Y, z);
    }

    /** drops the cached range corrections after the config or climate data changes */
    public static void clearCache() {
        BIAS.clear();
    }

    public static int at(RegistryKey<Biome> key, int x, int z, float y, float angle) {
        // ash falls in the ash lands, never snow
        if (ClimateData.of(key).ashLand()) return WARM;
        float t = temperature(key, x, z, y);
        if (t >= WeatherConfigME.PATCHY_SNOW_TEMP + 1) return WARM;
        if (t >= WeatherConfigME.PATCHY_SNOW_TEMP) return BARE;
        if (t < WeatherConfigME.SNOW_LINE_TEMP) return angle < STEEP ? SNOW : LEDGE;
        // the band just below freezing: snow in drifts and hollows, the rest snowy grass
        float share = (WeatherConfigME.PATCHY_SNOW_TEMP - t) / (WeatherConfigME.PATCHY_SNOW_TEMP - WeatherConfigME.SNOW_LINE_TEMP);
        if (valueNoise(x / 23.0 + 91, z / 23.0 - 17) < share) return angle < STEEP ? SNOW : LEDGE;
        return SNOWY_GRASS;
    }

    // the same cover as a share for far views, fading through the patchy band, and steep faces keep a fifth of their
    // rock (the near block rings draw them 80% white), so a slope never flickers between snow and stone
    public static float cover(RegistryKey<Biome> key, int x, int z, float y, float angle) {
        if (ClimateData.of(key).ashLand()) return 0;
        float t = temperature(key, x, z, y);
        float h = smooth((WeatherConfigME.PATCHY_SNOW_TEMP - t) / (WeatherConfigME.PATCHY_SNOW_TEMP - WeatherConfigME.SNOW_LINE_TEMP));
        return h * (1 - 0.2f * smooth((angle - STEEP + 10) / 20f));
    }

    /** the ground a biome's painted snow stands in for when it is too warm to lie: its first slope block that isn't snow */
    public static Block thawed(SlopeMap slopes, Block fallback) {
        for (SlopeMap.SlopeData d : slopes.slopeDatas) {
            if (d.block != Blocks.SNOW_BLOCK && d.block != Blocks.POWDER_SNOW && d.block != BlockRegistryME.SNOWY_GRASS_BLOCK) return d.block;
        }
        return fallback;
    }

    private static float smooth(float t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    private static double valueNoise(double x, double z) {
        int xi = (int) Math.floor(x), zi = (int) Math.floor(z);
        double fx = x - xi, fz = z - zi;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = lattice(xi, zi), b = lattice(xi + 1, zi), c = lattice(xi, zi + 1), d = lattice(xi + 1, zi + 1);
        return (a + (b - a) * fx) * (1 - fz) + (c + (d - c) * fx) * fz;
    }

    private static double lattice(int x, int z) {
        long h = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h & 0xFFFFFF) / (double) 0xFFFFFF;
    }
}
