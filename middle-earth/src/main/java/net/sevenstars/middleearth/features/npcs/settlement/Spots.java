package net.sevenstars.middleearth.features.npcs.settlement;

import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.poi.PointOfInterestStorage;
import net.sevenstars.middleearth.features.npcs.NpcBlocks;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;
import net.sevenstars.middleearth.features.npcs.Refuge;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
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
    private static final int SAMPLES = 128;

    static Optional<StructureStart> site(ServerWorld world, BlockPos bed) {
        return Optional.of(world.getStructureAccessor().getStructureContaining(bed, entry -> true)).filter(StructureStart::hasChildren);
    }

    // The seats in its site, or with no structure those within the longest way of the bed
    static List<BlockPos> seats(ServerWorld world, NpcEntity npc) {
        BlockPos bed = npc.household().bed().orElseThrow();
        Optional<StructureStart> site = site(world, bed);
        return world.getPointOfInterestStorage().getPositions(type -> type.value() == NpcBlocks.SEATS,
                // By column: a road follows the ground out of its box
                pos -> world.isPosLoaded(pos) && site.filter(start -> !start.getBoundingBox().intersectsXZ(pos.getX(), pos.getZ(), pos.getX(), pos.getZ())).isEmpty(),
                bed, LONGEST, PointOfInterestStorage.OccupationStatus.ANY).collect(Collectors.toList());
    }

    // All who can be bound for the same places
    static List<NpcEntity> others(ServerWorld world, NpcEntity npc) {
        return world.getEntitiesByClass(NpcEntity.class, new Box(npc.household().bed().orElseThrow()).expand(BOUND), other -> other != npc);
    }

    // Where they are bound. One that flees keeps its place
    static Set<BlockPos> taken(List<NpcEntity> others) {
        return others.stream().map(NpcEntity::getPositionTarget).collect(Collectors.toCollection(HashSet::new));
    }

    // Over its house
    static boolean rains(ServerWorld world, NpcEntity npc) {
        return world.hasRain(world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, npc.household().bed().orElseThrow()));
    }

    // Open to the sky inside the ring round its site. Every other time the highest first, which are its walls where a way leads up
    static List<BlockPos> grounds(ServerWorld world, NpcEntity npc) {
        if(npc.household().underground())
            return List.of();
        BlockPos bed = npc.household().bed().orElseThrow();
        Optional<Refuge> site = npc.household().refuge();
        BlockPos centre = site.map(ring -> BlockPos.ofFloored(ring.centre())).orElse(bed);
        int radius = site.map(ring -> MathHelper.ceil(ring.radius())).orElse(NpcSchedule.HOME_RADIUS);
        // A whole floor, which most roofs are not
        List<BlockPos> spots = columns(world, npc.getRandom(), centre, radius, SAMPLES).stream()
                .filter(spot -> spot.isWithinDistance(bed, NpcSchedule.HOME_RADIUS) && onWholeFloor(world, spot)).collect(Collectors.toList());
        if(npc.getRandom().nextBoolean())
            spots.sort(Comparator.comparingInt(BlockPos::getY).reversed());
        return spots;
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

    // Open to a side: a log not sunk in the ground, or the floor of a fountain's rim or a low wall, where a step is a drop or into the water
    static boolean bare(World world, BlockPos block) {
        return Direction.Type.HORIZONTAL.stream().map(block::offset).anyMatch(side -> world.getBlockState(side).getCollisionShape(world, side).isEmpty());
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
