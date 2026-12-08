package net.sevenstars.middleearth.features.world.performance;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.config.ServerConfigME;

/** The server's current Performance preset, from the server config or a live operator command. */
public final class Performance {
    private static final long CHECK_MILLIS = 1000;
    private static final long SETTLEMENT_BUDGET_DEDICATED_NANOS = 1_000_000;
    private static final long SETTLEMENT_BUDGET_SINGLEPLAYER_NANOS = 500_000;

    private static PerformancePreset chosen = PerformancePreset.STANDARD;
    private static PerformancePreset current = PerformancePreset.STANDARD;
    private static boolean auto = false;
    private static final AutoPreset AUTO = new AutoPreset();
    private static long lastCheck = 0;

    private Performance() {}

    // Must run after MiddleEarth's own SERVER_STARTING listener, which loads the config
    public static void register() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> loadFromConfig());
        ServerTickEvents.END_SERVER_TICK.register(Performance::tickAuto);
    }

    public static void loadFromConfig() {
        set(PerformancePreset.parse(ServerConfigME.PERFORMANCE_PRESET, PerformancePreset.STANDARD), ServerConfigME.PERFORMANCE_AUTO);
    }

    public static PerformancePreset current() {
        return current;
    }

    public static PerformancePreset chosen() {
        return chosen;
    }

    public static boolean isAuto() {
        return auto;
    }

    public static void set(PerformancePreset preset, boolean autoMode) {
        chosen = preset;
        current = preset;
        auto = autoMode;
        AUTO.reset();
    }

    public static long settlementBudgetNanos(MinecraftServer server) {
        return server.isDedicated() ? SETTLEMENT_BUDGET_DEDICATED_NANOS : SETTLEMENT_BUDGET_SINGLEPLAYER_NANOS;
    }

    private static void tickAuto(MinecraftServer server) {
        if (!auto)
            return;
        long now = System.currentTimeMillis();
        if (now - lastCheck < CHECK_MILLIS)
            return;
        lastCheck = now;
        PerformancePreset next = AUTO.observe(server.getAverageNanosPerTick() / 1_000_000.0, now, current, chosen);
        if (next != current) {
            MiddleEarth.LOGGER.logInfoMsg("Performance auto mode: " + current.displayName() + " -> " + next.displayName());
            current = next;
        }
    }
}
