package net.sevenstars.middleearth.features.npcs.pathing;

import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityPose;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.npcs.NpcEntity;

import java.util.List;
import java.util.Optional;

// Where a sleeper stands once out of bed: the body, at its own size, touches no block and has a floor under it
// Vanilla goes by the size of the type, and wakes sleepers on top of crates or behind a wall
public class WakeSpot {
    // Lower than what the path maker walks over: nobody gets up onto a wood pile
    private static final double CARPET = 1 / 16.0;
    // Blocks from the bed's head to the furthest one read: the way on from a spot past the foot, and vanilla's look round the body there
    public static final int REACH = 4;

    public static Optional<Vec3d> beside(NpcEntity npc, BlockPos bed) {
        World world = npc.getEntityWorld();
        Direction facing = BedBlock.getDirection(world, bed);
        // Broken under the sleeper
        if(facing == null)
            return Optional.empty();
        List<BlockPos> halves = List.of(bed, bed.offset(facing.getOpposite()));
        // The bed's level, then down to the floor under a bunk. A cell up last: the floor round a sunken bed, or else a crate's top
        for(int[] levels : new int[][]{{0, -1, -2}, {1}}) {
            Optional<Vec3d> closedIn = Optional.empty();
            for(int level : levels)
                for(BlockPos half : halves)
                    for(Direction side : Direction.Type.HORIZONTAL) {
                        BlockPos cell = half.offset(side).up(level);
                        Optional<Vec3d> spot = standIn(npc, cell);
                        if(spot.isPresent() && hasWayOn(npc, cell, spot.get().y))
                            return spot;
                        if(closedIn.isEmpty())
                            closedIn = spot;
                    }
            if(closedIn.isPresent())
                return closedIn;
        }
        // Walled in: on the bed itself, if there is headroom
        return halves.stream().flatMap(half -> fit(npc, half, world.getBlockState(half).getCollisionShape(world, half)).stream()).findFirst();
    }

    // A spot beside it, its floor within a step
    private static boolean hasWayOn(NpcEntity npc, BlockPos cell, double floor) {
        for(Direction side : Direction.Type.HORIZONTAL)
            for(int level = -1; level <= 1; level++)
                if(standIn(npc, cell.offset(side).up(level)).filter(next -> Math.abs(next.y - floor) <= npc.getStepHeight()).isPresent())
                    return true;
        return false;
    }

    // Feet on a carpet in the cell, else on what is under it. Furniture in the cell leaves no room, and a bed or a fence's top is no floor
    private static Optional<Vec3d> standIn(NpcEntity npc, BlockPos cell) {
        World world = npc.getEntityWorld();
        BlockState in = world.getBlockState(cell);
        BlockState under = world.getBlockState(cell.down());
        // Vanilla's own list of what a respawning player is kept off, and water
        if(npc.getType().isInvalidSpawn(in) || npc.getType().isInvalidSpawn(under) || !in.getFluidState().isEmpty())
            return Optional.empty();
        VoxelShape own = in.getCollisionShape(world, cell);
        // The path maker's floor, so it can walk off
        if(own.getMax(Direction.Axis.Y) <= CARPET && NpcPathNodeMaker.holdsUp(own, npc.getWidth(), npc.getStepHeight()))
            return fit(npc, cell, own);
        VoxelShape floor = under.getCollisionShape(world, cell.down());
        boolean stands = !(under.getBlock() instanceof BedBlock) && !NpcPathNodeMaker.isTooTall(floor) && NpcPathNodeMaker.holdsUp(floor, npc.getWidth(), npc.getStepHeight());
        return stands ? fit(npc, cell.down(), floor) : Optional.empty();
    }

    // On top of the shape in that cell, if the body has room there
    private static Optional<Vec3d> fit(NpcEntity npc, BlockPos cell, VoxelShape floor) {
        Vec3d spot = Vec3d.ofBottomCenter(cell).add(0, floor.getMax(Direction.Axis.Y), 0);
        return npc.getEntityWorld().isSpaceEmpty(npc, npc.getDimensions(EntityPose.STANDING).getBoxAt(spot)) ? Optional.of(spot) : Optional.empty();
    }
}
