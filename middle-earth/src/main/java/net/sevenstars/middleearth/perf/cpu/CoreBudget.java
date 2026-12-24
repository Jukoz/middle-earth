package net.sevenstars.middleearth.perf.cpu;

import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.perf.GenTraffic;
import net.sevenstars.middleearth.perf.PerfSettings;
import net.sevenstars.middleearth.perf.pregen.Pregen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.IntSupplier;

/**
 * One budget of worker cores for the whole game process: the client and, in singleplayer, the server inside it.
 * <p>
 * Each kind of background work is a consumer with a need class (urgent, catch-up, background, idle), a minimum, a
 * maximum and a demand it reports. Four times a second the budget works out how many permits each consumer should
 * have (see {@link Allocation}): urgent work first, then the rest class by class. Missed frames (from the frame
 * governor) and late server ticks raise a pressure that is taken from the lower classes first. Work left short for five
 * seconds moves up one class, so nothing waits forever.
 * <p>
 * cpuAllocator in performance.properties picks how far it goes:
 * <ul>
 * <li>watch (the default for now): it works out the permits and reports them, but nothing follows them;</li>
 * <li>on: the work follows them. World generation runs each distance class (near players, just ahead of them, far
 * away) on its own permits; chunk saves and cold packing wait at a {@link Gate} for theirs. On the client, section
 * meshing, the long view and the sky workers wait at gates of their own, unless the player sets Thread Allocation to
 * Manual, which keeps every client pool at its fixed size;</li>
 * <li>off: none of it runs.</li>
 * </ul>
 * Either way it reports through the F3 entry, the "/middle_earth perf threads" command, a JFR event and, with
 * -Dmiddleearth.cpuStats=true, a log line every 30 s.
 */
public final class CoreBudget {
    private static final int STEP_MS = 250;
    private static final int STEPS_PER_SECOND = 1000 / STEP_MS;
    private static final int AGE_STEPS = 5 * STEPS_PER_SECOND;
    private static final double LATE_TICK_MS = 45.0, EASY_TICK_MS = 35.0;
    private static final boolean STATS = Boolean.getBoolean("middleearth.cpuStats");
    private static final String[] CLASS_NAMES = {"urgent", "catch-up", "background", "idle"};

    public static final int CORES = Runtime.getRuntime().availableProcessors();
    private static final boolean CLIENT = FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;

    private static final List<Consumer> consumers = new CopyOnWriteArrayList<>();
    private static ScheduledExecutorService ticker;
    private static volatile boolean serverRunning, stopping;
    private static volatile double tickMs = -1;
    private static volatile long lastFrameReport;
    private static volatile boolean frameMiss, frameEasy;
    private static int framePressure, tickPressure, steps;
    private static volatile int budget = 1, pressure;
    private static String lastSummary = "";
    // world generation's counts, read once at the start of each step so busy and waiting come from one snapshot
    private static volatile int[] gen = new int[11];
    // the same size as the chunk saver pool (see ServerChunkLoadingManagerMixin)
    private static final int SAVER_THREADS = Math.max(2, Math.min(16, CORES / 2));

    /** Chunk saves and cold packing take a permit here before they start. */
    public static final Gate SAVES = new Gate(), PACKING = new Gate();
    /** The client pools: section meshing, the long view's far terrain builds and the sky workers. */
    public static final Gate MESH = new Gate(), LOD = new Gate(), SKY = new Gate();
    private static Consumer genNear, genAhead, genFar, saves, packing, mesh, lod, sky;
    /** The client's Thread Allocation option: false (Manual) keeps the client pools at their fixed sizes. */
    public static volatile boolean clientAuto = true;

    private CoreBudget() {
    }

    /** One kind of work the budget hands permits to. */
    public static final class Consumer {
        final String name;
        final int baseNeed, min;
        final IntSupplier max, busy, waiting;
        final boolean server;
        // when set and true, the consumer counts as urgent this step whatever its class (saves once they back up)
        java.util.function.BooleanSupplier urgentWhen;
        volatile int need, effectiveNeed, grant, lastBusy, lastWaiting, lastMax;
        int shortSteps, metSteps;

        Consumer(String name, int need, int min, IntSupplier max, IntSupplier busy, IntSupplier waiting, boolean server) {
            this.name = name;
            this.baseNeed = this.need = this.effectiveNeed = need;
            this.min = min;
            this.max = max;
            this.busy = busy;
            this.waiting = waiting;
            this.server = server;
        }
    }

    public static boolean enabled() {
        return !"off".equalsIgnoreCase(PerfSettings.get("cpuAllocator", "watch"));
    }

    /** True when the server's work follows the permits (cpuAllocator=on), not just reports them. */
    public static boolean controlling() {
        return "on".equalsIgnoreCase(PerfSettings.get("cpuAllocator", "watch"));
    }

    /** From onInitialize: registers the consumers for this side and starts the four-a-second step. */
    public static void register() {
        if (!enabled()) return;
        if (CLIENT) {
            mesh = add(gated("mesh", Allocation.URGENT, 1, MESH, new ThreadSampler("ME Section Builder")));
            // client lighting is one thread that keeps up on its own: watched, not gated
            add(sampled("light", Allocation.CATCH_UP, new ThreadSampler("ME Client Light"), false));
            lod = add(gated("lod", Allocation.BACKGROUND, 0, LOD, new ThreadSampler("ME long view")));
            sky = add(gated("sky", Allocation.BACKGROUND, 0, SKY, new ThreadSampler("ME airflow", "ME cloud map", "ME skyline")));
        }
        // world generation by distance from the nearest player: near is urgent, the ring ahead is background, and
        // anything further (pre-generation among it) is idle work
        genNear = add(new Consumer("gen near", Allocation.URGENT, 1, GenTraffic::maxLanes,
                () -> gen[5 + GenTraffic.NEAR], () -> gen[8 + GenTraffic.NEAR], true));
        genAhead = add(new Consumer("gen ahead", Allocation.BACKGROUND, 0, GenTraffic::maxLanes,
                () -> gen[5 + GenTraffic.AHEAD], () -> gen[8 + GenTraffic.AHEAD], true));
        genFar = add(new Consumer("gen far", Allocation.IDLE, 0, GenTraffic::maxLanes,
                () -> gen[5 + GenTraffic.FAR], () -> gen[8 + GenTraffic.FAR], true));
        // saves always keep one permit, and once three quarters of the save limit is queued they count as urgent
        saves = add(new Consumer("saves", Allocation.CATCH_UP, 1, () -> SAVER_THREADS, SAVES::running,
                () -> Math.max(0, gen[3] - SAVES.running()), true));
        saves.urgentWhen = () -> gen[4] > 0 && gen[3] > gen[4] * 3 / 4;
        packing = add(new Consumer("packing", Allocation.IDLE, 0, () -> 1, PACKING::running, PACKING::waiting, true));

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            stopping = false;
            serverRunning = true;
        });
        // saves while shutting down are never held back
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            stopping = true;
            apply(false);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            serverRunning = false;
            tickMs = -1;
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 10 == 0) tickMs = server.getAverageNanosPerTick() / 1_000_000.0;
        });

        ticker = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "ME core budget");
            t.setDaemon(true);
            return t;
        });
        ticker.scheduleAtFixedRate(CoreBudget::stepSafely, STEP_MS, STEP_MS, TimeUnit.MILLISECONDS);
    }

    private static Consumer add(Consumer c) {
        consumers.add(c);
        return c;
    }

    // a pool seen only through its threads: busy is the number running, and a pool with every thread busy is
    // counted as wanting one more
    private static Consumer sampled(String name, int need, ThreadSampler threads, boolean server) {
        return new Consumer(name, need, 0, threads::threads, threads::busy,
                () -> threads.threads() > 0 && threads.busy() >= threads.threads() ? 1 : 0, server);
    }

    // a client pool held to a gate: its maximum is its thread count, and what it uses and waits for comes from the gate
    // (or, for a pool not wrapped yet, from its threads)
    private static Consumer gated(String name, int need, int min, Gate gate, ThreadSampler threads) {
        return new Consumer(name, need, min, () -> Math.max(1, threads.threads()),
                () -> Math.max(gate.running(), threads.busy()),
                () -> gate.waiting() > 0 ? gate.waiting() : threads.threads() > 0 && threads.busy() >= threads.threads() ? 1 : 0, false);
    }

    /**
     * The section builder pool held to the mesh permits. Only CompletableFuture jobs (section builds, the visible-section
     * graph) wait: the builder's own one-at-a-time dispatch queue runs on the same pool and must never queue behind builds.
     * With the game's development flag set or a Tracy profiler attached, NameableExecutor.named wraps each job and hides
     * the marker, so meshing runs ungated in those runs.
     */
    public static java.util.concurrent.ExecutorService meshPool(java.util.concurrent.ExecutorService pool) {
        return MESH.wrap(pool, task -> task instanceof java.util.concurrent.CompletableFuture.AsynchronousCompletionTask);
    }

    /** True when the client's pools follow the permits: cpuAllocator=on and Thread Allocation on Auto. */
    public static boolean clientControlling() {
        return CLIENT && clientAuto && controlling();
    }

    /**
     * From the frame governor, once a second: whether the last second missed the frame-time line, and whether it was
     * comfortably inside it.
     */
    public static void reportFrame(boolean miss, boolean easy) {
        frameMiss = miss;
        frameEasy = easy;
        lastFrameReport = System.nanoTime();
    }

    private static void stepSafely() {
        try {
            step();
        } catch (Throwable t) {
            MiddleEarth.LOGGER.logError("Core budget step failed: " + t);
        }
    }

    private static synchronized void step() {
        steps++;
        boolean server = serverRunning;
        budget = Allocation.budget(CORES, CLIENT, server, PerfSettings.number("cpuReserve", -1));

        if (steps % STEPS_PER_SECOND == 0) {
            // frame reports stop in menus and on dedicated servers: then frame pressure just eases off
            boolean fresh = System.nanoTime() - lastFrameReport < 3_000_000_000L;
            if (fresh && frameMiss) framePressure = Math.min(budget, framePressure + 1);
            else if (!fresh || frameEasy) framePressure = Math.max(0, framePressure - 1);
            double t = tickMs;
            if (server && t > LATE_TICK_MS) tickPressure = Math.min(budget, tickPressure + 1);
            else if (!server || t < EASY_TICK_MS) tickPressure = Math.max(0, tickPressure - 1);
        }
        pressure = Math.max(framePressure, tickPressure);
        if (server) gen = GenTraffic.totals();

        List<Consumer> active = new ArrayList<>();
        for (Consumer c : consumers) if (!c.server || server) active.add(c);
        int n = active.size();
        int[] need = new int[n], min = new int[n], max = new int[n], demand = new int[n];
        for (int i = 0; i < n; i++) {
            Consumer c = active.get(i);
            c.lastBusy = c.busy.getAsInt();
            c.lastWaiting = c.waiting.getAsInt();
            c.lastMax = Math.max(0, c.max.getAsInt());
            c.effectiveNeed = c.urgentWhen != null && c.urgentWhen.getAsBoolean() ? Allocation.URGENT : c.need;
            need[i] = c.effectiveNeed;
            min[i] = c.lastMax == 0 ? 0 : c.min;
            max[i] = c.lastMax;
            demand[i] = c.lastBusy + c.lastWaiting;
        }
        int[] grant = Allocation.allocate(budget, pressure, need, min, max, demand);
        for (int i = 0; i < n; i++) {
            Consumer c = active.get(i);
            c.grant = grant[i];
            age(c, grant[i] < Math.min(demand[i], max[i]) && c.lastWaiting > 0);
        }
        for (Consumer c : consumers) if (c.server && !server) c.grant = 0;
        apply(server && !stopping && controlling());
        applyClient(clientControlling());

        String summary = summary(active);
        if (!summary.equals(lastSummary)) {
            lastSummary = summary;
            CoreBudgetEvent event = new CoreBudgetEvent();
            if (event.isEnabled()) {
                event.budget = budget;
                event.pressure = pressure;
                event.grants = summary;
                event.commit();
            }
        }
        if (STATS && steps % (30 * STEPS_PER_SECOND) == 0) MiddleEarth.LOGGER.logInfoMsg("[cpuStats] " + String.join("; ", describe()));
    }

    // hands the server consumers' permits to the pools they govern, or lifts every limit while only watching
    private static void apply(boolean control) {
        if (control) {
            GenTraffic.permits(new int[]{genNear.grant, genAhead.grant, genFar.grant});
            // saves never stop entirely: on a 2-core machine the whole budget can go to world generation
            SAVES.limit(Math.max(1, saves.grant));
            PACKING.limit(packing.grant);
        } else {
            GenTraffic.permits(null);
            SAVES.limit(Integer.MAX_VALUE);
            PACKING.limit(Integer.MAX_VALUE);
        }
    }

    // every client pool keeps at least one permit, so far terrain, clouds and the skyline only ever slow down
    private static void applyClient(boolean control) {
        if (!CLIENT) return;
        MESH.limit(control ? Math.max(1, mesh.grant) : Integer.MAX_VALUE);
        LOD.limit(control ? Math.max(1, lod.grant) : Integer.MAX_VALUE);
        SKY.limit(control ? Math.max(1, sky.grant) : Integer.MAX_VALUE);
    }

    // left short with work waiting for five seconds: up one class (never into urgent); satisfied for five: back down
    private static void age(Consumer c, boolean shortNow) {
        if (shortNow) {
            c.metSteps = 0;
            if (++c.shortSteps >= AGE_STEPS && c.need > Allocation.CATCH_UP) {
                c.need--;
                c.shortSteps = 0;
            }
        } else {
            c.shortSteps = 0;
            if (c.need != c.baseNeed && ++c.metSteps >= AGE_STEPS) {
                c.need++;
                c.metSteps = 0;
            }
        }
    }

    private static String summary(List<Consumer> active) {
        StringBuilder s = new StringBuilder();
        for (Consumer c : active) {
            if (s.length() > 0) s.append(", ");
            s.append(c.name).append(' ').append(c.grant);
        }
        return s.toString();
    }

    private static String mode(boolean server) {
        if (!controlling()) return "watching only";
        if (!CLIENT) return "following";
        String client = clientAuto ? "client follows" : "client manual";
        return server ? "server and " + client : client;
    }

    /** Permits currently held back because frames are missing or ticks are late; 0 while the budget is off. */
    public static int pressure() {
        return pressure;
    }

    /** For the F3 entry and the command: the budget, health and each consumer's permits against what it is using. */
    public static List<String> describe() {
        List<String> out = new ArrayList<>();
        if (ticker == null) {
            out.add("CPU budget: off");
            return out;
        }
        boolean server = serverRunning;
        int granted = 0;
        for (Consumer c : consumers) if (!c.server || server) granted += c.grant;
        double t = tickMs;
        out.add(String.format(Locale.ROOT, "CPU %d/%d cores (%s): pressure %d%s%s", granted, budget,
                mode(server), pressure,
                framePressure > 0 ? ", frames missing" : "", t > LATE_TICK_MS ? ", ticks late" : ""));
        StringBuilder line = new StringBuilder();
        for (Consumer c : consumers) {
            if (c.server && !server) continue;
            if (line.length() > 60) {
                out.add(line.toString());
                line.setLength(0);
            }
            if (line.length() > 0) line.append("  ");
            line.append(String.format(Locale.ROOT, "%s %d (using %d/%d%s, %s)", c.name, c.grant, c.lastBusy, c.lastMax,
                    c.lastWaiting > 0 ? ", +" + c.lastWaiting + " waiting" : "", CLASS_NAMES[c.effectiveNeed]));
        }
        if (line.length() > 0) out.add(line.toString());
        if (server && Pregen.running()) out.add("Pre-generation runs as gen far");
        return out;
    }
}
