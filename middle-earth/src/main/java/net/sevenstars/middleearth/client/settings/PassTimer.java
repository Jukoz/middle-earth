package net.sevenstars.middleearth.client.settings;

import jdk.jfr.Category;
import jdk.jfr.Label;
import jdk.jfr.Name;
import jdk.jfr.StackTrace;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL33;

import java.util.HashMap;
import java.util.Map;

/**
 * GPU and CPU time per render pass. Each begin/end drops a GPU timestamp query plus a CPU clock reading; results are read
 * three frames later so the GPU is never waited on. Spans may nest (terrain inside main) and repeat within a frame
 * (they add up). Runs only while the GPU Timings setting is on or a Flight Recorder capture is recording passes.
 * Other render code times its own work with begin("name") / end("name") on the render thread.
 */
@Environment(EnvType.CLIENT)
public final class PassTimer {
    private static final int FRAMES = 4, MAX_MARKS = 256;
    private static final PassEvent EVENT = new PassEvent();

    private static final Map<String, Integer> IDS = new HashMap<>();
    private static String[] names = new String[16];
    private static int nameCount;

    // per frame slot: marks of (name id, begin?, query, cpu ns)
    private static final int[][] markName = new int[FRAMES][MAX_MARKS];
    private static final boolean[][] markBegin = new boolean[FRAMES][MAX_MARKS];
    private static final int[][] markQuery = new int[FRAMES][MAX_MARKS];
    private static final long[][] markCpu = new long[FRAMES][MAX_MARKS];
    private static final int[] markCount = new int[FRAMES];
    private static int frame;
    private static boolean active, recording;

    // one-second averages for the F3 lines
    private static double[] gpuSum = new double[16], cpuSum = new double[16];
    private static int sumFrames;
    private static long sumStart;
    private static double[] gpuAvg = new double[16], cpuAvg = new double[16];
    private static int avgNames;

    private PassTimer() {
    }

    /** Called once per frame on the render thread, before anything is drawn. */
    public static void startFrame() {
        recording = EVENT.isEnabled();
        net.minecraft.client.MinecraftClient client = net.minecraft.client.MinecraftClient.getInstance();
        boolean want = recording || MeOptions.GPU_TIMINGS.getValue() && client.getDebugHud() != null && client.getDebugHud().shouldShowDebugHud();
        if (!want) {
            active = false;
            return;
        }
        active = true;
        frame = (frame + 1) % FRAMES;
        collect(frame); // the slot written FRAMES frames ago
        markCount[frame] = 0;
    }

    public static void begin(String name) {
        if (active) mark(name, true);
    }

    public static void end(String name) {
        if (active) mark(name, false);
    }

    public static boolean active() {
        return active;
    }

    private static void mark(String name, boolean begin) {
        int n = markCount[frame];
        if (n >= MAX_MARKS) return;
        int[] q = markQuery[frame];
        if (q[n] == 0) q[n] = GL15.glGenQueries();
        GL33.glQueryCounter(q[n], GL33.GL_TIMESTAMP);
        markName[frame][n] = id(name);
        markBegin[frame][n] = begin;
        markCpu[frame][n] = System.nanoTime();
        markCount[frame] = n + 1;
    }

    private static int id(String name) {
        Integer id = IDS.get(name);
        if (id != null) return id;
        if (nameCount == names.length) {
            names = java.util.Arrays.copyOf(names, nameCount * 2);
            gpuSum = java.util.Arrays.copyOf(gpuSum, nameCount * 2);
            cpuSum = java.util.Arrays.copyOf(cpuSum, nameCount * 2);
        }
        names[nameCount] = name;
        IDS.put(name, nameCount);
        return nameCount++;
    }

    private static final long[] openGpu = new long[64], openCpu = new long[64];
    private static final int[] openName = new int[64];
    private static final long[] frameGpu = new long[64], frameCpu = new long[64];

    private static void collect(int slot) {
        int n = markCount[slot];
        if (n == 0) return;
        if (GL15.glGetQueryObjecti(markQuery[slot][n - 1], GL15.GL_QUERY_RESULT_AVAILABLE) == 0) {
            markCount[slot] = 0; // still in flight: drop it rather than stall
            return;
        }
        java.util.Arrays.fill(frameGpu, 0, Math.min(nameCount, 64), 0);
        java.util.Arrays.fill(frameCpu, 0, Math.min(nameCount, 64), 0);
        int depth = 0;
        for (int i = 0; i < n; i++) {
            long gpu = GL33.glGetQueryObjectui64(markQuery[slot][i], GL15.GL_QUERY_RESULT);
            int name = markName[slot][i];
            if (markBegin[slot][i]) {
                if (depth < 64) {
                    openName[depth] = name;
                    openGpu[depth] = gpu;
                    openCpu[depth] = markCpu[slot][i];
                }
                depth++;
            } else if (depth > 0) {
                depth--;
                if (depth < 64 && openName[depth] == name && name < 64) {
                    frameGpu[name] += gpu - openGpu[depth];
                    frameCpu[name] += markCpu[slot][i] - openCpu[depth];
                }
            }
        }
        int count = Math.min(nameCount, 64);
        for (int k = 0; k < count; k++) {
            if (frameGpu[k] == 0 && frameCpu[k] == 0) continue;
            gpuSum[k] += frameGpu[k];
            cpuSum[k] += frameCpu[k];
            if (recording) {
                PassEvent e = new PassEvent();
                e.pass = names[k];
                e.gpuNs = frameGpu[k];
                e.cpuNs = frameCpu[k];
                e.commit();
            }
        }
        sumFrames++;
        long now = System.nanoTime();
        if (now - sumStart > 1_000_000_000L) {
            avgNames = count;
            if (gpuAvg.length < count) {
                gpuAvg = new double[gpuSum.length];
                cpuAvg = new double[cpuSum.length];
            }
            for (int k = 0; k < count; k++) {
                gpuAvg[k] = gpuSum[k] / sumFrames / 1e6;
                cpuAvg[k] = cpuSum[k] / sumFrames / 1e6;
                gpuSum[k] = cpuSum[k] = 0;
            }
            sumFrames = 0;
            sumStart = now;
        }
    }

    /** F3 lines: GPU / CPU milliseconds per frame for each pass, last second's average, slowest GPU first. */
    public static void lines(java.util.function.Consumer<String> out) {
        if (!MeOptions.GPU_TIMINGS.getValue()) return;
        Integer[] order = new Integer[avgNames];
        for (int k = 0; k < avgNames; k++) order[k] = k;
        java.util.Arrays.sort(order, (a, b) -> Double.compare(gpuAvg[b], gpuAvg[a]));
        out.accept("ME passes, ms per frame (GPU / CPU):");
        for (int k : order) {
            if (gpuAvg[k] < 0.005 && cpuAvg[k] < 0.005) continue;
            out.accept(String.format("  %-12s %6.2f / %6.2f", names[k], gpuAvg[k], cpuAvg[k]));
        }
    }

    @Name("middleearth.Pass")
    @Label("Middle-earth Render Pass")
    @Category({"Middle-earth", "Client"})
    @StackTrace(false)
    public static class PassEvent extends jdk.jfr.Event {
        @Label("Pass")
        public String pass;
        @Label("GPU (ns)")
        public long gpuNs;
        @Label("CPU (ns)")
        public long cpuNs;
    }
}
