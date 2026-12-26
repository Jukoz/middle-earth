package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.mob.MobEntity;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;
import net.sevenstars.middleearth.features.npcs.NpcTargets;

import java.util.Optional;
import java.util.function.Predicate;

// Vanilla's goal never asks the home point: this one keeps to the sight ring round it. A sleeper sees nothing
public class SightGoal extends ActiveTargetGoal<LivingEntity> {
    // Ticks it keeps an enemy out of sight, as vanilla's revenge goal does
    static final int UNSEEN = 300;
    // Blocks by which another at hand has to be nearer, or it turns this way and that in a crowd
    private static final double NEARER = 1;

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
        targetEntity = pick(getFollowRange(), other -> true).orElse(null);
    }

    // It turns on the nearest that is better to fight now
    @Override
    public boolean shouldContinue() {
        LivingEntity enemy = npc.getTarget();
        if(enemy != null && !npc.isInAttackRange(enemy))
            pick(npc.holdsRanged() ? RangedGoal.RANGE : NpcTargets.AT_HAND, other -> isBetter(other, enemy)).ifPresent(other -> {
                targetEntity = other;
                start();
            });
        return super.shouldContinue();
    }

    // One at hand, the nearer, not to pass it by or take its blows. With none there an archer turns on one it can shoot from one it can't, or from one that is not after it on one that is
    private boolean isBetter(LivingEntity other, LivingEntity enemy) {
        if(NpcTargets.isAtHand(npc, other) || NpcTargets.isAtHand(npc, enemy))
            return npc.distanceTo(other) + NEARER < npc.distanceTo(enemy);
        return npc.holdsRanged() && canShoot(other) && (!canShoot(enemy) || isAfterIt(other) && !isAfterIt(enemy));
    }

    private boolean canShoot(LivingEntity enemy) {
        return npc.isInRange(enemy, RangedGoal.RANGE) && npc.getVisibilityCache().canSee(enemy);
    }

    private boolean isAfterIt(LivingEntity enemy) {
        return enemy instanceof MobEntity mob && mob.getTarget() == npc;
    }

    // The range is of the box searched, whose corners reach further
    private Optional<LivingEntity> pick(double range, Predicate<LivingEntity> wanted) {
        return NpcTargets.pick(npc, getServerWorld(npc).getTargets(LivingEntity.class, targetPredicate.setBaseMaxDistance(getFollowRange()), npc, getSearchBox(range)).stream().filter(wanted));
    }

    // Kept when something else clears it, and a while out of sight: the safe way round can hide the enemy
    @Override
    public void start() {
        super.start();
        target = targetEntity;
        maxTimeWithoutVisibility = UNSEEN;
    }
}
