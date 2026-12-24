package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;
import net.sevenstars.middleearth.features.npcs.settlement.Duties;

import java.util.EnumSet;

// Stands still with its head bowed where one of its own fell
public class MournGoal extends Goal {
    private final NpcEntity npc;

    public MournGoal(NpcEntity npc) {
        this.npc = npc;
        setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    @Override
    public boolean canStart() {
        return npc.duties().doing(Duties.Kind.MOURN) && NpcSchedule.atPlace(npc);
    }

    @Override
    public void start() {
        npc.getNavigation().stop();
    }

    @Override
    public void tick() {
        Vec3d ground = Vec3d.ofBottomCenter(npc.getPositionTarget());
        npc.getLookControl().lookAt(ground.x, ground.y, ground.z);
    }
}
