package net.sevenstars.middleearth.client.clouds;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.sevenstars.middleearth.client.particle.ParticleBudget;

/**
 * Small cues around the changes of weather: a storm's thunder grumbles far off while its cloud builds,
 * before the first flash; after rain the leaves keep dripping and the wet fades over a few minutes.
 */
@Environment(EnvType.CLIENT)
public final class WeatherCues {
    private static final Random RNG = Random.create();
    private static final int DRY_TICKS = 20 * 240, MAX_DRIPS = 6, MAX_GUSTS = 10;
    private static float wet;

    private WeatherCues() {
    }

    /** 0..1 how wet things still are: full in rain, drying over about four minutes after it stops */
    public static float wet() {
        return wet;
    }

    public static void tick(ClientWorld world) {
        MinecraftClient client = MinecraftClient.getInstance();
        PlayerEntity player = client.player;
        if (player == null || client.isPaused() || !LocalWeather.active()) return;
        float rain = LocalWeather.rain(), thunder = LocalWeather.thunder(), storm = LocalWeather.cloudThunder();
        wet = rain > wet ? rain : Math.max(0, wet - 1f / DRY_TICKS);
        // distant grumbling while the storm cloud builds and before the thunder proper
        float grumble = storm * (1 - Math.min(1, thunder * 2.5f));
        if (grumble > 0.15f && RNG.nextFloat() < 0.004f * grumble) {
            world.playSoundClient(player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.WEATHER,
                    0.15f + 0.35f * grumble, 0.5f + RNG.nextFloat() * 0.2f, false);
        }
        // ahead of the weather, while the wind rises and before the rain: leaves torn off the trees, dust off dry ground
        float ahead = LocalWeather.windUp() * (1 - Math.min(1, rain * 4));
        if (ahead > 0.3f) {
            int n = Math.round((ahead - 0.3f) * MAX_GUSTS * ParticleBudget.setting() * (0.4f + 0.6f * Blizzard.gust()));
            float run = 0.25f + 0.35f * ahead;
            for (int i = 0; i < n; i++) {
                BlockPos p = player.getBlockPos().add(RNG.nextInt(25) - 12 - Math.round(Blizzard.windX() * 6), RNG.nextInt(11) - 2, RNG.nextInt(25) - 12 - Math.round(Blizzard.windZ() * 6));
                var state = world.getBlockState(p);
                net.minecraft.particle.ParticleEffect fx;
                if (state.isIn(BlockTags.LEAVES) && world.getBlockState(p.down()).isAir()) {
                    fx = net.minecraft.particle.TintedParticleEffect.create(ParticleTypes.TINTED_LEAVES, leafTint(client, state, world, p));
                } else if ((state.isIn(BlockTags.SAND) || state.isOf(net.minecraft.block.Blocks.DIRT) || state.isOf(net.minecraft.block.Blocks.COARSE_DIRT)) && world.getBlockState(p.up()).isAir()) {
                    fx = new net.minecraft.particle.DustParticleEffect(0xB9A27A, 1.4f);
                    p = p.up();
                } else continue;
                world.addParticleClient(fx, p.getX() + RNG.nextDouble(), p.getY() + RNG.nextDouble() * 0.5, p.getZ() + RNG.nextDouble(),
                        Blizzard.windX() * run, 0.02, Blizzard.windZ() * run);
            }
        }
        // drips from the leaves after the rain, thinning as things dry
        float after = wet - rain;
        if (after > 0.05f) {
            int n = Math.round(after * MAX_DRIPS * ParticleBudget.setting());
            for (int i = 0; i < n; i++) {
                BlockPos p = player.getBlockPos().add(RNG.nextInt(17) - 8, RNG.nextInt(9) - 1, RNG.nextInt(17) - 8);
                if (!world.getBlockState(p).isIn(BlockTags.LEAVES) || !world.getBlockState(p.down()).isAir()) continue;
                world.addParticleClient(ParticleTypes.DRIPPING_WATER, p.getX() + RNG.nextDouble(), p.getY() - 0.05, p.getZ() + RNG.nextDouble(), 0, 0, 0);
            }
        }
    }

    private static int leafTint(MinecraftClient client, net.minecraft.block.BlockState state, ClientWorld world, BlockPos p) {
        int c = client.getBlockColors().getColor(state, world, p, 0);
        if (c != -1) return c;
        int own = net.sevenstars.middleearth.client.lod.LeafParticleColours.of(state.getBlock());
        return own != 0 ? own : 0x6A8F3A;
    }
}
