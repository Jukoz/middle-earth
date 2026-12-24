package net.sevenstars.middleearth.client.render;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.sevenstars.middleearth.client.settings.FrameEvent;
import net.sevenstars.middleearth.compat.ModCompat;

/**
 * Where a recorded frame was drawn and what the player was doing: biome, motion, height above the ground, render distance
 * and how many entities were loaded. With these, two play sessions (with and without another renderer, say) can be
 * compared frame against frame in like situations rather than as two different afternoons. Only filled while Flight
 * Recorder is recording frames. Render thread only.
 */
@Environment(EnvType.CLIENT)
public final class FrameContext {
    // motion classes in blocks per second: below WALK is still, below FAST walking, beyond it running, riding or flying
    private static final double WALK = 0.5, FAST = 7.0;

    private static final BlockPos.Mutable AT = new BlockPos.Mutable();
    private static long lastBiomeBlock = Long.MIN_VALUE;
    private static String biome = "none";
    private static double lastX, lastY, lastZ, speed;
    private static long lastNs;

    private FrameContext() {
    }

    public static void fill(FrameEvent e, MinecraftClient client, long now) {
        e.sodium = ModCompat.SODIUM;
        e.renderDistance = client.options.getClampedViewDistance();
        if (client.world == null || client.gameRenderer == null) return;
        Vec3d cam = client.gameRenderer.getCamera().getCameraPos();
        // speed, smoothed over about half a second so a single jump or stop doesn't flip the class
        if (lastNs != 0) {
            double dt = (now - lastNs) * 1e-9;
            if (dt > 0 && dt < 1) {
                double dx = cam.x - lastX, dy = cam.y - lastY, dz = cam.z - lastZ;
                double v = Math.sqrt(dx * dx + dy * dy + dz * dz) / dt;
                double k = Math.min(1, dt / 0.5);
                speed += (Math.min(v, 200) - speed) * k;
            }
        }
        lastX = cam.x;
        lastY = cam.y;
        lastZ = cam.z;
        lastNs = now;
        e.motion = (byte) (speed < WALK ? 0 : speed < FAST ? 1 : 2);
        AT.set(cam.x, cam.y, cam.z);
        // the camera's chunk may not be loaded yet (just joined, or flying ahead of it): leave the place empty
        if (!client.world.isChunkLoaded(AT.getX() >> 4, AT.getZ() >> 4)) {
            e.biome = "unloaded";
            return;
        }
        long block = AT.asLong();
        if (block != lastBiomeBlock) {
            lastBiomeBlock = block;
            biome = client.world.getBiome(AT).getKey().map(k -> k.getValue().toString()).orElse("unknown");
        }
        e.biome = biome;
        e.aboveGround = (int) Math.floor(cam.y) - client.world.getTopY(Heightmap.Type.MOTION_BLOCKING, AT.getX(), AT.getZ());
        e.entities = client.world.getRegularEntityCount();
    }
}
