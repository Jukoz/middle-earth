package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcTargets;

import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

// One who comes to a band ahead of the others waits a while for them, not to die there alone
public class CompanyGoal extends Goal {
    // Ticks it waits at most, and not twice running for the same enemy
    private static final int PATIENCE = 100;

    private final NpcEntity npc;
    private @Nullable LivingEntity waitedFor;
    private int left;

    public CompanyGoal(NpcEntity npc) {
        this.npc = npc;
        setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    @Override
    public boolean canStart() {
        return npc.getTarget() != waitedFor && waits();
    }

    @Override
    public boolean shouldContinue() {
        return npc.getTarget() == waitedFor && left > 0 && waits();
    }

    private boolean waits() {
        return npc.fights() && !npc.holdsRanged() && NpcTargets.isAhead(npc, npc.getTarget());
    }

    @Override
    public void start() {
        waitedFor = npc.getTarget();
        left = getTickCount(PATIENCE);
        npc.getNavigation().stop();
        // Still in the fight for the client, which would light its torch again
        npc.setAttacking(true);
    }

    @Override
    public void stop() {
        npc.setAttacking(false);
    }

    @Override
    public void tick() {
        left--;
        npc.getLookControl().lookAt(waitedFor, 30, 30);
    }
}
