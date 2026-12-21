package net.sevenstars.middleearth.client.settings;

import jdk.jfr.Category;
import jdk.jfr.DataAmount;
import jdk.jfr.Event;
import jdk.jfr.Label;
import jdk.jfr.Name;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.sevenstars.middleearth.client.render.SectionBufferPool;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GLCapabilities;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicLongArray;
import java.util.function.Consumer;

/**
 * Video memory held by every Blaze3D buffer and texture, by owner (from its debug label), counted as they are created
 * and closed. Shown under the GPU Timings F3 lines with the driver's own used/total figure (NVIDIA and AMD only), and
 * recorded once a second as a middleearth.GpuMemory event so captures show what grows while walking.
 */
@Environment(EnvType.CLIENT)
public final class GpuMemory {
    public static final int SECTIONS = 0, FAR_VIEW = 1, SHADOWS = 2, CLOUDS = 3, TEXTURES = 4, OTHER = 5;
    private static final String[] NAMES = {"sections", "far view", "shadows", "clouds", "textures", "other"};
    private static final AtomicLongArray BYTES = new AtomicLongArray(NAMES.length);
    private static final AtomicLongArray COUNT = new AtomicLongArray(NAMES.length);
    private static long nextSample;
    private static long driverUsedKb = -1, driverTotalKb = -1;

    private GpuMemory() {
    }

    public static int categoryOf(String label, boolean texture) {
        if (label == null) return texture ? TEXTURES : OTHER;
        if (label.equals(net.sevenstars.middleearth.client.render.SectionArena.SLICE_LABEL)) return -1; // its arena is counted
        if (label.startsWith("Section ") || label.equals("ME section arena")) return SECTIONS;
        if (label.startsWith("ME long view")) return FAR_VIEW;
        if (label.startsWith("ME shadow")) return SHADOWS;
        if (label.startsWith("ME cloud")) return CLOUDS;
        return texture ? TEXTURES : OTHER;
    }

    public static void add(int category, long bytes) {
        BYTES.addAndGet(category, bytes);
        COUNT.incrementAndGet(category);
    }

    public static void remove(int category, long bytes) {
        BYTES.addAndGet(category, -bytes);
        COUNT.decrementAndGet(category);
    }

    /** Once a second on the render thread: reads the driver's figure and records the event. */
    public static void frame() {
        long now = System.nanoTime();
        if (now < nextSample) return;
        nextSample = now + 1_000_000_000L;
        readDriver();
        long pool = SectionBufferPool.pooledBytes();
        long others = BYTES.get(FAR_VIEW) + BYTES.get(SHADOWS) + BYTES.get(CLOUDS) + BYTES.get(TEXTURES) + BYTES.get(OTHER);
        net.sevenstars.middleearth.client.render.SectionBudget.update(BYTES.get(SECTIONS) - pool, others,
                driverUsedKb < 0 ? -1 : driverUsedKb << 10, driverTotalKb <= 0 ? -1 : driverTotalKb << 10);
        GpuMemoryEvent e = new GpuMemoryEvent();
        if (!e.isEnabled()) return;
        e.drawnDistance = net.sevenstars.middleearth.client.render.SectionBudget.radius() == Integer.MAX_VALUE ? -1 : net.sevenstars.middleearth.client.render.SectionBudget.radius();
        e.sections = BYTES.get(SECTIONS) - pool;
        e.sectionPool = pool;
        e.farView = BYTES.get(FAR_VIEW);
        e.shadows = BYTES.get(SHADOWS);
        e.clouds = BYTES.get(CLOUDS);
        e.textures = BYTES.get(TEXTURES);
        e.other = BYTES.get(OTHER);
        e.driverUsed = driverUsedKb < 0 ? -1 : driverUsedKb << 10;
        e.driverTotal = driverTotalKb < 0 ? -1 : driverTotalKb << 10;
        e.commit();
    }

    private static void readDriver() {
        GLCapabilities caps = GL.getCapabilities();
        if (caps.GL_NVX_gpu_memory_info) {
            driverTotalKb = GL11.glGetInteger(0x9048); // total available memory
            driverUsedKb = driverTotalKb - GL11.glGetInteger(0x9049); // minus current available
        } else if (caps.GL_ATI_meminfo) {
            int[] free = new int[4];
            GL11.glGetIntegerv(0x87FC, free); // texture free memory, KB
            if (HardwareProfile.vramMb > 0) {
                driverTotalKb = (long) HardwareProfile.vramMb << 10;
                driverUsedKb = driverTotalKb - free[0];
            }
        }
    }

    public static void lines(Consumer<String> out) {
        long pool = SectionBufferPool.pooledBytes();
        StringBuilder sb = new StringBuilder("ME video memory");
        if (driverUsedKb >= 0 && driverTotalKb > 0) sb.append(String.format(Locale.ROOT, ": %s / %s used (driver)", mb(driverUsedKb << 10), mb(driverTotalKb << 10)));
        out.accept(sb.toString());
        long ours = 0;
        for (int i = 0; i < NAMES.length; i++) {
            long bytes = BYTES.get(i) - (i == SECTIONS ? pool : 0);
            ours += BYTES.get(i);
            out.accept(String.format(Locale.ROOT, " %-9s %9s  (%d)", NAMES[i], mb(bytes), COUNT.get(i)));
        }
        out.accept(String.format(Locale.ROOT, " %-9s %9s", "spare", mb(pool)));
        out.accept(String.format(Locale.ROOT, " %-9s %9s", "counted", mb(ours)));
        long budget = net.sevenstars.middleearth.client.render.SectionBudget.budgetBytes();
        if (budget > 0) out.accept(net.sevenstars.middleearth.client.render.SectionBudget.limited()
                ? String.format(Locale.ROOT, " chunks drawn to %d (meshes over %s budget)", net.sevenstars.middleearth.client.render.SectionBudget.radius(), mb(budget))
                : String.format(Locale.ROOT, " mesh budget %s", mb(budget)));
    }

    private static String mb(long bytes) {
        return String.format(Locale.ROOT, "%.0f MB", bytes / 1048576.0);
    }

    @Name("middleearth.GpuMemory")
    @Label("Video Memory")
    @Category("Middle-earth")
    static final class GpuMemoryEvent extends Event {
        @DataAmount @Label("Sections") long sections;
        @DataAmount @Label("Section Pool") long sectionPool;
        @DataAmount @Label("Far View") long farView;
        @DataAmount @Label("Shadows") long shadows;
        @DataAmount @Label("Clouds") long clouds;
        @DataAmount @Label("Textures") long textures;
        @DataAmount @Label("Other") long other;
        @DataAmount @Label("Driver Used") long driverUsed;
        @DataAmount @Label("Driver Total") long driverTotal;
        @Label("Drawn Distance (budget, -1 = none)") int drawnDistance;
    }
}
