package net.sevenstars.middleearth.features.world.performance;

import java.util.Locale;

/** The World Update's load numbers; every system reads them from the current preset. */
public enum PerformancePreset {
    LOW(32, 64, 4, 8, 16),
    STANDARD(48, 96, 8, 12, 24),
    HIGH(64, 128, 12, 16, 32);

    public final int fullDetailRange;
    public final int reducedDetailRange;
    public final int pathStartsPerTick;
    public final int fightersPerSide;
    public final int detectionRange;

    PerformancePreset(int fullDetailRange, int reducedDetailRange, int pathStartsPerTick, int fightersPerSide, int detectionRange) {
        this.fullDetailRange = fullDetailRange;
        this.reducedDetailRange = reducedDetailRange;
        this.pathStartsPerTick = pathStartsPerTick;
        this.fightersPerSide = fightersPerSide;
        this.detectionRange = detectionRange;
    }

    public PerformancePreset lower() {
        return this == HIGH ? STANDARD : LOW;
    }

    public PerformancePreset higher() {
        return this == LOW ? STANDARD : HIGH;
    }

    public String displayName() {
        return name().charAt(0) + name().substring(1).toLowerCase(Locale.ROOT);
    }

    public static PerformancePreset parse(String value, PerformancePreset fallback) {
        for (PerformancePreset preset : values())
            if (preset.name().equalsIgnoreCase(value.trim()))
                return preset;
        return fallback;
    }
}
