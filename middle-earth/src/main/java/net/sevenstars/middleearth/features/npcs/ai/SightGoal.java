package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.sevenstars.middleearth.features.npcs.NpcAlarm;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;

import java.util.Optional;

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
        targetEntity = pick(getFollowRange()).orElse(null);
    }

    // It turns from one out of its reach on the nearest at hand, not to pass that by or take its blows
    @Override
    public boolean shouldContinue() {
        LivingEntity enemy = npc.getTarget();
        if(enemy != null && !npc.isInAttackRange(enemy))
            pick(NpcAlarm.AT_HAND).filter(other -> other != enemy && NpcAlarm.isAtHand(npc, other)).ifPresent(other -> {
                targetEntity = other;
                start();
            });
        return super.shouldContinue();
    }

    // The range is of the box searched, whose corners reach further
    private Optional<LivingEntity> pick(double range) {
        return NpcAlarm.pick(npc, getServerWorld(npc).getTargets(LivingEntity.class, targetPredicate.setBaseMaxDistance(getFollowRange()), npc, getSearchBox(range)).stream());
    }

    // Kept when something else clears it, and a while out of sight: the safe way round can hide the enemy
    @Override
    public void start() {
        super.start();
        target = targetEntity;
        maxTimeWithoutVisibility = UNSEEN;
    }
}
