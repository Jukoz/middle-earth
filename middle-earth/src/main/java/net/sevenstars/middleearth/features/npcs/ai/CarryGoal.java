package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.item.Items;
import net.sevenstars.middleearth.features.npcs.NpcEntity;

// Holds what it brings home from an errand on the way. It is only shown
public class CarryGoal extends Goal {
    private final NpcEntity npc;

    public CarryGoal(NpcEntity npc) {
        this.npc = npc;
    }

    @Override
    public boolean canStart() {
        return npc.getTarget() == null && npc.duties().load() != Items.AIR;
    }

    @Override
    public void start() {
        npc.takeUp(npc.duties().load());
    }

    @Override
    public void stop() {
        npc.putAway();
    }
}
