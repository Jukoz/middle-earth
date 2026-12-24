package net.sevenstars.middleearth.client.render;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.minecraft.util.math.BlockPos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.CompletionException;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicLong;

/**
 * How many section rebuilds may wait at once. Each queued rebuild holds a copy of its section's blocks and their
 * neighbours', taken when the task is made, so an unlimited queue held hundreds of thousands of copies while loading.
 * Each frame new tasks are made only until builder threads × 16 (at least 64) are queued or running; the rest keep
 * their rebuild flag and wait. The visible list grows outward from the camera, so the first ones taken are the nearest.
 * Rebuilds vanilla runs at once (near the player, or caused by them) are never held back.
 * Queued tasks for sections out of view for 30 frames and at least a quarter second are cancelled, which flags them to
 * rebuild when seen again (as an ordinary rebuild; it was out of view, so nothing near the player waits on it).
 * Also counts builds that failed and were recovered (RebuildQueueMixin). -Dmiddleearth.rebuildLimit=false turns the
 * limit and the sweep off.
 */
@Environment(EnvType.CLIENT)
public final class RebuildBudget {
    private static final Logger LOGGER = LoggerFactory.getLogger("middle-earth/section-rebuilds");
    private static final boolean ON = !"false".equals(System.getProperty("middleearth.rebuildLimit"));
    private static final int STALE_FRAMES = 30;
    private static final long STALE_NANOS = 250_000_000L;
    private static final int HISTORY = 1024;
    private static final double NEAR_SQ = 768.0;

    private static int frame;
    private static final long[] frameStart = new long[HISTORY];
    private static int limit;
    private static int slots = Integer.MAX_VALUE;
    private static int inFlight;
    private static long dropped;
    private static final AtomicLong recovered = new AtomicLong();
    private static volatile long nextLog;

    private RebuildBudget() {
    }

    /** At the start of the render thread's rebuild pass. */
    public static void beginFrame(RebuildQueue queue) {
        frame++;
        long now = System.nanoTime();
        frameStart[frame & (HISTORY - 1)] = now;
        // stale means unseen since a frame at least STALE_FRAMES back and STALE_NANOS ago
        int staleBefore = frame - STALE_FRAMES;
        while (staleBefore > frame - HISTORY + 1 && now - frameStart[staleBefore & (HISTORY - 1)] < STALE_NANOS) staleBefore--;
        limit = Math.max(64, SectionBuildPool.threads() * 16);
        inFlight = queue.middleearth$frame(staleBefore, ON);
        slots = ON ? limit - inFlight : Integer.MAX_VALUE;
    }

    public static int frame() {
        return frame;
    }

    /** Whether a section flagged for rebuild may be considered this frame; the rest keep their flag. */
    public static boolean admit(ChunkBuilder.BuiltChunk chunk, Camera camera) {
        if (slots > 0 || chunk.needsImportantRebuild()) return true;
        BlockPos origin = chunk.getOrigin();
        BlockPos cam = camera.getBlockPos();
        double dx = origin.getX() + 8 - cam.getX(), dy = origin.getY() + 8 - cam.getY(), dz = origin.getZ() + 8 - cam.getZ();
        return dx * dx + dy * dy + dz * dz < NEAR_SQ;
    }

    /** A section was handed a background rebuild. */
    public static void took() {
        slots--;
    }

    /** Render thread: queued tasks dropped by the sweep. */
    public static void dropped(int count) {
        dropped += count;
    }

    /**
     * A build failed on its way through the builder. Running out of memory, or the pool refusing work, is recovered:
     * the buffers go back and the section is queued again. Anything else is a real fault and returns false, so the
     * caller raises vanilla's crash report.
     */
    public static boolean failed(Throwable error) {
        Throwable cause = error;
        while (cause instanceof CompletionException && cause.getCause() != null) cause = cause.getCause();
        boolean recoverable = cause instanceof OutOfMemoryError || cause instanceof RejectedExecutionException;
        if (!recoverable) return false;
        long count = recovered.incrementAndGet();
        long now = System.nanoTime();
        if (now - nextLog >= 0) {
            nextLog = now + 60_000_000_000L;
            try {
                LOGGER.warn("Section build failed ({}); its buffers were handed back and the section queued again ({} so far)", cause.getClass().getSimpleName(), count);
            } catch (Throwable ignored) {
                // logging can itself fail while memory is short
            }
        }
        return true;
    }

    private static volatile boolean parkFullLogged;

    /** Every slot for buffers waiting to go back is taken; more are lost, and the builder's queue is surely stuck. */
    public static void parkFull() {
        if (parkFullLogged) return;
        parkFullLogged = true;
        try {
            LOGGER.error("Section build buffers could not be returned and no slot is left to hold them; meshing capacity is shrinking");
        } catch (Throwable ignored) {
            // logging can itself fail while memory is short
        }
    }

    /** The builder's queue thread stopped taking steps; meshing is stuck until the world reloads. */
    public static void stalled(int waiting) {
        LOGGER.error("Section builder queue has stopped draining ({} steps waiting); sections won't update until the world reloads", waiting);
    }

    /** F3 line; none under Sodium, which builds sections itself. */
    public static String line() {
        if (net.sevenstars.middleearth.compat.ModCompat.SODIUM) return null;
        if (!ON) return "ME rebuild limit: off";
        return "ME rebuilds: " + inFlight + " queued or running (limit " + limit + "), " + dropped + " dropped, "
                + recovered.get() + " failed builds recovered";
    }
}
