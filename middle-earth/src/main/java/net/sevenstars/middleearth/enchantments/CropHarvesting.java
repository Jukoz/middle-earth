package net.sevenstars.middleearth.enchantments;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.stat.Stats;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.ArrayList;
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
            List<BlockPos> crops = new ArrayList<>(List.of(center));
            if (!player.isSneaking()) {
                crops.addAll(BlockArea.around(center, facing, facing.rotateYClockwise(), harvestLevel));
            }

            for (BlockPos pos : crops) {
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

        player.incrementStat(Stats.MINED.getOrCreateStat(state.getBlock()));
        world.breakBlock(pos, false, player);
        if (replant) {
            // Replants even when no seed dropped
            takeSeed(drops, state.getPickStack(world, pos, false));
            world.setBlockState(pos, ((CropBlock) state.getBlock()).withAge(0));
            if (world.random.nextFloat() < EXPERIENCE_CHANCE) {
                state.getBlock().dropExperience(world, pos, world.random.nextBetween(1, MAX_EXPERIENCE));
            }
        }
        drops.forEach(drop -> Block.dropStack(world, pos, drop));
    }

    private static void takeSeed(List<ItemStack> drops, ItemStack seed) {
        drops.stream()
                .filter(drop -> drop.isOf(seed.getItem()))
                .findFirst()
                .ifPresent(drop -> drop.decrement(1));
    }
}
