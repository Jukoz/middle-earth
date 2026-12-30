package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.ai.pathing.PathNode;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.settlement.Spots;
import org.jetbrains.annotations.Nullable;

public class StrollGoal extends WanderAroundFarGoal {
    // Longest path for a stroll, in blocks. Anything longer is a detour to another floor
    private static final int STROLL_LENGTH = 32;

    private final NpcEntity npc;

    public StrollGoal(NpcEntity npc, double speed) {
        super(npc, speed);
        this.npc = npc;
    }

    // Vanilla checks the range and then lifts a spot inside a wall to the top of it, onto the floor above
    @Override
    protected @Nullable Vec3d getWanderTarget() {
        Vec3d target = super.getWanderTarget();
        return target == null || mob.isInPositionTargetRange(BlockPos.ofFloored(target)) ? target : null;
    }

    // Not in a fight: the melee goal rests up to a second between two chases
    @Override
    public boolean canStart() {
        return npc.getTarget() == null && super.canStart();
    }

    // Over when its home has moved, as at the start of work: it would walk past its station and out again
    @Override
    public boolean shouldContinue() {
        BlockPos end = mob.getNavigation().getTargetPos();
        return npc.getTarget() == null && super.shouldContinue() && end != null && mob.isInPositionTargetRange(end);
    }

    // Most spots indoors are out of reach, so walk part of the way instead
    @Override
    public void start() {
        npc.setTakesStairs(true);
        Path path = findStroll(BlockPos.ofFloored(targetX, targetY, targetZ));
        BlockPos end = path == null ? null : strollEnd(path);
        path = end == null ? null : findStroll(end);
        if(path != null && path.reachesTarget())
            mob.getNavigation().startMovingAlong(path, speed);
    }

    @Override
    public void stop() {
        npc.setTakesStairs(false);
        super.stop();
    }

    // Stops before leaving its home radius, and before it would get wet
    private @Nullable BlockPos strollEnd(Path path) {
        BlockPos end = null;
        World world = mob.getEntityWorld();
        boolean inRing = mob.isInPositionTargetRange();
        boolean dry = !mob.isTouchingWaterOrRain();
        for(int i = 1; i < path.getLength(); i++) {
            PathNode node = path.getNode(i);
            BlockPos pos = node.getBlockPos();
            if(inRing && !mob.isInPositionTargetRange(pos) || dry && world.hasRain(pos) || !mob.isTouchingWater() && world.isWater(pos))
                break;
            if(isStrollEnd(node) || path.reachesTarget() && node == path.getEnd())
                end = pos;
        }
        return end;
    }

    // Vanilla's checks plus a full floor, so a stroll never ends on a ladder
    private boolean isStrollEnd(PathNode end) {
        return end.penalty == 0 && mob.isInPositionTargetRange(end.getBlockPos()) && Spots.onWholeFloor(mob.getEntityWorld(), end.getBlockPos());
    }

    // To the very cell: a path to within a block can end in the doorway or on the ladder before it
    private @Nullable Path findStroll(BlockPos spot) {
        return npc.getNavigation().findPathTo(spot, 0, STROLL_LENGTH);
    }
}
