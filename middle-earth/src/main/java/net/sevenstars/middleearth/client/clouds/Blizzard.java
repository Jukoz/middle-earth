package net.sevenstars.middleearth.client.clouds;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.client.particle.ParticleBudget;
import net.sevenstars.middleearth.common.weather.Climate;

/**
 * How hard it is snowing where the camera is, 0..1: light snow stays gentle, a snowstorm is in between, a
 * blizzard is a whiteout. Drives the fog closing in (with gusts), the snow driven sideways, loose snow streaming along
 * the ground and the wind's howl. Particles are capped per tick and scale with the particle setting.
 */
@Environment(EnvType.CLIENT)
public final class Blizzard {
    private static final int MAX_DRIFT = 36, MAX_DRIVEN = 24;
    private static final Random RNG = Random.create();
    private static float strength, gust, windX = 1, windZ;
    private static Howl howl;

    private Blizzard() {
    }

    public static float strength() {
        return strength;
    }

    /** 0..1 the gusts, a slow swell with faster flurries on top */
    public static float gust() {
        return gust;
    }

    public static float windX() {
        return windX;
    }

    public static float windZ() {
        return windZ;
    }

    public static void tick(ClientWorld world) {
        MinecraftClient client = MinecraftClient.getInstance();
        PlayerEntity player = client.player;
        if (player == null || !LocalWeather.active()) {
            strength = 0;
            return;
        }
        long t = world.getTime();
        BlockPos at = player.getBlockPos();
        boolean snow = world.getBiome(at).value().getPrecipitation(at, world.getSeaLevel()) == Biome.Precipitation.SNOW;
        float rain = LocalWeather.rain(), thunder = LocalWeather.thunder();
        Climate.Wind w = Climate.wind(player.getX(), player.getZ(), t);
        float speed = w.speed();
        if (speed > 1e-4f) {
            windX = w.x() / speed;
            windZ = w.z() / speed;
        }
        // a strong wind alone makes a snowstorm of plain snow
        float windy = Math.min(1, speed / 0.35f);
        float want = snow ? Math.min(1, rain * (0.3f + 0.25f * windy) + thunder * 0.7f) : 0;
        strength += (want - strength) * 0.02f;
        double s = t / 20.0;
        gust = (float) Math.min(1, Math.max(0, 0.55 + 0.3 * Math.sin(s * 0.21) + 0.2 * Math.sin(s * 0.93 + 1.7) + 0.12 * Math.sin(s * 2.3)));
        if (strength > 0.05f && !client.isPaused()) particles(world, player, t);
        if (strength > 0.1f && (howl == null || howl.isDone())) {
            howl = new Howl(player);
            client.getSoundManager().play(howl);
        }
    }

    private static void particles(ClientWorld world, PlayerEntity player, long t) {
        float k = strength * strength * ParticleBudget.setting();
        float run = 0.4f + 0.9f * strength * (0.6f + 0.4f * gust);
        // loose snow streaming along the ground, on snowy ground only
        int n = Math.round(k * MAX_DRIFT * (0.5f + 0.5f * gust));
        for (int i = 0; i < n; i++) {
            double x = player.getX() + (RNG.nextDouble() - 0.5) * 28 - windX * 8, z = player.getZ() + (RNG.nextDouble() - 0.5) * 28 - windZ * 8;
            int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
            if (Math.abs(y - player.getY()) > 12) continue;
            BlockPos below = BlockPos.ofFloored(x, y - 1, z);
            if (!world.getBlockState(below).isIn(net.minecraft.registry.tag.BlockTags.SNOW) && !world.getBlockState(below.up()).isIn(net.minecraft.registry.tag.BlockTags.SNOW)) continue;
            world.addParticleClient(ParticleTypes.SNOWFLAKE, x, y + RNG.nextDouble() * 0.6, z,
                    windX * run * (0.8 + RNG.nextDouble() * 0.4), 0.01 + RNG.nextDouble() * 0.03, windZ * run * (0.8 + RNG.nextDouble() * 0.4));
        }
        // driven flakes crossing the near air, almost level
        int m = Math.round(k * MAX_DRIVEN);
        Vec3d eye = player.getEyePos();
        for (int i = 0; i < m; i++) {
            double x = eye.x + (RNG.nextDouble() - 0.5) * 20 - windX * 6, z = eye.z + (RNG.nextDouble() - 0.5) * 20 - windZ * 6;
            double y = eye.y + (RNG.nextDouble() - 0.4) * 8;
            world.addParticleClient(ParticleTypes.SNOWFLAKE, x, y, z, windX * run * 1.4, -0.04 - RNG.nextDouble() * 0.05, windZ * run * 1.4);
        }
    }

    /** the wind's howl, rising and falling with the gusts; Elytra's rush pitched down */
    private static final class Howl extends MovingSoundInstance {
        private final PlayerEntity player;

        Howl(PlayerEntity player) {
            super(SoundEvents.ITEM_ELYTRA_FLYING, SoundCategory.WEATHER, soundRandom());
            this.player = player;
            this.repeat = true;
            this.repeatDelay = 0;
            this.volume = 0.01f;
            this.pitch = 0.55f;
            this.relative = true;
        }

        @Override
        public void tick() {
            if (player.isRemoved() || strength < 0.06f) {
                setDone();
                return;
            }
            volume = Math.min(0.85f, strength * strength * (0.35f + 0.65f * gust));
            pitch = 0.5f + 0.25f * gust;
        }

        @Override
        public boolean shouldAlwaysPlay() {
            return true;
        }
    }

    private static Random soundRandom() {
        return net.minecraft.client.sound.SoundInstance.createRandom();
    }
}
