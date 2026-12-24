package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.server.world.ServerWorld;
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
        ServerWorld world = getServerWorld(npc);
        targetPredicate.setBaseMaxDistance(getFollowRange());
        targetEntity = NpcAlarm.pick(npc, world.getEntitiesByClass(LivingEntity.class, getSearchBox(getFollowRange()), other -> targetPredicate.test(world, npc, other)).stream()).orElse(null);
    }

    // Kept when something else clears it, and a while out of sight: the safe way round can hide the enemy
    @Override
    public void start() {
        super.start();
        target = targetEntity;
        maxTimeWithoutVisibility = UNSEEN;
    }
}
