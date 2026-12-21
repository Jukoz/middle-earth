package net.sevenstars.middleearth.features.water.ice;

import net.sevenstars.middleearth.common.weather.Climate;
import net.sevenstars.middleearth.common.weather.WeatherOverrides;
import net.sevenstars.middleearth.config.WeatherConfigME;
import net.sevenstars.middleearth.features.water.RiverFlow;

/**
 * How open water freezes, column by column, from the climate and the river flow field alone. Still water ices near
 * 0 °C; running water needs harder cold the faster it runs. Ice grows out from the banks first, a block or so per few
 * degrees of frost; slow rivers then carry floating pans that crowd together as it gets colder and jam in the narrows;
 * calm reaches close over in deep cold; rapids and falls only fringe their banks in the bitterest weather.
 * One pure rule serves the live ticks, the catch-up of chunks nobody watched, and the client's frost rim. The thaw
 * reads the same rule a degree warmer, so ice at its limit doesn't come and go.
 */
public final class RiverIce {
    public enum Water { SEA, POND, CALM, RIVER, RAPIDS }

    public enum Stage { OPEN, PAN, ICE }

    /** °C the thaw waits past the freezing limit */
    public static final float THAW_MARGIN = 1;
    /** °C of frost below the pond limit at which a pond closes over entirely */
    private static final float POND_CLOSE = 4;
    /** °C above a water's limit where the client starts drawing the frost rim */
    public static final float FROST_RIM = 2;

    private RiverIce() {
    }

    /** what kind of water a column holds, or null while the river field is still being built */
    public static Water classify(int x, int z) {
        if (!RiverFlow.ready()) return null;
        if (RiverFlow.seaWater(x, z)) return Water.SEA;
        float[] f = RiverFlow.at(x, z);
        if (f == null) return Water.POND;
        float speed = (float) Math.hypot(f[0], f[1]);
        if (speed >= WeatherConfigME.RAPIDS_MIN_SPEED) return Water.RAPIDS;
        return speed <= WeatherConfigME.CALM_REACH_MAX_SPEED ? Water.CALM : Water.RIVER;
    }

    /** the °C at which this kind of water starts to freeze */
    public static float limit(Water w) {
        return switch (w) {
            case SEA, POND -> WeatherConfigME.POND_FREEZE_TEMP;
            case CALM, RIVER -> WeatherConfigME.RIVER_FREEZE_TEMP;
            case RAPIDS -> WeatherConfigME.RAPIDS_FREEZE_TEMP;
        };
    }

    /**
     * The air a water surface answers to: still water feels half the night's chill and the whole of a passing front;
     * running water, which needs days of cold, only the day's mean and half a front.
     */
    public static float waterTemp(double x, double y, double z, Water w, long tick, long timeOfDay, boolean fronts) {
        float t = Climate.mean(x, y, z) + Climate.seasonal(x, z, timeOfDay) + WeatherOverrides.current().offset();
        boolean still = w == Water.SEA || w == Water.POND;
        if (still) t += 0.5f * Climate.diurnal(x, y, z, timeOfDay);
        if (fronts) t += (still ? 1f : 0.5f) * Climate.frontAnomaly(x, z, tick);
        return t;
    }

    /** whether this kind of water at this temperature could hold any ice at all, before looking at its banks */
    public static boolean mayFreeze(Water w, float t) {
        return t <= limit(w);
    }

    /**
     * What a column should hold. bank: blocks to the nearest bank (1 = touching it); width: water blocks across the
     * narrower axis through the column.
     */
    public static Stage target(Water w, float t, int bank, int width, int x, int z) {
        float cold = limit(w) - t;
        if (cold < 0) return Stage.OPEN;
        switch (w) {
            case POND -> {
                // a pond closes in from its shores a block for each degree of frost, then over entirely
                return cold >= POND_CLOSE || bank <= 1 + (int) cold ? Stage.ICE : Stage.OPEN;
            }
            case SEA -> {
                return bank <= Math.min(3, 1 + (int) (cold / 3)) ? Stage.ICE : Stage.OPEN;
            }
            case RAPIDS -> {
                return bank <= 1 ? Stage.ICE : Stage.OPEN;
            }
            default -> {
                if (w == Water.CALM && t <= WeatherConfigME.CALM_REACH_FREEZE_TEMP) return Stage.ICE;
                if (bank <= Math.min(3, 1 + (int) (cold / 2))) return Stage.ICE;
                // pans crowd in as the cold deepens toward the reach's closing limit, and jam where the river narrows
                float gap = Math.max(1, WeatherConfigME.RIVER_FREEZE_TEMP - WeatherConfigME.CALM_REACH_FREEZE_TEMP);
                float density = w == Water.CALM ? 0.15f + 0.6f * Math.min(1, cold / gap) : 0.1f + 0.4f * Math.min(1, cold / 6);
                if (width <= 5) density += 0.25f;
                return hash(x, z, 0x51A7) < density ? Stage.PAN : Stage.OPEN;
            }
        }
    }

    /** a pan's size, 0..2, steady for its column */
    public static int panSize(int x, int z) {
        return Math.min(2, (int) (hash(x, z, 0x2C1B) * 3));
    }

    // 0..1, fixed per column
    private static float hash(int x, int z, int salt) {
        long h = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ salt;
        h = (h ^ (h >>> 31)) * 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 40) / (float) (1L << 24);
    }
}
