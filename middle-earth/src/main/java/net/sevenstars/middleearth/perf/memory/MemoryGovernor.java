package net.sevenstars.middleearth.perf.memory;

import com.sun.management.HotSpotDiagnosticMXBean;
import com.sun.management.VMOption;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.perf.GenTraffic;
import net.sevenstars.middleearth.perf.PerfSettings;
import net.sevenstars.middleearth.perf.cpu.CoreBudget;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryUsage;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Lets the Java heap follow what the game needs under its fixed ceiling (-Xmx), and hand the rest back to the system.
 * <p>
 * Once a second it decides whether the game is calm or under load. Load is any of: frames missing, world generation
 * running or queued, server ticks running late, pressure in the core budget, memory reported tight, or the live heap
 * growing fast. Ten seconds without any of them is calm.
 * <ul>
 * <li>With G1 (the default collector), calm lowers the spare heap kept after a collection (MaxHeapFreeRatio and
 * MinHeapFreeRatio) and turns on G1's periodic background collection, so unused heap is returned within a minute.
 * Load puts the launcher's values straight back, so the heap grows freely and nothing is handed back mid-ride.</li>
 * <li>With ZGC, calm sets the soft heap target (SoftMaxHeapSize); load lifts it back to the ceiling. ZGC returns idle
 * memory itself.</li>
 * </ul>
 * Calm never asks for less than the live heap plus a margin of max(512 MB, 25%), within G1's default 70% spare, so
 * the next burst has room. It never forces a full collection and never changes the ceiling or the collector. These
 * are the JVM's manageable flags, set through the HotSpot diagnostic bean; if the JVM refuses one it puts back what it
 * changed and stops ("not supported").
 * <p>
 * Adaptive is the default. The client's Memory option (Advanced, Engine) or memory=fixed in performance.properties on
 * a dedicated server leave the launcher's values alone.
 */
public final class MemoryGovernor {
    private static final long MB = 1L << 20;
    private static final double GB = 1L << 30;
    private static final long MIN_MARGIN = 512 * MB;
    private static final int CALM_AFTER_SECONDS = 10;
    private static final long PERIODIC_GC_MS = 15_000;
    private static final double LATE_TICK_MS = 45.0;
    private static final boolean CLIENT = FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;

    private enum Collector { G1, Z, OTHER }

    /** The Memory option: false (Fixed) leaves the launcher's settings exactly as they were. */
    public static volatile boolean adaptive = true;

    private static final Policy POLICY = new Policy();
    private static ScheduledExecutorService ticker;
    private static HotSpotDiagnosticMXBean bean;
    private static Collector collector = Collector.OTHER;
    private static volatile boolean supported;
    private static volatile boolean frameMiss;
    private static volatile long frameReportAt;
    private static volatile MinecraftServer server;
    private static String launcherMin, launcherMax, launcherPeriodic, launcherSoftMax;
    private static long ceiling;
    private static boolean changed, lastAdaptive;
    // the live heap: the lowest heap use in each of the last two 5-second windows
    private static long windowLow = Long.MAX_VALUE, liveNow, livePrevious;
    private static int windowSeconds;
    private static volatile String state = "starting";
    private static boolean periodicOn;
    private static long appliedSoftMax = -1;

    private MemoryGovernor() {
    }

    /**
     * The calm-or-load decision and the headroom arithmetic, apart from the JVM so they can be checked on their own.
     * One step a second: load ends calm at once; calm needs ten quiet seconds in a row.
     */
    public static final class Policy {
        private int quietSeconds;
        private boolean calm;

        /** One second's reading; true while calm. */
        public boolean step(boolean load) {
            if (load) {
                quietSeconds = 0;
                calm = false;
            } else if (++quietSeconds >= CALM_AFTER_SECONDS) {
                calm = true;
            }
            return calm;
        }

        public boolean calm() {
            return calm;
        }

        public void reset() {
            quietSeconds = 0;
            calm = false;
        }

        /** The heap always kept above the live set: 25% of it, and never under 512 MB. */
        public static long margin(long live) {
            return Math.max(MIN_MARGIN, live / 4);
        }

        /** The least heap calm may leave: live plus the margin, within the ceiling. */
        public static long floor(long live, long ceiling) {
            return Math.min(ceiling, Math.max(0, live) + margin(live));
        }

        /**
         * The MaxHeapFreeRatio that keeps at least the floor. After a collection G1 shrinks the heap to no less than
         * live / (1 - ratio / 100); solving that for the floor gives ratio = 100 * (floor - live) / floor, rounded up.
         * Kept between 10 and the default 70.
         */
        public static int maxFreeRatio(long live, long ceiling) {
            long f = floor(live, ceiling);
            if (live <= 0 || f <= live) return 70;
            int r = (int) Math.ceil(100.0 * (f - live) / f);
            return Math.max(10, Math.min(70, r));
        }

        /** MinHeapFreeRatio to pair with it: half, never above the default 40. */
        public static int minFreeRatio(int maxRatio) {
            return Math.max(0, Math.min(40, maxRatio / 2));
        }
    }

    /** From onInitialize: reads the launcher's values and starts the once-a-second step. */
    public static void register() {
        if (!CLIENT) adaptive = !"fixed".equalsIgnoreCase(PerfSettings.get("memory", "adaptive"));
        ServerLifecycleEvents.SERVER_STARTED.register(s -> server = s);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> server = null);
        try {
            bean = ManagementFactory.getPlatformMXBean(HotSpotDiagnosticMXBean.class);
            for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
                if (gc.getName().startsWith("G1")) collector = Collector.G1;
                else if (gc.getName().startsWith("ZGC")) collector = Collector.Z;
            }
            ceiling = Runtime.getRuntime().maxMemory();
            if (collector == Collector.G1) {
                launcherMin = writable("MinHeapFreeRatio");
                launcherMax = writable("MaxHeapFreeRatio");
                launcherPeriodic = writable("G1PeriodicGCInterval");
                supported = launcherMin != null && launcherMax != null && launcherPeriodic != null;
            } else if (collector == Collector.Z) {
                launcherSoftMax = writable("SoftMaxHeapSize");
                supported = launcherSoftMax != null;
            }
        } catch (RuntimeException | LinkageError e) {
            supported = false;
        }
        if (!supported) {
            state = "not supported";
            return;
        }
        ticker = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "ME memory");
            t.setDaemon(true);
            return t;
        });
        ticker.scheduleAtFixedRate(MemoryGovernor::stepSafely, 1, 1, TimeUnit.SECONDS);
    }

    /** From the frame governor once a second while playing: whether frames are missing the target. */
    public static void reportFrame(boolean miss) {
        frameMiss = miss;
        frameReportAt = System.nanoTime();
    }

    /** True when the launcher set the starting heap (-Xms) to the ceiling, which keeps the heap from ever shrinking. */
    public static boolean launcherPinsHeap() {
        try {
            HotSpotDiagnosticMXBean b = ManagementFactory.getPlatformMXBean(HotSpotDiagnosticMXBean.class);
            return Long.parseLong(b.getVMOption("MinHeapSize").getValue()) >= Long.parseLong(b.getVMOption("MaxHeapSize").getValue());
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    /** For the F3 entry and the threads command: heap in use, held from the system, the ceiling and the mode. */
    public static String describe() {
        MemoryUsage heap = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
        String mode = !supported ? "not supported" : !adaptive ? "fixed" : "adaptive, " + state;
        return String.format(Locale.ROOT, "Memory %.1f GB used, %.1f GB held, ceiling %.1f GB (%s)",
                heap.getUsed() / GB, heap.getCommitted() / GB, Runtime.getRuntime().maxMemory() / GB, mode);
    }

    private static String writable(String flag) {
        VMOption o = bean.getVMOption(flag);
        return o.isWriteable() ? o.getValue() : null;
    }

    private static void stepSafely() {
        try {
            step();
        } catch (RuntimeException e) {
            // a flag the JVM refused after all: put back what was changed and stop for this session
            MiddleEarth.LOGGER.logError("Adaptive memory stopped: the JVM refused a setting (" + e + ")");
            try {
                restore();
            } catch (RuntimeException ignored) {
                // nothing more can be done; the launcher's values were the ones refused
            }
            supported = false;
            state = "not supported";
            ticker.shutdown();
        }
    }

    private static synchronized void step() {
        boolean grew = sampleLive();
        boolean on = adaptive;
        if (on != lastAdaptive) {
            lastAdaptive = on;
            POLICY.reset();
            if (!on) restore();
        }
        if (!on) {
            state = "fixed";
            return;
        }
        boolean wasCalm = POLICY.calm();
        boolean calm = POLICY.step(grew || underLoad());
        if (calm) squeeze(Math.max(liveNow, livePrevious));
        else if (wasCalm) restore();
        state = calm ? "calm" : "under load";
        if (calm != wasCalm) record(calm);
    }

    // the lowest heap use over a 5-second window approximates what survives a collection; true when it jumped
    private static boolean sampleLive() {
        long used = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage().getUsed();
        windowLow = Math.min(windowLow, used);
        if (++windowSeconds < 5) return false;
        livePrevious = liveNow;
        liveNow = windowLow;
        windowLow = Long.MAX_VALUE;
        windowSeconds = 0;
        return livePrevious > 0 && liveNow > livePrevious + Math.max(256 * MB, livePrevious / 10);
    }

    private static boolean underLoad() {
        if (CLIENT && frameMiss && System.nanoTime() - frameReportAt < 3_000_000_000L) return true;
        MinecraftServer s = server;
        // a paused singleplayer world stops ticking, so tick times, the generation queue and the core budget's tick
        // pressure keep their last values: none of them means load
        if (s != null && s.isPaused()) return false;
        if (CoreBudget.pressure() > 0 || GenTraffic.memoryTight()) return true;
        if (s == null) return false;
        int[] gen = GenTraffic.totals();
        if (gen[0] + gen[1] > 0) return true;
        return s.getAverageNanosPerTick() / 1_000_000.0 > LATE_TICK_MS;
    }

    private static void squeeze(long live) {
        if (live <= 0) return;
        // marked first, so a set the JVM refuses halfway still gets put back
        changed = true;
        if (collector == Collector.G1) {
            int max = Policy.maxFreeRatio(live, ceiling);
            setRatios(Policy.minFreeRatio(max), max);
            if (!periodicOn) {
                bean.setVMOption("G1PeriodicGCInterval", Long.toString(PERIODIC_GC_MS));
                periodicOn = true;
            }
        } else {
            long target = Policy.floor(live, ceiling) / MB * MB;
            if (appliedSoftMax < 0 || Math.abs(target - appliedSoftMax) > 64 * MB) {
                bean.setVMOption("SoftMaxHeapSize", Long.toString(target));
                appliedSoftMax = target;
            }
        }
    }

    // the JVM refuses a Min above the current Max or a Max below the current Min, so the order follows the direction;
    // the current values are read back from the JVM, so a set refused halfway can't leave the order guessing
    private static void setRatios(int min, int max) {
        int currentMin = Integer.parseInt(bean.getVMOption("MinHeapFreeRatio").getValue());
        int currentMax = Integer.parseInt(bean.getVMOption("MaxHeapFreeRatio").getValue());
        if (min == currentMin && max == currentMax) return;
        if (min > currentMax) {
            if (max != currentMax) bean.setVMOption("MaxHeapFreeRatio", Integer.toString(max));
            if (min != currentMin) bean.setVMOption("MinHeapFreeRatio", Integer.toString(min));
        } else {
            if (min != currentMin) bean.setVMOption("MinHeapFreeRatio", Integer.toString(min));
            if (max != currentMax) bean.setVMOption("MaxHeapFreeRatio", Integer.toString(max));
        }
    }

    private static void restore() {
        if (!changed) return;
        if (collector == Collector.G1) {
            bean.setVMOption("G1PeriodicGCInterval", launcherPeriodic);
            periodicOn = false;
            setRatios(Integer.parseInt(launcherMin), Integer.parseInt(launcherMax));
        } else {
            bean.setVMOption("SoftMaxHeapSize", launcherSoftMax);
        }
        appliedSoftMax = -1;
        changed = false;
    }

    private static void record(boolean calm) {
        MemoryGovernorEvent e = new MemoryGovernorEvent();
        if (!e.isEnabled()) return;
        MemoryUsage heap = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
        long live = Math.max(liveNow, livePrevious);
        e.calm = calm;
        e.live = live;
        e.held = heap.getCommitted();
        e.floor = calm ? Policy.floor(live, ceiling) : ceiling;
        e.commit();
    }
}
