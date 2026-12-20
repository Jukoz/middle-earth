package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.RangedAttackMob;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.item.RangedWeaponItem;
import net.minecraft.util.Hand;
import net.sevenstars.middleearth.features.npcs.NpcEntity;

// Raises the off-hand shield against a shooter and lowers it within reach, so that the melee goal can strike
// Holds no control, as the melee goal keeps walking and striking with the shield up. Vanilla has no goal that raises a shield
public class ShieldGoal extends Goal {
    private final NpcEntity npc;

    public ShieldGoal(NpcEntity npc) {
        this.npc = npc;
    }

    private static boolean shoots(LivingEntity target) {
        return target instanceof RangedAttackMob || target.isHolding(stack -> stack.getItem() instanceof RangedWeaponItem);
    }

    private boolean wants() {
        LivingEntity target = npc.getTarget();
        return npc.fights() && npc.getOffHandStack().contains(DataComponentTypes.BLOCKS_ATTACKS)
                && !RangedGoal.holdsRanged(npc) && shoots(target) && !npc.isInAttackRange(target);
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
