package net.sevenstars.middleearth.features.npcs.settlement;

import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.poi.PointOfInterestStorage;
import net.sevenstars.middleearth.features.npcs.NpcBlocks;
import net.sevenstars.middleearth.features.npcs.NpcEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

// What there is to go to round a resident's bed, and whether it can walk there
public class Spots {
    // Spots a way is looked for to, each a search
    static final int TRIES = 4;
    // Longest way to one, in blocks, and how far from the bed a seat can be
    static final int LONGEST = 96;
    // A seat can be the longest way from the bed, and one bound for it that far beyond
    private static final int BOUND = 2 * LONGEST;

    static Optional<StructureStart> site(ServerWorld world, BlockPos bed) {
        return Optional.of(world.getStructureAccessor().getStructureContaining(bed, entry -> true)).filter(StructureStart::hasChildren);
    }

    // The box of its site's pieces. The start's own is 12 blocks wider where the structure shapes its ground
    static Optional<BlockBox> grounds(ServerWorld world, BlockPos bed) {
        return site(world, bed).map(start -> StructurePiece.boundingBox(start.getChildren().stream()));
    }

    // By column: a road follows the ground out of its box
    static boolean isOn(BlockBox grounds, BlockPos pos) {
        return grounds.intersectsXZ(pos.getX(), pos.getZ(), pos.getX(), pos.getZ());
    }

    // The seats in its site, or with no structure those within the longest way of the bed
    static List<BlockPos> seats(ServerWorld world, NpcEntity npc) {
        BlockPos bed = npc.bed();
        Optional<BlockBox> grounds = grounds(world, bed);
        return world.getPointOfInterestStorage().getPositions(type -> type.value() == NpcBlocks.SEATS,
                pos -> world.isPosLoaded(pos) && grounds.filter(box -> !isOn(box, pos)).isEmpty(),
                bed, LONGEST, PointOfInterestStorage.OccupationStatus.ANY).collect(Collectors.toList());
    }

    // All who can be bound for the same places
    static List<NpcEntity> others(ServerWorld world, NpcEntity npc) {
        return world.getEntitiesByClass(NpcEntity.class, new Box(npc.bed()).expand(BOUND), other -> other != npc);
    }

    // Where they are bound
    static Set<BlockPos> taken(List<NpcEntity> others) {
        return others.stream().flatMap(other -> other.duties().place().stream()).collect(Collectors.toSet());
    }

    // Over its house
    static boolean rains(ServerWorld world, NpcEntity npc) {
        return world.hasRain(world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, npc.bed()));
    }

    // The open cell on top of the ground in random columns round the centre
    static List<BlockPos> columns(ServerWorld world, Random random, BlockPos centre, int radius, int samples) {
        List<BlockPos> tops = new ArrayList<>();
        for(int i = 0; i < samples; i++) {
            BlockPos column = centre.add(random.nextBetween(-radius, radius), 0, random.nextBetween(-radius, radius));
            if(world.isPosLoaded(column))
                tops.add(world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, column));
        }
        return tops;
    }

    // The position is the cell stood in
    public static boolean onWholeFloor(World world, BlockPos pos) {
        return world.getBlockState(pos.down()).isSideSolidFullSquare(world, pos.down(), Direction.UP);
    }

    // Nothing in the cell to bump into
    public static boolean isClear(World world, BlockPos pos) {
        return world.getBlockState(pos).getCollisionShape(world, pos).isEmpty();
    }

    // Open to a side: a log not sunk in the ground, or the floor of a fountain's rim or a low wall, where a step is a drop or into the water
    static boolean bare(World world, BlockPos block) {
        return Direction.Type.HORIZONTAL.stream().map(block::offset).anyMatch(side -> isClear(world, side));
    }

    static Optional<Duties.Stop> reachable(NpcEntity npc, List<BlockPos> places, Duties.Kind kind) {
        return firstPath(npc, places, 1, Path::reachesTarget).map(path -> new Duties.Stop(path.getTarget(), kind));
    }

    // The first way found to one of a few places, searched to within the distance and ending where it should
    static Optional<Path> firstPath(NpcEntity npc, List<BlockPos> places, int distance, Predicate<Path> arrives) {
        for(BlockPos place : places.subList(0, Math.min(TRIES, places.size()))) {
            // Unlike the search without a length, this one does not move a solid target up
            Path path = npc.getNavigation().findPathTo(place, distance, LONGEST);
            if(path != null && arrives.test(path))
                return Optional.of(path);
        }
        return Optional.empty();
    }
}
