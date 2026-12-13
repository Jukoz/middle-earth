package net.sevenstars.middleearth.features.npcs.pathing;

import net.minecraft.entity.ai.pathing.MobNavigation;
import net.minecraft.entity.ai.pathing.PathNodeNavigator;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class NpcNavigation extends MobNavigation {
    // Round a house to its door or loft is longer than the default follow range
    private static final float FOLLOW_RANGE = 64;
    // Node budget is range * 16 * multiplier, 1024 * 2
    private static final float RANGE_MULTIPLIER = 2;
    // Blocks from the walker or its home point within which a block change may open or close its way
    private static final int NEARBY = 16;

    // World time of the last such change that was not a door or gate
    private long changedNearby;

    public NpcNavigation(MobEntity mob, World world) {
        super(mob, world);
        setMaxFollowRange(FOLLOW_RANGE);
        setRangeMultiplier(RANGE_MULTIPLIER);
        setCanOpenDoors(true);
    }

    @Override
    protected PathNodeNavigator createPathNodeNavigator(int range) {
        nodeMaker = new NpcPathNodeMaker();
        return new PathNodeNavigator(nodeMaker, range);
    }

    public long changedNearby() {
        return changedNearby;
    }

    // A walker opens a door or gate that is shut when it gets there, so one changing on its way does not make it plan again. A hatch does: its open leaf and the step onto the ladder under it are part of the way
    // Vanilla asks every loaded mob before its own tests, which is the one place to see a change near a walker that has no path to plan again
    @Override
    public boolean shouldRecalculatePath(BlockPos pos) {
        boolean replan = super.shouldRecalculatePath(pos);
        boolean nearby = pos.isWithinDistance(entity.getBlockPos(), NEARBY) || entity.hasPositionTarget() && pos.isWithinDistance(entity.getPositionTarget(), NEARBY);
        if(!replan && !nearby || Openable.of(world.getBlockState(pos)) != null)
            return false;
        if(nearby)
            changedNearby = world.getTime();
        return replan;
    }

    @Override
    protected boolean isAtValidPosition() {
        return super.isAtValidPosition() || entity.isClimbing();
    }
}
