package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.mob.MobEntity;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcTargets;

import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

// One thrown off its mount gets back on, unless an enemy is at hand
public class RemountGoal extends Goal {
    // Blocks
    private static final double RANGE = 24;
    private static final double MOUNTING_GAP = 1;
    // Ticks between walks, as the mount moves too
    private static final int REPATH = 10;

    private final NpcEntity npc;
    private final double speed;
    private @Nullable MobEntity mount;
    private int repath;

    public RemountGoal(NpcEntity npc, double speed) {
        this.npc = npc;
        this.speed = speed;
        setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    @Override
    public boolean canStart() {
        mount = npc.lostMount().boardable(npc);
        return mount != null && npc.isInRange(mount, RANGE)
                && !npc.hasVehicle() && (npc.getTarget() == null || !NpcTargets.isAtHand(npc, npc.getTarget()));
    }

    @Override
    public void start() {
        repath = 0;
    }

    @Override
    public void stop() {
        npc.getNavigation().stop();
    }

    @Override
    public void tick() {
        npc.getLookControl().lookAt(mount, 30, 30);
        if(npc.getBoundingBox().squaredMagnitude(mount.getBoundingBox()) <= MOUNTING_GAP * MOUNTING_GAP) {
            npc.getNavigation().stop();
            // Refused for the first three seconds after a fall
            npc.startRiding(mount);
        }
        else if(--repath <= 0) {
            repath = getTickCount(REPATH);
            npc.getNavigation().startMovingTo(mount, speed);
        }
    }
}
