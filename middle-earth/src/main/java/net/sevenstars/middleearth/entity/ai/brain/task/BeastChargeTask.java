package net.sevenstars.middleearth.entity.ai.brain.task;

import com.google.common.collect.ImmutableMap;
import net.minecraft.entity.ai.brain.MemoryModuleState;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.task.MultiTickTask;
import net.minecraft.server.world.ServerWorld;
import net.sevenstars.middleearth.entity.beasts.AbstractBeastEntity;

public class BeastChargeTask extends MultiTickTask<AbstractBeastEntity> {
    public BeastChargeTask(int runtime) {
        super(
                ImmutableMap.of(
                        MemoryModuleType.ATTACK_TARGET,
                        MemoryModuleState.VALUE_PRESENT
                ),
                runtime
        );
    }

    @Override
    protected boolean shouldRun(ServerWorld world, AbstractBeastEntity entity) {
        return entity.getTarget() != null &&
                entity.getChargeTimeout() == 0  &&
                entity.canSee(entity.getTarget()) &&
                entity.canCharge();
    }

    @Override
    protected boolean shouldKeepRunning(ServerWorld world, AbstractBeastEntity entity, long time) {
        return entity.isCharging();
    }

    @Override
    protected void run(ServerWorld world, AbstractBeastEntity entity, long time) {
        entity.startCharge();
    }

    @Override
    protected void finishRunning(ServerWorld world, AbstractBeastEntity entity, long time) {
        entity.setCharging(false);
    }
}
