package net.sevenstars.middleearth.common.weather;

import net.sevenstars.middleearth.config.WeatherConfigME;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The wind field, a pure function of position and world time so server and client agree without syncing state.
 * Prevailing wind: the datapack wind zones (WindData), blended by distance, moved north in summer and south in winter,
 * veering and backing over a day or two. On top: slow lows and highs born on cell grids from the pressure patterns
 * (lows carry the fronts in WeatherFronts; highs bring calm and suppress new lows), each front's own wind, sea and
 * land breezes, valley winds and funnelling through gaps. at() samples a 512-block grid refreshed every in-game
 * minute and cached, then adds gusts. prevailing() alone is what fronts and dust storms steer by.
 */
public final class Wind {
    public static final int NODE = 512;
    public static final long REFRESH = 1200;
    // lows are born a little more often to make up for those highs keep from forming
    private static final double LOW_MAKEUP = 1.12, HIGH_CHANCE = 0.7;
    // a point on the Shire, for callers that want one map-wide steering wind
    private static final double REF_X = 60000, REF_Z = 58000;

    /** a low or a high: where it was born and how it moves; steady systems sit at their pattern's centre */
    public record Sys(boolean low, boolean steady, double x0, double z0, long born, long life, double trackX, double trackZ,
                      double speed, float radius, float depth, int fronts, long hash, double draw, double chance) {
        public double x(long tick) {
            return steady ? x0 + radius * 0.2 * (WeatherFronts.valueNoise(tick / 90000.0, 1.3, 7.1) - 0.5) * 2
                    : x0 + trackX * speed * (tick - born);
        }

        public double z(long tick) {
            return steady ? z0 + radius * 0.2 * (WeatherFronts.valueNoise(tick / 90000.0, 5.9, 2.4) - 0.5) * 2
                    : z0 + trackZ * speed * (tick - born);
        }

        public boolean alive(long tick) {
            return steady || (tick >= born && tick < born + life);
        }

        /** 0..1+ how strong it is now: swells over its first fifth, fades over its last third */
        public float strength(long tick) {
            if (steady) return depth * (float) (0.7 + 0.3 * WeatherFronts.valueNoise(tick / 60000.0, 3.3, 8.8));
            double age = (tick - born) / (double) life;
            if (age < 0 || age >= 1) return 0;
            return depth * (float) (WeatherFronts.smooth(0, 0.2, age) * (1 - WeatherFronts.smooth(0.67, 1, age)));
        }
    }

    private static final Sys NONE = new Sys(false, false, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 2, 0);
    private static final ConcurrentHashMap<Long, Sys> LOWS = new ConcurrentHashMap<>(), HIGHS = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Long, float[]> NODES = new ConcurrentHashMap<>(), GROUND = new ConcurrentHashMap<>();

    private Wind() {
    }

    /** drops every cached system and grid value, after the wind data or the weather config changes */
    public static void clearCache() {
        LOWS.clear();
        HIGHS.clear();
        NEAR_LOWS.clear();
        NEAR_HIGHS.clear();
        NODES.clear();
        GROUND.clear();
    }

    // -1 deep winter .. 1 high summer, from the calendar
    static double summer() {
        float share = ShireCalendar.yearShare(Math.floorDiv(Climate.clockTimeOfDay(), 24000L));
        return -Math.cos(2 * Math.PI * (share - 15.5 / 365));
    }

    /** the prevailing wind: unit direction it blows toward, speed in blocks a tick, and a 0..1 gustiness of the day */
    public static double[] prevailing(double x, double z, long tick) {
        double s = summer();
        double vx = 0, vz = 0, var = 0, w = 0;
        List<WindData.Zone> zones = WindData.table().zones();
        int defaults = 0;
        for (WindData.Zone zn : zones) {
            if (zn.area().isDefault()) {
                defaults++;
                continue;
            }
            double k = zn.area().weight(x, z, s);
            if (k <= 0) continue;
            vx += k * zn.dirX() * zn.strength();
            vz += k * zn.dirZ() * zn.strength();
            var += k * zn.variability();
            w += k;
        }
        if (defaults > 0 && w < 1) {
            double k = (1 - w) / defaults;
            for (WindData.Zone zn : zones) {
                if (!zn.area().isDefault()) continue;
                vx += k * zn.dirX() * zn.strength();
                vz += k * zn.dirZ() * zn.strength();
                var += k * zn.variability();
            }
            w = 1;
        }
        if (w <= 0) return new double[]{1, 0, 0, 0};
        vx /= w;
        vz /= w;
        var /= w;
        double mag = Math.hypot(vx, vz);
        double t = tick / 30000.0;
        // the heading wanders regionally as well as in time, so neighbouring lands can disagree for a while
        double a = Math.atan2(vz, vx) + (WeatherFronts.valueNoise(t + x / 50000.0, 3.7 + z / 50000.0, 0.5) - 0.5) * 2 * var;
        double g = WeatherFronts.valueNoise(t * 1.3 + x / 70000.0, 9.1 + z / 70000.0, 2.5);
        return new double[]{Math.cos(a), Math.sin(a), (0.12 + 0.08 * g) * mag, g};
    }

    /** the old map-wide steering wind: the prevailing wind over the Shire, {dirX, dirZ, 0..1 strength} */
    public static double[] steering(long tick) {
        double[] p = prevailing(REF_X, REF_Z, tick);
        return new double[]{p[0], p[1], p[3]};
    }

    // ---- lows and highs ----

    private static int lowCell() {
        return WeatherConfigME.FRONT_CELL_SIZE * 3 / 2;
    }

    private static int highCell() {
        return WeatherConfigME.FRONT_CELL_SIZE * 3;
    }

    private static long lowLife(double mult) {
        return Math.max(WeatherConfigME.FRONT_LIFE, Math.round(WeatherConfigME.FRONT_LIFE * 2.0 * mult));
    }

    private static long highLife(double mult) {
        return Math.round(WeatherConfigME.FRONT_LIFE * 2.5 * mult);
    }

    private static long key(int i, int j, long k) {
        return (k << 20) | ((long) (i & 0x3FF) << 10) | (j & 0x3FF);
    }

    /** lows alive now whose centre lies within `range` plus two and a half radii of (x, z) */
    public static List<Sys> lowsNear(double x, double z, double range, long tick) {
        return near(true, x, z, range, tick);
    }

    /** highs alive now, steady ones included, within `range` plus two and a half radii of (x, z) */
    public static List<Sys> highsNear(double x, double z, double range, long tick) {
        return near(false, x, z, range, tick);
    }

    // the systems that may come near any point of a 4 km square within a minute, kept for that minute; each call then
    // only checks those few
    private static final int AREA = 4096;
    private static final ConcurrentHashMap<Long, List<Sys>> NEAR_LOWS = new ConcurrentHashMap<>(), NEAR_HIGHS = new ConcurrentHashMap<>();

    private static List<Sys> near(boolean low, double x, double z, double range, long tick) {
        int ci = (int) Math.floor(x / AREA), cj = (int) Math.floor(z / AREA);
        int rc = (int) Math.min(255, Math.ceil(range / AREA));
        long b = Math.floorDiv(tick, REFRESH);
        long key = (b << 28) | ((long) rc << 20) | ((long) (ci & 0x3FF) << 10) | (cj & 0x3FF);
        ConcurrentHashMap<Long, List<Sys>> near = low ? NEAR_LOWS : NEAR_HIGHS;
        List<Sys> cand = near.get(key);
        if (cand == null) {
            cand = scan(low, (ci + 0.5) * AREA, (cj + 0.5) * AREA, rc * (double) AREA + AREA * 0.75, b * REFRESH, (b + 1) * REFRESH);
            if (near.size() > 4096) near.clear();
            near.put(key, cand);
        }
        double rate = low ? WeatherOverrides.current().frontRate() : 1;
        List<Sys> out = new ArrayList<>(cand.size());
        for (Sys s : cand) {
            if (s.draw() > s.chance() * rate || !s.alive(tick)) continue;
            if (Math.hypot(s.x(tick) - x, s.z(tick) - z) < range + s.radius() * 2.5) out.add(s);
        }
        return out;
    }

    // every system alive at some time in [from, to) whose reach comes within `range` of (x, z) then
    private static List<Sys> scan(boolean low, double x, double z, double range, long from, long to) {
        List<Sys> out = new ArrayList<>();
        long mid = (from + to) / 2;
        List<WindData.Pattern> patterns = WindData.table().patterns();
        double maxSpeed = 0.01, maxSize = 0.2, maxLife = 0.2;
        for (WindData.Pattern p : patterns) {
            if (p.low() != low) continue;
            if (p.steady()) {
                Sys s = steady(p);
                if (Math.hypot(s.x(mid) - x, s.z(mid) - z) < range + s.radius() * 2.5 + s.radius() * 0.1) out.add(s);
                continue;
            }
            maxSpeed = Math.max(maxSpeed, p.speed());
            maxSize = Math.max(maxSize, p.size());
            maxLife = Math.max(maxLife, p.life());
        }
        int cell = low ? lowCell() : highCell();
        long period = low ? WeatherConfigME.FRONT_PERIOD : WeatherConfigME.FRONT_PERIOD * 2;
        long life = low ? lowLife(maxLife) : highLife(maxLife);
        double speed = WeatherConfigME.FRONT_SPEED * (low ? 1.4 : 0.35 * 1.4) * maxSpeed;
        double drift = speed * (to - from);
        double pad = range + drift + speed * life + (low ? 20000 : 28000) * maxSize * 2.5;
        int i0 = (int) Math.floor((x - pad) / cell), i1 = (int) Math.floor((x + pad) / cell);
        int j0 = (int) Math.floor((z - pad) / cell), j1 = (int) Math.floor((z + pad) / cell);
        long k1 = Math.floorDiv(to, period), k0 = Math.floorDiv(from, period) - life / period - 1;
        ConcurrentHashMap<Long, Sys> cache = low ? LOWS : HIGHS;
        if (cache.size() > 50000) cache.clear();
        for (int i = i0; i <= i1; i++)
            for (int j = j0; j <= j1; j++)
                for (long k = k0; k <= k1; k++) {
                    long key = key(i, j, k);
                    Sys s = cache.get(key);
                    if (s == null) {
                        s = born(low, i, j, k);
                        cache.put(key, s);
                    }
                    if (s == NONE || s.born() >= to || s.born() + s.life() <= from) continue;
                    if (Math.hypot(s.x(mid) - x, s.z(mid) - z) < range + drift + s.radius() * 2.5) out.add(s);
                }
        return List.copyOf(out);
    }

    private static Sys steady(WindData.Pattern p) {
        WindData.Area a = p.area();
        double cz = a.z() - a.seasonShift() * summer();
        return new Sys(p.low(), true, a.x(), cz, 0, Long.MAX_VALUE, 0, 0, 0, (float) Math.max(a.rx(), a.rz()),
                (float) p.depth(), 0, 0, 0, 1);
    }

    // a system's birth in one grid cell and period, or NONE; the chance is checked when it's used, so /weather's front
    // rate still applies to cached lows
    private static Sys born(boolean low, int i, int j, long k) {
        long h = WeatherFronts.mix(WeatherFronts.mix(WeatherFronts.mix(low ? 0x10F5_7A11L : 0x4167_B0A7L, i), j), k);
        int cell = low ? lowCell() : highCell();
        long period = low ? WeatherConfigME.FRONT_PERIOD : WeatherConfigME.FRONT_PERIOD * 2;
        double sx = (i + 0.1 + 0.8 * WeatherFronts.unit(h, 3)) * cell, sz = (j + 0.1 + 0.8 * WeatherFronts.unit(h, 4)) * cell;
        long bornAt = k * period + (long) (WeatherFronts.unit(h, 2) * period);
        WindData.Pattern p = pick(low, sx, sz, WeatherFronts.unit(h, 9));
        if (p == null) return NONE;
        double chance;
        if (low) {
            // a high overhead keeps lows from forming
            double calm = calm(sx, sz, bornAt);
            chance = Math.min(1, WeatherConfigME.FRONT_CHANCE * p.rate() * LOW_MAKEUP * (1 - 0.8 * calm));
        } else chance = Math.min(1, HIGH_CHANCE * p.rate());
        double tx = p.trackX(), tz = p.trackZ();
        if (Double.isNaN(tx)) {
            double[] st = prevailing(sx, sz, bornAt);
            tx = st[0];
            tz = st[1];
        }
        double speed = WeatherConfigME.FRONT_SPEED * p.speed() * (0.6 + 0.8 * WeatherFronts.unit(h, 5)) * (low ? 1 : 0.35);
        float radius = (float) ((low ? 12000 + 8000 * WeatherFronts.unit(h, 6) : 18000 + 10000 * WeatherFronts.unit(h, 6)) * p.size());
        float depth = (float) ((0.6 + 0.4 * WeatherFronts.unit(h, 7)) * p.depth());
        int fronts = low ? 1 + (int) (WeatherFronts.unit(h, 8) * 3) : 0;
        long life = low ? lowLife(p.life()) : highLife(p.life());
        return new Sys(low, false, sx, sz, bornAt, life, tx, tz, speed, radius, depth, fronts, h, WeatherFronts.unit(h, 1), chance);
    }

    // which pattern a system born here follows: by the patterns' weights at the spot, defaults filling the rest
    private static WindData.Pattern pick(boolean low, double x, double z, double u) {
        double s = summer();
        List<WindData.Pattern> ps = WindData.table().patterns();
        double total = 0;
        int defaults = 0;
        for (WindData.Pattern p : ps) {
            if (p.low() != low || p.steady()) continue;
            if (p.area().isDefault()) defaults++;
            else total += p.area().weight(x, z, s);
        }
        double fill = defaults > 0 ? Math.max(0, 1 - total) / defaults : 0;
        double sum = total + fill * defaults;
        if (sum <= 0) return null;
        double target = u * sum;
        WindData.Pattern last = null;
        for (WindData.Pattern p : ps) {
            if (p.low() != low || p.steady()) continue;
            double w = p.area().isDefault() ? fill : p.area().weight(x, z, s);
            if (w <= 0) continue;
            last = p;
            target -= w;
            if (target < 0) return p;
        }
        return last;
    }

    /** 0..1 how settled the air is under the highs here: calm, clear, and no new lows */
    public static float calm(double x, double z, long tick) {
        double c = 0;
        for (Sys s : highsNear(x, z, 0, tick)) {
            double r = Math.hypot(x - s.x(tick), z - s.z(tick)) / s.radius();
            c += s.strength(tick) * (1 - WeatherFronts.smooth(0.25, 1, r));
        }
        return (float) Math.min(1, c);
    }

    // ---- the full wind ----

    /** the wind in blocks a tick at a point: the cached grid, blended in space and time, with gusts */
    public static Climate.Wind at(double x, double z, long tick) {
        long b0 = Math.floorDiv(tick, REFRESH);
        double ft = (tick - b0 * REFRESH) / (double) REFRESH;
        double fx = x / NODE, fz = z / NODE;
        int i = (int) Math.floor(fx), j = (int) Math.floor(fz);
        double ax = fx - i, az = fz - j;
        double wx = 0, wz = 0, gust = 0;
        for (int c = 0; c < 8; c++) {
            int di = c & 1, dj = (c >> 1) & 1, db = (c >> 2) & 1;
            double k = (di == 1 ? ax : 1 - ax) * (dj == 1 ? az : 1 - az) * (db == 1 ? ft : 1 - ft);
            if (k <= 0) continue;
            float[] n = node(i + di, j + dj, b0 + db);
            wx += k * n[0];
            wz += k * n[1];
            gust += k * n[2];
        }
        // gusts: a fast wobble in speed, stronger toward a storm's edge
        double g = 1 + gust * (WeatherFronts.valueNoise(x / 1500.0, z / 1500.0 + 31.7, tick / 50.0) - 0.5) * 1.0;
        double k = Math.max(0.2, g) * WeatherConfigME.WIND_STRENGTH * WeatherOverrides.current().windScale();
        return new Climate.Wind((float) (wx * k), (float) (wz * k));
    }

    private static float[] node(int i, int j, long bucket) {
        long key = (bucket << 22) | ((long) (i & 0x7FF) << 11) | (j & 0x7FF);
        float[] v = NODES.get(key);
        if (v != null) return v;
        v = compute(i * (double) NODE, j * (double) NODE, bucket * REFRESH, i, j);
        if (NODES.size() > 8192) NODES.keySet().removeIf(kk -> (kk >> 22) < bucket - 2 || (kk >> 22) > bucket + 2);
        NODES.put(key, v);
        return v;
    }

    // {wx, wz, gustiness} at a grid point
    private static float[] compute(double x, double z, long tick, int i, int j) {
        double[] p = prevailing(x, z, tick);
        float calm = calm(x, z, tick);
        double wx = p[0] * p[2] * (1 - 0.5 * calm), wz = p[1] * p[2] * (1 - 0.5 * calm);
        double gust = 0.12 * (1 - calm);
        // round the lows (anticlockwise, turning in) and the highs (clockwise, turning out)
        for (Sys s : lowsNear(x, z, 0, tick)) {
            double[] v = swirl(x - s.x(tick), z - s.z(tick), s.radius(), s.strength(tick) * 0.11, 0.35);
            wx += v[0];
            wz += v[1];
        }
        for (Sys s : highsNear(x, z, 0, tick)) {
            double[] v = swirl(x - s.x(tick), z - s.z(tick), s.radius(), -s.strength(tick) * 0.06, 0.3);
            wx += v[0];
            wz += v[1];
        }
        // each front's own wind: a storm spins with gusts at its edge; ahead of a front the wind backs, behind it veers
        for (WeatherFronts.Front f : WeatherFronts.near(x, z, 0, tick)) {
            double rx = x - f.x(), rz = z - f.z();
            double r = Math.hypot(rx, rz) / f.radius();
            if (f.storm()) {
                double[] v = swirl(rx, rz, f.radius(), f.strength() * 0.3, 0.4);
                wx += v[0];
                wz += v[1];
                gust += f.strength() * WeatherFronts.smooth(0.5, 0.9, r) * (1 - WeatherFronts.smooth(1.2, 1.7, r));
                continue;
            }
            double in = f.strength() * (1 - WeatherFronts.smooth(0.8, 1.6, f.reach(x, z)));
            if (in <= 0.001) continue;
            double mx = f.dirX(), mz = f.dirZ();
            // poleward of the front's track (north for an eastbound front)
            double lx = mz, lz = -mx;
            double aheadX = 0.5 * mx + 0.85 * lx, aheadZ = 0.5 * mz + 0.85 * lz;
            double behindX, behindZ;
            if (f.kind() == WeatherFronts.Kind.COLD) {
                behindX = 0.8 * mx - 0.6 * lx;
                behindZ = 0.8 * mz - 0.6 * lz;
            } else {
                behindX = 0.9 * mx + 0.45 * lx;
                behindZ = 0.9 * mz + 0.45 * lz;
            }
            double t = WeatherFronts.smooth(-0.15, 0.15, f.along(x, z) / f.radius());
            double vx = behindX + (aheadX - behindX) * t, vz = behindZ + (aheadZ - behindZ) * t;
            double len = Math.max(1e-6, Math.hypot(vx, vz));
            wx += vx / len * 0.08 * in;
            wz += vz / len * 0.08 * in;
            gust += 0.15 * in;
        }
        double[] local = local(x, z, tick, i, j, Math.hypot(wx, wz));
        wx += local[0];
        wz += local[1];
        // funnelled along a gap or vale: faster along it, turned to follow it
        float[] gr = ground(i, j);
        if (gr != null && gr[8] > 0) {
            double c = gr[8], axx = gr[6], axz = gr[7];
            double along = wx * axx + wz * axz;
            double cx = wx - axx * along, cz = wz - axz * along;
            wx = axx * along * (1 + 0.6 * c) + cx * (1 - 0.5 * c);
            wz = axz * along * (1 + 0.6 * c) + cz * (1 - 0.5 * c);
        }
        return new float[]{(float) wx, (float) wz, (float) Math.min(1, gust)};
    }

    // flow round a centre at (rx, rz) from it: positive amount turns anticlockwise seen from above, north up; `turn`
    // is the share pulled in (out, for a negative amount)
    private static double[] swirl(double rx, double rz, double radius, double amount, double turn) {
        double d = Math.hypot(rx, rz);
        double r = d / radius;
        if (r > 2.5 || d < 1) return new double[]{0, 0};
        double s = amount * r * Math.exp(1 - r * r) / d;
        return new double[]{(rz - turn * rx) * s, (-rx - turn * rz) * s};
    }

    // sea and land breezes and valley winds by time of day, weaker under a strong wind
    private static double[] local(double x, double z, long tick, int i, int j, double synoptic) {
        float[] gr = ground(i, j);
        if (gr == null) return new double[]{0, 0};
        long tod = Climate.clockTimeOfDay() + (tick - Climate.clockTick());
        // +1 mid-afternoon, -1 before dawn
        double sun = Math.cos(((Math.floorMod(tod, 24000L)) - 8000) / 24000.0 * Math.PI * 2);
        double keep = 1 - 0.6 * WeatherFronts.smooth(0.12, 0.3, synoptic);
        double sea = gr[2] * (sun > 0 ? 0.07 * sun : 0.035 * sun);
        double slope = gr[5] * (sun > 0 ? 0.04 * sun : 0.06 * sun);
        return new double[]{(gr[0] * sea + gr[3] * slope) * keep, (gr[1] * sea + gr[4] * slope) * keep};
    }

    // the land around a grid point, kept for good: {inland x, z, coast weight, upslope x, z, slope weight, gap axis x, z,
    // gap strength}; null until the map's sea distances are ready
    private static float[] ground(int i, int j) {
        long key = ((long) i << 32) ^ (j & 0xFFFFFFFFL);
        float[] v = GROUND.get(key);
        if (v != null) return v;
        if (!Climate.seaReady()) return null;
        double x = i * (double) NODE, z = j * (double) NODE;
        v = new float[9];
        double d0 = Climate.seaDistance(x, z);
        double gx = (Climate.seaDistance(x + 1024, z) - Climate.seaDistance(x - 1024, z)) / 2048;
        double gz = (Climate.seaDistance(x, z + 1024) - Climate.seaDistance(x, z - 1024)) / 2048;
        double gl = Math.hypot(gx, gz);
        if (gl > 0.2) {
            v[0] = (float) (gx / gl);
            v[1] = (float) (gz / gl);
            v[2] = (float) (1 - WeatherFronts.smooth(1500, 6000, d0));
        }
        int ix = (int) x, iz = (int) z;
        float h0 = Climate.groundY(ix, iz);
        double hx = (Climate.groundY(ix + 1024, iz) - Climate.groundY(ix - 1024, iz)) / 2048.0;
        double hz = (Climate.groundY(ix, iz + 1024) - Climate.groundY(ix, iz - 1024)) / 2048.0;
        double hl = Math.hypot(hx, hz);
        if (hl > 1e-4) {
            v[3] = (float) (hx / hl);
            v[4] = (float) (hz / hl);
            v[5] = (float) WeatherFronts.smooth(0.02, 0.12, hl);
        }
        // a gap: high ground on both sides across one of four headings
        double best = 0;
        for (int a = 0; a < 4; a++) {
            double ang = a * Math.PI / 4, axx = Math.cos(ang), axz = Math.sin(ang);
            for (int dist : new int[]{2500, 5000}) {
                int px = (int) Math.round(-axz * dist), pz = (int) Math.round(axx * dist);
                double walls = Math.min(Climate.groundY(ix + px, iz + pz), Climate.groundY(ix - px, iz - pz)) - h0;
                if (walls > best) {
                    best = walls;
                    v[6] = (float) axx;
                    v[7] = (float) axz;
                }
            }
        }
        v[8] = (float) WeatherFronts.smooth(120, 350, best);
        GROUND.put(key, v);
        return v;
    }
}
