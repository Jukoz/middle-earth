package net.sevenstars.middleearth.enchantments;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class TreeFeller {

    public static void afterBreak(World world, PlayerEntity player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
        int level = EnchantmentsME.getLevel(world, EnchantmentsME.TREE_FELLER, player.getMainHandStack());
        if (level > 0 && state.isIn(BlockTags.LOGS) && BlockBreaking.canBreakExtra(player, state)) {
            BlockBreaking.breakExtra(player, state, findLogs(world, pos, level));
        }
    }

    private static List<BlockPos> findLogs(World world, BlockPos mined, int level) {
        int limit = switch (level) {
            case 1 -> 16;
            case 2 -> 64;
            default -> 256;
        };
        List<BlockPos> logs = new ArrayList<>();
        BlockPos.iterateRecursively(mined, Integer.MAX_VALUE, limit,
                (log, queue) -> BlockPos.iterate(log.add(-2, 1, -2), log.add(2, 1, 2)).forEach(pos -> queue.accept(pos.toImmutable())),
                pos -> {
                    // Already broken, but counts towards the limit
                    if (pos.equals(mined)) {
                        return BlockPos.IterationState.ACCEPT;
                    }
                    if (!world.getBlockState(pos).isIn(BlockTags.LOGS)) {
                        return BlockPos.IterationState.SKIP;
                    }
                    logs.add(pos);
                    return BlockPos.IterationState.ACCEPT;
                });
        return logs;
    }
}
