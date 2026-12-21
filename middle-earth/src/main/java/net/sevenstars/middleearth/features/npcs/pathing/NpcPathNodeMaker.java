package net.sevenstars.middleearth.features.npcs.pathing;

import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.ai.pathing.LandPathNodeMaker;
import net.minecraft.entity.ai.pathing.PathContext;
import net.minecraft.entity.ai.pathing.PathNode;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.state.property.Properties;
import net.minecraft.util.function.BooleanBiFunction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.utils.BlockTagsME;

// Vanilla has no ladders, walks across fields as if they were road, and does not know a gate, a large door or a hatch can be opened
public class NpcPathNodeMaker extends LandPathNodeMaker {
    private static final float FIELD_PENALTY = 8f;
    // Same as a field, so an open way up to about that much longer wins
    public static final float OPENABLE_PENALTY = 8f;

    // Up to this high it is floor, not furniture
    private static final double RUG = 0.25;

    // A piece this close to a shape's top is at its top
    private static final double EDGE = 1.0E-3;

    private final BlockPos.Mutable probe = new BlockPos.Mutable();
    // The node whose successors are being made
    private PathNode current;

    @Override
    public int getSuccessors(PathNode[] successors, PathNode node) {
        current = node;
        int count = super.getSuccessors(successors, node);
        for(int i = 0; i < count; i++) {
            PathNode next = successors[i];
            if(stateAt(next.x, next.y - 1, next.z).isIn(BlockTagsME.FARMLANDS))
                next.penalty = Math.max(next.penalty, FIELD_PENALTY);
            // Over a bench or a chair only where the floor is that much longer; a rug is floor
            double top = shapeAt(next.x, next.y, next.z).getMax(Direction.Axis.Y);
            if(top > RUG && top < 1)
                next.penalty = Math.max(next.penalty, FIELD_PENALTY);
        }
        if(isLadderCell(node.x, node.y, node.z)) {
            // Only from rungs or a hatch, not from the open cell above the top rung
            boolean onRungs = !shapeAt(node.x, node.y, node.z).isEmpty();
            if(onRungs && isLadderCell(node.x, node.y + 1, node.z) && hasTop(node.x, node.y + 1, node.z))
                count = addStep(node, successors, count, node.x, node.y + 1, node.z);
            if(isLadderCell(node.x, node.y - 1, node.z))
                count = addStep(node, successors, count, node.x, node.y - 1, node.z);
        }
        // Onto a ladder from the side, from a floor beside its top or through the hole above it, which vanilla takes for a fall
        for(Direction side : Direction.Type.HORIZONTAL) {
            for(int down = 0; down <= 1; down++) {
                int x = node.x + side.getOffsetX();
                int y = node.y - down;
                int z = node.z + side.getOffsetZ();
                // Not under a shut hatch beside the walker, which is stepped through so that it gets opened
                if(down == 1 && isShutHatch(x, node.y, z))
                    continue;
                if(isLadderCell(x, y, z) && reachesFloor(x, y, z))
                    count = addStep(node, successors, count, x, y, z);
            }
        }
        return count;
    }

    @Override
    protected boolean isValidAdjacentSuccessor(PathNode candidate, PathNode from) {
        return super.isValidAdjacentSuccessor(candidate, from) && canPassBetween(from, candidate);
    }

    // Vanilla's test of a diagonal node is not told which node the step is from
    @Override
    protected boolean isValidDiagonalSuccessor(PathNode diagonal) {
        // The corner test needs level floors, which leaves nothing for clears to refuse
        return super.isValidDiagonalSuccessor(diagonal) && !crossesFace(current, diagonal) && isCornerOpen(current, diagonal);
    }

    // Vanilla rounds a mob standing above half a block into the cell above it, which a low ceiling blocks; on a ladder the start is the ladder's own cell, not a floor beside it
    @Override
    public PathNode getStart() {
        BlockPos feet = entity.getBlockPos();
        if(isLadderCell(feet.getX(), feet.getY(), feet.getZ()))
            return getStart(feet);
        PathNode start = super.getStart();
        PathNode middle = getStart(feet);
        if(start.penalty >= 0) {
            // Over open air vanilla starts under a corner of the body; from the middle a walker on a bed's edge steps off it first. In the gap between two beds it starts in the air over the gap
            boolean offTheMiddle = start.x != feet.getX() || start.z != feet.getZ() || start.type == PathNodeType.OPEN;
            if(start.type == PathNodeType.OPEN && middle.type == PathNodeType.OPEN) {
                // On the rim of a table with its middle over the floor beside: nothing leads on from the air, so it starts where it will land
                PathNode below = getStart(feet.down());
                if(below.type == PathNodeType.WALKABLE)
                    return below;
            }
            return offTheMiddle && middle.type != PathNodeType.OPEN && middle.penalty >= 0 ? middle : start;
        }
        if(middle.penalty >= 0)
            return middle;
        // On a flower pot the walker is in the pot's cell, and the floor it stands on is the one of the cell above
        PathNode above = getStart(feet.up());
        if(above.penalty >= 0 && Math.abs(floorAt(feet.getX(), feet.getY() + 1, feet.getZ()) - entity.getY()) < 0.01)
            return above;
        // The npc's own cell can be blocked, on a sill or a bucket. Start from a clear floor beside it that it has the headroom to step onto
        for(Direction side : Direction.Type.HORIZONTAL) {
            BlockPos level = feet.offset(side);
            for(int down = 0; down <= 1; down++) {
                PathNode beside = getStart(level.down(down));
                if(beside.type == PathNodeType.WALKABLE && stepsOffTo(beside, side))
                    return beside;
            }
        }
        return middle;
    }

    // Checks the way at the height the npc stands now, since a lantern or ladder can hang there
    private boolean stepsOffTo(PathNode beside, Direction side) {
        double rise = Math.clamp(floorAt(beside.x, beside.y, beside.z) - entity.getY(), 0, entity.getStepHeight());
        double way = Vec3d.ofBottomCenter(beside.getBlockPos()).subtract(entity.getEntityPos()).getComponentAlongAxis(side.getAxis());
        Box body = entity.getBoundingBox().offset(0, rise, 0).contract(EDGE);
        return context.getWorld().isBlockSpaceEmpty(entity, side.getAxis() == Direction.Axis.X ? body.stretch(way, 0, 0) : body.stretch(0, 0, way));
    }

    // A ladder hung in the air is no way up or down: the column has to end on a floor
    private boolean reachesFloor(int x, int y, int z) {
        if(!isClimbable(x, y, z))
            y--;
        while(isClimbable(x, y, z))
            y--;
        return coversMiddle(shapeAt(x, y, z), 0);
    }

    private int addStep(PathNode from, PathNode[] successors, int count, int x, int y, int z) {
        if(count >= successors.length)
            return count;
        PathNode node = getNode(x, y, z);
        if(node == null || node.visited)
            return count;
        for(int i = 0; i < count; i++) {
            if(successors[i] == node)
                return count;
        }
        node.type = PathNodeType.WALKABLE;
        // Vanilla may have marked the rung blocked, as the end of too deep a drop
        node.penalty = Math.max(node.penalty, isShutHatch(x, y, z) ? OPENABLE_PENALTY : 0);
        if(!canPassBetween(from, node))
            return count;
        successors[count] = node;
        return count + 1;
    }

    // Not through a face a block stands across, out of its cell or into it: a ladder's panel, an open trapdoor's leaf, a table
    private boolean canPassBetween(PathNode from, PathNode to) {
        return !crossesFace(from, to) && clears(from, to);
    }

    // Between floors at different heights the body is at the higher one over both cells, so the lower cell needs the headroom for that
    private boolean clears(PathNode from, PathNode to) {
        double fromFloor = floorAt(from.x, from.y, from.z);
        double toFloor = floorAt(to.x, to.y, to.z);
        PathNode low = fromFloor < toFloor ? from : to;
        return fromFloor == toFloor || from.x == to.x && from.z == to.z || headFits(context, low.x, low.y, low.z, entity, Math.max(fromFloor, toFloor))
                || risesInside(low == from ? to : from, low, Math.min(fromFloor, toFloor));
    }

    // On stairs that face away the step up is far enough in that a narrow npc clears the lower cell's ceiling first
    private boolean risesInside(PathNode high, PathNode low, double lowFloor) {
        double tread = lowFloor - (high.y - 1);
        if(tread >= 1 || tread + entity.getStepHeight() < 1)
            return false;
        VoxelShape stairs = shapeAt(high.x, high.y - 1, high.z);
        double width = entity.getWidth();
        int dx = high.x - low.x;
        int dz = high.z - low.z;
        VoxelShape front = VoxelShapes.cuboid(dx < 0 ? 1 - width : 0, tread, dz < 0 ? 1 - width : 0, dx > 0 ? width : 1, 1, dz > 0 ? width : 1);
        return !VoxelShapes.matchesAnywhere(stairs, front, BooleanBiFunction.AND);
    }

    // Where feet stand in a cell: the floor under it, or what lies in it up to a step. A bucket mid-cell just over a step is hopped on, which vanilla's bare floor would push against; a door's leaf is at the side. Over a gap that piece is the floor itself, a board over a pit included
    public static double floorY(BlockView world, BlockPos cell, double step) {
        VoxelShape own = world.getBlockState(cell).getCollisionShape(world, cell);
        double floor = getFeetY(world, cell);
        if(own.isEmpty())
            return floor;
        double top = own.getMax(Direction.Axis.Y);
        if(top > step && (top >= 1 || !coversMiddle(own, 0)))
            return floor;
        BlockPos under = cell.down();
        return (world.getBlockState(under).getCollisionShape(world, under).isEmpty() ? cell.getY() : floor) + top;
    }

    // A diagonal step cuts through both cells beside it, and a door or trapdoor in either one blocks it
    private boolean isCornerOpen(PathNode from, PathNode to) {
        PathNode east = getNode(to.x, from.y, from.z);
        PathNode south = getNode(from.x, from.y, to.z);
        return isLevel(from, to) && isOpenVia(from, east, to) && isOpenVia(from, south, to) && meetsAtCorner(from, to) && meetsAtCorner(to, from);
    }

    // The floor reaches the corner the step crosses: a well's rim is four pieces round a hole in their middle
    private boolean meetsAtCorner(PathNode node, PathNode other) {
        VoxelShape floor = shapeAt(node.x, node.y, node.z);
        if(floor.isEmpty())
            floor = shapeAt(node.x, node.y - 1, node.z);
        double half = entity.getWidth() / 2;
        boolean east = other.x > node.x, south = other.z > node.z;
        return VoxelShapes.matchesAnywhere(floor, VoxelShapes.cuboid(east ? 1 - half : 0, 0, south ? 1 - half : 0, east ? 1 : half, 1, south ? 1 : half), BooleanBiFunction.AND);
    }

    private boolean isOpenVia(PathNode from, PathNode corner, PathNode to) {
        return !crossesFace(from, corner) && !crossesFace(corner, to);
    }

    // The body passes over both corners of a diagonal, so it is taken on level ground only: over a drop, which vanilla allows, it hangs off a ladder or up a stair, and over a stool it is lifted into a beam
    private boolean isLevel(PathNode from, PathNode to) {
        double floor = floorAt(from.x, from.y, from.z);
        return floorAt(to.x, to.y, to.z) == floor && floorAt(to.x, from.y, from.z) == floor && floorAt(from.x, from.y, to.z) == floor;
    }

    private double floorAt(int x, int y, int z) {
        return floorY(context.getWorld(), probe.set(x, y, z), entity.getStepHeight());
    }

    private boolean crossesFace(PathNode from, PathNode to) {
        int dx = to.x - from.x;
        int dz = to.z - from.z;
        return dx != 0 && crossesFace(from, to, dx > 0 ? Direction.EAST : Direction.WEST) || dz != 0 && crossesFace(from, to, dz > 0 ? Direction.SOUTH : Direction.NORTH);
    }

    private boolean crossesFace(PathNode from, PathNode to, Direction move) {
        // On a drop, the cell above the landing can hold a railing
        return covers(from, move) || covers(to, move.getOpposite())
                || to.y < from.y && covers(to.x, from.y, to.z, floorAt(from.x, from.y, from.z) - from.y, move.getOpposite());
    }

    // Whether a block's shape stands across that side of its cell anywhere up the walker's height from a step up, with no room to walk past. A shut door or hatch is walked through to open it
    // Measured from the floor, not the node: on a bed the node is the cell above
    private boolean covers(PathNode node, Direction face) {
        return node.type != PathNodeType.WALKABLE_DOOR && covers(node.x, node.y, node.z, floorAt(node.x, node.y, node.z) - node.y, face);
    }

    private boolean covers(int x, int y, int z, double rise, Direction face) {
        Direction.Axis across = face.rotateYClockwise().getAxis();
        for(int up = 0; up < rise + entity.getHeight(); up++) {
            if(isShutHatch(x, y + up, z))
                continue;
            BlockState state = stateAt(x, y + up, z);
            // A door's upper half turns after its lower one, and the path is planned again in between
            boolean upperHalf = state.getBlock() instanceof DoorBlock && state.get(DoorBlock.HALF) == DoubleBlockHalf.UPPER;
            VoxelShape side = shapeAt(x, upperHalf ? y + up - 1 : y + up, z).getFace(face);
            if(side.getMin(Direction.Axis.Y) + up < rise + entity.getHeight() && side.getMax(Direction.Axis.Y) + up > rise + entity.getStepHeight() && side.getMax(across) - side.getMin(across) > 1 - entity.getWidth())
                return true;
        }
        return false;
    }

    private BlockState stateAt(int x, int y, int z) {
        return context.getBlockState(probe.set(x, y, z));
    }

    private VoxelShape shapeAt(int x, int y, int z) {
        return stateAt(x, y, z).getCollisionShape(context.getWorld(), probe);
    }

    // The tag holds vines too; they have no shape and are no way up or down
    private boolean isClimbable(int x, int y, int z) {
        BlockState state = stateAt(x, y, z);
        return state.isIn(BlockTags.CLIMBABLE) && !state.getCollisionShape(context.getWorld(), probe).isEmpty();
    }

    private boolean isPassable(int x, int y, int z) {
        BlockState state = stateAt(x, y, z);
        return isClimbable(x, y, z) || shapeAt(x, y, z).isEmpty()
                || Openable.of(state, stateAt(x, y - 1, z)) == Openable.HATCH && !isLocked(x, y, z);
    }

    // Shut, and this npc may not open it
    private boolean isLocked(int x, int y, int z) {
        BlockState state = stateAt(x, y, z);
        Openable kind = Openable.of(state, stateAt(x, y - 1, z));
        return kind != null && !state.get(Properties.OPEN) && !kind.mayOpen((NpcEntity) entity, context.getWorld(), new BlockPos(x, y, z), state);
    }

    // A gate or a large door is walkable where there is a floor under it, not a gate or fence; most gates in Dale hang in the air
    @Override
    public PathNodeType getDefaultNodeType(PathContext context, int x, int y, int z) {
        PathNodeType type = super.getDefaultNodeType(context, x, y, z);
        if(type != PathNodeType.FENCE && type != PathNodeType.BLOCKED)
            return type;
        BlockState state = context.getBlockState(probe.set(x, y, z));
        Openable kind = Openable.of(state);
        if(kind != Openable.GATE && kind != Openable.LARGE_DOOR || state.get(Properties.OPEN))
            return type;
        BlockState below = context.getBlockState(probe.set(x, y - 1, z));
        boolean floor = !below.getCollisionShape(context.getWorld(), probe).isEmpty()
                && !(Openable.of(below) == Openable.GATE || below.isIn(BlockTags.FENCES) || below.isIn(BlockTags.WALLS));
        return floor ? PathNodeType.WALKABLE_DOOR : type;
    }

    @Override
    public PathNodeType getNodeType(PathContext context, int x, int y, int z, MobEntity mob) {
        PathNodeType type = super.getNodeType(context, x, y, z, mob);
        if(type == PathNodeType.BLOCKED)
            type = onLowFloor(context, x, y, z, mob);
        if(type == PathNodeType.WALKABLE_DOOR) {
            BlockState door = context.getBlockState(probe.set(x, y, z));
            Openable own = Openable.of(door);
            // Vanilla's type is for the whole body: with no door of its own the cell has one at head height, a gate hung over a bench
            // The upper cells of a door are headroom for a walker in its bottom cell, not somewhere to stand: a way over a shut cell door
            if(own == null || isLocked(x, y, z) || own == Openable.DOOR && door.get(DoorBlock.HALF) == DoubleBlockHalf.UPPER
                    || own == Openable.LARGE_DOOR && Openable.of(context.getBlockState(probe.set(x, y - 1, z))) == Openable.LARGE_DOOR)
                return PathNodeType.BLOCKED;
        }
        if(type != PathNodeType.DANGER_TRAPDOOR && type != PathNodeType.WALKABLE)
            return type;
        VoxelShape own = context.getBlockState(probe.set(x, y, z)).getCollisionShape(context.getWorld(), probe);
        VoxelShape below = context.getBlockState(probe.set(x, y - 1, z)).getCollisionShape(context.getWorld(), probe);
        // Vanilla takes an open trapdoor's leaf, a ladder's panel or a composter's rim for a floor
        if(!coversMiddle(own, 0) && !holdsUp(below, mob.getWidth()))
            return PathNodeType.OPEN;
        // Vanilla walks the top of a fence or a wall where a roof comes down to it
        if(own.isEmpty() && below.getMax(Direction.Axis.Y) > 1)
            return PathNodeType.BLOCKED;
        // Vanilla walks through any furniture short of a whole cube
        return type == PathNodeType.WALKABLE && (inColumn(own, mob.getWidth(), 1 - EDGE, 1) || !headFits(context, x, y, z, mob, floorY(context.getWorld(), probe.set(x, y, z), mob.getStepHeight()))) ? PathNodeType.BLOCKED : type;
    }

    // On a bed or slab the feet are below the node, so vanilla asks for too much headroom. Check only the node's own cell here, headFits checks the rest
    private PathNodeType onLowFloor(PathContext context, int x, int y, int z, MobEntity mob) {
        VoxelShape below = context.getBlockState(probe.set(x, y - 1, z)).getCollisionShape(context.getWorld(), probe);
        if(below.isEmpty() || below.getMax(Direction.Axis.Y) >= 1)
            return PathNodeType.BLOCKED;
        int cells = entityBlockYSize;
        entityBlockYSize = 1;
        PathNodeType type = super.getNodeType(context, x, y, z, mob);
        entityBlockYSize = cells;
        // Furniture is walked in its own cell, not the one above
        return type == PathNodeType.OPEN ? PathNodeType.BLOCKED : type;
    }

    // Something under the middle, with its top under the walker's body
    private static boolean holdsUp(VoxelShape shape, double width) {
        if(!coversMiddle(shape, 0))
            return false;
        double top = shape.getMax(Direction.Axis.Y);
        return inColumn(shape, width, top - EDGE, top);
    }

    // Whether any piece of the shape is in the walker's column between those heights
    private static boolean inColumn(VoxelShape shape, double width, double from, double to) {
        return VoxelShapes.matchesAnywhere(shape, VoxelShapes.cuboid(0.5 - width / 2, from, 0.5 - width / 2, 0.5 + width / 2, to, 0.5 + width / 2), BooleanBiFunction.AND);
    }

    // Vanilla looks at whole cells above the walker, but its head reaches further on a crate or a gate's top, up to what hangs in the third cell
    private boolean headFits(PathContext context, int x, int y, int z, MobEntity mob, double feet) {
        double head = feet - y + mob.getHeight();
        // One cell more, since a wall lantern hangs below its own
        for(int up = 1; up < head + 1; up++) {
            VoxelShape shape = context.getBlockState(probe.set(x, y + up, z)).getCollisionShape(context.getWorld(), probe);
            if(!shape.isEmpty() && up + shape.getMin(Direction.Axis.Y) < head && coversMiddle(shape, mob.getWidth()))
                return false;
        }
        return true;
    }

    // Whether a shape's whole outline stands in the way of a walker down the middle of its cell
    private static boolean coversMiddle(VoxelShape shape, double width) {
        return shape.getMin(Direction.Axis.X) < 0.5 + width / 2 && shape.getMax(Direction.Axis.X) > 0.5 - width / 2
                && shape.getMin(Direction.Axis.Z) < 0.5 + width / 2 && shape.getMax(Direction.Axis.Z) > 0.5 - width / 2;
    }

    private boolean isShutHatch(int x, int y, int z) {
        BlockState state = stateAt(x, y, z);
        return Openable.of(state, stateAt(x, y - 1, z)) == Openable.HATCH && !state.get(Properties.OPEN);
    }

    // Above the top needs a floor to step off onto, unlike a one-block garden fence
    private boolean isLadderCell(int x, int y, int z) {
        boolean here = isClimbable(x, y, z);
        if(!here && !isClimbable(x, y - 1, z))
            return false;
        if(!isPassable(x, y, z) || !isPassable(x, y + 1, z))
            return false;
        return here || hasLanding(x, y, z);
    }

    // Only climb to somewhere to stand, or the npc climbs off the end. The floor can be part of the way up
    private boolean hasTop(int x, int y, int z) {
        while(isLadderCell(x, y, z)) {
            if(hasLanding(x, y, z))
                return true;
            y++;
        }
        return false;
    }

    // Passable, or only blocked at the side, like an open trapdoor
    private boolean hasRoom(int x, int y, int z) {
        return isPassable(x, y, z) || !coversMiddle(shapeAt(x, y, z), entity.getWidth());
    }

    private boolean hasLanding(int x, int y, int z) {
        for(Direction side : Direction.Type.HORIZONTAL) {
            int nextX = x + side.getOffsetX();
            int nextZ = z + side.getOffsetZ();
            for(int up = 0; up <= 1; up++) {
                int floor = y + up - 1;
                if(hasRoom(nextX, floor + 1, nextZ) && hasRoom(nextX, floor + 2, nextZ) && !hasRoom(nextX, floor, nextZ))
                    return true;
            }
        }
        return false;
    }
}
