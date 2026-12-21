package net.sevenstars.middleearth.particles.custom;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.ParticlesMode;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.features.generation.biomes.BiomeAmbianceME;
import net.sevenstars.middleearth.particles.ParticleTypeRegistryME;

// Biome mist as a fixed handful of large, slow banks lying on the ground around the camera, instead of a roll for every
// air block near it: the cost is the same everywhere and small (at most THICK banks alive), and the particle setting
// scales it. A bank is only laid where the ground's own biome is misty, so the field ends at the biome's edge.
@Environment(EnvType.CLIENT)
public final class MistField {
    private static final int THICK = 30;
    private static final int THIN = 16;
    private static final double NEAR = 6;
    private static final double FAR = 40;
    private static final double LEAVE = 52;

    private static int target;
    private static int ticks;
    private static double camX, camZ;

    private MistField() {
    }

    public static boolean tooFar(double x, double z) {
        double dx = x - camX, dz = z - camZ;
        return dx * dx + dz * dz > LEAVE * LEAVE;
    }

    public static void tick(MinecraftClient client) {
        ClientWorld world = client.world;
        if (world == null || client.isPaused() || client.gameRenderer == null) return;
        Vec3d cam = client.gameRenderer.getCamera().getCameraPos();
        camX = cam.x;
        camZ = cam.z;
        int alive = BiomeFogParticle.banksAlive(world);
        if (ticks++ % 20 == 0) target = targetAt(world, cam, client.options.getParticles().getValue());
        if (target == 0 || alive >= target) return;

        // one try a tick: a ring round the camera, on the ground (under the canopy in a forest)
        Random r = world.random;
        double a = r.nextDouble() * Math.PI * 2, d = NEAR + r.nextDouble() * (FAR - NEAR);
        int x = (int) Math.floor(cam.x + Math.cos(a) * d), z = (int) Math.floor(cam.z + Math.sin(a) * d);
        if (!world.isChunkLoaded(x >> 4, z >> 4)) return;
        int ground = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (Math.abs(ground - cam.y) > 48 || !misty(world, new BlockPos(x, ground, z))) return;
        BiomeFogParticle.addBank(world, x + r.nextDouble(), ground + 0.2 + r.nextDouble() * 0.8, z + r.nextDouble(), 500 + r.nextInt(240));
    }

    // the densest mist at the camera or a little way round it, so mist shows inside a misty biome seen from its edge
    // (banks are still only laid on misty ground)
    private static int targetAt(ClientWorld world, Vec3d cam, ParticlesMode mode) {
        if (mode == ParticlesMode.MINIMAL) return 0;
        int n = 0;
        for (int k = 0; k < 5; k++) {
            double a = k * Math.PI / 2, d = k == 0 ? 0 : FAR * 0.6;
            int x = (int) Math.floor(cam.x + Math.cos(a) * d), z = (int) Math.floor(cam.z + Math.sin(a) * d);
            BiomeAmbianceME ambiance = ambiance(world, new BlockPos(x, (int) cam.y, z));
            if (ambiance == null || ambiance.getParticles() == null) continue;
            n = Math.max(n, Math.round((ambiance.getParticles().equals(BiomeAmbianceME.Particles.MIST_THICK) ? THICK : isMist(ambiance) ? THIN : 0)
                    * net.sevenstars.middleearth.client.settings.MeOptions.regionEffects()));
        }
        return mode == ParticlesMode.DECREASED ? n / 2 : n;
    }

    private static boolean misty(ClientWorld world, BlockPos pos) {
        BiomeAmbianceME ambiance = ambiance(world, pos);
        return ambiance != null && isMist(ambiance);
    }

    private static boolean isMist(BiomeAmbianceME ambiance) {
        return ambiance.getParticles() != null && ambiance.getParticles().particle() == ParticleTypeRegistryME.BIOME_FOG_PARTICLE;
    }

    private static BiomeAmbianceME ambiance(ClientWorld world, BlockPos pos) {
        RegistryKey<Biome> key = world.getBiome(pos).getKey().orElse(null);
        return key == null ? null : BiomeAmbianceME.of(key);
    }
}
