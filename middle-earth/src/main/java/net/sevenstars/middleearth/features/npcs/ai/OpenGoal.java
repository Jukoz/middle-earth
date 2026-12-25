package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.pathing.Openable;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Predicate;

// Opens the next shut door, large door, gate or hatch on the path and shuts it again once the npc has been through
public class OpenGoal extends Goal {
    private static final Logger LOG = LoggerFactory.getLogger("OpenGoal");

    // Further than this from the cell it entered, the npc has turned away
    private static final double GONE_DISTANCE = 2.5;

    private final NpcEntity npc;
    // The shut thing's cell, found by canStart
    private @Nullable BlockPos next;
    // What this goal opened, null when nothing
    private @Nullable Opening opening;

    // A large door by its origin, with the cell the path entered and whether the npc has been in it
    private record Opening(BlockPos origin, Openable kind, Block block, BlockPos entered, boolean been) {
        Opening beenIn() {
            return new Opening(origin, kind, block, entered, true);
        }
    }

    public OpenGoal(NpcEntity npc) {
        this.npc = npc;
    }

    @Override
    public boolean canStart() {
        next = shutAhead();
        return next != null;
    }

    private @Nullable BlockPos shutAhead() {
        Path path = npc.getNavigation().getCurrentPath();
        return path == null || path.isFinished() ? null : shutAhead(path);
    }

    // The next node's, or the one the npc stands in: from a doorway the walk is past the door's node, the leaf shut behind
    private @Nullable BlockPos shutAhead(Path path) {
        int index = path.getCurrentNodeIndex();
        if(isShut(path, index))
            return path.getNodePos(index);
        return index > 0 && npc.getBlockPos().equals(path.getNodePos(index - 1)) && isShut(path, index - 1) ? path.getNodePos(index - 1) : null;
    }

    private boolean isShut(Path path, int index) {
        BlockPos at = path.getNodePos(index);
        World world = npc.getEntityWorld();
        BlockState state = world.getBlockState(at);
        Openable kind = Openable.of(state, world.getBlockState(at.down()));
        if(kind == null || state.get(Properties.OPEN) || !kind.mayOpen(npc, at, state))
            return false;
        // A door hung as a shutter beside the way is walked past; opened, its leaf would swing across
        if(kind == Openable.DOOR) {
            Direction.Axis axis = state.get(DoorBlock.FACING).getAxis();
            if(!eitherNeighbour(path, index, pos -> pos.getComponentAlongAxis(axis) != at.getComponentAlongAxis(axis)))
                return false;
        }
        // A hatch is opened to climb up through it or to step down onto the ladder under it, not to walk across
        return kind != Openable.HATCH || eitherNeighbour(path, index, at.down()::equals);
    }

    private static boolean eitherNeighbour(Path path, int index, Predicate<BlockPos> test) {
        return index > 0 && test.test(path.getNodePos(index - 1)) || index + 1 < path.getLength() && test.test(path.getNodePos(index + 1));
    }

    @Override
    public boolean shouldContinue() {
        return opening != null;
    }

    @Override
    public boolean shouldRunEveryTick() {
        return true;
    }

    @Override
    public void start() {
        World world = npc.getEntityWorld();
        BlockState state = world.getBlockState(next);
        Openable thing = Openable.of(state, world.getBlockState(next.down()));
        if(!thing.setOpen(npc, world, state, next, true))
            return;
        LOG.debug("opened {} at {}", state.getBlock(), next);
        opening = new Opening(thing.anchor(next, state), thing, state.getBlock(), next, false);
    }

    // Shuts it once the npc has been through, or its walk is over or elsewhere, or it now waits at another shut one, as at a pair's other leaf
    @Override
    public void tick() {
        if(opening == null)
            return;
        Box area = area();
        boolean inside = area != null && area.contains(npc.getEntityPos());
        if(inside)
            opening = opening.beenIn();
        if(area == null || !inside && (opening.been() || npc.getNavigation().isIdle() || isGone() && !leadsThrough(area) || waitsAtAnother()))
            shut(area, false);
    }

    // The path around an open door can lead away before it comes back through
    private boolean leadsThrough(Box area) {
        Path path = npc.getNavigation().getCurrentPath();
        for(int i = path.getCurrentNodeIndex(); i < path.getLength(); i++)
            if(area.contains(Vec3d.ofBottomCenter(path.getNodePos(i))))
                return true;
        return false;
    }

    private boolean waitsAtAnother() {
        BlockPos ahead = shutAhead();
        return ahead != null && !ahead.equals(opening.entered());
    }

    @Override
    public void stop() {
        if(opening != null)
            shut(area(), true);
    }

    private boolean isGone() {
        BlockPos entered = opening.entered();
        return npc.getEntityPos().squaredDistanceTo(entered.getX() + 0.5, entered.getY() + 0.5, entered.getZ() + 0.5) > GONE_DISTANCE * GONE_DISTANCE;
    }

    // Where the shut thing stands, null when what was opened is no longer there or no longer open
    private @Nullable Box area() {
        BlockState state = npc.getEntityWorld().getBlockState(opening.origin());
        if(state.getBlock() != opening.block() || !state.get(Properties.OPEN))
            return null;
        return opening.kind().shutBox(opening.origin(), state);
    }

    // Shuts it unless someone stands in the opening, trying while the npc is near and giving up once it is gone or the goal is over
    // With no area what was opened is gone
    private void shut(@Nullable Box area, boolean ending) {
        World world = npc.getEntityWorld();
        boolean occupied = area != null && !world.getEntitiesByClass(LivingEntity.class, area, other -> area.contains(other.getEntityPos())).isEmpty();
        if(occupied && !ending && !isGone())
            return;
        if(area != null) {
            BlockPos origin = opening.origin();
            if(occupied)
                LOG.debug("left {} open at {}, someone is in it", opening.block(), origin);
            else {
                boolean shut = opening.kind().setOpen(npc, world, world.getBlockState(origin), origin, false);
                LOG.debug(shut ? "shut {} at {}" : "left {} open at {}, no room to swing", opening.block(), origin);
            }
        }
        opening = null;
    }
}
