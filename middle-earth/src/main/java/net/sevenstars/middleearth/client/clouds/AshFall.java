package net.sevenstars.middleearth.client.clouds;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.sevenstars.middleearth.client.particle.ParticleBudget;
import net.sevenstars.middleearth.common.weather.WeatherSetup;
import net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator;
import net.sevenstars.middleearth.features.generation.chunkgen.OrodruinCrater;

/**
 * Mordor's weather: where rain would fall elsewhere, ash falls in the ash lands, heavier in an ash storm
 * when a storm front crosses. Orodruin's surges every few minutes, shared by the plume, its lightning and the ash.
 * The crater's heat keeps its lower part clear of ash: fog, plume and flakes thin with depth below the rim.
 */
public final class AshFall {
    private static final int MAX_PER_TICK = 40;
    private static final double SURGE_PERIOD = 260;
    private static final double SURGE_LENGTH = 50;
    private static final Random RNG = Random.create();
    // the crater until the loaded ground has been measured: the rim's height and the mouth's radius
    private static final int DEFAULT_RIM_Y = (int) OrodruinCrater.RIM;
    private static final int DEFAULT_MOUTH = (int) OrodruinCrater.MOUTH;
    // how far out from the axis the rim is looked for, and how near the player must be to look
    private static final int MEASURE_REACH = 120;
    // the crater stays clear from this share of its depth below the rim (thinning starts) to this one (clear)
    private static final float CLEAR_FROM = 0.15f, CLEAR_TO = 0.75f;
    private static final int lavaY = MiddleEarthChunkGenerator.MOUNT_DOOM_LAVA_TOP;
    private static int rimY = DEFAULT_RIM_Y;
    private static int mouth = DEFAULT_MOUTH;
    private static ClientWorld measuredIn;
    private static long nextMeasure;

    private AshFall() {
    }

    /** 0 to 1: how hard Orodruin is erupting now, a swell every few minutes, each one its own strength */
    public static float surge(double seconds) {
        double cycle = Math.floor(seconds / SURGE_PERIOD);
        double in = seconds - cycle * SURGE_PERIOD;
        if (in > SURGE_LENGTH) return 0;
        float strength = 0.5f + 0.5f * (float) Math.abs(Math.sin(cycle * 12.9898) * 43758.5453 % 1.0);
        return strength * (float) Math.sin(Math.PI * in / SURGE_LENGTH);
    }

    public static double doomX() {
        return MiddleEarthChunkGenerator.mountDoom.x;
    }

    public static double doomZ() {
        return MiddleEarthChunkGenerator.mountDoom.y;
    }

    public static int lavaY() {
        return lavaY;
    }

    public static int rimY() {
        return rimY;
    }

    /** the crater mouth's radius in blocks */
    public static int mouth() {
        return mouth;
    }

    /** 0 to 1: how clear the lava's heat keeps this point of ash, 0 at the rim and outside the crater, 1 near the lava */
    public static float craterClear(double x, double y, double z) {
        if (y >= rimY) return 0;
        double dx = x - doomX(), dz = z - doomZ();
        double outer = mouth * 1.3;
        double d2 = dx * dx + dz * dz;
        if (d2 > outer * outer) return 0;
        float inside = 1 - smooth(mouth * 1.05f, (float) outer, (float) Math.sqrt(d2));
        float depth = (float) (rimY - y) / Math.max(rimY - lavaY, 1);
        return inside * smooth(CLEAR_FROM, CLEAR_TO, depth);
    }

    private static float smooth(float lo, float hi, float v) {
        float k = Math.clamp((v - lo) / (hi - lo), 0f, 1f);
        return k * k * (3 - 2 * k);
    }

    // the rim as the crest along eight rays out from the axis, counted only where the ground was seen to fall away
    // beyond it, so a ray cut short by unloaded chunks doesn't mistake a slope for the rim. The rays start inside the
    // mouth, over the crater's spires and lava, and climb to the lip
    private static void measure(ClientWorld world) {
        int cx = (int) Math.floor(doomX()), cz = (int) Math.floor(doomZ());
        if (!world.isChunkLoaded(cx >> 4, cz >> 4)) return;
        int rays = 0, rimSum = 0, reachSum = 0;
        for (int a = 0; a < 8; a++) {
            double ang = a * Math.PI / 4;
            int best = Integer.MIN_VALUE, bestR = 0;
            boolean crest = false;
            for (int r = 8; r <= MEASURE_REACH; r += 4) {
                int x = cx + (int) Math.round(Math.cos(ang) * r), z = cz + (int) Math.round(Math.sin(ang) * r);
                if (!world.isChunkLoaded(x >> 4, z >> 4)) break;
                int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z) - 1;
                if (y > best) {
                    best = y;
                    bestR = r;
                } else if (best - y >= 8) crest = true;
            }
            if (!crest) continue;
            rays++;
            rimSum += best;
            reachSum += bestR;
        }
        if (rays < 3) return;
        measuredIn = world;
        int rim = rimSum / rays;
        // no crater deep enough to speak of: keep the defaults
        if (rim - lavaY < 20) return;
        rimY = rim;
        mouth = reachSum / rays;
    }

    public static void tick(ClientWorld world) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.isPaused()) return;
        BlockPos at = client.player.getBlockPos();
        if (measuredIn != world && world.getTime() >= nextMeasure
                && Math.hypot(at.getX() - doomX(), at.getZ() - doomZ()) < MEASURE_REACH + 160) {
            nextMeasure = world.getTime() + 100;
            measure(world);
        }
        if (!WeatherSetup.ASH_BIOMES.contains(world.getBiome(at).value())) return;
        double seconds = world.getTime() / 20.0;
        float near = (float) Math.max(0, 1 - Math.hypot(at.getX() - doomX(), at.getZ() - doomZ()) / 6000.0);
        float amount = Math.min(1, LocalWeather.rain() + LocalWeather.thunder() * 0.8f + surge(seconds) * near * 0.6f);
        int n = Math.round(amount * MAX_PER_TICK * ParticleBudget.setting());
        var wind = net.sevenstars.middleearth.common.weather.Climate.wind(at.getX(), at.getZ(), world.getTime());
        double ws = Math.max(1e-4, wind.speed()), driftX = wind.x() / ws * 0.2, driftZ = wind.z() / ws * 0.2;
        for (int i = 0; i < n; i++) {
            double x = at.getX() + (RNG.nextDouble() - 0.5) * 40;
            double z = at.getZ() + (RNG.nextDouble() - 0.5) * 40;
            double y = at.getY() + RNG.nextDouble() * 20 - 4;
            if (RNG.nextFloat() < craterClear(x, y, z)) continue;
            // grey flakes drift with the storm's wind; in a storm, some are black cinders
            float storm = LocalWeather.thunder();
            world.addParticleClient(RNG.nextFloat() < storm * 0.4f ? ParticleTypes.ASH : ParticleTypes.WHITE_ASH, x, y, z,
                    (RNG.nextDouble() - 0.5 + driftX) * 0.05 * (1 + storm * 3), -0.02, (RNG.nextDouble() - 0.5 + driftZ) * 0.05 * (1 + storm * 3));
        }
    }
}
