package net.sevenstars.middleearth.features.npcs.settlement;

import net.minecraft.entity.ai.brain.Activity;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.poi.PointOfInterestStorage;
import net.minecraft.world.poi.PointOfInterestType;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.npcs.NpcBlocks;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;
import net.sevenstars.middleearth.features.npcs.Refuge;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

// Where a guard or one with no station goes in its work hours, and anybody in its free time, one place after another. It moves on when it has been there a while, not by the clock
// A guard shares its site's markers with the others there: it stands at a post nobody has, goes by the patrol spots and takes another post. With no markers it walks the grounds and the walls and looks in on somebody's work or cell. Anybody else goes on errands: a chore about the house, or out to gather, chop, fish or hunt, and brings home what it found. Free time is spent on seats and in the square
public class Duties {
    // With the seconds it stays there. A post and a patrol spot are markers, the others it finds
    public enum Kind {
        POST(50), PATROL(4), ROUND(8), CHORE(25), GATHER(25), CHOP(40), FISH(60), HUNT(40), HAUL(3), SIT(90), MEET(40);

        private final int stay;

        Kind(int stay) {
            this.stay = stay;
        }
    }

    // With what it carries there
    record Stop(BlockPos pos, Kind kind, Item load) {
        Stop(BlockPos pos, Kind kind) {
            this(pos, kind, Items.AIR);
        }
    }

    // Seconds at most on the way to a place, and before it looks again when it found none
    private static final int WALK = 150, RETRY = 8;
    // Blocks round the bed it goes on its rounds, the whole grounds where no structure says how far they go
    private static final int GROUNDS = 32;
    private static final int SPOT_SAMPLES = 128;
    // Spots a way is looked for to, each a search
    private static final int TRIES = 4;
    // Longest way to one, in blocks, and how far from the bed a marker can be. One further off is gone to from a spot between
    static final int LONGEST = 96;
    // One round in this many is indoors
    private static final int INDOORS = 4;

    // On guard it sees as far as it may take an enemy on
    private static final EntityAttributeModifier WATCHFUL = new EntityAttributeModifier(MiddleEarth.id("watchful"), NpcSchedule.GUARD_SIGHT_RADIUS - NpcEntity.BASE_SIGHT, EntityAttributeModifier.Operation.ADD_VALUE);

    private Optional<Stop> stop = Optional.empty();
    // The patrol spots it has still to go by before they start over
    private final List<BlockPos> lap = new ArrayList<>();
    private Optional<BlockPos> post = Optional.empty();
    private boolean arrived;
    private int left;
    private @Nullable Activity during;

    // The place for now. Empty off duty and when it finds none
    public Optional<BlockPos> place() {
        return stop.map(Stop::pos);
    }

    public boolean doing(Kind... kinds) {
        return stop.filter(found -> List.of(kinds).contains(found.kind)).isPresent();
    }

    // Air when it carries nothing
    public Item load() {
        return stop.map(Stop::load).orElse(Items.AIR);
    }

    // On its shift, a fight in it included
    public static boolean guarding(NpcEntity npc) {
        return npc.getAttributeInstance(EntityAttributes.FOLLOW_RANGE).hasModifier(WATCHFUL.id());
    }

    // Once a second. A fight stops the count, so it goes back to where it was
    public void update(ServerWorld world, NpcEntity npc) {
        if(npc.getTarget() != null)
            return;
        Activity activity = NpcSchedule.activity(npc);
        boolean guard = npc.isGuard(), working = activity == Activity.WORK;
        setGuarding(npc, guard && working);
        // Its trade's stations go by the clock, and a prisoner has nowhere to be
        boolean kept = activity == null || NpcSchedule.staysIn(npc) || npc.isPrisoner() || working && !npc.household().links().isEmpty();
        if(kept || activity != during) {
            stop = Optional.empty();
            lap.clear();
            left = 0;
        }
        during = activity;
        if(kept)
            return;
        if(!arrived && place().filter(npc.getPositionTarget()::equals).isPresent() && npc.isInPositionTargetRange()) {
            arrived = true;
            left = stop.get().kind.stay;
        }
        if(left-- > 0 || npc.isSleeping())
            return;
        // It gets up first: no way is found from a seat or in the air
        if(npc.hasVehicle())
            stop = Optional.empty();
        if(!npc.footed())
            return;
        Optional<Stop> last = arrived ? stop : Optional.empty();
        arrived = false;
        // A lord's work is his leisure
        boolean lord = npc.identity().job().filter(job -> job.value().category() == NpcJob.Category.DUTY).isPresent();
        stop = !working || lord ? Pastimes.pastime(world, npc) : guard ? next(world, npc) : Errands.errand(world, npc, last);
        // With nowhere to go it soon looks again
        left = stop.isPresent() ? WALK : RETRY;
    }

    private static void setGuarding(NpcEntity npc, boolean on) {
        if(guarding(npc) == on)
            return;
        EntityAttributeInstance range = npc.getAttributeInstance(EntityAttributes.FOLLOW_RANGE);
        if(on)
            range.updateModifier(WATCHFUL);
        else
            range.removeModifier(WATCHFUL);
    }

    private Optional<Stop> next(ServerWorld world, NpcEntity npc) {
        // Taken by others, and then also those it tries in this choice
        Set<BlockPos> closed = taken(world, npc);
        Optional<Stop> next = nextSpot(npc, closed);
        if(next.isPresent())
            return next;
        // The lap is over, also when others are at all that is left of it
        if(closed.containsAll(lap)) {
            lap.clear();
            lap.addAll(markers(world, npc, NpcBlocks.PATROL_SPOTS));
        }
        return nextPost(world, npc, closed).or(() -> nextSpot(npc, closed)).or(() -> round(world, npc));
    }

    // The nearest it has not been by that no other guard is at and it can walk to
    private Optional<Stop> nextSpot(NpcEntity npc, Set<BlockPos> closed) {
        place().ifPresent(lap::remove);
        List<BlockPos> free = lap.stream().filter(spot -> !closed.contains(spot)).sorted(Comparator.comparingDouble(spot -> spot.getSquaredDistance(npc.getBlockPos()))).limit(TRIES).toList();
        Optional<Stop> next = reachable(npc, free, Kind.PATROL);
        // Off the lap with those it cannot get to, and not looked for again in this choice
        List<BlockPos> tried = next.map(stop -> free.subList(0, free.indexOf(stop.pos()) + 1)).orElse(free);
        lap.removeAll(tried);
        closed.addAll(tried);
        return next;
    }

    // One no other guard is at, the last it had only when there is no other
    private Optional<Stop> nextPost(ServerWorld world, NpcEntity npc, Set<BlockPos> closed) {
        List<BlockPos> free = markers(world, npc, NpcBlocks.GUARD_POSTS);
        free.removeIf(found -> place().equals(Optional.of(found)) || closed.contains(found));
        Util.shuffle(free, npc.getRandom());
        if(post.isPresent() && free.remove(post.get()))
            free.add(post.get());
        Optional<Stop> next = reachable(npc, free, Kind.POST);
        if(next.isPresent())
            post = next.map(Stop::pos);
        return next;
    }

    // Each marker of the kind in its site, or with no structure each within the longest way of the bed
    static List<BlockPos> markers(ServerWorld world, NpcEntity npc, PointOfInterestType kind) {
        BlockPos bed = npc.household().bed().orElseThrow();
        StructureStart site = site(world, npc);
        return world.getPointOfInterestStorage().getPositions(type -> type.value() == kind,
                // By column: a road follows the ground out of its box
                pos -> world.isPosLoaded(pos) && (!site.hasChildren() || site.getBoundingBox().intersectsXZ(pos.getX(), pos.getZ(), pos.getX(), pos.getZ())),
                bed, LONGEST, PointOfInterestStorage.OccupationStatus.ANY).collect(Collectors.toList());
    }

    // Without children when its bed is in no structure
    static StructureStart site(ServerWorld world, NpcEntity npc) {
        return world.getStructureAccessor().getStructureContaining(npc.household().bed().orElseThrow(), entry -> true);
    }

    // Where the others are bound. Twice the longest way: a marker can be that far from the bed, and one bound for it that far beyond
    static Set<BlockPos> taken(ServerWorld world, NpcEntity npc) {
        Box box = new Box(npc.household().bed().orElseThrow()).expand(2 * LONGEST);
        return world.getEntitiesByClass(NpcEntity.class, box, other -> other != npc).stream().map(NpcEntity::getPositionTarget).collect(Collectors.toCollection(HashSet::new));
    }

    private static Optional<Stop> round(ServerWorld world, NpcEntity npc) {
        if(npc.household().refuge().filter(Refuge::underground).isPresent())
            return indoors(world, npc);
        Optional<Stop> indoors = npc.getRandom().nextInt(INDOORS) == 0 ? indoors(world, npc) : Optional.empty();
        return indoors.or(() -> reachable(npc, outdoors(world, npc), Kind.ROUND));
    }

    // Open to the sky inside the ring round the site. Every other time the highest first, which are its walls where a way leads up
    private static List<BlockPos> outdoors(ServerWorld world, NpcEntity npc) {
        BlockPos bed = npc.household().bed().orElseThrow();
        Optional<Refuge> site = npc.household().refuge();
        BlockPos centre = site.map(ring -> BlockPos.ofFloored(ring.centre())).orElse(bed);
        int radius = site.map(ring -> MathHelper.ceil(ring.radius())).orElse(GROUNDS);
        Random random = npc.getRandom();
        // A whole floor, which most roofs are not
        List<BlockPos> spots = Errands.columns(world, random, centre, radius, SPOT_SAMPLES).stream()
                .filter(spot -> spot.isWithinDistance(bed, GROUNDS) && Errands.onWholeFloor(world, spot))
                .collect(Collectors.toList());
        if(random.nextBoolean())
            spots.sort((a, b) -> b.getY() - a.getY());
        return spots;
    }

    // A station of one of the residents near its bed, each counted once so a field does not outweigh the rest, or a prisoner
    private static Optional<Stop> indoors(ServerWorld world, NpcEntity npc) {
        BlockPos own = npc.household().bed().orElseThrow();
        List<BlockPos> places = new ArrayList<>();
        for(NpcEntity other : world.getEntitiesByClass(NpcEntity.class, new Box(own).expand(LONGEST), resident -> resident != npc)) {
            Optional<BlockPos> bed = other.household().bed().filter(found -> found.isWithinDistance(own, GROUNDS));
            if(bed.isPresent())
                (other.isPrisoner() ? bed : Util.getRandomOrEmpty(other.household().links(), npc.getRandom())).ifPresent(places::add);
        }
        return Util.getRandomOrEmpty(places, npc.getRandom()).map(pos -> new Stop(pos, Kind.ROUND));
    }

    static Optional<Stop> reachable(NpcEntity npc, List<BlockPos> places, Kind kind) {
        return firstPath(npc, places, 1).map(path -> new Stop(path.getTarget(), kind));
    }

    // To within the distance of the first of a few places it can walk to
    static Optional<Path> firstPath(NpcEntity npc, List<BlockPos> places, int distance) {
        for(BlockPos place : places.subList(0, Math.min(TRIES, places.size()))) {
            // Unlike the search without a length, this one does not move a solid target up
            Path path = npc.getNavigation().findPathTo(place, distance, LONGEST);
            if(path != null && path.reachesTarget())
                return Optional.of(path);
        }
        return Optional.empty();
    }
}
