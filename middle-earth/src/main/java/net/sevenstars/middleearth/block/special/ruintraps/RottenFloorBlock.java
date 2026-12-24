package net.sevenstars.middleearth.block.special.ruintraps;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

// Flagstones gone dark and wet over the flooded hollow beneath. Stood on, they groan and drip into the dark below, and a second later the whole
// joined stretch of rotten floor gives way into the water
public class RottenFloorBlock extends Block {
    public static final MapCodec<RottenFloorBlock> CODEC = createCodec(RottenFloorBlock::new);
    private static final int DELAY = 20;
    private static final int MAX_SPAN = 24;

    public RottenFloorBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    public void onSteppedOn(World world, BlockPos pos, BlockState state, Entity entity) {
        if (world instanceof ServerWorld server && entity instanceof PlayerEntity player && !player.isSpectator()
                && !server.getBlockTickScheduler().isQueued(pos, this)) {
            world.playSound(null, pos, SoundEvents.BLOCK_POINTED_DRIPSTONE_LAND, SoundCategory.BLOCKS, 1.0f, 0.5f);
            world.playSound(null, pos, SoundEvents.BLOCK_POINTED_DRIPSTONE_DRIP_WATER, SoundCategory.BLOCKS, 1.0f, 0.7f);
            server.spawnParticles(ParticleTypes.FALLING_WATER, pos.getX() + 0.5, pos.getY() - 0.05, pos.getZ() + 0.5, 8, 0.4, 0.0, 0.4, 0.0);
            server.scheduleBlockTick(pos, this, DELAY);
        }
        super.onSteppedOn(world, pos, state, entity);
    }

    @Override
    protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(pos);
        seen.add(pos);
        world.playSound(null, pos, SoundEvents.BLOCK_DEEPSLATE_BRICKS_BREAK, SoundCategory.BLOCKS, 1.5f, 0.5f);
        while (!queue.isEmpty() && seen.size() <= MAX_SPAN) {
            BlockPos at = queue.poll();
            world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, state), at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 8, 0.3, 0.2, 0.3, 0.05);
            world.setBlockState(at, world.getBlockState(at.down()).isOf(Blocks.WATER) ? Blocks.WATER.getDefaultState() : Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
            for (Direction direction : Direction.Type.HORIZONTAL) {
                BlockPos next = at.offset(direction);
                if (world.getBlockState(next).isOf(this) && seen.add(next)) queue.add(next);
            }
        }
    }
}
