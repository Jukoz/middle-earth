package net.sevenstars.middleearth.enchantments;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ToolComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.stat.Stats;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class HewingAndFelling {

    public static void afterBreak(World world, PlayerEntity player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
        ItemStack stack = player.getMainHandStack();
        ToolComponent tool = stack.get(DataComponentTypes.TOOL);
        if (player.isCreative() || player.isSneaking() || tool == null || !tool.isCorrectForDrops(state)) {
            return;
        }

        float hardness = state.getBlock().getHardness();
        // Found before hewing, which can break the log that leads to the rest of the tree
        Set<BlockPos> logs = state.isIn(BlockTags.LOGS) ? findLogs(world, pos, stack) : Set.of();
        hew(world, player, pos, stack, hardness);
        for (BlockPos log : logs) {
            breakAndDamage(world, player, log, stack, hardness);
        }
    }

    private static void hew(World world, PlayerEntity player, BlockPos center, ItemStack stack, float hardness) {
        int level = EnchantmentsME.getLevel(world, EnchantmentsME.HEWING, stack);
        Direction facing = player.getHorizontalFacing();
        Direction along = player.getFacing().getAxis().isVertical() ? facing : Direction.UP;
        for (BlockPos pos : BlockArea.around(center, along, facing.rotateYClockwise(), level)) {
            breakAndDamage(world, player, pos, stack, hardness);
        }
    }

    private static Set<BlockPos> findLogs(World world, BlockPos mined, ItemStack stack) {
        int level = EnchantmentsME.getLevel(world, EnchantmentsME.TREE_FELLER, stack);
        if (level == 0) {
            return Set.of();
        }

        int limit = switch (level) {
            case 1 -> 16;
            case 2 -> 64;
            default -> 256;
        };
        // The mined log counts towards the limit
        int maxLogs = limit - 1;
        Set<BlockPos> logs = new LinkedHashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>(List.of(mined));
        while (!queue.isEmpty() && logs.size() < maxLogs) {
            BlockPos above = queue.poll().up();
            for (BlockPos pos : BlockPos.iterate(above.add(-2, 0, -2), above.add(2, 0, 2))) {
                if (logs.size() < maxLogs && world.getBlockState(pos).isIn(BlockTags.LOGS)) {
                    BlockPos log = pos.toImmutable();
                    if (logs.add(log)) queue.add(log);
                }
            }
        }
        return logs;
    }

    private static void breakAndDamage(World world, PlayerEntity player, BlockPos pos, ItemStack stack, float hardness) {
        // Read again for every block, the tool can break partway through
        ToolComponent tool = stack.get(DataComponentTypes.TOOL);
        BlockState state = world.getBlockState(pos);
        if (state.isAir() || tool == null || !tool.isCorrectForDrops(state) || state.getBlock().getHardness() > hardness) {
            return;
        }

        BlockEntity blockEntity = state.hasBlockEntity() ? world.getBlockEntity(pos) : null;
        if (!BlockProtection.canBreak(world, player, pos, state, blockEntity)) {
            return;
        }

        player.incrementStat(Stats.MINED.getOrCreateStat(state.getBlock()));
        Block.dropStacks(state, world, pos, blockEntity, player, stack);
        world.breakBlock(pos, false, player);
        stack.postMine(world, state, pos, player);
    }
}
