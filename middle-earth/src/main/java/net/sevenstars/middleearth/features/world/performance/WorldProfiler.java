package net.sevenstars.middleearth.features.world.performance;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/** Always-on timing of the World Update's systems over the last 10 seconds. Server thread only. */
public final class WorldProfiler {
    public enum WorldSystem {
        SETTLEMENTS("Settlement ticks"),
        NPC_AI("NPC AI"),
        PATHFINDING("Pathfinding"),
        DETECTION("Detection"),
        FIGHTS("Fights");

        public final String label;

        WorldSystem(String label) {
            this.label = label;
        }
    }

    public static final int WINDOW_TICKS = 200;
    private static final int SYSTEMS = WorldSystem.values().length;
    /** NPC counts kept per tick: full, reduced and held detail (the order of NpcDetail.Band), then asleep. */
    public static final int NPC_KINDS = 4;
    private static final int ASLEEP = 3;

    private static final long[] thisTick = new long[SYSTEMS];
    private static int npcsThisTick = 0;
    private static final int[] kindsThisTick = new int[NPC_KINDS];
    private static int refusedThisTick = 0;
    private static final long[][] window = new long[WINDOW_TICKS][SYSTEMS];
    private static final long[] tickNanos = new long[WINDOW_TICKS];
    private static final int[] npcs = new int[WINDOW_TICKS];
    private static final int[][] kinds = new int[WINDOW_TICKS][NPC_KINDS];
    private static final int[] refused = new int[WINDOW_TICKS];
    private static int slot = 0;
    private static int filled = 0;
    private static long tickStart = 0;

    /** npcKinds are averages per tick; refusedPerSecond counts path searches the shared queue turned away. */
    public record Report(int ticks, double tickMs, double[] systemMs, double activeNpcs, double[] npcKinds, double refusedPerSecond) {}

    private WorldProfiler() {}

    public static void register() {
        ServerTickEvents.START_SERVER_TICK.register(server -> tickStart = System.nanoTime());
        ServerTickEvents.END_SERVER_TICK.register(server -> roll(System.nanoTime() - tickStart));
    }

    // Sections nest (pathfinding inside a brain tick); each counts only its own time, so every begin needs its end
    private static final long[] childNanos = new long[16];
    private static int depth = 0;

    public static long begin() {
        if (depth < childNanos.length - 1)
            childNanos[++depth] = 0;
        return System.nanoTime();
    }

    public static void end(WorldSystem system, long start) {
        long nanos = System.nanoTime() - start;
        thisTick[system.ordinal()] += nanos - childNanos[depth];
        if (depth > 0)
            depth--;
        if (depth > 0)
            childNanos[depth] += nanos;
    }

    public static void countNpc(int band, boolean asleep) {
        npcsThisTick++;
        kindsThisTick[asleep ? ASLEEP : band]++;
    }

    public static void countRefusedPath() {
        refusedThisTick++;
    }

    private static void roll(long nanos) {
        depth = 0;
        System.arraycopy(thisTick, 0, window[slot], 0, SYSTEMS);
        java.util.Arrays.fill(thisTick, 0);
        tickNanos[slot] = nanos;
        npcs[slot] = npcsThisTick;
        npcsThisTick = 0;
        System.arraycopy(kindsThisTick, 0, kinds[slot], 0, NPC_KINDS);
        java.util.Arrays.fill(kindsThisTick, 0);
        refused[slot] = refusedThisTick;
        refusedThisTick = 0;
        slot = (slot + 1) % WINDOW_TICKS;
        filled = Math.min(filled + 1, WINDOW_TICKS);
    }

    public static Report report() {
        int n = Math.max(filled, 1);
        double[] systemMs = new double[SYSTEMS];
        double[] npcKinds = new double[NPC_KINDS];
        long tickTotal = 0, npcTotal = 0, refusedTotal = 0;
        for (int i = 0; i < filled; i++) {
            for (int s = 0; s < SYSTEMS; s++)
                systemMs[s] += window[i][s];
            for (int k = 0; k < NPC_KINDS; k++)
                npcKinds[k] += kinds[i][k];
            tickTotal += tickNanos[i];
            npcTotal += npcs[i];
            refusedTotal += refused[i];
        }
        for (int s = 0; s < SYSTEMS; s++)
            systemMs[s] = systemMs[s] / n / 1_000_000.0;
        for (int k = 0; k < NPC_KINDS; k++)
            npcKinds[k] /= n;
        return new Report(filled, tickTotal / (double) n / 1_000_000.0, systemMs, npcTotal / (double) n, npcKinds, refusedTotal * 20.0 / n);
    }
}
