package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.TrackTargetGoal;
import net.sevenstars.middleearth.features.npcs.NpcAlarm;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;

import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.EnumSet;

// A fighter with nobody to fight goes after an enemy its site was called about, or one it hears, out of sight and out of its bed too
public class SearchGoal extends TrackTargetGoal {
    // Blocks at which it hears one through a wall
    private static final int HEARING = 12;
    // One try to hear in this many
    private static final int CHANCE = 10;

    private final NpcEntity npc;

    public SearchGoal(NpcEntity npc) {
        super(npc, true);
        this.npc = npc;
        setControls(EnumSet.of(Control.TARGET));
        setMaxTimeWithoutVisibility(SightGoal.UNSEEN);
    }

    @Override
    protected double getFollowRange() {
        return NpcSchedule.CALL_RADIUS;
    }

    @Override
    public boolean canStart() {
        if(!npc.isFighter() || npc.getTarget() != null)
            return false;
        target = NpcAlarm.wanted(npc).orElseGet(this::audible);
        return target != null;
    }

    // Of its own kind only: a beast in a cave below is no raid
    private @Nullable LivingEntity audible() {
        if(npc.getRandom().nextInt(CHANCE) != 0)
            return null;
        return npc.getEntityWorld().getEntitiesByClass(NpcEntity.class, npc.getBoundingBox().expand(HEARING), other -> other.isAlive() && NpcSchedule.inChase(npc, other) && npc.canTarget(other)).stream()
                .min(Comparator.comparingDouble(npc::squaredDistanceTo)).orElse(null);
    }

    @Override
    public void start() {
        npc.alarm().goFor(npc, target);
        super.start();
    }
}
