package net.sevenstars.middleearth.client.render;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.fluid.FlowableFluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.sevenstars.middleearth.client.settings.MeOptions;
import net.sevenstars.middleearth.features.generation.biomes.surface.Coasts;
import net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapRuntime;
import net.sevenstars.middleearth.features.water.RiverFlow;

import java.util.ArrayList;
import java.util.List;

/**
 * Spray, mist and the roar of falls, and sea spray on rocks and cliffs, at the River flow lever's Full setting.
 * A few random columns near the player are looked at each tick; falls and spray spots found are remembered and given
 * particles under a hard budget, so the cost stays flat however much water is around.
 */
@Environment(EnvType.CLIENT)
public final class WaterAmbience {
    private static final int REACH = 28;
    private static final int SAMPLES_PER_TICK = 24;
    private static final int MAX_FALLS = 12;
    private static final int MAX_SPRAY = 16;
    private static final int PARTICLES_PER_TICK = 24;
    private static final int FORGET_TICKS = 200;
    private static final int MAX_FALL = 64;
    private static final int CREST_TRIES = 48;
    private static final int CREST_PARTICLES = 6;

    private static final List<Spot> falls = new ArrayList<>();
    private static final List<Spot> spray = new ArrayList<>();
    private static int ticks;

    private WaterAmbience() {
    }

    private static final class Spot {
        final BlockPos pos;
        final int size;
        int seen;
        int nextSound;

        Spot(BlockPos pos, int size, int seen) {
            this.pos = pos;
            this.size = size;
            this.seen = seen;
        }
    }

    public static void tick(MinecraftClient client) {
        ClientWorld world = client.world;
        RiverFlow.clientInMiddleEarth = world != null && world.getRegistryKey() == DimensionRegistryME.ME_WORLD_KEY;
        if (!RiverFlow.clientInMiddleEarth || client.player == null || client.isPaused()) return;
        if (MeOptions.riverFlow() < 2) {
            falls.clear();
            spray.clear();
            return;
        }
        ticks++;
        Random random = world.getRandom();
        BlockPos player = client.player.getBlockPos();
        for (int i = 0; i < SAMPLES_PER_TICK; i++) look(world, player.getX() + random.nextBetween(-REACH, REACH), player.getZ() + random.nextBetween(-REACH, REACH));
        int budget = PARTICLES_PER_TICK;
        budget = emitFalls(world, random, player, budget);
        emitSpray(world, random, player, budget);
        emitCrests(world, random, player);
    }

    // a few droplets thrown up where a crest is passing over open water near the shore
    private static void emitCrests(ClientWorld world, Random random, BlockPos player) {
        long time = world.getTime();
        int sea = MiddleEarthChunkGenerator.WATER_HEIGHT, made = 0;
        BlockPos.Mutable at = new BlockPos.Mutable();
        for (int i = 0; i < CREST_TRIES && made < CREST_PARTICLES; i++) {
            float x = player.getX() + random.nextBetween(-REACH, REACH) + random.nextFloat();
            float z = player.getZ() + random.nextBetween(-REACH, REACH) + random.nextFloat();
            float d = RiverFlow.shoreField(x, z);
            if (d < 1.5f || d > 9f) continue;
            float q = RiverFlow.wavePhase(x, z, d, time);
            if (q > 0.03f && q < 0.97f) continue;
            at.set(x, sea, z);
            if (!world.getFluidState(at).isIn(FluidTags.WATER) || !world.isAir(at.up()) || !RiverFlow.seaWater(at.getX(), at.getZ())) continue;
            world.addParticleClient(random.nextInt(4) == 0 ? ParticleTypes.BUBBLE_POP : ParticleTypes.SPLASH, x, sea + 0.92, z,
                    (random.nextDouble() - 0.5) * 0.03, 0.02 + random.nextDouble() * 0.03, (random.nextDouble() - 0.5) * 0.03);
            made++;
        }
    }

    private static void look(ClientWorld world, int x, int z) {
        int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z) - 1;
        BlockPos.Mutable at = new BlockPos.Mutable(x, top, z);
        FluidState fluid = world.getFluidState(at);
        if (fluid.isIn(FluidTags.WATER) && fluid.contains(FlowableFluid.FALLING) && fluid.get(FlowableFluid.FALLING)) {
            int size = 0;
            while (size < MAX_FALL) {
                at.move(0, -1, 0);
                FluidState below = world.getFluidState(at);
                if (!below.isIn(FluidTags.WATER) || !below.contains(FlowableFluid.FALLING) || !below.get(FlowableFluid.FALLING)) break;
                size++;
            }
            if (size >= 2) remember(falls, MAX_FALLS, at.toImmutable().up(), size);
            return;
        }
        // sea spray: a rock or cliff standing at the sea's edge, with open sea beside it
        BlockState block = world.getBlockState(at);
        int sea = MiddleEarthChunkGenerator.WATER_HEIGHT;
        if (top < sea - 1 || top > sea + 12 || block.isAir() || !block.getFluidState().isEmpty()) return;
        MiddleEarthMapRuntime map;
        try {
            map = MiddleEarthMapRuntime.getInstance();
        } catch (RuntimeException e) {
            return;
        }
        if (map == null || Coasts.seaAt(map, x, z) == null) return;
        for (int d = 0; d < 4; d++) {
            int dx = d == 0 ? 1 : d == 1 ? -1 : 0, dz = d == 2 ? 1 : d == 3 ? -1 : 0;
            BlockPos water = new BlockPos(x + dx, sea, z + dz);
            if (!world.getFluidState(water).isIn(FluidTags.WATER) || !world.getFluidState(water.add(dx * 4, 0, dz * 4)).isIn(FluidTags.WATER)) continue;
            remember(spray, MAX_SPRAY, water, Math.max(1, top - sea));
            return;
        }
    }

    private static void remember(List<Spot> spots, int max, BlockPos pos, int size) {
        for (Spot s : spots) {
            if (s.pos.getSquaredDistance(pos) < 9) {
                s.seen = ticks;
                return;
            }
        }
        if (spots.size() >= max) spots.removeFirst();
        spots.add(new Spot(pos, size, ticks));
    }

    private static int emitFalls(ClientWorld world, Random random, BlockPos player, int budget) {
        falls.removeIf(s -> ticks - s.seen > FORGET_TICKS || !s.pos.isWithinDistance(player, REACH + 8));
        for (Spot s : falls) {
            int n = Math.min(budget, 1 + s.size / 8);
            for (int i = 0; i < n; i++) {
                double x = s.pos.getX() + random.nextDouble(), y = s.pos.getY() + 0.9, z = s.pos.getZ() + random.nextDouble();
                world.addParticleClient(i % 3 == 0 ? ParticleTypes.CLOUD : ParticleTypes.SPLASH, x, y, z,
                        (random.nextDouble() - 0.5) * 0.1, 0.05 + random.nextDouble() * 0.04 * Math.min(4, s.size / 4.0), (random.nextDouble() - 0.5) * 0.1);
            }
            budget -= n;
            if (ticks >= s.nextSound) {
                float volume = Math.min(2.5f, 0.4f + s.size / 16f);
                world.playSoundClient(s.pos.getX() + 0.5, s.pos.getY() + 0.5, s.pos.getZ() + 0.5, SoundEvents.BLOCK_WATER_AMBIENT, SoundCategory.AMBIENT, volume,
                        0.6f + random.nextFloat() * 0.2f - Math.min(0.3f, s.size / 100f), false);
                s.nextSound = ticks + 30 + random.nextInt(20);
            }
            if (budget <= 0) break;
        }
        return budget;
    }

    // spray bursts as a wave's crest reaches the rock (the same clock as the waves terrain.fsh draws), with the crash
    // of the nearest break heard
    private static void emitSpray(ClientWorld world, Random random, BlockPos player, int budget) {
        spray.removeIf(s -> ticks - s.seen > FORGET_TICKS || !s.pos.isWithinDistance(player, REACH + 8));
        long time = world.getTime();
        Spot heard = null;
        for (Spot s : spray) {
            if (budget <= 0) break;
            float x = s.pos.getX() + 0.5f, z = s.pos.getZ() + 0.5f, d = RiverFlow.shoreField(x, z);
            if (RiverFlow.wavePhase(x, z, d, time) >= RiverFlow.wavePhase(x, z, d, time - 1)) continue;
            int n = Math.min(budget, 6 + Math.min(10, s.size));
            for (int i = 0; i < n; i++) {
                double px = s.pos.getX() + random.nextDouble(), y = s.pos.getY() + 1, pz = s.pos.getZ() + random.nextDouble();
                world.addParticleClient(i % 2 == 0 ? ParticleTypes.CLOUD : ParticleTypes.SPLASH, px, y, pz,
                        (random.nextDouble() - 0.5) * 0.08, 0.08 + random.nextDouble() * 0.03 * Math.min(6, s.size), (random.nextDouble() - 0.5) * 0.08);
            }
            budget -= n;
            if (heard == null || s.pos.getSquaredDistance(player) < heard.pos.getSquaredDistance(player)) heard = s;
        }
        if (heard != null) {
            world.playSoundClient(heard.pos.getX() + 0.5, heard.pos.getY() + 0.5, heard.pos.getZ() + 0.5, SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED,
                    SoundCategory.AMBIENT, Math.min(0.8f, 0.25f + heard.size / 20f), 0.5f + random.nextFloat() * 0.15f, false);
        }
    }
}
