package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.sevenstars.middleearth.features.npcs.NpcEntity;

// A commoner's target is its threat, an enemy that is after it, where a fighter's is any enemy in view
public class ThreatGoal extends ActiveTargetGoal<LivingEntity> {
    // In blocks
    private static final double RANGE = 16;
    // A player's intent is not known, so it counts when this close
    private static final double PLAYER_RANGE = 8;
    // One try in this many, so about once a second
    private static final int CHANCE = 20;

    private final NpcEntity npc;

    public ThreatGoal(NpcEntity npc) {
        super(npc, LivingEntity.class, CHANCE, true, false, null);
        this.npc = npc;
    }

    // A sleeper looks for nothing: a blow wakes it and names its threat
    @Override
    public boolean canStart() {
        return !npc.isFighter() && npc.getTarget() == null && !npc.isSleeping() && super.canStart();
    }

    // Let go once it is after someone else, or the player has moved off
    @Override
    public boolean shouldContinue() {
        if(npc.getTarget() != null && npc.onceASecond())
            turnOnNearer(npc.getTarget());
        LivingEntity threat = npc.getTarget();
        boolean after = threat instanceof MobEntity mob ? mob.getTarget() == npc : threat != null && npc.squaredDistanceTo(threat) < RANGE * RANGE;
        return after && super.shouldContinue();
    }

    // Another that comes after it while the first is further off
    private void turnOnNearer(LivingEntity threat) {
        findClosestTarget();
        if(targetEntity != null && npc.squaredDistanceTo(targetEntity) < npc.squaredDistanceTo(threat))
            start();
    }

    // Whose target it is costs a field read, so that comes first; vanilla's predicate then asks the relations and, last, the sight ray
    @Override
    protected void findClosestTarget() {
        ServerWorld world = getServerWorld(npc);
        MobEntity mob = world.getClosestEntity(world.getEntitiesByClass(MobEntity.class, npc.getBoundingBox().expand(RANGE), other -> other.getTarget() == npc),
                targetPredicate.setBaseMaxDistance(RANGE), npc, npc.getX(), npc.getEyeY(), npc.getZ());
        PlayerEntity player = world.getClosestPlayer(targetPredicate.setBaseMaxDistance(PLAYER_RANGE), npc, npc.getX(), npc.getEyeY(), npc.getZ());
        targetEntity = player != null && (mob == null || npc.squaredDistanceTo(player) < npc.squaredDistanceTo(mob)) ? player : mob;
    }
}
