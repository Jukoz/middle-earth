package net.sevenstars.middleearth.features.world.performance;

/**
 * Auto mode: one level down after a minute over the tick budget, one back up (never above the chosen preset)
 * after a minute under the lower recovery mark, so a server near the line doesn't flip back and forth.
 */
public class AutoPreset {
    public static final double BUDGET_MS = 50;
    public static final double RECOVERED_MS = 40;
    public static final long HOLD_MILLIS = 60_000;

    private long overSince = -1;
    private long underSince = -1;

    public PerformancePreset observe(double averageTickMs, long nowMillis, PerformancePreset current, PerformancePreset chosen) {
        if (averageTickMs > BUDGET_MS) {
            underSince = -1;
            if (overSince < 0)
                overSince = nowMillis;
            if (nowMillis - overSince >= HOLD_MILLIS && current != PerformancePreset.LOW) {
                overSince = nowMillis;
                return current.lower();
            }
        } else {
            overSince = -1;
            if (averageTickMs < RECOVERED_MS && current.ordinal() < chosen.ordinal()) {
                if (underSince < 0)
                    underSince = nowMillis;
                if (nowMillis - underSince >= HOLD_MILLIS) {
                    underSince = nowMillis;
                    return current.higher();
                }
            } else {
                underSince = -1;
            }
        }
        return current;
    }

    public void reset() {
        overSince = -1;
        underSince = -1;
    }
}
