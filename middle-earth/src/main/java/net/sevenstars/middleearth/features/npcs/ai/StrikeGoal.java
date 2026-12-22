package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.sevenstars.middleearth.features.npcs.NpcEntity;

// Vanilla's melee goal for one that fights, with a weapon in each hand striking in turn and sooner
public class StrikeGoal extends MeleeAttackGoal {
    // Ticks taken off vanilla's 20 between blows, so that a dagger in the off hand is worth having
    private static final int DUAL_HASTE = 6;

    private final NpcEntity npc;

    // Not pausing when idle: that setting ends a fight with an enemy outside the home radius
    public StrikeGoal(NpcEntity npc, double speed) {
        super(npc, speed, false);
        this.npc = npc;
    }

    @Override
    public boolean canStart() {
        return npc.fights() && super.canStart();
    }

    // Vanilla ends it as the walk does, right beside the enemy, and starts it again no sooner than a second on
    @Override
    public boolean shouldContinue() {
        return super.shouldContinue() || npc.fights() && npc.getTarget().isAlive() && canStrike(npc.getTarget());
    }

    private boolean canStrike(LivingEntity target) {
        return npc.isInAttackRange(target) && npc.getVisibilityCache().canSee(target);
    }

    @Override
    protected boolean isCooledDown() {
        return getCooldown() <= (npc.dualWields() ? DUAL_HASTE : 0);
    }

    @Override
    protected void attack(LivingEntity target) {
        if(canAttack(target)) {
            resetCooldown();
            npc.strike(getServerWorld(npc), target);
        }
    }
}
