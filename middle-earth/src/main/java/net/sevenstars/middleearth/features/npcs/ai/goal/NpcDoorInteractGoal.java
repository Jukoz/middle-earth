package net.sevenstars.middleearth.features.npcs.ai.goal;

import net.minecraft.block.BlockState;
import net.minecraft.entity.ai.goal.LongDoorInteractGoal;
import net.minecraft.entity.mob.MobEntity;
import net.sevenstars.middleearth.block.registration.BlockRegistryME;

public class NpcDoorInteractGoal extends LongDoorInteractGoal {
    public NpcDoorInteractGoal(MobEntity mob, boolean delayedClose) {
        super(mob, delayedClose);
    }

    @Override
    protected void setDoorOpen(boolean open) {
        BlockState blockState = this.mob.getEntityWorld().getBlockState(this.doorPos);
        if(blockState.isOf(BlockRegistryME.TREATED_STEEL_DOOR))
            return;
        super.setDoorOpen(open);
    }
}
