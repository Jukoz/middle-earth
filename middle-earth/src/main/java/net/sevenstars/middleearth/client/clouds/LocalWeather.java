package net.sevenstars.middleearth.client.clouds;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;
import net.sevenstars.middleearth.common.weather.Climate;
import net.sevenstars.middleearth.common.weather.WeatherClock;
import net.sevenstars.middleearth.common.weather.WeatherFronts;
import net.sevenstars.middleearth.common.weather.WeatherState;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;

/**
 * The weather where the player stands: the larger of the regional fronts and the global (/weather) value, slowed down.
 * Clouds build over a few minutes (faster in a strong wind) and clear more slowly still; rain or snow starts only once
 * the cloud is built and fades in over about a minute, and stops first when it clears. Vanilla's rain and thunder
 * gradients on the client read the falling-rain value, so rain, its sounds and the sky darkening follow it; the clouds
 * read the cloud value. The global weather follows the server's WeatherClock phases when it has sent one, so settling
 * snow on the server never runs ahead of the sky.
 */
@Environment(EnvType.CLIENT)
public final class LocalWeather {
    private static float rain, thunder, cloudRain, cloudThunder, skyRain, skyThunder, frontCloud, frontStorm, frontRain, frontThunder, windUp;
    // the global change as the sky sweeps it in: old and new cloud, progress; old and new storm, progress
    private static final float[] sweep = {0, 0, 1, 0, 0, 1};
    private static boolean active;
    /** a full build of cloud takes this many ticks at an ordinary wind, a full fade-in of rain this many */
    private static final float CLOUD_TICKS = 20 * 180;
    private static long lastTick = Long.MIN_VALUE;
    private static WeatherState state = WeatherState.CLEAR;
    private static boolean raw;

    private LocalWeather() {
    }

    public static void tick(ClientWorld world) {
        long t = world.getTime();
        if (t == lastTick) return;
        lastTick = t;
        var player = MinecraftClient.getInstance().player;
        if (player == null || !DimensionRegistryME.isInMiddleEarth(world)) {
            rain = thunder = cloudRain = cloudThunder = skyRain = skyThunder = frontCloud = frontStorm = frontRain = frontThunder = windUp = 0;
            active = false;
            return;
        }
        active = true;
        WeatherFronts.Local l = WeatherFronts.at(player.getX(), player.getZ(), t);
        // orographic rain from the airflow model: heavier on windward slopes, a rain shadow in the lee
        float front = Math.min(1, l.rain() * (1 + (AirflowField.rainFactor(player.getX(), player.getZ()) - 1) * 0.7f));
        // a stronger wind brings the fronts in and out faster
        float wind = Math.max(0.5f, Math.min(2.2f, Climate.wind(player.getX(), player.getZ(), t).speed() / 0.15f));
        float build = wind / CLOUD_TICKS;
        WeatherClock clock = WeatherClock.client();
        float gRain, gThunder, gCloud, gStorm;
        if (clock != null) {
            // the global weather by the server's clock, so the sky turns exactly when the server's weather does
            WeatherClock.Phase p = clock.at(t);
            gRain = p.rain();
            gThunder = p.thunder();
            gCloud = p.cloud();
            gStorm = p.storm();
            windUp = p.wind();
            sweep[0] = clock.cloud0();
            sweep[1] = clock.toRain();
            sweep[2] = p.cloudK();
            sweep[3] = clock.storm0();
            sweep[4] = clock.toThunder();
            sweep[5] = p.stormK();
        } else {
            skyRain = approach(skyRain, rawRain(world, 1), build, build * 0.7f);
            skyThunder = approach(skyThunder, rawThunder(world, 1), build * 1.3f, build * 0.7f);
            gCloud = skyRain;
            gStorm = skyThunder;
            gRain = rawRain(world, 1) * smooth(0.45f, 0.85f, gCloud);
            gThunder = rawThunder(world, 1) * smooth(0.5f, 0.9f, gStorm);
            windUp = gCloud;
            sweep[0] = sweep[1] = gCloud;
            sweep[3] = sweep[4] = gStorm;
            sweep[2] = sweep[5] = 1;
        }
        skyRain = gCloud;
        skyThunder = gStorm;
        frontCloud = approach(frontCloud, front, build, build * 0.7f);
        frontStorm = approach(frontStorm, l.thunder(), build * 1.3f, build * 0.7f);
        // the wind rises ahead of a front's cloud as well
        windUp = Math.max(windUp, Math.max(frontCloud, frontStorm));
        cloudRain = Math.max(frontCloud, gCloud);
        cloudThunder = Math.max(frontStorm, gStorm);
        // front rain waits for its cloud, then fades in; when it passes the rain stops before the cloud clears
        frontRain = approach(frontRain, front * smooth(0.45f, 0.85f, frontCloud), 1f / net.sevenstars.middleearth.config.WeatherConfigME.RAIN_FADE_TICKS, 1.5f / net.sevenstars.middleearth.config.WeatherConfigME.RAIN_FADE_TICKS);
        frontThunder = approach(frontThunder, l.thunder() * smooth(0.5f, 0.9f, frontStorm), 1f / net.sevenstars.middleearth.config.WeatherConfigME.RAIN_FADE_TICKS, 1.5f / net.sevenstars.middleearth.config.WeatherConfigME.RAIN_FADE_TICKS);
        rain = Math.max(frontRain, gRain);
        thunder = Math.max(frontThunder, gThunder);
        state = WeatherFronts.state(new WeatherFronts.Local(rain, thunder, l.cloud(), l.fair()), false);
    }

    private static float approach(float v, float target, float up, float down) {
        return v < target ? Math.min(target, v + up) : Math.max(target, v - down);
    }

    private static float smooth(float a, float b, float x) {
        float k = Math.max(0, Math.min(1, (x - a) / (b - a)));
        return k * k * (3 - 2 * k);
    }

    /** 0..1 how far the global weather's wind has risen: it leads the cloud coming in and outlasts it going out */
    public static float windUp() {
        return windUp;
    }

    /** the global change for the clouds: {old cloud, new cloud, progress, old storm, new storm, progress} */
    public static float[] sweep() {
        return sweep;
    }

    public static boolean active() {
        return active;
    }

    /** the global weather's cloud, built up slowly: what the cloud shader reads as the sky-wide rain and thunder */
    public static float skyRain() {
        return skyRain;
    }

    public static float skyThunder() {
        return skyThunder;
    }

    /** how built the rain cloud is overhead, 0..1, for the clouds; leads the falling rain */
    public static float cloudRain() {
        return cloudRain;
    }

    public static float cloudThunder() {
        return cloudThunder;
    }

    public static float rain() {
        return rain;
    }

    public static float thunder() {
        return thunder;
    }

    public static WeatherState state() {
        return state;
    }

    public static boolean raw() {
        return raw;
    }

    public static float rawRain(World world, float delta) {
        raw = true;
        try {
            return world.getRainGradient(delta);
        } finally {
            raw = false;
        }
    }

    public static float rawThunder(World world, float delta) {
        raw = true;
        try {
            return world.getThunderGradient(delta);
        } finally {
            raw = false;
        }
    }
}
