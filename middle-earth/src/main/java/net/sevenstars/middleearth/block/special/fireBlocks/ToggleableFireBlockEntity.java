package net.sevenstars.middleearth.block.special.fireBlocks;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.sevenstars.middleearth.client.particle.ParticleBudget;

public class ToggleableFireBlockEntity extends BlockEntity {
    private static final float SMOKE_CHANCE = 0.05f;

    public ToggleableFireBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public static void clientTick(World world, BlockPos pos, BlockState state, ToggleableFireBlockEntity campfire) {
        Random random = world.random;
        // About as often as a campfire, which crackles from random display ticks
        if (random.nextInt(400) == 0) {
            world.playSoundClient(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.BLOCK_CAMPFIRE_CRACKLE,
                    SoundCategory.BLOCKS, 0.5f + random.nextFloat(), random.nextFloat() * 0.7f + 0.6f, false);
        }
        // roll first so the camera and setting checks only run on the rare tick that would smoke
        if (random.nextFloat() < SMOKE_CHANCE
                && random.nextFloat() < ParticleBudget.scale(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, ParticleBudget.SMOKE_RANGE)
                && ParticleBudget.takeSmoke(world)) {
            for (int i = random.nextInt(2) + 2; i > 0; i--) {
                spawnSmokeParticle(world, pos, false);
            }
        }
    }

    public static void spawnSmokeParticle(World world, BlockPos pos, boolean lotsOfSmoke) {
        Random random = world.getRandom();
        world.addImportantParticleClient(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, (double)pos.getX() + 0.5 + random.nextDouble() / 3.0 * (double)(random.nextBoolean() ? 1 : -1), (double)pos.getY() + 0.5 + random.nextDouble() + random.nextDouble(), (double)pos.getZ() + 0.5 + random.nextDouble() / 3.0 * (double)(random.nextBoolean() ? 1 : -1), 0.0, 0.07, 0.0);
        if (lotsOfSmoke) {
            world.addParticleClient(ParticleTypes.SMOKE, (double)pos.getX() + 0.5 + random.nextDouble() / 4.0 * (double)(random.nextBoolean() ? 1 : -1), (double)pos.getY() + 1.0, (double)pos.getZ() + 0.5 + random.nextDouble() / 4.0 * (double)(random.nextBoolean() ? 1 : -1), 0.0, 0.005, 0.0);
        }
    }
}
