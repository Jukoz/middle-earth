package net.sevenstars.api.entity.ai.brain.task;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.WalkTarget;
import net.minecraft.entity.ai.brain.task.SingleTickTask;
import net.minecraft.entity.ai.brain.task.TaskTriggerer;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.Predicate;

public class MoveTowardsBlockTask {

    private static final int DEFAULT_HORIZONTAL_RADIUS = 12;
    private static final int DEFAULT_VERTICAL_RADIUS = 7;

    public static SingleTickTask<LivingEntity> create(float speed, TagKey<Block> blockTag) {
        return create(speed, state -> state.isIn(blockTag), null);
    }

    public static SingleTickTask<LivingEntity> create(float speed, Block block) {
        return create(speed, state -> isValidBlock(state, block), null);
    }

    public static SingleTickTask<LivingEntity> create(float speed, Block block, Block lowPrioBlock) {
        return create(speed, state -> isValidBlock(state, block), state -> isValidBlock(state, lowPrioBlock));
    }

    private static SingleTickTask<LivingEntity> create(float speed, Predicate<BlockState> wanted, @Nullable Predicate<BlockState> fallback) {
        return TaskTriggerer.task((context) -> {
            return context.group(context.queryMemoryAbsent(MemoryModuleType.WALK_TARGET)).apply(context, (walkTarget) -> {
                return (world, entity, time) -> {
                    if (!entity.isOnGround()) {
                        return false;
                    }
                    walkTarget.remember(Optional.ofNullable(findTargetPos(entity, wanted, fallback)).map(pos -> new WalkTarget(pos, speed, 0)));
                    return true;
                };
            });
        });
    }

    private static boolean isValidBlock(BlockState blockState, Block block) {
        if(blockState.isOf(block)) {
            if(block == Blocks.SWEET_BERRY_BUSH) {
                return EatBerriesTask.isRipeBush(blockState);
            }
            return true;
        }

        return false;
    }

    @Nullable
    private static BlockPos findTargetPos(LivingEntity entity, Predicate<BlockState> wanted, @Nullable Predicate<BlockState> fallback) {
        World world = entity.getEntityWorld();
        BlockPos fallbackPos = null;

        // Own level first, then one up, one down, two up...
        for(int step = 0; step <= 2 * DEFAULT_VERTICAL_RADIUS; step++) {
            int offset = step % 2 == 0 ? -step / 2 : (step + 1) / 2;
            BlockPos pos = scanYLevel(entity, entity.getBlockY() + offset, wanted, fallback);
            if(pos != null && wanted.test(world.getBlockState(pos))) {
                return pos;
            }
            if(fallbackPos == null) {
                fallbackPos = pos;
            }
        }
        return fallbackPos;
    }

    @Nullable
    private static BlockPos scanYLevel(LivingEntity entity, int y, Predicate<BlockState> wanted, @Nullable Predicate<BlockState> fallback) {
        World world = entity.getEntityWorld();
        int x = entity.getBlockX();
        int z = entity.getBlockZ();
        BlockPos fallbackPos = null;

        // Spirals outwards in diamond rings
        for(int i = 0; i <= DEFAULT_HORIZONTAL_RADIUS; i++) {
            for(int j = 0; j < 4 * i + 4; j++) {
                BlockPos pos = new BlockPos(x, y, z);
                BlockState state = world.getBlockState(pos);
                if(wanted.test(state)) {
                    return pos;
                }
                if(fallback != null && fallbackPos == null && fallback.test(state)) {
                    fallbackPos = pos;
                }
                x += j <= i || j > 3 * i + 2 ? 1 : -1;
                if(j > 0) {
                    z += j <= 2 * i + 1 ? 1 : -1;
                }
            }
        }
        return fallbackPos;
    }
}
