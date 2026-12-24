package net.sevenstars.middleearth.client.settings;

import net.sevenstars.middleearth.client.render.FrameContext;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.toast.SystemToast;
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.Arrays;

/**
 * Target FPS: once a second it looks at the slowest 1% of the last three seconds of frames. On a miss it steps one
 * rung down a ladder of the least-noticed levers; after ten seconds of clear headroom it steps back up. It never goes
 * below the preset's floor. It also runs hardware auto-detect on the first frame, checks an Auto preset against real
 * frame times during the first five minutes of play, and shows the one-time garbage-collector notice.
 */
@Environment(EnvType.CLIENT)
public final class FrameGovernor {
    private static final Logger LOGGER = LoggerFactory.getLogger("middle-earth/settings");
    private static final MeOptions.Lever[] LADDER = {
            MeOptions.FAR_DETAIL, MeOptions.REGION_EFFECTS, MeOptions.AMBIENT_PARTICLES, MeOptions.LIGHT_SHADOWS, MeOptions.SHADOWS, MeOptions.CLOUDS, MeOptions.FAR_DISTANCE,
            MeOptions.FAR_DETAIL, MeOptions.REGION_EFFECTS, MeOptions.AMBIENT_PARTICLES, MeOptions.LIGHT_SHADOWS, MeOptions.SHADOWS, MeOptions.CLOUDS, MeOptions.FAR_DISTANCE,
            MeOptions.PRECIPITATION, MeOptions.LEAF_FAR_RING, MeOptions.FAR_DISTANCE, MeOptions.CLOUDS, MeOptions.FAR_DISTANCE};
    private static final long WINDOW = 3_000_000_000L;
    private static final int CAP = 4096;
    private static final int AUTO_CHECK = 300;

    private static final FrameEvent EVENT = new FrameEvent(); // only asked whether recording is on
    private static final long[] frameAt = new long[CAP];
    private static final long[] frameNs = new long[CAP];
    private static final long[] sorted = new long[CAP];
    private static int head, count;
    private static long last, nextEval, lastChange, lastDown, settleUntil;
    private static int step, missSeconds, goodSeconds, maxedSeconds, easySeconds;
    private static long gcCount = -1, gcTime;
    private static boolean hudSynced;
    private static int gcMinute;

    private FrameGovernor() {
    }

    /** Called at the start of every frame on the render thread. */
    public static void onFrame() {
        long now = System.nanoTime();
        MinecraftClient client = MinecraftClient.getInstance();
        if (MeOptions.detectedTier < 0 || MeOptions.detectVersion < HardwareProfile.VERSION) detect(client);
        HardwarePopupScreen.maybeShow(client);
        if (!hudSynced) {
            PassTimerHud.sync();
            hudSynced = true;
        }
        boolean playing = client.world != null && client.currentScreen == null && !client.isPaused() && client.isWindowFocused();
        if (!playing) {
            settleUntil = now + 2_000_000_000L; // loading and menus don't count, nor the first moments back
            last = 0;
            return;
        }
        if (last != 0 && now >= settleUntil) {
            frameAt[head] = now;
            frameNs[head] = now - last;
            if (EVENT.isEnabled()) {
                FrameEvent e = new FrameEvent();
                e.frameNs = now - last;
                e.target = targetFps();
                e.step = step;
                FrameContext.fill(e, client, now);
                e.commit();
            }
            head = (head + 1) % CAP;
            count = Math.min(count + 1, CAP);
        }
        last = now;
        if (now >= nextEval && now >= settleUntil) {
            nextEval = now + 1_000_000_000L;
            evaluate(client, now);
        }
    }

    /** How many levels the governor currently takes off this lever. */
    public static int reductionFor(MeOptions.Lever lever) {
        int cut = 0;
        for (int i = 0; i < step; i++) if (LADDER[i] == lever) cut++;
        return cut;
    }

    /** The frame rate being aimed for, after the FPS cap and vsync; 0 when Target FPS is off. */
    public static int targetFps() {
        return targetFpsFor(MeOptions.TARGET_FPS.getValue());
    }

    /** The frame rate a Target FPS choice really aims for: never above vanilla's Max Framerate, nor the monitor with VSync. */
    public static int targetFpsFor(int choice) {
        int t = MeOptions.TARGETS[choice];
        if (t == 0) return 0;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.options == null) return t < 0 ? 60 : t;
        int refresh = refreshRate();
        if (t < 0) t = refresh;
        int cap = client.options.getMaxFps().getValue();
        if (cap < 260) t = Math.min(t, cap);
        if (client.options.getEnableVsync().getValue()) t = Math.min(t, refresh);
        return t;
    }

    public static int refreshRate() {
        MinecraftClient client = MinecraftClient.getInstance();
        return client == null || client.getWindow() == null ? 60 : Math.max(30, client.getWindow().getRefreshRate());
    }

    public static int step() {
        return step;
    }

    public static void reset() {
        step = 0;
        missSeconds = 0;
        goodSeconds = 0;
        count = 0;
    }

    /** Re-runs auto-detect (the Advanced page's button). */
    public static void redetect() {
        MeOptions.detectVersion = 0;
        detect(MinecraftClient.getInstance());
    }

    private static void detect(MinecraftClient client) {
        int tier;
        try {
            tier = HardwareProfile.detect();
        } catch (RuntimeException e) {
            // an odd driver must not stop the game: Low until the frame-time check moves it
            LOGGER.warn("Hardware auto-detect failed; assuming the Low tier", e);
            tier = 1;
        }
        LOGGER.info("Hardware: {} ({} MB video), {} threads, {} MB memory, {} MB heap -> tier {} (gpu {}, cpu {}, memory {})",
                HardwareProfile.gpu, HardwareProfile.vramMb, HardwareProfile.threads, HardwareProfile.ramMb, HardwareProfile.heapMb,
                tier, HardwareProfile.gpuTier, HardwareProfile.cpuTier, HardwareProfile.memTier);
        MeOptions.detectedTier = tier;
        MeOptions.detectVersion = HardwareProfile.VERSION;
        MeOptions.autoCheckSeconds = 0;
        MeOptions.tierChanged();
        client.options.write();
    }

    private static void evaluate(MinecraftClient client, long now) {
        checkGc(client);
        int target = targetFps();
        long p99 = slowestPercentile(now);
        if (p99 <= 0) return;
        double avgFps = averageFps(now);
        // health for the core budget, against the same kind of line: 90% of the target (at most 60), or 30 fps with none
        double healthLine = target > 0 ? Math.min(target * 0.9, 60) : 30;
        long healthBudget = (long) (1e9 / healthLine);
        boolean healthMiss = avgFps < healthLine || p99 > healthBudget * 2;
        net.sevenstars.middleearth.perf.cpu.CoreBudget.reportFrame(healthMiss, avgFps >= healthLine * 1.25 && p99 < healthBudget * 3 / 2);
        net.sevenstars.middleearth.perf.memory.MemoryGovernor.reportFrame(healthMiss);
        CoreBudgetHud.ensure(client);
        MemoryHud.ensure(client);
        if (target > 0) {
            // quality only drops below 60 fps whatever the target (below 90% of a lower target), and only on a sustained
            // miss: three seconds in a row with the average under that line, or with the slowest 1% at half of it
            double line = Math.min(target * 0.9, 60);
            long budget = (long) (1e9 / line);
            boolean miss = avgFps < line || p99 > budget * 2;
            if (miss) {
                goodSeconds = 0;
                if (++missSeconds >= 3 && now - lastChange > 3_000_000_000L && stepDown()) {
                    lastChange = lastDown = now;
                    missSeconds = 0;
                }
            } else if (avgFps >= line * 1.25 && p99 < budget * 3 / 2) {
                missSeconds = 0;
                // a step back up waits 30 s right after a step down, so a level that just missed doesn't flicker
                if (++goodSeconds >= (now - lastDown < 60_000_000_000L ? 30 : 10) && step > 0) {
                    stepUp();
                    goodSeconds = 0;
                    lastChange = now;
                }
            } else {
                missSeconds = 0;
                goodSeconds = 0;
            }
        }
        if (target > 0) autoCheck(client, p99, target);
    }

    private static boolean stepDown() {
        while (step < LADDER.length) {
            MeOptions.Lever lever = LADDER[step];
            int before = lever.effective();
            step++;
            if (lever.effective() != before) return true;
        }
        return false;
    }

    private static void stepUp() {
        while (step > 0) {
            MeOptions.Lever lever = LADDER[step - 1];
            int before = lever.effective();
            step--;
            if (lever.effective() != before) return;
        }
    }

    private static double averageFps(long now) {
        long total = 0;
        int n = 0;
        for (int i = 0; i < count; i++) {
            int idx = (head - 1 - i + CAP) % CAP;
            if (now - frameAt[idx] > WINDOW) break;
            total += frameNs[idx];
            n++;
        }
        return total == 0 ? 0 : n * 1e9 / total;
    }

    /** The 99th-percentile frame time over the window, in ns; 0 with too few frames. */
    private static long slowestPercentile(long now) {
        int n = 0;
        for (int i = 0; i < count; i++) {
            int idx = (head - 1 - i + CAP) % CAP;
            if (now - frameAt[idx] > WINDOW) break;
            sorted[n++] = frameNs[idx];
        }
        if (n < 30) return 0;
        Arrays.sort(sorted, 0, n);
        return sorted[Math.min(n - 1, n * 99 / 100)];
    }

    // Auto preset only: five minutes of real play confirm the detected tier or move it one step
    private static void autoCheck(MinecraftClient client, long p99, int target) {
        if (MeOptions.PRESET.getValue() != MeOptions.Preset.AUTO || MeOptions.autoCheckSeconds >= AUTO_CHECK) return;
        long budget = 1_000_000_000L / target;
        if (step >= LADDER.length && averageFps(System.nanoTime()) < Math.min(target * 0.9, 60)) maxedSeconds++;
        if (step == 0 && p99 < budget / 2) easySeconds++;
        if (++MeOptions.autoCheckSeconds < AUTO_CHECK) return;
        int tier = MeOptions.detectedTier;
        if (maxedSeconds > 60 && tier > 0) {
            MeOptions.detectedTier = tier - 1;
            MeOptions.autoCheckSeconds = 0; // check the lower tier too
        } else if (easySeconds > 240 && tier < 3) {
            MeOptions.detectedTier = tier + 1;
        }
        maxedSeconds = easySeconds = 0;
        if (MeOptions.detectedTier != tier) {
            LOGGER.info("Auto preset: measured frame times move the tier from {} to {}", tier, MeOptions.detectedTier);
            MeOptions.tierChanged();
        }
        client.options.write();
    }

    // G1 pauses every second or so are the stutter ZGC removes; tell the player once, with the launcher line
    private static void checkGc(MinecraftClient client) {
        if (++gcMinute < 60) return;
        gcMinute = 0;
        long c = 0, t = 0;
        boolean g1 = false;
        for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
            if (gc.getName().startsWith("G1")) g1 = true;
            if (gc.getName().contains("Young") || gc.getName().contains("Old") || gc.getName().contains("Mixed")) {
                c += Math.max(0, gc.getCollectionCount());
                t += Math.max(0, gc.getCollectionTime());
            }
        }
        long dc = c - gcCount, dt = t - gcTime;
        boolean first = gcCount < 0;
        gcCount = c;
        gcTime = t;
        if (first || !g1 || !MeOptions.GC_NOTICE.getValue() || dc < 20 || dt / dc < 15) return;
        LOGGER.warn("Garbage collection paused the game {} times in the last minute, {} ms on average. For smoother play add "
                + "these Java arguments in your launcher: -XX:+UseZGC -XX:+ZGenerational -XX:+UseStringDeduplication -XX:ZUncommitDelay=30", dc, dt / dc);
        SystemToast.add(client.getToastManager(), SystemToast.Type.PERIODIC_NOTIFICATION,
                Text.translatable("me_settings.gc_toast.title"), Text.translatable("me_settings.gc_toast.body"));
        MeOptions.GC_NOTICE.setValue(false);
        client.options.write();
    }
}
