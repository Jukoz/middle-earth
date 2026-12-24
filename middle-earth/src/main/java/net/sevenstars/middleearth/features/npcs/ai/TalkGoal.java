package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.ai.TargetPredicate;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.util.Hand;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;
import net.sevenstars.middleearth.features.npcs.settlement.Duties;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

// Sitting or standing about, it turns to somebody who does the same and talks with its hands
public class TalkGoal extends Goal {
    // In blocks
    private static final double RANGE = 5;
    // In ticks, and between two gestures
    private static final int TALK = 100, TALK_SPREAD = 200, GESTURE = 30, GESTURE_SPREAD = 70;

    private final NpcEntity npc;
    private @Nullable NpcEntity mate;
    private long end, next;

    public TalkGoal(NpcEntity npc) {
        this.npc = npc;
        setControls(EnumSet.of(Control.LOOK));
    }

    @Override
    public boolean canStart() {
        if(!npc.onceASecond() || !isFree(npc))
            return false;
        mate = getServerWorld(npc).getClosestEntity(npc.getEntityWorld().getEntitiesByClass(NpcEntity.class, npc.getBoundingBox().expand(RANGE), TalkGoal::isFree),
                TargetPredicate.createNonAttackable().setBaseMaxDistance(RANGE), npc, npc.getX(), npc.getY(), npc.getZ());
        return mate != null;
    }

    private static boolean isFree(NpcEntity npc) {
        return npc.duties().doing(Duties.Kind.SIT, Duties.Kind.MEET) && npc.isInPositionTargetRange() && NpcSchedule.atPlace(npc);
    }

    @Override
    public boolean shouldContinue() {
        return npc.getEntityWorld().getTime() < end && isFree(npc) && mate.isAlive() && isFree(mate) && npc.isInRange(mate, RANGE);
    }

    @Override
    public void start() {
        long now = npc.getEntityWorld().getTime();
        end = now + TALK + npc.getRandom().nextInt(TALK_SPREAD + 1);
        next = now + npc.getRandom().nextInt(GESTURE_SPREAD + 1);
    }

    // One at a time
    @Override
    public void tick() {
        npc.getLookControl().lookAt(mate);
        long now = npc.getEntityWorld().getTime();
        if(now < next || mate.handSwinging)
            return;
        npc.swingHand(Hand.MAIN_HAND);
        next = now + GESTURE + npc.getRandom().nextInt(GESTURE_SPREAD + 1);
    }
}
