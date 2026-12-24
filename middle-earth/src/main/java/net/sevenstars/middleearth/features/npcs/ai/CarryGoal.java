package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.item.Item;
import net.sevenstars.middleearth.features.npcs.NpcEntity;

import java.util.Optional;

// Holds what it takes along: home what an errand brought in, to a seat its meal, or nothing among friends. It is only shown
// With no controls, as it runs beside the walk and the seat: no goal that takes a tool up runs at such a place
public class CarryGoal extends Goal {
    private final NpcEntity npc;
    private Optional<Item> held = Optional.empty();

    public CarryGoal(NpcEntity npc) {
        this.npc = npc;
    }

    @Override
    public boolean canStart() {
        return npc.getTarget() == null && npc.duties().load().isPresent();
    }

    @Override
    public boolean shouldContinue() {
        return canStart() && npc.duties().load().equals(held);
    }

    @Override
    public void start() {
        held = npc.duties().load();
        npc.takeUp(held.orElseThrow());
    }

    @Override
    public void stop() {
        npc.putAway();
    }
}
