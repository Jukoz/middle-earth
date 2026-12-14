package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.RangedAttackMob;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.item.RangedWeaponItem;
import net.minecraft.util.Hand;
import net.sevenstars.middleearth.features.npcs.NpcEntity;

// Raises the off-hand shield against an enemy that shoots, and lowers it within reach so that the melee goal can strike.
// It holds no control: the melee goal keeps walking and striking while the shield is up. Vanilla has no goal that raises a shield
public class ShieldGoal extends Goal {
    // Ticks a shield stays down once a blow has knocked it down, as an axe's 5 seconds on a player
    private static final int DISABLED_TICKS = 100;

    private final NpcEntity npc;
    // The age from which it may be raised again
    private int disabledUntil;

    public ShieldGoal(NpcEntity npc) {
        this.npc = npc;
    }

    private static boolean shoots(LivingEntity target) {
        return target instanceof RangedAttackMob || target.isHolding(stack -> stack.getItem() instanceof RangedWeaponItem);
    }

    private boolean wants() {
        LivingEntity target = npc.getTarget();
        return target != null && npc.getOffHandStack().contains(DataComponentTypes.BLOCKS_ATTACKS) && npc.stance() == NpcEntity.Stance.FIGHT
                && !RangedGoal.holdsRanged(npc) && shoots(target) && !npc.isInAttackRange(target);
    }

    @Override
    public boolean canStart() {
        return npc.age >= disabledUntil && wants();
    }

    // Something other than this goal lowered it, an axe's blow as the shield took it
    @Override
    public boolean shouldContinue() {
        if(!npc.isUsingItem()) {
            disabledUntil = npc.age + DISABLED_TICKS;
            return false;
        }
        return wants();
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
