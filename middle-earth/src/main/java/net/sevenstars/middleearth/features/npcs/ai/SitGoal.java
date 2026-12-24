package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;
import net.sevenstars.middleearth.block.special.SeatBlock;
import net.sevenstars.middleearth.entity.seat.SeatEntity;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;
import net.sevenstars.middleearth.features.npcs.settlement.Duties;
import net.sevenstars.middleearth.utils.ItemTagsME;

import java.util.EnumSet;

// Sits on the seat it has gone to, every other time with something to eat, until its time there is over
public class SitGoal extends Goal {
    // Ticks of chewing, ended before the food would be eaten up, and between two bites
    private static final int BITE = 24, REST = 60, REST_SPREAD = 100;

    private final NpcEntity npc;
    private boolean eats;
    private long next;

    public SitGoal(NpcEntity npc) {
        this.npc = npc;
        setControls(EnumSet.of(Control.MOVE, Control.JUMP));
    }

    // One loaded on a seat has no time left there: it takes the goal up to get off
    @Override
    public boolean canStart() {
        return sits() || stays() && npc.getNavigation().isIdle() && npc.isInPositionTargetRange() && SeatBlock.isFree(npc.getEntityWorld(), npc.getPositionTarget());
    }

    @Override
    public boolean shouldContinue() {
        return sits() && stays();
    }

    private boolean sits() {
        return npc.getVehicle() instanceof SeatEntity;
    }

    private boolean stays() {
        return npc.getTarget() == null && npc.duties().doing(Duties.Kind.SIT) && NpcSchedule.atPlace(npc);
    }

    @Override
    public void start() {
        if(!sits())
            SeatBlock.seat(npc.getEntityWorld(), npc.getPositionTarget(), npc);
        eats = npc.getRandom().nextBoolean();
        if(eats)
            Registries.ITEM.getRandomEntry(ItemTagsME.NPC_MEALS, npc.getRandom()).ifPresent(meal -> npc.takeUp(meal.value()));
        next = npc.getEntityWorld().getTime() + REST;
    }

    @Override
    public void tick() {
        long now = npc.getEntityWorld().getTime();
        if(!eats || now < next)
            return;
        if(npc.isUsingItem()) {
            npc.clearActiveItem();
            next = now + REST + npc.getRandom().nextInt(REST_SPREAD + 1);
        } else {
            npc.setCurrentHand(Hand.MAIN_HAND);
            next = now + BITE;
        }
    }

    @Override
    public void stop() {
        npc.clearActiveItem();
        npc.putAway();
        npc.stopRiding();
    }
}
