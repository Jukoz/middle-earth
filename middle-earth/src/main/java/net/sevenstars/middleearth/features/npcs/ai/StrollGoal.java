package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.ai.pathing.PathNode;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import org.jetbrains.annotations.Nullable;

public class StrollGoal extends WanderAroundFarGoal {
    // Longest path for a stroll, in blocks. Anything longer is a detour to another floor
    private static final int STROLL_LENGTH = 32;

    public StrollGoal(NpcEntity npc) {
        super(npc, 0.6);
    }

    // Vanilla checks the range and then lifts a spot inside a wall to the top of it, onto the floor above
    @Override
    protected Vec3d getWanderTarget() {
        Vec3d target = super.getWanderTarget();
        return target == null || mob.isInPositionTargetRange(BlockPos.ofFloored(target)) ? target : null;
    }

    // Most spots indoors are out of reach, so walk part of the way instead
    @Override
    public void start() {
        Path path = findStroll(BlockPos.ofFloored(targetX, targetY, targetZ));
        BlockPos end = path == null ? null : strollEnd(path);
        path = end == null ? null : findStroll(end);
        if(path != null && path.reachesTarget())
            mob.getNavigation().startMovingAlong(path, speed);
    }

    // Stops before a drop it can't climb back up, and before leaving its home radius
    private @Nullable BlockPos strollEnd(Path path) {
        BlockPos end = null;
        boolean inRing = mob.isInPositionTargetRange();
        for(int i = 1; i < path.getLength(); i++) {
            PathNode node = path.getNode(i);
            if(path.getNode(i - 1).y - node.y > 1 || inRing && !mob.isInPositionTargetRange(node.getBlockPos()))
                break;
            if(isStrollEnd(node) || path.reachesTarget() && node == path.getEnd())
                end = node.getBlockPos();
        }
        return end;
    }

    // Vanilla's checks plus a full floor, so a stroll never ends on a ladder
    private boolean isStrollEnd(PathNode end) {
        BlockPos floor = end.getBlockPos().down();
        return end.penalty == 0 && mob.isInPositionTargetRange(end.getBlockPos()) && mob.getEntityWorld().getBlockState(floor).isSideSolidFullSquare(mob.getEntityWorld(), floor, Direction.UP);
    }

    private @Nullable Path findStroll(BlockPos spot) {
        return mob.getNavigation().findPathTo(spot, 1, STROLL_LENGTH);
    }
}
