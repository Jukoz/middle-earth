package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.block.special.SeatBlock;
import net.sevenstars.middleearth.entity.seat.SeatEntity;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;
import net.sevenstars.middleearth.features.npcs.settlement.Duties;
import net.sevenstars.middleearth.utils.ItemTagsME;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

// Sits on the seat it has gone to, and eats what it has brought, until its time there is over
public class SitGoal extends Goal {
    // Ticks of chewing at most, and between two bites
    private static final int BITE = 24, REST = 60, REST_SPREAD = 100;

    private final NpcEntity npc;
    // Where it stood, null for one loaded on the seat
    private @Nullable Vec3d from;
    private long next;

    public SitGoal(NpcEntity npc) {
        this.npc = npc;
        setControls(EnumSet.of(Control.MOVE, Control.JUMP));
    }

    // One loaded on a seat has no time left there: it takes the goal up to get off
    @Override
    public boolean canStart() {
        return sits() || stays() && npc.getNavigation().isIdle() && SeatBlock.isFree(npc.getEntityWorld(), npc.getPositionTarget());
    }

    @Override
    public boolean shouldContinue() {
        return sits() && stays();
    }

    private boolean sits() {
        return npc.getVehicle() instanceof SeatEntity;
    }

    private boolean stays() {
        return npc.duties().doing(Duties.Kind.SIT) && NpcSchedule.atPlace(npc);
    }

    @Override
    public void start() {
        if(sits())
            return;
        from = npc.getEntityPos();
        SeatBlock.seat(npc.getEntityWorld(), npc.getPositionTarget(), npc);
        next = npc.getEntityWorld().getTime() + REST;
    }

    @Override
    public void tick() {
        long now = npc.getEntityWorld().getTime();
        if(now < next || !npc.getMainHandStack().isIn(ItemTagsME.NPC_MEALS))
            return;
        if(npc.isUsingItem()) {
            npc.clearActiveItem();
            next = now + REST + npc.getRandom().nextInt(REST_SPREAD + 1);
        } else {
            npc.setCurrentHand(Hand.MAIN_HAND);
            // Short of eating it up, as goals run every second tick
            next = now + Math.min(BITE, npc.getItemUseTimeLeft() - 2);
        }
    }

    // Back to where it sat down from: a side of the seat can be shut in by the table
    @Override
    public void stop() {
        npc.clearActiveItem();
        if(!sits())
            return;
        npc.stopRiding();
        if(from != null && npc.getEntityWorld().isSpaceEmpty(npc, npc.getDimensions(npc.getPose()).getBoxAt(from)))
            npc.refreshPositionAfterTeleport(from);
    }
}
