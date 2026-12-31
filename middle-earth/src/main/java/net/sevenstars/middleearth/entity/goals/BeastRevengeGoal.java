package net.sevenstars.middleearth.entity.goals;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.mob.MobEntity;
import net.sevenstars.middleearth.entity.beasts.AbstractBeastEntity;

// Vanilla revenge, but tamed beasts take none
public class BeastRevengeGoal extends RevengeGoal {
    private final AbstractBeastEntity beast;

    public BeastRevengeGoal(AbstractBeastEntity beast) {
        super(beast);
        this.beast = beast;
    }

    @Override
    public boolean canStart() {
        return !this.beast.isTame() && super.canStart();
    }

    // Vanilla puts a cleared target back while the goal runs
    @Override
    public boolean shouldContinue() {
        return !this.beast.isTame() && super.shouldContinue();
    }

    @Override
    protected void setMobEntityTarget(MobEntity mob, LivingEntity target) {
        if(!(mob instanceof AbstractBeastEntity other && other.isTame()))
            super.setMobEntityTarget(mob, target);
    }
}
