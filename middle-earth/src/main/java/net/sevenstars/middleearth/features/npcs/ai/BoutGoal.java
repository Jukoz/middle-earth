package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.command.argument.EntityAnchorArgumentType.EntityAnchor;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.item.Item;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

// At its place in work hours it faces something and acts on it for a while, tool in hand, a stroke on an interval
// A goal and not a look set once a second, as the look control turns back to the body after two ticks
public abstract class BoutGoal extends Goal {
    // Ticks to the first stroke, and the most added to a bout
    private static final int STROKE = 30;
    private static final int BOUT_SPREAD = 100;

    protected final NpcEntity npc;
    private final int bout;
    protected @Nullable BlockPos place;
    private long end, next;

    protected BoutGoal(NpcEntity npc, int bout) {
        this.npc = npc;
        this.bout = bout;
        setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    // Looks for what is worked at its place. The other hooks are only asked once it has found it
    protected abstract boolean finds();

    // Still there to work
    protected abstract boolean lasts();

    protected abstract Vec3d aim();

    // Air for bare hands
    protected abstract Item tool();

    // One stroke, and the ticks to the next
    protected abstract int stroke(ServerWorld world);

    @Override
    public boolean canStart() {
        // Once a second, and one try in three: a pause between bouts of a few seconds, in which it can glance at someone passing
        if(!npc.onceASecond() || npc.getRandom().nextInt(3) != 0 || npc.hasVehicle() || !NpcSchedule.atPlace(npc))
            return false;
        place = npc.getPositionTarget();
        return finds() && lasts();
    }

    @Override
    public boolean shouldContinue() {
        return npc.getEntityWorld().getTime() < end && npc.getPositionTarget().equals(place) && NpcSchedule.atPlace(npc) && lasts();
    }

    @Override
    public void start() {
        npc.getNavigation().stop();
        // Turned to it at once, the head and the body, and then held by the look control
        npc.lookAt(EntityAnchor.EYES, aim());
        npc.setBodyYaw(npc.getYaw());
        npc.takeUp(tool());
        long now = npc.getEntityWorld().getTime();
        end = now + bout + npc.getRandom().nextInt(BOUT_SPREAD + 1);
        next = now + STROKE;
    }

    @Override
    public void stop() {
        npc.putAway();
    }

    // Every second tick, so the time is the world's and not a count of goal ticks
    @Override
    public void tick() {
        Vec3d at = aim();
        npc.getLookControl().lookAt(at.x, at.y, at.z);
        ServerWorld world = getServerWorld(npc);
        if(world.getTime() < next)
            return;
        next = world.getTime() + stroke(world);
    }
}
