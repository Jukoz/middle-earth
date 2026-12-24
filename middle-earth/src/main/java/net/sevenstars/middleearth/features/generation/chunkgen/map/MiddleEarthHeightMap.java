package net.sevenstars.middleearth.features.generation.chunkgen.map;

import net.sevenstars.middleearth.features.generation.map.RiverChannels;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec2f;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.features.generation.biomes.BiomeGenerationData;
import net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME;
import net.sevenstars.middleearth.features.generation.biomes.surface.SubBiome;
import net.sevenstars.middleearth.features.generation.biomes.surface.SubBiomes;
import net.sevenstars.middleearth.features.generation.biomes.surface.BiomeSourceME;
import net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator;
import net.sevenstars.middleearth.features.generation.chunkgen.OrodruinCrater;
import net.sevenstars.middleearth.features.generation.noise.BlendedNoise;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedBiomePool;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedCustomBiome;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapConfigs;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapRuntime;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapUtils;

import java.util.Arrays;

public final class MiddleEarthHeightMap {
    private static final int SMOOTH_BRUSH_SIZE = 4;
    private static final int LATTICE = 4;
    private static final int PERLIN_STRETCH_X = 210;
    private static final int PERLIN_STRETCH_Y = 180;
    private static final int PERLIN_STRETCH_X2 = 37;
    private static final int PERLIN_STRETCH_Y2 = 37;
    private static final int PERLIN_HEIGHT_RANGE = 53;
    private static final float MOUNTAIN_HEIGHT_RANGE = 3.5f;
    private static final float MOUNTAIN_EXPONENTIAL_HEIGHT = 1.02f;
    static final int MOUNTAIN_START_HEIGHT = 32;
    private static final int PERLIN_HEIGHT_OFFSET = 8;
    private static final int WATER_MAX = 24;
    private static final float WATER_MULTIPLIER = 0.65f;
    private static final float WATER_PERLIN_DIVIDER = 3.6f;
    private static final float RIVER_FADE = 10; // river depth at which hills and landforms are gone
    private static final int PIXEL_WEIGHT = MiddleEarthMapConfigs.PIXEL_WEIGHT;
    private static MiddleEarthMapRuntime middleEarthMapRuntime;
    private static Float defaultWeightHeight = null;


    // above the start the terrain bends towards the ceiling, as y values
    private static final int SOFT_CEILING_START = ReliefLayer.ENABLED ? 781 : 640;
    private static final int SOFT_CEILING = ReliefLayer.ENABLED ? 798 : 690;

    private static Long SEED;
    private MiddleEarthHeightMap() {
    }

    public static void setSeed(long newSeed){
        if(SEED == null || newSeed != SEED){
            SEED = newSeed;
        }
    }

    public static Long getSeed(){
        if(SEED == null)
            return 0L;
        return SEED;
    }

    private static MiddleEarthMapRuntime map() {
        if(middleEarthMapRuntime == null) middleEarthMapRuntime = MiddleEarthMapRuntime.getInstance();
        return middleEarthMapRuntime;
    }

    // the height map's channels: red the land height, green the noise strength, blue the river depth
    private static int landChannel(int rgb) {
        return (rgb >> 16) & 0xFF;
    }

    private static int noiseChannel(int rgb) {
        return (rgb >> 8) & 0xFF;
    }

    private static int riverChannel(int rgb) {
        return rgb & 0xFF;
    }

    static float riverDepth(int x, int z) {
        return RiverChannels.fadeDepth(riverChannel(map().getHeightRgb(x, z)));
    }

    // 1 away from rivers, down to 0 where the river is RIVER_FADE deep
    static float riverFade(float riverDepth) {
        return Math.max(0, 1 - riverDepth / RIVER_FADE);
    }

    // A channel's water surface, as a land height: the river's own level along its course (RiverProfile). Off it, the
    // valley floor within SURFACE_REACH blocks less a block, on a 4-block lattice blended between.
    private static final int SURFACE_CELL = 4;
    private static final int SURFACE_REACH = 6;
    private static final int SURFACE_STEP = 3;
    private static final float PLUNGE_PER_DROP = 0.6f;
    private static final float PLUNGE_MAX = 6;
    private static final int SURFACE_CACHE = 1 << 12;
    private static final ThreadLocal<long[]> SURFACE_KEYS = ThreadLocal.withInitial(() -> {
        long[] k = new long[SURFACE_CACHE];
        java.util.Arrays.fill(k, Long.MIN_VALUE);
        return k;
    });
    private static final ThreadLocal<float[]> SURFACE_VALUES = ThreadLocal.withInitial(() -> new float[SURFACE_CACHE]);

    private static float rawLand(int x, int z) {
        return ReliefLayer.ENABLED ? ReliefLayer.height(x, z) : landChannel(map().getHeightRgb(x, z));
    }

    private static float surfaceNode(int cx, int cz) {
        long key = ((long) cx << 32) | (cz & 0xFFFFFFFFL);
        int slot = (int) ((key * 0x9E3779B97F4A7C15L) >>> 52) & (SURFACE_CACHE - 1);
        long[] keys = SURFACE_KEYS.get();
        float[] values = SURFACE_VALUES.get();
        if (keys[slot] == key) return values[slot];
        int x = cx * SURFACE_CELL, z = cz * SURFACE_CELL;
        float low = Float.MAX_VALUE;
        for (int dz = -SURFACE_REACH; dz <= SURFACE_REACH; dz += SURFACE_STEP)
            for (int dx = -SURFACE_REACH; dx <= SURFACE_REACH; dx += SURFACE_STEP)
                if (dx * dx + dz * dz <= SURFACE_REACH * SURFACE_REACH) low = Math.min(low, rawLand(x + dx, z + dz));
        float surface = Math.max(RiverChannels.seaLine(), low - 1);
        keys[slot] = key;
        values[slot] = surface;
        return surface;
    }

    private static final java.util.Set<RegistryKey<Biome>> WETLANDS = java.util.Set.of(BiomeKeyRegistryME.DEAD_MARSHES,
            BiomeKeyRegistryME.LONG_MARSHES, BiomeKeyRegistryME.MIRKWOOD_MARSHES, BiomeKeyRegistryME.MIRKWOOD_SWAMP,
            BiomeKeyRegistryME.NORTHERN_MIRKWOOD_MARSHES, BiomeKeyRegistryME.NORTHERN_MIRKWOOD_SWAMP, BiomeKeyRegistryME.NINDALF,
            BiomeKeyRegistryME.ETHIR_ANDUIN, BiomeKeyRegistryME.GORGOROTH_DELTA);

    /** A column's still-water level: its biome's, raised by the relief's water lift where the map paints water there. */
    public static int waterHeight(MapBasedCustomBiome biome, int x, int z) {
        int w = biome.getWaterHeight();
        RegistryKey<Biome> key = biome.getBiomeKey();
        if (key == BiomeKeyRegistryME.HARAD_DESERT || key == BiomeKeyRegistryME.HARAD_OASIS || key == BiomeKeyRegistryME.OASIS) {
            w = Math.max(w, HaradDesert.springLevel(x, z));
        }
        if (!ReliefLayer.ENABLED) return w;
        float graded = gradedRiverLevel(key, x, z);
        if (!Float.isNaN(graded)) {
            float blue = riverChannel(map().getHeightRgb(x, z));
            return blue >= BANK_BLUE && !RiverChannels.isCode((int) blue) ? Math.max(w, Math.round(graded)) : w;
        }
        // a lifted lake stands at one level and a wetland's pools at theirs, never above where they'd run out
        int body = StandingWater.level(biome, x, z);
        if (body != Integer.MIN_VALUE) return body;
        float lift = ReliefLayer.waterLift(x, z);
        if (lift < 0.5f) return w;
        // marshes take the level of the river running through them (river bake), painted water or not
        if (WETLANDS.contains(key)) return w + Math.round(lift);
        float river = riverChannel(map().getHeightRgb(x, z));
        if (river <= 0 || RiverChannels.isCode((int) river)) return w;
        return w + Math.round(lift);
    }

    private static final java.util.Map<RegistryKey<Biome>, Boolean> STANDING = new java.util.concurrent.ConcurrentHashMap<>();

    // lakes, ponds, the sea and wetlands hold their own level; a river meets them, it doesn't set them
    static boolean standingWater(RegistryKey<Biome> key) {
        if (key == null) return true;
        if (RIVER_WATER.contains(key) || RIVER_BANKS.contains(key)) return false;
        return STANDING.computeIfAbsent(key, k -> {
            String p = k.getValue().getPath();
            return WETLANDS.contains(k) || p.contains("oasis") || p.contains("shingle") || p.contains("lake") || p.contains("pond") || p.contains("ocean") || p.contains("sea")
                    || p.contains("nen_") || p.contains("marsh") || p.contains("swamp") || p.contains("delta") || p.contains("pool")
                    || p.contains("mere") || p.contains("shore") || p.contains("beach") || p.contains("coast");
        });
    }

    static boolean wetland(RegistryKey<Biome> key) {
        return WETLANDS.contains(key);
    }

    // desert springs set their own level
    static boolean springWater(RegistryKey<Biome> key) {
        return key == BiomeKeyRegistryME.HARAD_DESERT || key == BiomeKeyRegistryME.HARAD_OASIS || key == BiomeKeyRegistryME.OASIS;
    }

    static float riverBlue(int x, int z) {
        return riverChannel(map().getHeightRgb(x, z));
    }

    // blurred river depth from which base's carve puts the bed under the water (3.1); below it a river column is bank
    private static final float BANK_BLUE = 4;

    private static final java.util.Set<RegistryKey<Biome>> RIVER_WATER = java.util.Set.of(BiomeKeyRegistryME.RIVER,
            BiomeKeyRegistryME.GREAT_RIVER, BiomeKeyRegistryME.MIRKWOOD_RIVER, BiomeKeyRegistryME.MORGUL_RIVER,
            BiomeKeyRegistryME.NURN_RIVER, BiomeKeyRegistryME.MOUNTAIN_STREAM, BiomeKeyRegistryME.WOODLAND_RIVER,
            BiomeKeyRegistryME.MARSH_RIVER, BiomeKeyRegistryME.SOUTHERN_RIVER, BiomeKeyRegistryME.COLD_RIVER,
            BiomeKeyRegistryME.BLIGHTED_RIVER, BiomeKeyRegistryME.FROZEN_RIVER, BiomeKeyRegistryME.RIVER_RUNNING,
            BiomeKeyRegistryME.NEN_HITHOEL_RAPIDS);
    // river reaches and banks whose names read like standing water
    private static final java.util.Set<RegistryKey<Biome>> RIVER_BANKS = java.util.Set.of(BiomeKeyRegistryME.SARN_GEBIR_SHORES,
            BiomeKeyRegistryME.NEN_HITHOEL_FOREST);

    /**
     * The river bake's water level (graded down the course, steps only at falls), as a y, for any column along a river
     * whatever its biome (riverside biomes carry the river's water too); NaN off the bake and on standing water, which
     * keeps its own level.
     */
    static float gradedRiverLevel(RegistryKey<Biome> key, int x, int z) {
        if (!ReliefLayer.ENABLED || !ReliefLayer.hasRiverSurface() || standingWater(key)) return Float.NaN;
        float s = ReliefLayer.riverSurface(x, z);
        // a river the bake missed still falls along its course (the river profile, else its valley floor) rather
        // than lying at its biome's level
        if (Float.isNaN(s) && RIVER_WATER.contains(key)) s = riverSurface(x, z);
        return Float.isNaN(s) ? Float.NaN : s + net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator.DIRT_HEIGHT;
    }

    static float riverSurface(int x, int z) {
        float s = RiverProfile.surface(x, z, true, MiddleEarthHeightMap::rawLand);
        return Float.isNaN(s) ? localSurface(x, z) : s;
    }

    /** Whether a column lies on a carved river channel (its bed or bank). */
    public static boolean onRiverChannel(int x, int z) {
        try {
            return RiverChannels.isCode(riverChannel(map().getHeightRgb(x, z)));
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Whether a column lies on a carved river channel's bed, where its water stands. */
    public static boolean onRiverBed(int x, int z) {
        try {
            return RiverChannels.isBed(riverChannel(map().getHeightRgb(x, z)));
        } catch (RuntimeException e) {
            return false;
        }
    }

    // the old valley-floor level, for a channel off every river pixel the profile knows
    private static float localSurface(int x, int z) {
        int cx = Math.floorDiv(x, SURFACE_CELL), cz = Math.floorDiv(z, SURFACE_CELL);
        float ax = (float) (x - cx * SURFACE_CELL) / SURFACE_CELL, az = (float) (z - cz * SURFACE_CELL) / SURFACE_CELL;
        float top = surfaceNode(cx, cz) + (surfaceNode(cx + 1, cz) - surfaceNode(cx, cz)) * ax;
        float bottom = surfaceNode(cx, cz + 1) + (surfaceNode(cx + 1, cz + 1) - surfaceNode(cx, cz + 1)) * ax;
        return top + (bottom - top) * az;
    }

    /** How steeply a channel's surface falls, in blocks per block. */
    public static float riverSlope(int x, int z) {
        if (!RiverProfile.ready()) return 0;
        float sx = riverSurface(x + 4, z) - riverSurface(x - 4, z);
        float sz = riverSurface(x, z + 4) - riverSurface(x, z - 4);
        return (float) Math.sqrt(sx * sx + sz * sz) / 8;
    }

    // how far the surface just upstream stands above this point: the height of a fall landing here
    private static float dropInto(int x, int z, float surface) {
        float top = surface;
        top = Math.max(top, riverSurface(x + SURFACE_REACH, z));
        top = Math.max(top, riverSurface(x - SURFACE_REACH, z));
        top = Math.max(top, riverSurface(x, z + SURFACE_REACH));
        top = Math.max(top, riverSurface(x, z - SURFACE_REACH));
        return top - surface;
    }

    /** The y a river channel's water reaches at a column, or Integer.MIN_VALUE off a channel. */
    public static int riverWaterY(int x, int z) {
        if (!RiverChannels.isCode(riverChannel(map().getHeightRgb(x, z)))) return Integer.MIN_VALUE;
        // rounded as gradedRiverLevel's callers round it, so a channel and its riverside never disagree by a block
        return Math.round(net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator.DIRT_HEIGHT + riverSurface(x, z));
    }

    private static float getImageHeight(int xWorld, int zWorld) {
        int rgb = map().getHeightRgb(xWorld, zWorld);

        float river = riverChannel(rgb);
        float height = ReliefLayer.ENABLED ? ReliefLayer.height(xWorld, zWorld) : landChannel(rgb);

        if(RiverChannels.isCode((int) river)) {
            float surface = riverSurface(xWorld, zWorld);
            float plunge = RiverChannels.isBed((int) river) ? Math.min(PLUNGE_MAX, dropInto(xWorld, zWorld, surface) * PLUNGE_PER_DROP) : 0;
            return RiverChannels.apply((int) river, height, surface) - plunge;
        }
        if(river > 0) {
            MapBasedCustomBiome meBiome = map().getBiome(xWorld, zWorld);
            float percentage = (WATER_MAX - river) / WATER_MAX;
            percentage = Math.max(0, Math.min(1, percentage));
            float graded = gradedRiverLevel(meBiome.getBiomeKey(), xWorld, zWorld);
            // the narrowed-off edge of a painted river is bank: never below its water, so it can't flood back to full width
            if (!Float.isNaN(graded) && river < BANK_BLUE)
                return Math.max(height, Math.round(graded) - net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator.DIRT_HEIGHT);
            int body = Float.isNaN(graded) && ReliefLayer.ENABLED ? StandingWater.level(meBiome, xWorld, zWorld) : Integer.MIN_VALUE;
            float waterDifference = !Float.isNaN(graded)
                    ? Math.max(meBiome.getWaterHeight(), Math.round(graded)) - MapBasedCustomBiome.DEFAULT_WATER_HEIGHT
                    : body != Integer.MIN_VALUE ? body - MapBasedCustomBiome.DEFAULT_WATER_HEIGHT
                    : (float) (meBiome.getWaterHeight() - MapBasedCustomBiome.DEFAULT_WATER_HEIGHT)
                    + (ReliefLayer.ENABLED ? Math.round(ReliefLayer.waterLift(xWorld, zWorld)) : 0);
            height -= waterDifference;
            height *= percentage;
            height += waterDifference;
            height -= river * WATER_MULTIPLIER;
        }
        return height;
    }

    // rings searched for graded river water beside a dry column, and how much of the bank lift each keeps
    private static final int[] BANK_RINGS = {4, 8, 12};
    private static final float[] BANK_SHARE = {1f, 0.6f, 0.25f};

    /**
     * Dry ground beside graded river water never lies below it, or the water stands in a wall beside a hole. Applied to the
     * finished column (after noise and landforms); fades out over 12 blocks so it leaves no berm. NaN where it doesn't apply.
     */
    private static float bankFloor(int x, int z, float height) {
        if (!ReliefLayer.ENABLED || !ReliefLayer.hasRiverSurface() || Float.isNaN(ReliefLayer.riverSurface(x, z))) return height;
        float own = riverChannel(map().getHeightRgb(x, z));
        if (own >= BANK_BLUE || RiverChannels.isCode((int) own)) return height;
        MapBasedCustomBiome biome = map().getBiome(x, z);
        float graded = gradedRiverLevel(biome.getBiomeKey(), x, z);
        if (Float.isNaN(graded)) return height;
        // water fills to waterHeight inclusive: ground whose top block sits at that y is flush with the water, no lip
        float floor = Math.max(biome.getWaterHeight(), Math.round(graded)) - net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator.DIRT_HEIGHT;
        if (height >= floor) return height;
        for (int ring = 0; ring < BANK_RINGS.length; ring++) {
            int d = BANK_RINGS[ring];
            for (int i = -1; i <= 1; i++)
                for (int k = -1; k <= 1; k++) {
                    if (i == 0 && k == 0) continue;
                    int nx = x + i * d, nz = z + k * d;
                    float r = riverChannel(map().getHeightRgb(nx, nz));
                    if (r < BANK_BLUE || RiverChannels.isCode((int) r)) continue;
                    if (Float.isNaN(gradedRiverLevel(map().getBiome(nx, nz).getBiomeKey(), nx, nz))) continue;
                    return height + (floor - height) * BANK_SHARE[ring];
                }
        }
        return height;
    }

    // how far dry ground beside a lifted lake or wetland is raised to meet its water, at most
    private static final float SHORE_RAISE = 2;
    private static final float LIP_MAX = 32;
    // a lake's lip slopes back to the land over twice its height, within these
    private static final int LIP_REACH_MIN = 12, LIP_REACH_MAX = 48, LIP_STEP = 4;

    /**
     * Dry ground just beside a lifted lake or wetland never lies more than a block below its water, or the water stands
     * in a wall over it. Beside a wetland it is raised by up to SHORE_RAISE, fading out over 12 blocks. Beside a lake
     * that sits above the land around it, the land rises into a rock lip a block over the water, up to LIP_MAX, and
     * slopes smoothly back down over twice the lip's height.
     */
    private static float shoreFloor(int x, int z, float height) {
        if (!ReliefLayer.ENABLED || !StandingWater.near(x, z, 2)) return height;
        // lake water and river channels keep their beds. A lake's lip may rise through a marsh or a river's blurred
        // margin beside it; a wetland's bank touches only plain dry land
        MapBasedCustomBiome biome = map().getBiome(x, z);
        RegistryKey<Biome> key = biome.getBiomeKey();
        if (RIVER_WATER.contains(key)) return height;
        float blue = riverBlue(x, z);
        boolean lakeWater = !wetland(key) && StandingWater.level(biome, x, z) != Integer.MIN_VALUE;
        float lip = lakeWater || blue > BANK_BLUE ? height : lakeLip(x, z, height);
        float bank = standingWater(key) || blue > 0 ? height : wetlandBank(x, z, height);
        return Math.max(lip, bank);
    }

    private static float lakeLip(int x, int z, float height) {
        int dist = -1, level = Integer.MIN_VALUE;
        for (int d = LIP_STEP; d <= LIP_REACH_MAX && dist < 0; d += LIP_STEP) {
            level = ringLevel(x, z, d, true);
            if (level != Integer.MIN_VALUE) dist = d;
        }
        if (dist < 0) return height;
        // halfway in, for a finer distance
        int inner = ringLevel(x, z, dist - LIP_STEP / 2, true);
        if (inner != Integer.MIN_VALUE) {
            level = Math.max(level, inner);
            dist -= LIP_STEP / 2;
        }
        float gap = level + 1 - net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator.DIRT_HEIGHT - height;
        if (gap <= 0) return height;
        float reach = MathHelper.clamp(2 * gap, LIP_REACH_MIN, LIP_REACH_MAX);
        float t = MathHelper.clamp((dist - LIP_STEP) / (reach - LIP_STEP), 0, 1);
        return height + Math.min(LIP_MAX, gap) * (1 - t * t * (3 - 2 * t));
    }

    private static float wetlandBank(int x, int z, float height) {
        for (int ring = 0; ring < BANK_RINGS.length; ring++) {
            int highest = ringLevel(x, z, BANK_RINGS[ring], false);
            if (highest == Integer.MIN_VALUE) continue;
            float floor = highest - net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator.DIRT_HEIGHT;
            return height >= floor ? height : height + Math.min(SHORE_RAISE, floor - height) * BANK_SHARE[ring];
        }
        return height;
    }

    // the highest lake (or wetland) body level among the eight points a distance off
    private static int ringLevel(int x, int z, int d, boolean lakes) {
        int highest = Integer.MIN_VALUE;
        for (int i = -1; i <= 1; i++)
            for (int k = -1; k <= 1; k++) {
                if (i == 0 && k == 0) continue;
                int nx = x + i * d, nz = z + k * d;
                MapBasedCustomBiome near = map().getBiome(nx, nz);
                if (wetland(near.getBiomeKey()) == lakes) continue;
                highest = Math.max(highest, StandingWater.level(near, nx, nz));
            }
        return highest;
    }

    private static float getImageNoiseModifier(int xWorld, int zWorld) {
        return noiseChannel(map().getHeightRgb(xWorld, zWorld));
    }

    private static double getPerlinHeight(int x, int z) {
        x += getSeed();
        z += getSeed();
        double perlin = 1 * BlendedNoise.noise((double) x / PERLIN_STRETCH_X,(double) z / PERLIN_STRETCH_Y);
        perlin += 0.5f * BlendedNoise.noise((double) x * 2 / PERLIN_STRETCH_X,(double) z * 2 / PERLIN_STRETCH_Y);
        perlin += 0.25f * BlendedNoise.noise((double) x * 4 / PERLIN_STRETCH_X,(double) z * 4 / PERLIN_STRETCH_Y);
        perlin += 0.125f * BlendedNoise.noise((double) x * 8 / PERLIN_STRETCH_X,(double) z * 8 / PERLIN_STRETCH_Y);

        perlin = perlin / (1 + 0.5f + 0.25f + 0.125f);
        perlin *= PERLIN_HEIGHT_RANGE;
        perlin += PERLIN_HEIGHT_OFFSET;

        return perlin;
    }

    /** the map's own height before any landform, for landforms that level ground to it */
    static float baseHeight(int x, int z) {
        return getPerlinMapHeight(x, z);
    }

    private static float getPerlinMapHeight(int x, int z) {
        double additionalHeight;

        double perlin = getPerlinHeight(x, z);
        // the relief already carries the land's shape and height: the noise only adds detail, unbiased and halved.
        // Orodruin's cone is finished in the relief (its lip, road and eroded gullies), so it takes none
        if (ReliefLayer.ENABLED) perlin = (perlin - PERLIN_HEIGHT_OFFSET) * 0.5 * OrodruinCrater.detailScale(x, z);

        float biomeHeight = 0;

        if(MiddleEarthMapUtils.getInstance().isWorldCoordinateInBorder(x,z)) {
            biomeHeight = getBiomeWeightHeight(x, z);
            perlin *= getImageNoiseModifier(x, z) / 128f;
            perlin *= RiverChannels.noiseScale(riverChannel(map().getHeightRgb(x, z)));
        } else {
            biomeHeight = ((getSmoothHeight(x, z) + getDefaultWeightHeight()) / 2f);
        }

        // lowland keeps gentle ground: the detail noise grows from 40% on the plains to full strength 80 blocks up
        if (ReliefLayer.ENABLED) perlin *= 0.4 + 0.6 * Math.max(0, Math.min(1, biomeHeight / 80.0));
        // near sea level the noise may raise the shore but only dig into it gradually, so coasts never sink under the sea
        if (ReliefLayer.ENABLED && perlin < 0 && biomeHeight > -2) perlin *= Math.max(0, Math.min(1, (biomeHeight - 6) / 14.0));
        if(biomeHeight < 0) {
            perlin /= (Math.max(1, Math.min(5, Math.abs(biomeHeight / WATER_PERLIN_DIVIDER))));
        }

        if(!ReliefLayer.ENABLED && biomeHeight >= MOUNTAIN_START_HEIGHT) {
            float multiplier = (biomeHeight / MOUNTAIN_START_HEIGHT) - 1;
            biomeHeight += biomeHeight * multiplier * MOUNTAIN_EXPONENTIAL_HEIGHT;
            perlin += getMountainTerm(x, z, multiplier);
        }

        additionalHeight = biomeHeight + perlin;

        return (float) additionalHeight;
    }

    // without the relief layer: two smooth octaves over every mountain range, scaled by how far into the range it is
    private static double getMountainTerm(int x, int z, float multiplier) {
        double smooth = MOUNTAIN_EXPONENTIAL_HEIGHT * MOUNTAIN_HEIGHT_RANGE * BlendedNoise.noise((double) x / PERLIN_STRETCH_X2, (double) z / PERLIN_STRETCH_Y2);
        smooth += (MOUNTAIN_HEIGHT_RANGE / 2) * BlendedNoise.noise((double) (2 * x) / PERLIN_STRETCH_X2, (double) (2 * z) / PERLIN_STRETCH_Y2);
        return multiplier * smooth;
    }

    private static float getBiomeWeightHeight(int x, int z) {
        float topLeft = getImageHeight(x, z);
        float topRight = getImageHeight(x + PIXEL_WEIGHT, z);
        float bottomLeft = getImageHeight(x, z + PIXEL_WEIGHT);
        float bottomRight = getImageHeight(x + PIXEL_WEIGHT, z + PIXEL_WEIGHT);
        return getHeightBetween(topLeft, topRight, bottomLeft, bottomRight,
                (float) (x % PIXEL_WEIGHT) / PIXEL_WEIGHT, (float) (z % PIXEL_WEIGHT) / PIXEL_WEIGHT);
    }

    private static float getDefaultWeightHeight() {
        if(defaultWeightHeight == null) {
            defaultWeightHeight = getImageHeight(0, 0);
        }
        return defaultWeightHeight;
    }

    private static float getHeightBetween(float topLeft, float topRight, float bottomLeft, float bottomRight, float xPercent, float zPercent) {
        float h1 = getMiddleHeight(topLeft, topRight, xPercent);
        float h2 = getMiddleHeight(bottomLeft, bottomRight, xPercent);
        return getMiddleHeight(h1, h2, zPercent);
    }

    private static float getMiddleHeight(float a, float b, float percentage) {
        float percentage2 = 1 - percentage;
        return (a * percentage2) + (b * percentage);
    }

    private static float getSmoothHeight(int x, int z) {
        MiddleEarthMapUtils mapUtils = MiddleEarthMapUtils.getInstance();
        float imageHeight = Float.NaN; // the same for every sample, read once when first needed
        float total = 0;
        for(int i = -SMOOTH_BRUSH_SIZE; i <= SMOOTH_BRUSH_SIZE; i++) {
            for(int j = -SMOOTH_BRUSH_SIZE; j <= SMOOTH_BRUSH_SIZE; j++) {
                if(!mapUtils.isWorldCoordinateInBorder(x + i, z + j)) {
                    total += MapBasedBiomePool.defaultBiome.getHeight();
                } else {
                    if(Float.isNaN(imageHeight)) imageHeight = getImageHeight(x, z);
                    total += imageHeight;
                }
            }
        }

        return total / ((SMOOTH_BRUSH_SIZE * 2 + 1) * (SMOOTH_BRUSH_SIZE * 2 + 1));
    }

    // The terrain height every system agrees on, relative to DIRT_HEIGHT.
    public static float getHeight(int x, int z) {
        ChunkHeights heights = findChunkHeights(x >> 4, z >> 4);
        if(heights != null) return heights.at(x & 15, z & 15);
        return computeHeight(x, z);
    }

    // same value, cached per chunk for callers that read many columns
    public static float getCachedHeight(int x, int z) {
        return getChunkHeights(x >> 4, z >> 4).at(x & 15, z & 15);
    }

    // computed every LATTICE blocks and blended
    private static float computeHeight(int x, int z) {
        return finish(x, z, latticeHeight(x, z));
    }

    private static float latticeHeight(int x, int z) {
        int x0 = Math.floorDiv(x, LATTICE) * LATTICE;
        int z0 = Math.floorDiv(z, LATTICE) * LATTICE;
        float fx = (float) (x - x0) / LATTICE;
        float fz = (float) (z - z0) / LATTICE;
        return bilerp(latticeCorner(x0, z0), latticeCorner(x0 + LATTICE, z0), latticeCorner(x0, z0 + LATTICE), latticeCorner(x0 + LATTICE, z0 + LATTICE), fx, fz);
    }

    // hills and Helm's Deep are finer than the lattice
    private static float finish(int x, int z, float blended) {
        return softCeiling(LoreStreams.carve(x, z, HelmsDeep.carve(x, z, CoastCliffs.carve(x, z, MapHills.raise(x, z, blended)))));
    }

    // everything but the lore streams' own carve, which is graded against it
    static float getStreamGround(int x, int z) {
        return softCeiling(HelmsDeep.carve(x, z, CoastCliffs.carve(x, z, MapHills.raise(x, z, latticeHeight(x, z)))));
    }

    // with the named hills but before Helm's Deep is cut
    static float getRaisedHeight(int x, int z) {
        return MapHills.raise(x, z, latticeHeight(x, z));
    }

    private static float bilerp(float c00, float c10, float c01, float c11, float fx, float fz) {
        float top = c00 + (c10 - c00) * fx;
        float bottom = c01 + (c11 - c01) * fx;
        return top + (bottom - top) * fz;
    }

    // Lattice corner heights shared by every generation thread, so a corner is worked out once however many chunks,
    // steps and threads ask for it. One long per slot: the corner's packed lattice position high, the height's bits low.
    // Lossy (a newer corner takes the slot); -Dmiddleearth.heightCache=false turns it off.
    private static final boolean CORNER_CACHE = Boolean.parseBoolean(System.getProperty("middleearth.heightCache", "true"));
    private static final int CORNER_SLOTS = 1 << 20;
    private static final long[] CORNER_CACHE_SLOTS = new long[CORNER_SLOTS];
    private static final java.lang.invoke.VarHandle SLOT = java.lang.invoke.MethodHandles.arrayElementVarHandle(long[].class);
    private static volatile long cornerSeed = Long.MIN_VALUE;

    private static float latticeCorner(int x, int z) {
        int i = Math.floorDiv(x, LATTICE), k = Math.floorDiv(z, LATTICE);
        if(!CORNER_CACHE || i != (short) i || k != (short) k) return getUnraisedHeight(x, z);
        long seed = getSeed();
        if(cornerSeed != seed) {
            synchronized(CORNER_CACHE_SLOTS) {
                if(cornerSeed != seed) {
                    Arrays.fill(CORNER_CACHE_SLOTS, 0L);
                    cornerSeed = seed;
                }
            }
        }
        int key = (i & 0xFFFF) << 16 | (k & 0xFFFF);
        int slot = (key * 0x9E3779B1 >>> 12) & (CORNER_SLOTS - 1);
        long entry = (long) SLOT.getOpaque(CORNER_CACHE_SLOTS, slot);
        if(entry != 0L && (int) (entry >>> 32) == key) return Float.intBitsToFloat((int) entry);
        float height = getUnraisedHeight(x, z);
        SLOT.setOpaque(CORNER_CACHE_SLOTS, slot, (long) key << 32 | (Float.floatToRawIntBits(height) & 0xFFFFFFFFL));
        return height;
    }

    static float getUnraisedHeight(int x, int z) {
        return seaFloor(x, z, shoreFloor(x, z, preShoreHeight(x, z)));
    }

    /** How far a lake's lip or a wetland's bank raises a column, for the water survey. */
    public static float shoreRaise(int x, int z) {
        float before = preShoreHeight(x, z);
        return shoreFloor(x, z, before) - before;
    }

    private static float preShoreHeight(int x, int z) {
        float height = getPerlinMapHeight(x, z);

        MapBasedCustomBiome mapBiome = getBiomeFromMap(x, z);
        RegistryKey<Biome> key = mapBiome.getBiomeKey();
        SubBiome subBiome = SubBiomes.getSubBiome(key);
        if(subBiome != null) {
            double perlin = BiomeSourceME.getSubBiomeNoise(x, z, subBiome.getFrequency());
            double additionalHeight = Math.max(subBiome.getAdditionalHeight((float) perlin) - 1, 0);
            additionalHeight *= map().getEdge(x, z);
            height += (float) additionalHeight;
        } else if(!ReliefLayer.ENABLED && (key == BiomeKeyRegistryME.MOUNT_DOOM || key == BiomeKeyRegistryME.MOUNT_DOOM_PIT)) {
            float percentage = (float) Math.sqrt(MiddleEarthChunkGenerator.mountDoom.distanceSquared(new Vec2f(x, z))) / 42;
            percentage = Math.min(1, Math.max(0.0f, percentage));
            percentage = (float) Math.pow(percentage, 2.47f);
            height = height * percentage;
            height -= (1 - percentage) * MiddleEarthChunkGenerator.getNoisyHeight(x, z) * 8;
        } else if(key == BiomeKeyRegistryME.DEAD_MARSHES || key == BiomeKeyRegistryME.DEAD_MARSHES_WATER) {
            float oldHeight = height;
            height = MiddleEarthChunkGenerator.getMarshesHeight(x, z);
            float percentage = Math.min(getImageNoiseModifier(x, z), 0.3f) / 0.3f;
            height = lerp(height, oldHeight, percentage);
        }
        height = OwnTerrain.raise(x, z, height);
        return bankFloor(x, z, height);
    }

    // Dry land never lies below its biome's water: lowland that dips under sea level (the Pelennor and Lossarnach by the
    // Anduin) would otherwise fill with stray sea-level lakes. Water biomes, marshes, shores and river columns keep their
    // depth; the land is held flush with the water, so a low plain becomes a flat at y 64, not a lake.
    private static float seaFloor(int x, int z, float height) {
        MapBasedCustomBiome biome = map().getBiome(x, z);
        if (biome == null || standingWater(biome.getBiomeKey()) || RIVER_WATER.contains(biome.getBiomeKey()) || RIVER_BANKS.contains(biome.getBiomeKey())) return height;
        float floor = biome.getWaterHeight() - net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator.DIRT_HEIGHT;
        if (height >= floor) return height;
        float own = riverChannel(map().getHeightRgb(x, z));
        if (own > 0 || RiverChannels.isCode((int) own)) return height;
        return floor;
    }

    private static float softCeiling(float height) {
        float y = MiddleEarthChunkGenerator.DIRT_HEIGHT + height;
        if(y <= SOFT_CEILING_START) return height;
        float range = SOFT_CEILING - SOFT_CEILING_START;
        return SOFT_CEILING_START + range * (float) Math.tanh((y - SOFT_CEILING_START) / range) - MiddleEarthChunkGenerator.DIRT_HEIGHT;
    }

    // a chunk's columns plus a margin for slope samples, blended from lazily computed lattice corners
    public static final class ChunkHeights {
        private static final int CHUNK_SIZE = 16;
        public static final int MARGIN = 16; // the wide slope sample's reach
        private static final int CORNER_OFFSET = (MARGIN + LATTICE - 1) / LATTICE; // corners west and north of the chunk
        private static final int CORNERS = CORNER_OFFSET + (CHUNK_SIZE + MARGIN) / LATTICE + 2;
        private final long seed;
        private final int chunkX;
        private final int chunkZ;
        private final float[] corners = new float[CORNERS * CORNERS];

        private ChunkHeights(long seed, int chunkX, int chunkZ) {
            this.seed = seed;
            this.chunkX = chunkX;
            this.chunkZ = chunkZ;
            Arrays.fill(corners, Float.NaN);
        }

        public float at(int dx, int dz) {
            int i = Math.floorDiv(dx, LATTICE);
            int k = Math.floorDiv(dz, LATTICE);
            float fx = (float) (dx - i * LATTICE) / LATTICE;
            float fz = (float) (dz - k * LATTICE) / LATTICE;
            return finish((chunkX << 4) + dx, (chunkZ << 4) + dz, bilerp(corner(i, k), corner(i + 1, k), corner(i, k + 1), corner(i + 1, k + 1), fx, fz));
        }

        private float corner(int i, int k) {
            int index = (k + CORNER_OFFSET) * CORNERS + i + CORNER_OFFSET;
            float height = corners[index];
            if(Float.isNaN(height)) {
                height = latticeCorner((chunkX << 4) + i * LATTICE, (chunkZ << 4) + k * LATTICE);
                corners[index] = height;
            }
            return height;
        }
    }

    private static final int CHUNK_CACHE_SIZE = 16;
    private static final ThreadLocal<ChunkHeights[]> chunkCache = ThreadLocal.withInitial(() -> new ChunkHeights[CHUNK_CACHE_SIZE]);

    private static ChunkHeights findChunkHeights(int chunkX, int chunkZ) {
        ChunkHeights heights = chunkCache.get()[(chunkX * 31 + chunkZ) & (CHUNK_CACHE_SIZE - 1)];
        if(heights != null && heights.chunkX == chunkX && heights.chunkZ == chunkZ && heights.seed == getSeed()) return heights;
        return null;
    }

    public static ChunkHeights getChunkHeights(int chunkX, int chunkZ) {
        ChunkHeights heights = findChunkHeights(chunkX, chunkZ);
        if(heights == null) {
            heights = new ChunkHeights(getSeed(), chunkX, chunkZ);
            chunkCache.get()[(chunkX * 31 + chunkZ) & (CHUNK_CACHE_SIZE - 1)] = heights;
        }
        return heights;
    }

    private static float lerp(float a, float b, float interpolation) {
        return a + interpolation * (b - a);
    }

    public static MapBasedCustomBiome getBiomeFromMap(int posX, int posZ) {
        return map().getBiome(posX, posZ);
    }
}
