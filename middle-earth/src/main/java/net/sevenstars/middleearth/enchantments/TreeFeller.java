package net.sevenstars.middleearth.enchantments;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class TreeFeller {

    public static void afterBreak(World world, PlayerEntity player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
        int level = EnchantmentsME.getLevel(world, EnchantmentsME.TREE_FELLER, player.getMainHandStack());
        if (level > 0 && state.isIn(BlockTags.LOGS)) {
            BlockBreaking.breakExtra(world, player, state, findLogs(world, pos, level));
        }
    }

    private static Set<BlockPos> findLogs(World world, BlockPos mined, int level) {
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
}
