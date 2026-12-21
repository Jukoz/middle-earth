package net.sevenstars.middleearth.features.generation.map;

import net.sevenstars.middleearth.MiddleEarth;

import java.util.concurrent.CountDownLatch;

/**
 * Runs the map preparation (MiddleEarthMapGeneration: unpacking or baking the map images, building the terrain, then
 * validating them) once per launch and tells everything that reads the map when it may. A dedicated server runs it
 * in mod init as before. The client starts it on its own thread once the game window exists, so the window stays
 * live: while a first-launch stage runs, MapPreparationScreen shows its progress in place of the title screen. Map
 * readers call awaitReady(), which blocks until the preparation is done and rethrows its failure.
 */
public final class MapPreparation {
    public static final String UNPACK = "unpack", BAKE = "bake", TERRAIN = "terrain";

    private static final CountDownLatch READY = new CountDownLatch(1);
    private static volatile Thread worker;
    private static volatile Throwable failure;
    private static boolean started;

    // the stage shown on the client; any stage at all means this is a first launch
    private static volatile String stage, detail;
    private static volatile int done, total;
    private static volatile long stageStart;

    private MapPreparation() {
    }

    /** prepares on this thread; a failure stops the launch */
    public static void run() {
        if (!claim()) {
            awaitReady();
            return;
        }
        prepare();
        if (failure != null) throw failure instanceof RuntimeException r ? r : new IllegalStateException(failure);
    }

    /** prepares on a background thread; a failure is kept for the screen and for awaitReady */
    public static void start() {
        if (!claim()) return;
        Thread t = new Thread(MapPreparation::prepare, "ME map preparation");
        t.setDaemon(true);
        t.start();
    }

    private static synchronized boolean claim() {
        if (started) return false;
        started = true;
        return true;
    }

    private static void prepare() {
        worker = Thread.currentThread();
        try {
            new MiddleEarthMapGeneration();
        } catch (Throwable t) {
            failure = t;
            MiddleEarth.LOGGER.logError("Couldn't prepare the map of Middle-earth", t instanceof Exception e ? e : new RuntimeException(t));
        } finally {
            worker = null;
            READY.countDown();
        }
    }

    public static boolean isReady() {
        return READY.getCount() == 0;
    }

    /** blocks until the map data is ready (starting the preparation if nothing has); rethrows a failed preparation */
    public static void awaitReady() {
        if (READY.getCount() != 0) {
            if (Thread.currentThread() == worker) return;
            start();
            try {
                READY.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("interrupted while waiting for the map of Middle-earth", e);
            }
        }
        if (failure != null) throw new IllegalStateException("the map of Middle-earth couldn't be prepared: " + failure, failure);
    }

    /** a first-launch stage's progress; total 0 means its length isn't known */
    public static void stage(String stage, String detail, int done, int total) {
        if (!stage.equals(MapPreparation.stage) || !java.util.Objects.equals(detail, MapPreparation.detail)) stageStart = System.nanoTime();
        MapPreparation.detail = detail;
        MapPreparation.done = done;
        MapPreparation.total = total;
        MapPreparation.stage = stage;
    }

    /** true while a first-launch stage runs, and after any failure */
    public static boolean needsScreen() {
        return failure != null || (stage != null && !isReady());
    }

    public static Throwable failure() {
        return failure;
    }

    public static String stage() {
        return stage;
    }

    public static String detail() {
        return detail;
    }

    public static int done() {
        return done;
    }

    public static int total() {
        return total;
    }

    /** seconds left in the current stage from its pace so far; -1 until there is a pace */
    public static long secondsLeft() {
        int d = done, t = total;
        long elapsed = System.nanoTime() - stageStart;
        if (t <= 0 || d <= 0 || elapsed < 2_000_000_000L) return -1;
        return elapsed * (t - d) / d / 1_000_000_000L;
    }
}
