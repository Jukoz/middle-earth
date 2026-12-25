package net.sevenstars.middleearth.features.npcs.settlement;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import net.sevenstars.middleearth.features.npcs.NpcBlocks;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.Refuge;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

// Where a guard goes next on its shift
class Rounds {
    // Blocks round the bed it goes on its rounds, the whole grounds where no structure says how far they go
    private static final int GROUNDS = 32;
    private static final int SPOT_SAMPLES = 128;
    // One round in this many is indoors
    private static final int INDOORS = 4;

    // The patrol spots it has still to go by before they start over
    private final List<BlockPos> lap = new ArrayList<>();
    private Optional<BlockPos> post = Optional.empty();

    void endLap() {
        lap.clear();
    }

    // From where it is now
    Optional<Duties.Stop> next(ServerWorld world, NpcEntity npc, Optional<BlockPos> at) {
        // Taken by others, and then also those it tries in this choice
        Set<BlockPos> closed = Spots.taken(Spots.others(world, npc, Spots.BOUND));
        Optional<Duties.Stop> next = nextSpot(npc, at, closed);
        if(next.isPresent())
            return next;
        // The lap is over, also when others are at all that is left of it
        if(closed.containsAll(lap)) {
            lap.clear();
            lap.addAll(Spots.markers(world, npc, NpcBlocks.PATROL_SPOTS));
        }
        return nextPost(world, npc, at, closed).or(() -> nextSpot(npc, at, closed)).or(() -> round(world, npc));
    }

    // The nearest it has not been by that no other guard is at and it can walk to
    private Optional<Duties.Stop> nextSpot(NpcEntity npc, Optional<BlockPos> at, Set<BlockPos> closed) {
        at.ifPresent(lap::remove);
        List<BlockPos> free = lap.stream().filter(spot -> !closed.contains(spot)).sorted(Comparator.comparingDouble(spot -> spot.getSquaredDistance(npc.getBlockPos()))).limit(Spots.TRIES).toList();
        Optional<Duties.Stop> next = Spots.reachable(npc, free, Duties.Kind.PATROL);
        // Off the lap with those it cannot get to, and not looked for again in this choice
        List<BlockPos> tried = next.map(stop -> free.subList(0, free.indexOf(stop.pos()) + 1)).orElse(free);
        lap.removeAll(tried);
        closed.addAll(tried);
        return next;
    }

    // One no other guard is at, the last it had only when there is no other
    private Optional<Duties.Stop> nextPost(ServerWorld world, NpcEntity npc, Optional<BlockPos> at, Set<BlockPos> closed) {
        List<BlockPos> free = Spots.markers(world, npc, NpcBlocks.GUARD_POSTS);
        free.removeIf(found -> at.equals(Optional.of(found)) || closed.contains(found));
        Util.shuffle(free, npc.getRandom());
        if(post.isPresent() && free.remove(post.get()))
            free.add(post.get());
        Optional<Duties.Stop> next = Spots.reachable(npc, free, Duties.Kind.POST);
        if(next.isPresent())
            post = next.map(Duties.Stop::pos);
        return next;
    }

    private static Optional<Duties.Stop> round(ServerWorld world, NpcEntity npc) {
        if(npc.household().underground())
            return indoors(world, npc);
        Optional<Duties.Stop> indoors = npc.getRandom().nextInt(INDOORS) == 0 ? indoors(world, npc) : Optional.empty();
        return indoors.or(() -> Spots.reachable(npc, outdoors(world, npc), Duties.Kind.ROUND));
    }

    // Open to the sky inside the ring round the site. Every other time the highest first, which are its walls where a way leads up
    private static List<BlockPos> outdoors(ServerWorld world, NpcEntity npc) {
        BlockPos bed = npc.household().bed().orElseThrow();
        Optional<Refuge> site = npc.household().refuge();
        BlockPos centre = site.map(ring -> BlockPos.ofFloored(ring.centre())).orElse(bed);
        int radius = site.map(ring -> MathHelper.ceil(ring.radius())).orElse(GROUNDS);
        Random random = npc.getRandom();
        // A whole floor, which most roofs are not
        List<BlockPos> spots = Spots.columns(world, random, centre, radius, SPOT_SAMPLES).stream()
                .filter(spot -> spot.isWithinDistance(bed, GROUNDS) && Spots.onWholeFloor(world, spot))
                .collect(Collectors.toList());
        if(random.nextBoolean())
            spots.sort((a, b) -> b.getY() - a.getY());
        return spots;
    }

    // A station of one of the residents near its bed, each counted once so a field does not outweigh the rest, or a prisoner
    private static Optional<Duties.Stop> indoors(ServerWorld world, NpcEntity npc) {
        BlockPos own = npc.household().bed().orElseThrow();
        List<BlockPos> places = new ArrayList<>();
        for(NpcEntity other : Spots.others(world, npc, Spots.LONGEST)) {
            Optional<BlockPos> bed = other.household().bed().filter(found -> found.isWithinDistance(own, GROUNDS));
            if(bed.isPresent())
                (other.isPrisoner() ? bed : Util.getRandomOrEmpty(other.household().links(), npc.getRandom())).ifPresent(places::add);
        }
        return Util.getRandomOrEmpty(places, npc.getRandom()).map(pos -> new Duties.Stop(pos, Duties.Kind.ROUND));
    }
}
