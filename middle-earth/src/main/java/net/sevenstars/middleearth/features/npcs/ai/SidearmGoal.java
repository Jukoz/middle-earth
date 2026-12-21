package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.pathing.Path;
import net.sevenstars.middleearth.features.npcs.NpcEntity;

// An archer draws its blade on an enemy that gets close, and takes up its bow again once that one is off or cannot be walked up to
// Swaps and is done, the ranged and melee goals each start on what is in the hand. Vanilla mobs keep to one weapon
public class SidearmGoal extends Goal {
    // Blocks to the enemy, apart so that it does not swap back and forth at one distance
    private static final double DRAW = 4;
    private static final double SHEATHE = 8;
    // Ticks between looks: one can cost a search
    private static final int INTERVAL = 10;

    private final NpcEntity npc;

    public SidearmGoal(NpcEntity npc) {
        this.npc = npc;
    }

    @Override
    public boolean canStart() {
        return (npc.age + npc.getId()) % INTERVAL == 0 && npc.hasSidearm() && npc.fights() && npc.holdsRanged() == isMelee(npc.getTarget());
    }

    @Override
    public boolean shouldContinue() {
        return false;
    }

    @Override
    public void start() {
        npc.swapSidearm();
    }

    private boolean isMelee(LivingEntity enemy) {
        double reach = npc.holdsRanged() ? DRAW : SHEATHE;
        if(npc.squaredDistanceTo(enemy) > reach * reach)
            return false;
        Path path = npc.getNavigation().findPathTo(enemy, 1);
        return path != null && path.reachesTarget();
    }
}
