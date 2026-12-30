package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.pathing.Path;
import net.sevenstars.middleearth.features.npcs.NpcEntity;

// An archer draws its blade on an enemy that gets close, and takes up its bow again once that one is dead, off or cannot be walked up to
// Swaps and is done, the ranged and melee goals each start on what is in the hand. Vanilla mobs keep to one weapon
public class SidearmGoal extends Goal {
    // Blocks to the enemy, apart so that it does not swap back and forth at one distance
    private static final double DRAW = 4;
    private static final double SHEATHE = 8;
    // Longest walk to it, in blocks: not off a wall and round by the gate
    private static final int WALK = 16;
    // Ticks between looks: one can cost a search. An archer that is come upon backs out of DRAW in eight. Even, as vanilla asks only on even ticks of the same count
    private static final int INTERVAL = 4;

    private final NpcEntity npc;

    public SidearmGoal(NpcEntity npc) {
        this.npc = npc;
    }

    @Override
    public boolean canStart() {
        return (npc.age + npc.getId()) % INTERVAL == 0 && npc.hasSidearm() && npc.holdsRanged() == wantsBlade();
    }

    @Override
    public boolean shouldContinue() {
        return false;
    }

    @Override
    public void start() {
        npc.swapSidearm();
    }

    private boolean wantsBlade() {
        if(!npc.fights())
            return false;
        LivingEntity enemy = npc.getTarget();
        // A passenger does not steer, so it strikes only what comes within reach
        if(npc.hasVehicle() && npc.getControllingVehicle() == null)
            return npc.isInAttackRange(enemy);
        double reach = npc.holdsRanged() ? DRAW : SHEATHE;
        if(npc.squaredDistanceTo(enemy) > reach * reach)
            return false;
        Path path = npc.getNavigation().findPathTo(enemy.getBlockPos(), 1, WALK);
        // None is searched for in mid-air, as when a blow knocks it up: it keeps what it holds
        // The one it is walking already comes back whatever its length
        return path == null ? !npc.holdsRanged() : path.reachesTarget() && path.getLength() <= WALK;
    }
}
