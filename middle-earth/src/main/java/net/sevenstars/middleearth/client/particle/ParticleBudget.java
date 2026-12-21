package net.sevenstars.middleearth.client.particle;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.ParticlesMode;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Shared gate for ME's client particle emitters. Campfire smoke types always spawn, past the vanilla distance cull and
 * the Particles setting, so emitters that use them must ask here first. Call only from client code.
 */
@Environment(EnvType.CLIENT)
public final class ParticleBudget {
    public static final double SMOKE_RANGE = 112;
    public static final double CUE_RANGE = 32;
    private static final int SMOKE_BURSTS_PER_TICK = 6;

    private static long tick = Long.MIN_VALUE;
    private static int smokeLeft;

    private ParticleBudget() {
    }

    /** 1 on All, 0.5 on Decreased, 0 on Minimal, times the Ambient particle budget setting. */
    public static float setting() {
        ParticlesMode mode = MinecraftClient.getInstance().options.getParticles().getValue();
        return (mode == ParticlesMode.MINIMAL ? 0 : mode == ParticlesMode.DECREASED ? 0.5F : 1) * net.sevenstars.middleearth.client.settings.MeOptions.ambientParticles();
    }

    public static boolean minimal() {
        return MinecraftClient.getInstance().options.getParticles().getValue() == ParticlesMode.MINIMAL;
    }

    /** True when the camera is within {@code range} of the point. */
    public static boolean near(double x, double y, double z, double range) {
        Vec3d cam = MinecraftClient.getInstance().gameRenderer.getCamera().getCameraPos();
        return cam.squaredDistanceTo(x, y, z) <= range * range;
    }

    /**
     * Spawn-rate multiplier for a point: the setting's share, full up to half of {@code range}, then fading to 0 at
     * {@code range}.
     */
    public static float scale(double x, double y, double z, double range) {
        float s = setting();
        if (s == 0) return 0;
        Vec3d cam = MinecraftClient.getInstance().gameRenderer.getCamera().getCameraPos();
        double d2 = cam.squaredDistanceTo(x, y, z), half = range * 0.5;
        if (d2 <= half * half) return s;
        if (d2 >= range * range) return 0;
        return (float) (s * (range - Math.sqrt(d2)) / half);
    }

    /** Takes one smoke burst from this tick's shared allowance; false once it is spent. */
    public static boolean takeSmoke(World world) {
        long now = world.getTime();
        if (now != tick) {
            tick = now;
            smokeLeft = SMOKE_BURSTS_PER_TICK;
        }
        if (smokeLeft <= 0) return false;
        smokeLeft--;
        return true;
    }
}
