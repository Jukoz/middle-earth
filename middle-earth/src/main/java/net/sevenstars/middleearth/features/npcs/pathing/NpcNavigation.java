package net.sevenstars.middleearth.features.npcs.pathing;

import com.google.common.collect.MapMaker;
import net.minecraft.entity.ai.pathing.MobNavigation;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.ai.pathing.PathNodeNavigator;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

public class NpcNavigation extends MobNavigation {
    // At 64 vanilla refused a 49 block path around a house
    private static final float FOLLOW_RANGE = 128;
    // Times vanilla's count of nodes searched: from outside a keep's wall it gave up before it found the gate on the far side
    private static final float SEARCH = 4;
    // Blocks from the walker or its home point within which a block change may open or close its way
    private static final int NEARBY = 16;

    // World time of the last such change that was not a door or gate
    private long changedNearby;
    // The length cap of each search that had one, by the path it found. Weak and by identity: a path's hash moves as it is walked
    private final Map<Path, Integer> caps = new MapMaker().weakKeys().makeMap();
    // The cap the path being walked was found with, 0 for none, and the one a replan under way searches with
    private int walkedCap;
    private int replanCap;

    public NpcNavigation(MobEntity mob, World world) {
        super(mob, world);
        setMaxFollowRange(FOLLOW_RANGE);
        setRangeMultiplier(SEARCH);
        setCanOpenDoors(true);
    }

    @Override
    protected PathNodeNavigator createPathNodeNavigator(int range) {
        nodeMaker = new NpcPathNodeMaker();
        return new PathNodeNavigator(nodeMaker, range);
    }

    // Vanilla keeps a finished path when the new one has the same nodes, and a walker one step short would never set off
    @Override
    public boolean startMovingAlong(@Nullable Path path, double speed) {
        if(isIdle())
            stop();
        walkedCap = path == null ? 0 : caps.getOrDefault(path, 0);
        return super.startMovingAlong(path, speed);
    }

    @Override
    public @Nullable Path findPathTo(BlockPos target, int distance, int maxLength) {
        Path path = super.findPathTo(target, distance, maxLength);
        if(path != null)
            caps.put(path, maxLength);
        return path;
    }

    // Vanilla replans with the full follow range, which would turn a short walk into a long one
    @Override
    public @Nullable Path findPathTo(BlockPos target, int distance) {
        return replanCap > 0 ? findPathTo(target, distance, replanCap) : super.findPathTo(target, distance);
    }

    public long changedNearby() {
        return changedNearby;
    }

    // A walker opens a shut door or gate when it gets there, so one changing on its way is no reason to replan. A hatch is: its leaf and the step onto the ladder are part of the way
    // Vanilla asks every loaded mob before its own tests, the one place to see a change near a walker with no path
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
        if(isAtValidPosition()) {
            replanCap = walkedCap;
            try {
                super.recalculatePath();
            } finally {
                replanCap = 0;
            }
        } else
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

    // Vanilla aims at the top of the block under the node, which hides a layer or a bucket standing on it
    @Override
    protected double adjustTargetY(Vec3d pos) {
        return Math.max(super.adjustTargetY(pos), NpcPathNodeMaker.floorY(world, BlockPos.ofFloored(pos), entity.getStepHeight()));
    }

    @Override
    protected boolean isAtValidPosition() {
        return super.isAtValidPosition() || entity.isClimbing();
    }
}
