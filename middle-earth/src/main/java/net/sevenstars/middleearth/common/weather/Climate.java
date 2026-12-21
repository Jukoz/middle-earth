package net.sevenstars.middleearth.common.weather;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.sevenstars.middleearth.config.WeatherConfigME;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedCustomBiome;
import net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapRuntime;
import net.sevenstars.middleearth.features.smithing.heat.HeatSource;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Middle-earth's air temperature in °C, one formula for server, client and worldgen. The sea-level mean follows
 * latitude (north is low z), shifted by each biome's climate data and the western sea's mildness, cooling with height.
 * On top come the seasons, a day/night swing and the fronts' cold and warm air. Wind comes from Wind: regional
 * prevailing winds, lows and highs, fronts and local breezes. Tunables are in WeatherConfigME; the latitude curve and
 * per-biome values in ClimateData, the wind zones and pressure patterns in WindData.
 */
public final class Climate {
    public static final int SEA_Y = 63;
    private static final int REGION_CELL = 512;
    private static final ConcurrentHashMap<Long, float[]> REGIONS = new ConcurrentHashMap<>();

    public enum Precip { NONE, DRIZZLE, RAIN, SLEET, FREEZING_RAIN, SNOW }

    public record Wind(float x, float z) {
        public float speed() {
            return (float) Math.hypot(x, z);
        }
    }

    // the Middle-earth world's clock, for callers with no world in hand (vanilla's biome temperature)
    private static volatile long clockTick, clockTimeOfDay;

    private Climate() {
    }

    public static void setClock(long tick, long timeOfDay) {
        clockTick = tick;
        clockTimeOfDay = timeOfDay;
    }

    public static long clockTick() {
        return clockTick;
    }

    public static long clockTimeOfDay() {
        return clockTimeOfDay;
    }

    /** sea-level daily mean from latitude alone */
    public static float latitudeMean(double z) {
        ClimateData.Latitude lat = ClimateData.latitude();
        double[] zs = lat.z(), ts = lat.temperature();
        if (z <= zs[0]) return (float) ts[0];
        for (int i = 1; i < zs.length; i++) {
            if (z <= zs[i]) {
                double t = (z - zs[i - 1]) / (zs[i] - zs[i - 1]);
                return (float) (ts[i - 1] + (ts[i] - ts[i - 1]) * t * t * (3 - 2 * t));
            }
        }
        return (float) ts[ts.length - 1];
    }

    /** the climate's mean air temperature at a height, no time of day and no fronts: what worldgen's snow line reads */
    public static float mean(double x, double y, double z) {
        float lat = latitudeMean(z);
        float[] r = region(x, z);
        return lat + maritime(x, r[2], lat) + r[0] + orodruinHeat(x, z) - (float) Math.max(0, y - SEA_Y) * WeatherConfigME.HEIGHT_COOLING;
    }

    // Orodruin's own heat: strongest at the lip, fading to nothing at the foot of its skirt, so its high cone stays warm
    // where the region's blend alone would let snow lie
    private static final float ORODRUIN_HEAT = 18;
    private static final double ORODRUIN_LIP = 54, ORODRUIN_REACH = 1200;

    private static float orodruinHeat(double x, double z) {
        double dx = x - MiddleEarthChunkGenerator.mountDoom.x, dz = z - MiddleEarthChunkGenerator.mountDoom.y;
        double d2 = dx * dx + dz * dz;
        if (d2 >= ORODRUIN_REACH * ORODRUIN_REACH) return 0;
        double t = Math.max(0, Math.sqrt(d2) - ORODRUIN_LIP) / (ORODRUIN_REACH - ORODRUIN_LIP);
        return (float) (ORODRUIN_HEAT * (1 - t * t * (3 - 2 * t)));
    }

    // the western sea lifts cold coasts toward a mild mean: fully west of the full line, fading out by the end line, and in
    // biomes with sea_air 1; sea_air -1 keeps it out entirely
    private static float maritime(double x, float regional, float lat) {
        float mild = WeatherConfigME.WEST_SEA_MILD_TEMP;
        double full = WeatherConfigME.WEST_SEA_FULL_TO_X, end = WeatherConfigME.WEST_SEA_END_X;
        if (lat >= mild) return 0;
        double t = x <= full ? 1 : Math.max(0, 1 - (x - full) / (end - full));
        t = Math.max(t * t * (3 - 2 * t) * (1 + Math.min(regional, 0)), Math.max(regional, 0));
        return (float) t * (mild - lat);
    }

    /** the air temperature now, outdoors: mean, day/night, fronts, overrides */
    public static float air(double x, double y, double z, long tick, long timeOfDay) {
        float t = mean(x, y, z) + seasonal(x, z, timeOfDay) + diurnal(x, y, z, timeOfDay);
        return t + frontAnomaly(x, z, tick) + WeatherOverrides.current().offset();
    }

    // the year's swing about the annual mean: coldest mid-Afteryule, warmest mid-Afterlithe
    public static float seasonal(double x, double z, long timeOfDay) {
        float share = ShireCalendar.yearShare(Math.floorDiv(timeOfDay, 24000L));
        return (float) (-swing(x, z) * Math.cos(2 * Math.PI * (share - 15.5 / 365)));
    }

    /** the seasonal half-range at a place (°C) */
    public static float swing(double x, double z) {
        double coast = WeatherConfigME.SEASON_SWING_COAST, inland = WeatherConfigME.SEASON_SWING_INLAND;
        double t = Math.min(1, seaDistance(x, z) / WeatherConfigME.INLAND_DISTANCE);
        // milder winters in the south for the same distance inland
        ClimateData.Latitude lat = ClimateData.latitude();
        double s = Math.max(0, Math.min(1, (z - lat.mildFromZ()) / (lat.mildToZ() - lat.mildFromZ())));
        // a high range just to the north dams the winter's cold air: up to a quarter off the swing behind it
        float shelter = northShelter(x, z);
        return (float) ((coast + (inland - coast) * t * t * (3 - 2 * t)) * (1 - WeatherConfigME.SOUTH_SWING_CUT * s * s * (3 - 2 * s)) * (1 - 0.25 * shelter));
    }

    private static volatile float[] shelterGrid;

    // 0..1: how far the highest ground within ~12 km to the north stands over this cell's own (300 blocks = full)
    static float northShelter(double x, double z) {
        if (!net.sevenstars.middleearth.features.generation.chunkgen.map.ReliefLayer.ENABLED) return 0;
        float[] g = shelterGrid;
        if (g == null) {
            synchronized (Climate.class) {
                if (shelterGrid == null) {
                    float[] n = new float[SEA_N * SEA_N];
                    for (int k = 0; k < SEA_N; k++)
                        for (int i = 0; i < SEA_N; i++) {
                            int cx = i * SEA_CELL + SEA_CELL / 2, cz = k * SEA_CELL + SEA_CELL / 2;
                            float own = groundY(cx, cz), ridge = own;
                            for (int step = 1; step <= 12 && cz - step * SEA_CELL >= 0; step++)
                                for (int dx = -1; dx <= 1; dx++) ridge = Math.max(ridge, groundY(cx + dx * SEA_CELL / 2, cz - step * SEA_CELL));
                            double t = Math.max(0, Math.min(1, (ridge - own - 100) / 300.0));
                            n[k * SEA_N + i] = (float) (t * t * (3 - 2 * t));
                        }
                    shelterGrid = n;
                }
                g = shelterGrid;
            }
        }
        double fx = Math.max(0, Math.min(SEA_N - 1.001, x / SEA_CELL - 0.5)), fz = Math.max(0, Math.min(SEA_N - 1.001, z / SEA_CELL - 0.5));
        int i = (int) fx, k = (int) fz;
        double ax = fx - i, az = fz - k;
        double top = g[k * SEA_N + i] * (1 - ax) + g[k * SEA_N + i + 1] * ax;
        double bot = g[(k + 1) * SEA_N + i] * (1 - ax) + g[(k + 1) * SEA_N + i + 1] * ax;
        return (float) (top * (1 - az) + bot * az);
    }

    private static boolean reliefBroken;

    // absolute ground y from the relief; plain sea level if the relief data can't be read (never throws into the climate)
    static float groundY(int x, int z) {
        if (reliefBroken) return 64;
        x = Math.max(8, Math.min(191980, x));
        z = Math.max(8, Math.min(191980, z));
        try {
            return net.sevenstars.middleearth.features.generation.chunkgen.map.ReliefLayer.height(x, z) + net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator.DIRT_HEIGHT;
        } catch (RuntimeException e) {
            reliefBroken = true;
            return 64;
        }
    }

    /** builds the sea-distance and shelter grids off the calling thread, so the first frame that needs them doesn't stall */
    public static void warm() {
        java.util.concurrent.CompletableFuture.runAsync(() -> {
            seaDistance(96000, 96000);
            northShelter(96000, 96000);
        });
    }

    /** the mean of the coldest month: what decides which trees can live somewhere */
    public static float coldestMonth(double x, double y, double z) {
        return mean(x, y, z) - swing(x, z);
    }

    // distance (blocks) to the nearest open sea, from the biome map on 1024-block cells, chamfered once and kept
    private static final int SEA_CELL = 1024, SEA_N = 192000 / SEA_CELL;
    private static volatile float[] seaDist;
    private static volatile long nextSeaTry;

    static float seaDistance(double x, double z) {
        float[] d = seaDist;
        if (d == null) {
            // the map may not be loaded yet: retry at most every 5 s instead of rebuilding on every call
            if (System.currentTimeMillis() < nextSeaTry) return 30000;
            synchronized (Climate.class) {
                if (seaDist == null && System.currentTimeMillis() >= nextSeaTry) {
                    seaDist = buildSeaDistance();
                    if (seaDist == null) nextSeaTry = System.currentTimeMillis() + 5000;
                }
                d = seaDist;
            }
            if (d == null) return 30000;
        }
        double fx = Math.max(0, Math.min(SEA_N - 1.001, x / SEA_CELL - 0.5)), fz = Math.max(0, Math.min(SEA_N - 1.001, z / SEA_CELL - 0.5));
        int i = (int) fx, k = (int) fz;
        double ax = fx - i, az = fz - k;
        double top = d[k * SEA_N + i] * (1 - ax) + d[k * SEA_N + i + 1] * ax;
        double bot = d[(k + 1) * SEA_N + i] * (1 - ax) + d[(k + 1) * SEA_N + i + 1] * ax;
        return (float) (top * (1 - az) + bot * az);
    }

    // the cell centres (block 1024i + 512 = sample 8i + 4) from the coarse map, marked by the climate data's sea flag; off
    // the map, a missing region or an unknown colour counts as sea, as in the runtime. Null while the map isn't baked
    private static boolean[] seaCells() {
        if (!net.sevenstars.middleearth.features.generation.map.MapSampler.available()) return null;
        int per = SEA_CELL / net.sevenstars.middleearth.features.generation.map.MapSampler.STEP;
        boolean[] sea = new boolean[SEA_N * SEA_N];
        for (int k = 0; k < SEA_N; k++)
            for (int i = 0; i < SEA_N; i++) {
                MapBasedCustomBiome b = net.sevenstars.middleearth.features.generation.map.MapSampler.sample(i * per + per / 2, k * per + per / 2);
                // the inland seas (Rhûn, Núrnen) are lakes here: they don't make the lands round them maritime
                sea[k * SEA_N + i] = b == null || b.getBiomeKey() == null || ClimateData.of(b.getBiomeKey()).sea();
            }
        return sea;
    }

    private static float[] buildSeaDistance() {
        boolean[] seaCells = seaCells();
        if (seaCells == null) return null;
        float[] d = new float[SEA_N * SEA_N];
        boolean anySea = false;
        for (int j = 0; j < d.length; j++) {
            d[j] = seaCells[j] ? 0 : Float.MAX_VALUE / 4;
            if (seaCells[j]) anySea = true;
        }
        if (!anySea) return null;
        // sea air crosses high ground poorly: a cell on a range counts up to 4x its width, so the lands behind the
        // Misty Mountains, the White Mountains and the Ephel Dúath are more continental than plain distance says
        float[] cost = new float[SEA_N * SEA_N];
        for (int j = 0; j < cost.length; j++) cost[j] = 1;
        if (net.sevenstars.middleearth.features.generation.chunkgen.map.ReliefLayer.ENABLED) {
            for (int k = 0; k < SEA_N; k++)
                for (int i = 0; i < SEA_N; i++) {
                    float y = groundY(i * SEA_CELL + SEA_CELL / 2, k * SEA_CELL + SEA_CELL / 2);
                    double t = Math.max(0, Math.min(1, (y - 200) / 250.0));
                    cost[k * SEA_N + i] = (float) (1 + 3 * t * t * (3 - 2 * t));
                }
        }
        for (int pass = 0; pass < 3; pass++) {
            for (int k = 0; k < SEA_N; k++)
                for (int i = 0; i < SEA_N; i++) {
                    int j = k * SEA_N + i;
                    if (i > 0) d[j] = Math.min(d[j], d[j - 1] + SEA_CELL * cost[j]);
                    if (k > 0) d[j] = Math.min(d[j], d[j - SEA_N] + SEA_CELL * cost[j]);
                    if (i > 0 && k > 0) d[j] = Math.min(d[j], d[j - SEA_N - 1] + 1.4142f * SEA_CELL * cost[j]);
                    if (i < SEA_N - 1 && k > 0) d[j] = Math.min(d[j], d[j - SEA_N + 1] + 1.4142f * SEA_CELL * cost[j]);
                }
            for (int k = SEA_N - 1; k >= 0; k--)
                for (int i = SEA_N - 1; i >= 0; i--) {
                    int j = k * SEA_N + i;
                    if (i < SEA_N - 1) d[j] = Math.min(d[j], d[j + 1] + SEA_CELL * cost[j]);
                    if (k < SEA_N - 1) d[j] = Math.min(d[j], d[j + SEA_N] + SEA_CELL * cost[j]);
                    if (i < SEA_N - 1 && k < SEA_N - 1) d[j] = Math.min(d[j], d[j + SEA_N + 1] + 1.4142f * SEA_CELL * cost[j]);
                    if (i > 0 && k < SEA_N - 1) d[j] = Math.min(d[j], d[j + SEA_N - 1] + 1.4142f * SEA_CELL * cost[j]);
                }
        }
        return d;
    }

    /** the temperature a block feels: outdoor air, eased toward a mild indoor air under a roof, warmed by fires near it */
    public static float at(World world, BlockPos pos) {
        float t = air(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, world.getTime(), world.getTimeOfDay());
        if (!world.isSkyVisible(pos.up())) {
            // walls and a roof hold the air between the weather and a mild cellar warmth
            t = Math.max(t, t * 0.35f + 10 * 0.65f);
        }
        return t + fireWarmth(world, pos);
    }

    /** heat from the smithing heat sources near a block (fires, campfires, lava, magma, lit forges): up to ~25°C at 1 block */
    public static float fireWarmth(World world, BlockPos pos) {
        // every heat source glows (lit fires, braziers, lava, magma): no block light here, none near enough to count.
        // This runs on every snow random tick, so the dark case must not scan ~380 blocks
        if (world.isChunkLoaded(pos) && world.getLightLevel(net.minecraft.world.LightType.BLOCK, pos) == 0) return 0;
        float best = 0;
        BlockPos.Mutable m = new BlockPos.Mutable();
        for (int dx = -4; dx <= 4; dx++)
            for (int dy = -2; dy <= 3; dy++)
                for (int dz = -4; dz <= 4; dz++) {
                    float d = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (d > 4.5f) continue;
                    m.set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
                    if (!world.isChunkLoaded(m)) continue;
                    var state = world.getBlockState(m);
                    if (state.isAir()) continue;
                    HeatSource s = HeatSource.of(world, state);
                    if (s == null) continue;
                    float w = s.maxHeat() * 0.25f / (1 + d * d * 0.35f);
                    best = Math.max(best, w);
                }
        return best;
    }

    /** day/night: warmest mid-afternoon, coldest before dawn; wide in deserts and on high ground, narrow at sea */
    public static float diurnal(double x, double y, double z, long timeOfDay) {
        float swing = region(x, z)[1] * (1 + (float) Math.max(0, y - SEA_Y) / 600f);
        // timeOfDay 0 = 6:00; peak at 14:00 (8000), low at 2:00
        double phase = ((timeOfDay % 24000) - 8000) / 24000.0 * Math.PI * 2;
        return swing * (float) Math.cos(phase);
    }

    /** cold air behind cold fronts and storms, warm air behind warm fronts */
    public static float frontAnomaly(double x, double z, long tick) {
        float cold = 0, warm = 0;
        for (WeatherFronts.Front f : WeatherFronts.near(x, z, 0, tick)) {
            double r = f.reach(x, z);
            double behind = smooth(0.2, -0.9, f.along(x, z) / f.radius());
            double inside = 1 - smooth(1.2, 2.2, r);
            if (f.kind() == WeatherFronts.Kind.WARM) warm = Math.max(warm, (float) (4 * f.strength() * behind * inside));
            else cold = Math.max(cold, (float) ((f.kind() == WeatherFronts.Kind.STORM ? 7 : 6) * f.strength() * behind * inside));
        }
        return warm - cold;
    }

    /** warm air riding over the cold ahead of a warm front: rain falling through it reaches frozen ground still liquid */
    public static float warmAloft(double x, double z, long tick) {
        float a = 0;
        for (WeatherFronts.Front f : WeatherFronts.near(x, z, 0, tick)) {
            if (f.kind() != WeatherFronts.Kind.WARM) continue;
            double ahead = smooth(-0.1, 0.4, f.along(x, z) / f.radius());
            a = Math.max(a, (float) (f.strength() * ahead * (1 - smooth(0.9, 1.6, f.reach(x, z)))));
        }
        if (WeatherOverrides.current().precip() == Precip.FREEZING_RAIN) a = 1;
        return a;
    }

    /** what falls at a point given how hard it rains: by the air at that height and the layer above it */
    public static Precip precipitation(float temperature, float rain, float aloft) {
        WeatherOverrides o = WeatherOverrides.current();
        if (o.precip() != null && rain > 0.05f) return o.precip();
        if (rain < 0.05f) return Precip.NONE;
        if (temperature <= WeatherConfigME.SNOW_AT) return aloft > 0.4f ? Precip.FREEZING_RAIN : Precip.SNOW;
        if (temperature < WeatherConfigME.SLEET_BELOW) return Precip.SLEET;
        return rain < 0.3f ? Precip.DRIZZLE : Precip.RAIN;
    }

    /** the wind in blocks a tick (roughly m/s divided by 20 at 20 m a block across), from the wind field */
    public static Wind wind(double x, double z, long tick) {
        return net.sevenstars.middleearth.common.weather.Wind.at(x, z, tick);
    }

    /** regional offset and day/night swing, blended over ~1.5 km so no border shows as a step in the snow line */
    static float[] region(double x, double z) {
        int cx = (int) Math.floor(x / REGION_CELL), cz = (int) Math.floor(z / REGION_CELL);
        double fx = x / REGION_CELL - cx, fz = z / REGION_CELL - cz;
        float[] a = cell(cx, cz), b = cell(cx + 1, cz), c = cell(cx, cz + 1), d = cell(cx + 1, cz + 1);
        float[] out = new float[3];
        for (int i = 0; i < 3; i++) {
            out[i] = (float) ((a[i] * (1 - fx) + b[i] * fx) * (1 - fz) + (c[i] * (1 - fx) + d[i] * fx) * fz);
        }
        return out;
    }

    private static float[] cell(int cx, int cz) {
        // mixed: packed coordinates collide in Long.hashCode, turning map bins into slow reflective trees
        long key = it.unimi.dsi.fastutil.HashCommon.mix(((long) cx << 32) ^ (cz & 0xFFFFFFFFL));
        float[] v = REGIONS.get(key);
        if (v != null) return v;
        MiddleEarthMapRuntime map = MiddleEarthMapRuntime.getInstance();
        float off = 0, swing = 0, sea = 0;
        int n = 0;
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) {
                MapBasedCustomBiome b = map == null ? null : map.getBiome(cx * REGION_CELL + i * REGION_CELL, cz * REGION_CELL + j * REGION_CELL);
                ClimateData.Entry r = biomeClimate(b);
                off += r.offset();
                swing += r.swing();
                sea += r.seaAir();
                n++;
            }
        v = new float[]{off / n, swing / n, sea / n};
        if (map != null) REGIONS.put(key, v);
        return v;
    }

    private static ClimateData.Entry biomeClimate(MapBasedCustomBiome biome) {
        return ClimateData.of(biome == null ? null : biome.getBiomeKey());
    }

    /** whether the distance-to-sea grid has been built */
    static boolean seaReady() {
        return seaDist != null;
    }

    /** rebuilds the distance-to-sea grid on next use, after the sea biomes change */
    public static void clearSea() {
        seaDist = null;
        nextSeaTry = 0;
    }

    /** drops the per-region cache after the climate data or config changes */
    public static void clearCaches() {
        REGIONS.clear();
    }

    private static double smooth(double a, double b, double x) {
        double t = Math.min(1, Math.max(0, (x - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }
}
