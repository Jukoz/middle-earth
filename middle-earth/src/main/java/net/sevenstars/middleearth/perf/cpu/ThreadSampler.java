package net.sevenstars.middleearth.perf.cpu;

import java.util.ArrayList;
import java.util.List;

/**
 * Watches a pool from outside, through its threads' names: how many threads it has and how many are running right
 * now (a pool thread waiting for work is parked, not running). The thread list is refreshed every five seconds; a
 * read in between only asks each known thread its state.
 */
final class ThreadSampler {
    private static final long REFRESH_NS = 5_000_000_000L;

    private final String[] prefixes;
    private volatile Thread[] threads = new Thread[0];
    private long refreshedAt;

    ThreadSampler(String... prefixes) {
        this.prefixes = prefixes;
    }

    int threads() {
        refresh();
        return threads.length;
    }

    int busy() {
        refresh();
        int n = 0;
        for (Thread t : threads) if (t.getState() == Thread.State.RUNNABLE) n++;
        return n;
    }

    private synchronized void refresh() {
        long now = System.nanoTime();
        if (refreshedAt != 0 && now - refreshedAt < REFRESH_NS) return;
        refreshedAt = now;
        ThreadGroup root = Thread.currentThread().getThreadGroup();
        while (root.getParent() != null) root = root.getParent();
        Thread[] all = new Thread[root.activeCount() + 32];
        int count = root.enumerate(all, true);
        List<Thread> mine = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String name = all[i].getName();
            for (String prefix : prefixes) {
                if (name.startsWith(prefix)) {
                    mine.add(all[i]);
                    break;
                }
            }
        }
        threads = mine.toArray(new Thread[0]);
    }
}
