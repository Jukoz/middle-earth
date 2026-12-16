package net.sevenstars.middleearth.features.npcs.pathing;

import net.minecraft.entity.ai.pathing.MobNavigation;
import net.minecraft.entity.ai.pathing.PathNodeNavigator;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class NpcNavigation extends MobNavigation {
    // At 64 vanilla refused a 49 block path around a house. The search still stops after range * 16 nodes
    private static final float FOLLOW_RANGE = 128;
    // Blocks from the walker or its home point within which a block change may open or close its way
    private static final int NEARBY = 16;

    // World time of the last such change that was not a door or gate
    private long changedNearby;

    public NpcNavigation(MobEntity mob, World world) {
        super(mob, world);
        setMaxFollowRange(FOLLOW_RANGE);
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

    // Vanilla can't search in mid-air and drops the path, so wait until it lands. tick() retries
    @Override
    public void recalculatePath() {
        if(isAtValidPosition())
            super.recalculatePath();
        else
            inRecalculationCooldown = true;
    }

    // Vanilla counts a node as reached from the cell before it or from a block below
    // The last node has to be entered, or the npc stops just short of its station or slides back down a ladder
    @Override
    protected void continueFollowingPath() {
        BlockPos node = currentPath.getCurrentNodePos();
        boolean inside = entity.getBlockX() == node.getX() && entity.getBlockZ() == node.getZ() && !(entity.isClimbing() && entity.getBlockY() < node.getY());
        if(currentPath.getCurrentNodeIndex() == currentPath.getLength() - 1 && !inside)
            checkTimeouts(getPos());
        else
            super.continueFollowingPath();
    }

    // Vanilla never resets this timer between nodes, so slow npcs lost any path over about 30 blocks
    @Override
    protected void checkTimeouts(Vec3d pos) {
        if(currentPath != null && !currentPath.isFinished() && !currentPath.getCurrentNodePos().equals(lastNodePosition))
            currentNodeMs = 0;
        super.checkTimeouts(pos);
    }

    @Override
    protected boolean isAtValidPosition() {
        return super.isAtValidPosition() || entity.isClimbing();
    }
}
