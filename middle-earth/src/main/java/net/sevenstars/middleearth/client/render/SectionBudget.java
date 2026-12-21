package net.sevenstars.middleearth.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BuiltChunkStorage;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.minecraft.client.render.chunk.ChunkRenderData;
import net.minecraft.util.math.ChunkSectionPos;
import net.sevenstars.middleearth.client.settings.HardwareProfile;
import net.sevenstars.middleearth.client.settings.MeOptions;
import net.sevenstars.middleearth.mixin.perf.WorldRendererChunksAccessor;

/**
 * Video memory budget. Chunk meshes may use a share of the card's memory (80% of it, less what our far
 * view, shadows, clouds and textures hold, less a 384 MB reserve). Once they pass it, the chunk distance actually drawn
 * steps in, so the driver never has to page; when there is room again it steps back out one chunk at a time, never past
 * the player's own Render Distance and never under 8. Everything that reads the render distance (fog, far view, shadows,
 * entities) follows the drawn distance, so the far view closes the gap. Meshes beyond it are freed once a second.
 * Vanilla's chunk storage keeps the player's full distance, so a step never rebuilds the world.
 */
@Environment(EnvType.CLIENT)
public final class SectionBudget {
    private static final int MIN_RADIUS = 8;
    private static final long RESERVE = 384L << 20;

    private static volatile int radius = Integer.MAX_VALUE;
    private static int bypass;
    private static long holdUntil;
    private static long nextStep;
    private static long budgetBytes = -1;

    private SectionBudget() {
    }

    /** The chunk distance to draw: the player's (clamped) distance, capped by the budget. */
    public static int cap(int clamped) {
        if (bypass > 0 && RenderSystem.isOnRenderThread()) return clamped;
        return Math.min(clamped, radius);
    }

    /** Radius vanilla's section graph may reach, in chunks. */
    public static int graphRadius(int storageRadius) {
        return Math.min(storageRadius, radius);
    }

    public static void beginBypass() {
        bypass++;
    }

    public static void endBypass() {
        bypass--;
    }

    public static boolean limited() {
        return radius != Integer.MAX_VALUE;
    }

    public static int radius() {
        return radius;
    }

    public static long budgetBytes() {
        return budgetBytes;
    }

    private static int requested(MinecraftClient client) {
        beginBypass();
        try {
            return client.options.getClampedViewDistance();
        } finally {
            endBypass();
        }
    }

    /**
     * Once a second on the render thread, from GpuMemory.
     * sections: live mesh bytes; others: our other counted video memory; driverUsed/Total: -1 when unknown.
     */
    public static void update(long sections, long others, long driverUsed, long driverTotal) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || !SectionArena.active() || !MeOptions.VRAM_BUDGET.getValue()) {
            release(client);
            return;
        }
        long total = driverTotal > 0 ? driverTotal : (long) HardwareProfile.vramMb << 20;
        if (total <= 0) {
            release(client);
            return;
        }
        budgetBytes = Math.max(256L << 20, (long) (total * 0.80) - others - RESERVE);
        int want = requested(client);
        int r = Math.min(radius, want);
        long now = System.nanoTime();
        boolean driverFull = driverUsed > 0 && driverUsed > total * 0.93;
        int next = r;
        if ((sections > budgetBytes || driverFull) && now >= nextStep && r > MIN_RADIUS) {
            // mesh bytes grow with the drawn area, so the radius that fits is about r * sqrt(budget / used)
            double fit = sections > 0 ? r * Math.sqrt(0.9 * budgetBytes / (double) sections) : r - 1;
            next = Math.max(MIN_RADIUS, Math.min(r - 1, (int) Math.floor(fit)));
            holdUntil = now + 30_000_000_000L;
            nextStep = now + 3_000_000_000L;
        } else if (r < want && now >= holdUntil && now >= nextStep && !driverFull) {
            double grown = sections * Math.pow((r + 1) / (double) r, 2);
            if (grown < 0.85 * budgetBytes) {
                next = r + 1;
                nextStep = now + 5_000_000_000L;
            }
        }
        setRadius(client, next >= want ? Integer.MAX_VALUE : next);
        if (limited()) sweep(client);
    }

    private static void release(MinecraftClient client) {
        budgetBytes = -1;
        setRadius(client, Integer.MAX_VALUE);
    }

    private static void setRadius(MinecraftClient client, int r) {
        if (r == radius) return;
        radius = r;
        if (client.worldRenderer != null) client.worldRenderer.getChunkRenderingDataPreparer().scheduleTerrainUpdate();
    }

    // frees the meshes of sections outside the drawn distance; they rebuild when it grows back over them
    private static void sweep(MinecraftClient client) {
        if (client.worldRenderer == null) return;
        BuiltChunkStorage storage = ((WorldRendererChunksAccessor) client.worldRenderer).middleearth$chunks();
        if (storage == null || storage.chunks == null) return;
        int cx = ChunkSectionPos.getSectionCoord(client.gameRenderer.getCamera().getCameraPos().x);
        int cz = ChunkSectionPos.getSectionCoord(client.gameRenderer.getCamera().getCameraPos().z);
        int r = radius;
        long reach = (long) r * r;
        for (ChunkBuilder.BuiltChunk chunk : storage.chunks) {
            if (chunk.getCurrentRenderData() == ChunkRenderData.HIDDEN) continue;
            long pos = chunk.getSectionPos();
            long dx = ChunkSectionPos.unpackX(pos) - cx, dz = ChunkSectionPos.unpackZ(pos) - cz;
            if (dx * dx + dz * dz > reach + r) chunk.clear();
        }
    }
}
