package net.sevenstars.middleearth.features.generation.chunkgen.profile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

// Time spent per world generation stage, structure and placed feature, summed over all worker threads
public final class GenProfile {
    public static volatile boolean on = false;
    public static volatile boolean shieldOff = false;
    private static final Map<String, LongAdder[]> TIMES = new ConcurrentHashMap<>();
    private static final ThreadLocal<long[]> STACK = ThreadLocal.withInitial(() -> new long[64]);
    private static final ThreadLocal<int[]> DEPTH = ThreadLocal.withInitial(() -> new int[1]);

    public static void push() {
        if (!on) return;
        int[] d = DEPTH.get();
        if (d[0] < 64) STACK.get()[d[0]] = System.nanoTime();
        d[0]++;
    }

    public static void pop(String key) {
        if (!on) return;
        int[] d = DEPTH.get();
        if (d[0] == 0) return;
        d[0]--;
        if (d[0] < 64) add(key, System.nanoTime() - STACK.get()[d[0]]);
    }

    public static void add(String key, long nanos) {
        LongAdder[] a = TIMES.computeIfAbsent(key, k -> new LongAdder[]{new LongAdder(), new LongAdder()});
        a[0].add(nanos);
        a[1].increment();
    }

    public static void reset() {
        TIMES.clear();
    }

    public static List<String> report(int chunks, int top) {
        List<Map.Entry<String, LongAdder[]>> rows = new ArrayList<>(TIMES.entrySet());
        rows.sort((a, b) -> Long.compare(b.getValue()[0].sum(), a.getValue()[0].sum()));
        List<String> out = new ArrayList<>();
        for (int i = 0; i < Math.min(top, rows.size()); i++) {
            long ns = rows.get(i).getValue()[0].sum();
            long n = rows.get(i).getValue()[1].sum();
            out.add(String.format("%9.1f ms total %7.3f ms/chunk %8d calls  %s", ns / 1e6, ns / 1e6 / Math.max(1, chunks), n, rows.get(i).getKey()));
        }
        return out;
    }
}
