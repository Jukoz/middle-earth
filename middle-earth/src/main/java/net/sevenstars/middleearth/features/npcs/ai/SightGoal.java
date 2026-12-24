package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.sevenstars.middleearth.features.npcs.NpcAlarm;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;

// Vanilla's goal never asks the home point: this one keeps to the sight ring round it. A sleeper sees nothing
public class SightGoal extends ActiveTargetGoal<LivingEntity> {
    // Ticks it keeps an enemy out of sight, as vanilla's revenge goal does
    static final int UNSEEN = 300;

    private final NpcEntity npc;

    public SightGoal(NpcEntity npc) {
        super(npc, LivingEntity.class, true, (target, world) -> NpcSchedule.inSight(npc, target));
        this.npc = npc;
    }

    @Override
    public boolean canStart() {
        return npc.isFighter() && !npc.isSleeping() && super.canStart();
    }

    // Vanilla takes the nearest, which would bring everybody on the same one
    @Override
    protected void findClosestTarget() {
        double range = getFollowRange();
        targetEntity = NpcAlarm.pick(npc, getServerWorld(npc).getTargets(LivingEntity.class, targetPredicate.setBaseMaxDistance(range), npc, getSearchBox(range)).stream()).orElse(null);
    }

    // One further off is let go for one it would pass by
    @Override
    public boolean shouldContinue() {
        LivingEntity enemy = npc.getTarget();
        boolean passes = enemy != null && !npc.isInRange(enemy, NpcAlarm.BESIDE)
                && !getServerWorld(npc).getTargets(LivingEntity.class, targetPredicate, npc, npc.getBoundingBox().expand(NpcAlarm.BESIDE)).isEmpty();
        return !passes && super.shouldContinue();
    }

    // Kept when something else clears it, and a while out of sight: the safe way round can hide the enemy
    @Override
    public void start() {
        super.start();
        target = targetEntity;
        maxTimeWithoutVisibility = UNSEEN;
    }
}
