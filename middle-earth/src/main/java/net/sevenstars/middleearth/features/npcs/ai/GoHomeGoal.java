package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.features.npcs.NpcAlarm;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;
import net.sevenstars.middleearth.features.npcs.pathing.NpcNavigation;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

// Vanilla's GoToWalkTargetGoal hops to random spots toward the home point and rarely finds the way to another floor
public class GoHomeGoal extends Goal {
    // Ticks before trying again after a way home that does not reach, doubled after each such try up to the cap
    private static final int RETRY = 40;
    private static final int MAX_RETRY = 400;
    // Ticks after such a try before a change to the blocks nearby brings another
    private static final int CHANGE_GAP = 60;

    private final NpcEntity npc;
    private final double speed;
    // To hide, and out of the rain
    private final double haste;
    // The home the walk under way is for, and whether its path reaches it
    private @Nullable BlockPos walkingTo;
    private boolean reaching;
    // World time the way was searched for
    private long planned;
    // Null after a walk that reached
    private @Nullable Failure failed;

    // The home it did not reach, when its way was searched for and when the walk ended, the squared distance from it there, and the ticks before the next try
    private record Failure(BlockPos home, long planned, long at, double distance, int pause) {}

    public GoHomeGoal(NpcEntity npc, double speed, double haste) {
        this.npc = npc;
        this.speed = speed;
        this.haste = haste;
        setControls(EnumSet.of(Control.MOVE));
    }

    // Not every time it is asked: a home with no way to it costs a search
    @Override
    public boolean canStart() {
        return npc.getRandom().nextInt(10) == 0 && !npc.isInPositionTargetRange() && npc.getEntityWorld().isPosLoaded(npc.getPositionTarget()) && mayTry(npc.getPositionTarget());
    }

    // A home further than its radius from the one it failed for is a new place; the same one is tried after the wait, or sooner when a block has changed near it since its way was searched for
    private boolean mayTry(BlockPos home) {
        if(failed == null || moved(failed.home(), home))
            return true;
        long since = npc.getEntityWorld().getTime() - failed.at();
        return since >= patience() || since >= CHANGE_GAP && npc.getNavigation() instanceof NpcNavigation navigation && navigation.changedNearby() >= failed.planned();
    }

    // Enemies in the way move off, so one that hides does not wait longer each time
    private int patience() {
        return NpcAlarm.hides(npc) ? RETRY : failed.pause();
    }

    private boolean moved(BlockPos from, BlockPos to) {
        double radius = npc.getPositionTargetRange();
        return from.getSquaredDistance(to) > radius * radius;
    }

    @Override
    public boolean shouldContinue() {
        // A work turn can move the home mid-walk: the walk to the old one is dropped for a new one
        return !npc.getNavigation().isIdle() && !npc.isInPositionTargetRange() && npc.getPositionTarget().equals(walkingTo);
    }

    @Override
    public void start() {
        BlockPos home = npc.getPositionTarget();
        // Unlike the search without a length, this one does not move a solid target, a station block, up to the loft or the roof
        Path path = npc.getNavigation().findPathTo(home, 1, NpcNavigation.FOLLOW_RANGE);
        // No path at all is a walker that is not at a valid position, in the air: not a way that does not reach
        if(path != null) {
            walkingTo = home;
            planned = npc.getEntityWorld().getTime();
        }
        npc.getNavigation().startMovingAlong(path, speed());
    }

    // An alarm can be raised on the way, and the navigation plans it anew
    @Override
    public void tick() {
        npc.getNavigation().setSpeed(speed());
        Path path = npc.getNavigation().getCurrentPath();
        if(path != null)
            reaching = path.reachesTarget();
    }

    private double speed() {
        return NpcSchedule.takesShelter(npc) ? haste : speed;
    }

    // A walk has failed when it ended with the navigation idle and the walker still out of range; one cut off by another goal, or for a home that has moved, has not
    // A long way takes several walks, so ending nearer home than last time resets the wait
    // One dropped by vanilla's stuck check was held up by a crowd or a slow climb: it fails, but its wait does not grow
    @Override
    public void stop() {
        if(walkingTo == null)
            return;
        BlockPos home = walkingTo;
        walkingTo = null;
        // The navigation would walk the path to the old home out with no goal behind it
        if(!home.equals(npc.getPositionTarget()))
            npc.getNavigation().stop();
        if(npc.isInPositionTargetRange())
            failed = null;
        else if(npc.getNavigation().isIdle() && home.equals(npc.getPositionTarget())) {
            boolean heldUp = reaching && npc.getNavigation().getCurrentPath() == null;
            double distance = npc.getBlockPos().getSquaredDistance(home);
            boolean again = failed != null && !moved(failed.home(), home) && distance >= failed.distance() && !heldUp && !NpcAlarm.hides(npc);
            failed = new Failure(home, planned, npc.getEntityWorld().getTime(), distance, again ? Math.min(failed.pause() * 2, MAX_RETRY) : RETRY);
        }
    }
}
