package net.sevenstars.middleearth.enchantments;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.stat.Stats;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.rule.GameRules;

import java.util.List;

public class CropHarvesting {
    private static final float EXPERIENCE_CHANCE = 0.25f;
    private static final int MAX_EXPERIENCE = 3;

    public static ActionResult onUseBlock(PlayerEntity player, World world, Hand hand, BlockHitResult hitResult) {
        ItemStack stack = player.getStackInHand(hand);
        int harvestLevel = EnchantmentsME.getLevel(world, EnchantmentsME.HARVEST, stack);
        boolean replant = EnchantmentsME.getLevel(world, EnchantmentsME.YAVANNA_TOUCH, stack) > 0;
        BlockPos center = hitResult.getBlockPos();

        if ((harvestLevel == 0 && !replant) || !isMatureCrop(world.getBlockState(center))) {
            return ActionResult.PASS;
        }

        if (world instanceof ServerWorld serverWorld) {
            Direction facing = player.getHorizontalFacing();
            int areaLevel = player.isSneaking() ? 0 : harvestLevel;

            for (BlockPos pos : BlockArea.around(center, facing, facing.rotateYClockwise(), areaLevel)) {
                // The hoe can break partway through
                if (stack.isEmpty()) {
                    break;
                }
                BlockState state = world.getBlockState(pos);
                if (isMatureCrop(state) && BlockProtection.canBreak(world, player, pos, state, null)) {
                    harvest(serverWorld, player, pos, state, stack, replant);
                    stack.damage(1, player, hand);
                }
            }
        }
        return ActionResult.SUCCESS;
    }

    private static boolean isMatureCrop(BlockState state) {
        return state.getBlock() instanceof CropBlock crop && crop.isMature(state);
    }

    private static void harvest(ServerWorld world, PlayerEntity player, BlockPos pos, BlockState state, ItemStack stack, boolean replant) {
        List<ItemStack> drops = Block.getDroppedStacks(state, world, pos, null, player, stack);
        ItemStack seed = state.getPickStack(world, pos, false);

        player.incrementStat(Stats.MINED.getOrCreateStat(state.getBlock()));
        world.breakBlock(pos, false, player);
        if (replant) {
            takeSeed(drops, seed);
            world.setBlockState(pos, ((CropBlock) state.getBlock()).withAge(0));
            dropExperience(world, pos);
        }
        drops.forEach(drop -> Block.dropStack(world, pos, drop));
    }

    private static void dropExperience(ServerWorld world, BlockPos pos) {
        if (world.getGameRules().getValue(GameRules.DO_TILE_DROPS) && world.random.nextFloat() < EXPERIENCE_CHANCE) {
            ExperienceOrbEntity.spawn(world, Vec3d.ofCenter(pos), world.random.nextBetween(1, MAX_EXPERIENCE));
        }
    }

    private static void takeSeed(List<ItemStack> drops, ItemStack seed) {
        drops.stream()
                .filter(drop -> drop.isOf(seed.getItem()))
                .findFirst()
                .ifPresent(drop -> drop.decrement(1));
    }
}
