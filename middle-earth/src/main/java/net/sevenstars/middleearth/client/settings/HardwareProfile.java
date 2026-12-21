package net.sevenstars.middleearth.client.settings;

import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GLCapabilities;

import java.lang.management.ManagementFactory;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Auto-detect: reads the graphics card, video memory, CPU threads, system memory and Java heap, and rates each as a
 * tier (0 potato, 1 low, 2 mid, 3 high). The machine's tier is the lowest of them. Runs on the render thread.
 */
@Environment(EnvType.CLIENT)
public final class HardwareProfile {
    // 2: cloud shadows moved up to High; re-applies Auto once and shows the hardware popup to existing players
    // 3: memory rated by system RAM rather than heap, AMD free memory as a lower bound, Vega cards told from APUs
    static final int VERSION = 3;
    private static final Pattern NUMBER = Pattern.compile("(\\d{3,4})");
    private static final Pattern VEGA = Pattern.compile("vega(?:\\s*(\\d{1,2})\\b)?");

    public static String gpu = "?";
    public static int vramMb = -1;
    // AMD's meminfo reports free memory, not the card's size: vramMb is then only a lower bound
    public static boolean vramLowerBound;
    public static int threads;
    public static long ramMb;
    public static long heapMb;
    public static int gpuTier, cpuTier, memTier;

    private HardwareProfile() {
    }

    /** Reads the hardware and returns its tier. */
    public static int detect() {
        String renderer;
        try {
            GpuDevice device = RenderSystem.tryGetDevice();
            renderer = device == null ? null : device.getRenderer();
        } catch (Throwable e) {
            renderer = null;
        }
        gpu = renderer == null || renderer.isBlank() ? "?" : renderer;
        vramLowerBound = false;
        vramMb = vram();
        threads = Runtime.getRuntime().availableProcessors();
        heapMb = Runtime.getRuntime().maxMemory() >> 20;
        ramMb = -1;
        try {
            if (ManagementFactory.getOperatingSystemMXBean() instanceof com.sun.management.OperatingSystemMXBean os) {
                ramMb = os.getTotalMemorySize() >> 20;
            }
        } catch (Throwable ignored) {
        }
        gpuTier = gpuTier(gpu, vramMb, vramLowerBound);
        cpuTier = threads <= 4 ? 0 : threads <= 8 ? 1 : threads <= 12 ? 2 : 3;
        // the machine's memory, not the heap: launchers default to 2 GB of heap whatever the machine has, and the
        // features a preset turns on live mostly off the heap (video memory, mapped files)
        memTier = ramMb < 0 ? 2 : ramMb < 10_000 ? 0 : ramMb < 14_000 ? 1 : ramMb < 28_000 ? 2 : 3;
        return Math.min(gpuTier, Math.min(cpuTier, memTier));
    }

    /** Dedicated video memory from the NVIDIA or AMD memory-info extensions, -1 when the driver doesn't say. */
    private static int vram() {
        try {
            GLCapabilities caps = GL.getCapabilities();
            if (caps.GL_NVX_gpu_memory_info) return GL11.glGetInteger(0x9047) >> 10; // dedicated video memory, KB
            if (caps.GL_ATI_meminfo) {
                int[] free = new int[4];
                GL11.glGetIntegerv(0x87FC, free); // texture free memory, KB: a lower bound
                if (free[0] <= 0) return -1;
                vramLowerBound = true;
                return free[0] >> 10;
            }
        } catch (Throwable ignored) {
        }
        return -1;
    }

    static int gpuTier(String renderer, int vramMb, boolean vramLowerBound) {
        String r = String.valueOf(renderer).toLowerCase(Locale.ROOT);
        int byName = -1;
        Matcher m = NUMBER.matcher(r);
        int model = m.find() ? Integer.parseInt(m.group(1)) : -1;
        // Vega with 3 to 11 compute units is a Ryzen APU's graphics; Vega 56/64, Frontier and a bare "RX Vega" are cards
        Matcher vega = VEGA.matcher(r);
        boolean hasVega = vega.find();
        boolean apuVega = hasVega && (vega.group(1) != null ? Integer.parseInt(vega.group(1)) <= 11 : !r.contains("rx ") && !r.contains("pro "));
        if (hasVega && !apuVega) {
            byName = 1;
        } else if (r.contains("intel") || r.contains("uhd") || r.contains("iris") || apuVega || r.contains("radeon(tm) graphics")
                || r.contains("radeon graphics") || r.contains("mali") || r.contains("adreno") || r.contains("llvmpipe")) {
            byName = r.contains("arc") ? 2 : 0;
        } else if (r.contains("rtx")) {
            int series = model / 1000, tier = model % 100 / 10; // 4070 -> series 4, tier 7
            if (model >= 1000) byName = series >= 4 && tier >= 7 || series >= 3 && tier >= 8 ? 3 : tier >= 6 ? 2 : 1;
            else byName = 2;
        } else if (r.contains("gtx")) {
            byName = model >= 1070 && model < 1100 || model >= 1660 && model < 1700 ? 1 : 0;
        } else if (r.contains("rx ")) {
            int tier = model % 1000 / 100; // 6600 -> 6
            if (model >= 5000) byName = tier >= 8 && model >= 6000 ? 3 : tier >= 6 ? 2 : 1;
            else byName = 0;
        } else if (r.contains("apple m")) {
            byName = r.contains("max") || r.contains("ultra") ? 3 : r.contains("pro") ? 2 : 1;
        }
        int byVram = vramMb < 0 ? -1 : vramMb < 3_000 ? 0 : vramMb < 6_000 ? 1 : vramMb < 10_000 ? 2 : 3;
        if (byName < 0) return byVram < 0 ? 1 : vramLowerBound ? Math.max(1, byVram) : byVram;
        // free memory understates the card, so it can't pull a known model down
        return byVram < 0 || vramLowerBound ? byName : Math.min(byName, byVram + 1);
    }
}
