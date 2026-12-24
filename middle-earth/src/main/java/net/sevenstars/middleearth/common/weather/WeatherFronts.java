package net.sevenstars.middleearth.common.weather;

import net.sevenstars.middleearth.config.WeatherConfigME;

import java.util.ArrayList;
import java.util.List;

/**
 * Regional weather as moving fronts, a pure function of world time, so server and client agree without syncing.
 * Fronts ride the lows in Wind: each low carries three to five, a warm front ahead of it, a cold front trailing on its
 * equator side and storms near its centre, each born at its own time in the low's life, swelling, maturing and dying.
 * Cold fronts bring a narrow band of showers and cold air behind; warm fronts a wide cloud shield ahead and warm air
 * behind; storm fronts carry thunder in their core. Between fronts the fair-weather cover wanders slowly from clear to
 * mostly cloudy, and clears under a high. Cell size, period, life, speed and chance are in WeatherConfigME.
 */
public final class WeatherFronts {
    /** the old westerlies' heading; now only the fallback wind zone uses it */
    public static final double DIR_X = 0.94, DIR_Z = 0.34;
    private static final double MAX_R = 9000;

    public enum Kind { COLD, WARM, STORM }

    /** id: the same front keeps it all its life, so the sky can ease a front in and out of the few it draws */
    public record Front(long id, double x, double z, float radius, float strength, Kind kind, double dirX, double dirZ) {
        public boolean storm() {
            return kind == Kind.STORM;
        }

        /** 0..1 how deep a point lies in this front; above 1 outside it, out to the foreshadowing cloud halo at ~1.7.
         * Cold fronts are narrow bands; warm fronts reach far ahead */
        public double reach(double px, double pz) {
            double along = along(px, pz), across = -(px - x) * dirZ + (pz - z) * dirX;
            double k = kind == Kind.WARM ? (along > 0 ? 1.1 : 1.8) : 2.2;
            return Math.hypot(along * k, across * 0.8) / radius;
        }

        /** blocks ahead of the front's line along its motion; behind it is negative */
        public double along(double px, double pz) {
            return (px - x) * dirX + (pz - z) * dirZ;
        }
    }

    public record Local(float rain, float thunder, float cloud, float fair) {
    }

    private WeatherFronts() {
    }

    /** every front alive at this tick whose halo may reach within `range` blocks of (x, z) */
    public static List<Front> near(double x, double z, double range, long tick) {
        List<Front> out = new ArrayList<>();
        double pad = range + MAX_R * 2.2;
        for (Wind.Sys low : Wind.lowsNear(x, z, pad, tick)) {
            for (int m = 0; m < low.fronts(); m++) {
                Front f = front(low, m, tick);
                if (f != null && Math.hypot(f.x - x, f.z - z) < pad) out.add(f);
            }
        }
        for (WeatherOverrides.Placed p : WeatherOverrides.current().placed()) {
            Front f = placed(p, tick);
            if (f != null && Math.hypot(f.x - x, f.z - z) < pad) out.add(f);
        }
        return out;
    }

    /** a front set down by /weather front: it starts a radius upwind of the spot, full strength, crosses it in about
     * ten minutes and blows on out */
    private static Front placed(WeatherOverrides.Placed p, long tick) {
        double age = (tick - p.born()) / 24000.0;
        if (age < 0 || age >= 1) return null;
        double env = smooth(0, 0.03, age) * (1 - smooth(0.7, 1, age));
        double[] st = Wind.prevailing(p.x(), p.z(), p.born());
        float radius = p.kind() == Kind.WARM ? 5000 : 3500;
        double speed = radius * 1.4 / 12000.0;
        double d = -radius * 0.9 + speed * (tick - p.born());
        return new Front(mix(p.born(), 0x200 + p.kind().ordinal()) ^ Double.doubleToLongBits(p.x() * 31 + p.z()), p.x() + d * st[0], p.z() + d * st[1], radius, (float) env, p.kind(), st[0], st[1]);
    }

    // the m-th front of a low: born at its own time in the low's life, set where its kind sits round the low, and
    // carried along with it
    private static Front front(Wind.Sys low, int m, long tick) {
        long h = mix(low.hash(), 0x100 + m);
        long life = WeatherConfigME.FRONT_LIFE;
        long born = low.born() + (long) (unit(h, 2) * Math.max(0, low.life() - life));
        double age = (tick - born) / (double) life;
        if (age < 0 || age >= 1) return null;
        // swells over the first quarter, holds, then breaks up over the last third
        double env = smooth(0, 0.25, age) * (1 - smooth(0.65, 1, age));
        if (env <= 0.001) return null;
        float radius = (float) (3000 + 6000 * unit(h, 5));
        double kr = unit(h, 6);
        Kind kind = kr < 0.3 ? Kind.STORM : kr < 0.65 ? Kind.COLD : Kind.WARM;
        if (kind == Kind.WARM) radius *= 1.3f;
        // along the low's track and to its right (the equator side for a low heading east)
        double tx = low.trackX(), tz = low.trackZ(), rx = -tz, rz = tx;
        double lr = low.radius(), a, c, dx = tx, dz = tz;
        if (kind == Kind.WARM) {
            a = lr * (0.4 + 0.8 * unit(h, 3));
            c = lr * (0.6 * unit(h, 4));
        } else if (kind == Kind.COLD) {
            a = lr * (-0.8 + 1.0 * unit(h, 3));
            c = lr * (0.3 + 0.9 * unit(h, 4));
            // a cold front swings round toward the equator as it goes
            dx = tx * 0.87 + rx * 0.5;
            dz = tz * 0.87 + rz * 0.5;
        } else {
            a = lr * (-0.4 + 0.8 * unit(h, 3));
            c = lr * (-0.5 + 1.0 * unit(h, 4));
        }
        double fx = low.x(tick) + tx * a + rx * c, fz = low.z(tick) + tz * a + rz * c;
        return new Front(h, fx, fz, radius, (float) (env * (0.55 + 0.45 * unit(h, 7))), kind, dx, dz);
    }

    /** the prevailing wind over the Shire: unit direction toward which it blows, and a 0..1 strength. Kept for old
     * callers; the wind now differs from place to place, see Wind.prevailing and Wind.at */
    public static double[] steering(long tick) {
        return Wind.steering(tick);
    }

    /** the weather at a point: rain and thunder 0..1, front cloud 0..1 (with the halo ahead), fair-weather cover 0..1 */
    public static Local at(double x, double z, long tick) {
        float rain = 0, thunder = 0, cloud = 0;
        for (Front f : near(x, z, 0, tick)) {
            double r = f.reach(x, z);
            rain = Math.max(rain, (float) (f.strength * (1 - smooth(0.35, 1.0, r))));
            if (f.storm()) thunder = Math.max(thunder, (float) (f.strength * (1 - smooth(0.15, 0.6, r))));
            cloud = Math.max(cloud, (float) (f.strength * (1 - smooth(0.8, 1.7, r))));
        }
        return new Local(rain, thunder, cloud, fair(x, z, tick));
    }

    /** the fair-weather cover: smooth value noise over ~40 km and ~2 days, so a region's sky drifts through its moods;
     * a high clears it */
    public static float fair(double x, double z, long tick) {
        double u = x / 40000.0, v = z / 40000.0, w = tick / 48000.0;
        float cover = (float) Math.min(1, Math.max(0, valueNoise(u, v, w) * 1.3 - 0.15));
        return cover * (1 - 0.7f * Wind.calm(x, z, tick));
    }

    public static WeatherState state(Local l, boolean cold) {
        if (l.thunder > 0.45) return cold ? WeatherState.BLIZZARD : WeatherState.THUNDERSTORM;
        if (l.rain > 0.45) return cold ? WeatherState.SNOW : WeatherState.RAIN;
        if (l.rain > 0.2) return cold ? WeatherState.SNOW : WeatherState.DRIZZLE;
        if (l.cloud > 0.4) return WeatherState.OVERCAST;
        float c = Math.max(l.fair, l.cloud);
        return c < 0.2 ? WeatherState.CLEAR : c < 0.4 ? WeatherState.FAIR : c < 0.6 ? WeatherState.PARTLY_CLOUDY : WeatherState.MOSTLY_CLOUDY;
    }

    static double valueNoise(double x, double y, double t) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y), ti = (int) Math.floor(t);
        double fx = fade(x - xi), fy = fade(y - yi), ft = fade(t - ti);
        double r = 0;
        for (int c = 0; c < 8; c++) {
            int dx = c & 1, dy = (c >> 1) & 1, dt = (c >> 2) & 1;
            double wgt = (dx == 1 ? fx : 1 - fx) * (dy == 1 ? fy : 1 - fy) * (dt == 1 ? ft : 1 - ft);
            r += wgt * unit(mix(mix(mix(0x3C0D_F00DL, xi + dx), yi + dy), ti + dt), 0);
        }
        return r;
    }

    private static double fade(double t) {
        return t * t * (3 - 2 * t);
    }

    static double smooth(double a, double b, double x) {
        double t = Math.min(1, Math.max(0, (x - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }

    static long mix(long h, long v) {
        h ^= v + 0x9E3779B97F4A7C15L + (h << 6) + (h >>> 2);
        h *= 0xBF58476D1CE4E5B9L;
        return h ^ (h >>> 31);
    }

    static double unit(long h, int salt) {
        long x = mix(h, salt * 0x632BE59BD9B4E019L);
        x ^= x >>> 33;
        x *= 0xFF51AFD7ED558CCDL;
        x ^= x >>> 33;
        return (x >>> 11) * 0x1.0p-53;
    }

    /** Desert dust at a column: {sandstorm 0..1, haboob 0..1}, from the Harad storm walls */
    public static float[] dust(double x, double z, long tick) {
        return DustStorms.sample(x, z, tick);
    }
}
