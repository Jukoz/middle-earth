package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.sevenstars.middleearth.features.npcs.NpcAlarm;
import net.sevenstars.middleearth.features.npcs.NpcEntity;

import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

// One who comes to a band ahead of the others waits a while for them, not to die there alone
public class CompanyGoal extends Goal {
    // Ticks it waits at most, once for each enemy
    private static final int PATIENCE = 100;

    private final NpcEntity npc;
    private @Nullable LivingEntity enemy;
    private int left;

    public CompanyGoal(NpcEntity npc) {
        this.npc = npc;
        setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    @Override
    public boolean canStart() {
        return npc.getTarget() != enemy && waits();
    }

    @Override
    public boolean shouldContinue() {
        return npc.getTarget() == enemy && left > 0 && waits();
    }

    private boolean waits() {
        return npc.fights() && !npc.holdsRanged() && NpcAlarm.isAhead(npc, npc.getTarget());
    }

    @Override
    public void start() {
        enemy = npc.getTarget();
        left = getTickCount(PATIENCE);
        npc.getNavigation().stop();
    }

    @Override
    public void tick() {
        left--;
        npc.getLookControl().lookAt(enemy, 30, 30);
    }
}
