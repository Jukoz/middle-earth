package net.sevenstars.middleearth.client.light;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.debug.DebugHudEntry;
import net.minecraft.client.gui.hud.debug.DebugHudEntryVisibility;
import net.minecraft.client.gui.hud.debug.DebugHudLines;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.mixin.perf.settings.DebugHudEntriesInvoker;
import org.jspecify.annotations.Nullable;

/**
 * Timings for the client light thread and the brick uploads. With -Dmiddleearth.lightStats=true (or the brick debug
 * view) they show as an F3 entry, refreshed each second, and as a log line every 30 seconds.
 */
public final class LightStats implements DebugHudEntry {
    private static final boolean ON = Boolean.getBoolean("middleearth.lightStats") || Boolean.getBoolean("middleearth.lightBricksDebug");
    private static final Identifier ID = MiddleEarth.id("light_engine");
    private static final long SECOND = 1_000_000_000L;

    // written by the light thread only
    private static volatile long vanillaNanos, colourNanos, runs, tasks, bricks, constants;
    // written by the render thread only
    private static long uploadNanos, uploadBricks, uploadBytes, frames;

    private static long windowStart, logStart;
    private static long[] windowBase = new long[10], logBase = new long[10];
    private static String[] lines = new String[0];
    private static boolean registered;

    static void lightRun(long vanilla, long colour, int taskCount) {
        if (!ON) return;
        vanillaNanos += vanilla;
        colourNanos += colour;
        runs++;
        tasks += taskCount;
    }

    static void published(boolean brick) {
        if (!ON) return;
        if (brick) bricks++;
        else constants++;
    }

    static void uploaded(int count, long bytes, long nanos) {
        if (!ON) return;
        uploadBricks += count;
        uploadBytes += bytes;
        uploadNanos += nanos;
    }

    /** Once a frame, on the render thread. */
    static void frame() {
        if (!ON) return;
        frames++;
        long now = System.nanoTime();
        if (!registered) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.debugHudEntryList == null) return;
            registered = true;
            windowStart = logStart = now;
            windowBase = snapshot();
            logBase = snapshot();
            DebugHudEntriesInvoker.middleearth$register(ID, new LightStats());
            client.debugHudEntryList.setEntryVisibility(ID, DebugHudEntryVisibility.IN_OVERLAY);
        }
        if (now - windowStart >= SECOND) {
            long[] current = snapshot();
            lines = describe(windowBase, current, now - windowStart);
            windowBase = current;
            windowStart = now;
        }
        if (now - logStart >= 30 * SECOND) {
            long[] current = snapshot();
            MiddleEarth.LOGGER.logInfoMsg(String.join("; ", describe(logBase, current, now - logStart)));
            logBase = current;
            logStart = now;
        }
    }

    private static long[] snapshot() {
        return new long[]{vanillaNanos, colourNanos, runs, tasks, bricks, constants, uploadNanos, uploadBricks, uploadBytes, frames};
    }

    private static String[] describe(long[] from, long[] to, long span) {
        double seconds = span / (double) SECOND;
        long frameCount = Math.max(1, to[9] - from[9]);
        return new String[]{
                String.format("ME light thread: %.1f ms/s vanilla, %.1f ms/s colour, %.0f runs/s, %.0f changes/s",
                        (to[0] - from[0]) / 1e6 / seconds, (to[1] - from[1]) / 1e6 / seconds, (to[2] - from[2]) / seconds, (to[3] - from[3]) / seconds),
                String.format("ME light bricks: %.0f/s built, %.0f/s constant; upload %.2f ms/frame, %.1f bricks/frame, %.0f KB/s",
                        (to[4] - from[4]) / seconds, (to[5] - from[5]) / seconds, (to[6] - from[6]) / 1e6 / frameCount,
                        (to[7] - from[7]) / (double) frameCount, (to[8] - from[8]) / 1024.0 / seconds),
                String.format("ME light atlas: %d/%d slots, %d constant sections, path %s",
                        LightBrickAtlas.used(), LightBrickAtlas.capacity(), LightBrickAtlas.constants(), MeLightPath.active() ? "on" : "off")
        };
    }

    @Override
    public void render(DebugHudLines out, @Nullable World world, @Nullable WorldChunk clientChunk, @Nullable WorldChunk chunk) {
        for (String line : lines) out.addLine(line);
    }

    @Override
    public boolean canShow(boolean reducedDebugInfo) {
        return true;
    }
}
