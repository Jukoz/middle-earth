package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.RangedAttackMob;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.util.Hand;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.classes.data.Gear;

// Raises the off-hand shield against a shooter and lowers it within reach, so that the melee goal can strike
// Holds no control, as the melee goal keeps walking and striking with the shield up. Vanilla has no goal that raises a shield
public class ShieldGoal extends Goal {
    private final NpcEntity npc;

    public ShieldGoal(NpcEntity npc) {
        this.npc = npc;
    }

    private static boolean shoots(LivingEntity target) {
        LivingEntity rider = target.getControllingPassenger();
        return target instanceof RangedAttackMob || target.isHolding(Gear::isRanged) || rider != null && shoots(rider);
    }

    private boolean wants() {
        LivingEntity target = npc.getTarget();
        return npc.fights() && npc.getOffHandStack().contains(DataComponentTypes.BLOCKS_ATTACKS)
                && !npc.holdsRanged() && shoots(target) && !npc.isInAttackRange(target);
    }

    @Override
    public boolean canStart() {
        return npc.age >= npc.shieldDownUntil() && wants();
    }

    @Override
    public boolean shouldContinue() {
        return npc.isUsingItem() && wants();
    }

    @Override
    public void start() {
        npc.setCurrentHand(Hand.OFF_HAND);
    }

    @Override
    public void stop() {
        if(npc.isUsingItem() && npc.getActiveHand() == Hand.OFF_HAND)
            npc.clearActiveItem();
    }
}
