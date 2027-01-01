package net.sevenstars.api.entity.ai.brain.task;

import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.WalkTarget;
import net.minecraft.entity.ai.brain.task.SingleTickTask;
import net.minecraft.entity.ai.brain.task.TaskTriggerer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.Predicate;

public class MoveTowardsBlockTask {

    private static final int HORIZONTAL_RADIUS = 13;
    private static final int VERTICAL_RADIUS = 7;

    public static SingleTickTask<LivingEntity> create(float speed, Predicate<BlockState> wanted) {
        return create(speed, wanted, state -> false);
    }

    public static SingleTickTask<LivingEntity> create(float speed, Predicate<BlockState> wanted, Predicate<BlockState> fallback) {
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

    @Nullable
    private static BlockPos findTargetPos(LivingEntity entity, Predicate<BlockState> wanted, Predicate<BlockState> fallback) {
        World world = entity.getEntityWorld();
        BlockPos fallbackPos = null;

        // Own level first, then one up, one down, two up...
        for(int step = 0; step <= 2 * VERTICAL_RADIUS; step++) {
            int offset = step % 2 == 0 ? -step / 2 : (step + 1) / 2;
            BlockPos center = entity.getBlockPos().up(offset);
            for(BlockPos pos : BlockPos.iterateOutwards(center, HORIZONTAL_RADIUS, 0, HORIZONTAL_RADIUS)) {
                // Would go on into the corners of the square
                if(pos.getManhattanDistance(center) > HORIZONTAL_RADIUS) {
                    break;
                }
                BlockState state = world.getBlockState(pos);
                if(wanted.test(state)) {
                    return pos.toImmutable();
                }
                if(fallbackPos == null && fallback.test(state)) {
                    fallbackPos = pos.toImmutable();
                }
            }
        }
        return fallbackPos;
    }
}
