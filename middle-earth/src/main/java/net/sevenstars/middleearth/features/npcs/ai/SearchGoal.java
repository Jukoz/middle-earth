package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.ai.goal.TrackTargetGoal;
import net.sevenstars.middleearth.features.npcs.NpcAlarm;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;

import java.util.EnumSet;

// A fighter with nobody left to fight goes after an enemy its site was called about, out of sight and out of its bed too
public class SearchGoal extends TrackTargetGoal {
    private final NpcEntity npc;

    public SearchGoal(NpcEntity npc) {
        super(npc, true);
        this.npc = npc;
        setControls(EnumSet.of(Control.TARGET));
        // As SightGoal's
        setMaxTimeWithoutVisibility(300);
    }

    @Override
    protected double getFollowRange() {
        return NpcSchedule.CHASE_RADIUS;
    }

    @Override
    public boolean canStart() {
        if(!npc.isFighter() || npc.getTarget() != null)
            return false;
        target = NpcAlarm.wanted(npc).orElse(null);
        return target != null;
    }

    @Override
    public void start() {
        npc.alarm().answer(npc, target);
        super.start();
    }
}
