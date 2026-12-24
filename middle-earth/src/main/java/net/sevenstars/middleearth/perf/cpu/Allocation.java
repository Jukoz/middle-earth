package net.sevenstars.middleearth.perf.cpu;

/**
 * The core budget's arithmetic, kept free of game state so it can be tested on its own.
 * <p>
 * Given a budget of worker cores and, for each consumer, its need class, minimum, maximum and current demand, it
 * hands out permits:
 * <ol>
 * <li>every consumer gets its minimum (capped by its maximum), while the budget lasts;</li>
 * <li>urgent consumers get their demand from the full budget; if that still leaves urgent work waiting, one extra
 * permit may be borrowed above the budget;</li>
 * <li>pressure (from missed frames or late ticks) is taken off what remains, so it is the lower classes that lose
 * permits first;</li>
 * <li>what remains goes class by class (catch-up, background, idle), one permit at a time to the consumer with the
 * most unmet demand in that class.</li>
 * </ol>
 */
public final class Allocation {
    public static final int URGENT = 0, CATCH_UP = 1, BACKGROUND = 2, IDLE = 3, CLASSES = 4;

    private Allocation() {
    }

    /**
     * @param budget   worker cores to hand out (at least 1)
     * @param pressure permits held back from the non-urgent classes because frames or ticks are struggling (0 or more)
     * @param need     each consumer's class after aging (URGENT..IDLE)
     * @param min      each consumer's minimum
     * @param max      each consumer's maximum
     * @param demand   each consumer's demand right now: busy plus waiting work, in threads
     * @return the permits for each consumer
     */
    public static int[] allocate(int budget, int pressure, int[] need, int[] min, int[] max, int[] demand) {
        int n = need.length;
        int[] grant = new int[n];
        int left = Math.max(1, budget);

        for (int i = 0; i < n && left > 0; i++) {
            int g = Math.min(Math.min(min[i], max[i]), left);
            grant[i] = g;
            left -= g;
        }

        left = fill(URGENT, left, need, max, demand, grant);
        boolean urgentShort = false;
        for (int i = 0; i < n; i++) if (need[i] == URGENT && grant[i] < Math.min(demand[i], max[i])) urgentShort = true;
        if (left == 0 && urgentShort) fill(URGENT, 1, need, max, demand, grant);

        left = Math.max(0, left - Math.max(0, pressure));
        for (int c = CATCH_UP; c < CLASSES && left > 0; c++) left = fill(c, left, need, max, demand, grant);
        return grant;
    }

    // hands permits to one class, one at a time to whoever is furthest below their demand; returns what is left
    private static int fill(int cls, int left, int[] need, int[] max, int[] demand, int[] grant) {
        while (left > 0) {
            int best = -1, bestGap = 0;
            for (int i = 0; i < need.length; i++) {
                if (need[i] != cls) continue;
                int gap = Math.min(demand[i], max[i]) - grant[i];
                if (gap > bestGap) {
                    best = i;
                    bestGap = gap;
                }
            }
            if (best < 0) break;
            grant[best]++;
            left--;
        }
        return left;
    }

    /** The worker cores left once the threads that must never wait have theirs. */
    public static int budget(int cores, boolean client, boolean server, int reserveOverride) {
        int reserve = reserveOverride >= 0 ? reserveOverride
                : (client ? 1 : 0) + (server ? 1 : 0) + (cores >= 8 ? 1 : 0);
        return Math.max(1, cores - reserve);
    }
}
