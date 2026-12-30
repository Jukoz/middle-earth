package net.sevenstars.middleearth.features.npcs.pathing;

import com.google.common.collect.MapMaker;
import net.minecraft.block.BlockState;
import net.minecraft.entity.ai.pathing.MobNavigation;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.ai.pathing.PathNodeNavigator;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.npcs.NpcAlarm;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Set;

public class NpcNavigation extends MobNavigation {
    // At 64 vanilla refused a 49 block path around a house
    public static final int FOLLOW_RANGE = 128;
    // Times vanilla's count of nodes searched: from outside a keep's wall it gave up before it found the gate on the far side
    private static final float SEARCH = 4;
    // Blocks from the walker or its home point within which a block change may open or close its way
    private static final int NEARBY = 16;
    // Ticks between replans, as vanilla
    private static final int REPLAN_INTERVAL = 20;
    // Blocks a hop rises
    private static final double HOP = 1.25;

    // World time of the last such change that was not a door or gate it may open
    private long changedNearby;
    // What each path was searched with. Weak and by identity: a path's hash moves as it is walked
    private final Map<Path, Search> searches = new MapMaker().weakKeys().makeMap();
    // The one of the path last set off on. Vanilla keeps only its last search, walked or not
    private @Nullable Search walked;

    private record Search(BlockPos target, int distance, int length) {}

    public NpcNavigation(NpcEntity npc, World world) {
        super(npc, world);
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
        // The path under way may be an older one with the same nodes
        if(path != null && path != currentPath)
            walked = searches.get(path);
        if(isIdle())
            stop();
        return super.startMovingAlong(path, speed);
    }

    // Vanilla hands back the path under way when the last search had this target, even one for somewhere else
    @Override
    protected @Nullable Path findPathToAny(Set<BlockPos> targets, int range, boolean above, int distance, float length) {
        Path underWay = currentPath;
        if(walked == null || !targets.contains(walked.target()))
            currentPath = null;
        Path path = super.findPathToAny(targets, range, above, distance, length);
        currentPath = underWay;
        if(path != null && path != underWay)
            searches.put(path, new Search(path.getTarget(), distance, (int) length));
        return path;
    }

    @Override
    public @Nullable BlockPos getTargetPos() {
        return walked == null ? null : walked.target();
    }

    // The enemies one on its way to hide keeps clear of move. Too soon after the last replan, vanilla's tick tries again
    @Override
    public void tick() {
        NpcEntity npc = (NpcEntity) entity;
        if(!isIdle() && (fellOffPath() || npc.onceASecond() && !NpcAlarm.shunned(npc).isEmpty()))
            recalculatePath();
        super.tick();
    }

    // Knocked off a wall or a bridge, it would hop under the way it had up there, and in the air it finds no other
    private boolean fellOffPath() {
        return entity.isOnGround() && !entity.isClimbing() && currentPath.getCurrentNodePos().getY() - entity.getY() > HOP;
    }

    public long changedNearby() {
        return changedNearby;
    }

    // A walker opens a shut door or gate when it gets there, so one changing on its way is no reason to replan, unless it may not open it. A hatch is: its leaf and the step onto the ladder are part of the way
    // Vanilla asks every loaded mob before its own tests, the one place to see a change near a walker with no path
    @Override
    public boolean shouldRecalculatePath(BlockPos pos) {
        boolean replan = super.shouldRecalculatePath(pos);
        boolean nearby = pos.isWithinDistance(entity.getBlockPos(), NEARBY) || entity.hasPositionTarget() && pos.isWithinDistance(entity.getPositionTarget(), NEARBY);
        if(!replan && !nearby)
            return false;
        BlockState state = world.getBlockState(pos);
        Openable kind = Openable.of(state);
        if(kind != null && kind.mayOpen((NpcEntity) entity, pos, state))
            return false;
        if(nearby)
            changedNearby = world.getTime();
        return replan;
    }

    // Vanilla replans to its last search's target, with the full follow range, and even a walk that was stopped
    // It can't search in mid-air and drops the path, so wait until it lands. tick() retries
    @Override
    public void recalculatePath() {
        inRecalculationCooldown = !isAtValidPosition() || world.getTime() - lastRecalculateTime <= REPLAN_INTERVAL;
        if(inRecalculationCooldown || currentPath == null || walked == null)
            return;
        currentPath = null;
        currentPath = findPathTo(walked.target(), walked.distance(), walked.length());
        lastRecalculateTime = world.getTime();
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
