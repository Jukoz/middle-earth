package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.util.Hand;
import net.sevenstars.middleearth.features.npcs.NpcEntity;

import java.util.EnumSet;

// A cornered commoner stands its ground: it faces an enemy that is close and strikes one within reach, and never walks at it. Vanilla's melee goal chases
public class StandGoal extends Goal {
    // Blocks within which the threat holds it where it stands; further off it goes about its day
    private static final double CLOSE = 8;
    // Ticks between blows, as vanilla's melee goal
    private static final int INTERVAL = 20;

    private final NpcEntity npc;
    private int cooldown;

    public StandGoal(NpcEntity npc) {
        this.npc = npc;
        setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    @Override
    public boolean canStart() {
        LivingEntity threat = npc.getTarget();
        return threat != null && threat.isAlive() && npc.stance() == NpcEntity.Stance.STAND && npc.squaredDistanceTo(threat) < CLOSE * CLOSE;
    }

    @Override
    public void start() {
        npc.getNavigation().stop();
        cooldown = 0;
    }

    @Override
    public boolean shouldRunEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity threat = npc.getTarget();
        if(threat == null)
            return;
        npc.lookAtEntity(threat, 30, 30);
        npc.getLookControl().lookAt(threat, 30, 30);
        if(--cooldown <= 0 && npc.isInAttackRange(threat) && npc.getVisibilityCache().canSee(threat)) {
            cooldown = INTERVAL;
            npc.swingHand(Hand.MAIN_HAND);
            npc.tryAttack(getServerWorld(npc), threat);
        }
    }
}
