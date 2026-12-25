package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.util.Hand;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

// Sitting or standing about, it turns to somebody who does the same and talks, with its hands and a bubble
public class TalkGoal extends Goal {
    // In blocks
    private static final double RANGE = 5;
    // In ticks. A gesture opens each speech, and a pause follows it
    private static final int TALK = 100, TALK_SPREAD = 200, SPEECH = 40, PAUSE = 10, PAUSE_SPREAD = 70;

    private final NpcEntity npc;
    private @Nullable NpcEntity mate;
    private long end;
    // When the speech or the pause it is in ends
    private long next;

    public TalkGoal(NpcEntity npc) {
        this.npc = npc;
        setControls(EnumSet.of(Control.LOOK));
    }

    @Override
    public boolean canStart() {
        if(!npc.onceASecond() || !isFree(npc))
            return false;
        mate = npc.closest(getServerWorld(npc), npc.getEntityWorld().getEntitiesByClass(NpcEntity.class, npc.getBoundingBox().expand(RANGE), TalkGoal::isFree), RANGE);
        return mate != null;
    }

    private static boolean isFree(NpcEntity npc) {
        return npc.duties().atLeisure() && NpcSchedule.atPlace(npc);
    }

    @Override
    public boolean shouldContinue() {
        return npc.getEntityWorld().getTime() < end && isFree(npc) && mate.isAlive() && isFree(mate) && npc.isInRange(mate, RANGE);
    }

    @Override
    public void start() {
        long now = npc.getEntityWorld().getTime();
        end = now + TALK + npc.getRandom().nextInt(TALK_SPREAD + 1);
        next = now + npc.getRandom().nextInt(PAUSE_SPREAD + 1);
    }

    @Override
    public void stop() {
        npc.setSpeaking(false);
    }

    // Not while its mate speaks
    @Override
    public void tick() {
        npc.getLookControl().lookAt(mate);
        long now = npc.getEntityWorld().getTime();
        if(now < next)
            return;
        if(npc.isSpeaking()) {
            npc.setSpeaking(false);
            next = now + PAUSE + npc.getRandom().nextInt(PAUSE_SPREAD + 1);
        } else if(!mate.isSpeaking()) {
            npc.swingHand(Hand.MAIN_HAND);
            npc.setSpeaking(true);
            next = now + SPEECH;
        }
    }
}
