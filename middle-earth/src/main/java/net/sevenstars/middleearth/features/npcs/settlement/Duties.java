package net.sevenstars.middleearth.features.npcs.settlement;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.ai.brain.Activity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.special.SeatBlock;
import net.sevenstars.middleearth.features.npcs.NpcBlocks;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;
import net.sevenstars.middleearth.features.npcs.Refuge;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.utils.BlockTagsME;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

// Where a guard or one with no station goes in its work hours, and anybody in its free time, one place after another. It moves on when it has been there a while, not by the clock
// A guard shares its site's markers with the others there: it stands at a post nobody has, goes by the patrol spots and takes another post. With no markers it walks the grounds and the walls and looks in on somebody's work or cell. Anybody else goes on errands: a chore about the house, or out to gather, chop, fish or hunt, and brings home what it found. Free time is spent on seats and in the square. All of them first go to where one of their own fell
public class Duties {
    // With the seconds it stays there, and the blocks and the tool of one done to a block. A post and a patrol spot are markers, the others it finds
    public enum Kind {
        POST(50), PATROL(4), ROUND(8), CHORE(25, BlockTagsME.NPC_CHORES, Items.AIR), GATHER(25, BlockTagsME.NPC_FORAGE, Items.AIR), CHOP(40, BlockTags.LOGS, Items.IRON_AXE),
        FISH(60), HUNT(40), HAUL(3), SIT(90), MEET(40), MOURN(20);

        private final int stay;
        private final @Nullable TagKey<Block> blocks;
        private final Item tool;

        Kind(int stay) {
            this(stay, null, Items.AIR);
        }

        Kind(int stay, @Nullable TagKey<Block> blocks, Item tool) {
            this.stay = stay;
            this.blocks = blocks;
            this.tool = tool;
        }

        boolean isDoneTo(BlockState state) {
            return blocks != null && state.isIn(blocks);
        }
    }

    // With what it was given to hold: a meal, or what it brings home
    record Stop(BlockPos pos, Kind kind, Optional<Item> load) {
        Stop(BlockPos pos, Kind kind) {
            this(pos, kind, Optional.empty());
        }
    }

    // Seconds at most on the way to a place, and before it looks again when it found none or chose to stroll
    private static final int WALK = 150, RETRY = 8;
    // Blocks round the bed it goes on its rounds, the whole grounds where no structure says how far they go
    private static final int GROUNDS = 32;
    private static final int SPOT_SAMPLES = 128;
    // Blocks from one who fell at which the others stand, and from each other
    private static final int RING = 3, APART = 3;
    // One round in this many is indoors
    private static final int INDOORS = 4;

    // On guard it sees as far as it may take an enemy on
    private static final EntityAttributeModifier WATCHFUL = new EntityAttributeModifier(MiddleEarth.id("watchful"), NpcSchedule.GUARD_SIGHT_RADIUS - NpcEntity.BASE_SIGHT, EntityAttributeModifier.Operation.ADD_VALUE);

    private Optional<Stop> stop = Optional.empty();
    // The patrol spots it has still to go by before they start over
    private final List<BlockPos> lap = new ArrayList<>();
    private Optional<BlockPos> post = Optional.empty();
    // Where one of its own fell, until it sets out for there
    private Optional<BlockPos> fallen = Optional.empty();
    // Whom its mourning stop is for, of no meaning at any other stop
    private Optional<BlockPos> grave = Optional.empty();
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

    // Before all else but a fight and shelter
    // Of several who fell it goes to the one nearest its bed. Once it has set out it keeps to that one
    public void mourn(BlockPos bed, BlockPos where) {
        if(!doing(Kind.MOURN) && fallen.filter(other -> other.getSquaredDistance(bed) <= where.getSquaredDistance(bed)).isEmpty())
            fallen = Optional.of(where);
    }

    // Whom it mourns lies there
    public Optional<BlockPos> grave() {
        return grave;
    }

    public boolean mourns() {
        return fallen.isPresent() || doing(Kind.MOURN);
    }

    public boolean atLeisure() {
        return doing(Kind.SIT, Kind.MEET);
    }

    // What its errand does to the block there, which can be gone or another since it was chosen
    public Optional<NpcJob.Work> work(BlockState state) {
        return stop.filter(found -> found.kind.isDoneTo(state)).map(found -> new NpcJob.Work(found.kind.tool, false));
    }

    // What it holds from the way there on: air for empty hands, as at leisure, and nothing for what it has in hand anyway
    public Optional<Item> load() {
        return stop.flatMap(Stop::load).or(() -> atLeisure() ? Optional.of(Items.AIR) : Optional.empty());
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
        setGuarding(npc, NpcSchedule.onShift(npc));
        // Its trade's stations go by the clock, and a prisoner has nowhere to be
        boolean chooses = activity != null && !NpcSchedule.staysIn(npc) && !NpcSchedule.atTrade(npc) && !npc.isPrisoner();
        if(!chooses || activity != during)
            reset();
        during = activity;
        if(!chooses)
            return;
        if(!arrived && NpcSchedule.atPlace(npc)) {
            arrived = true;
            left = stop.orElseThrow().kind.stay;
        }
        // Its seat has gone to somebody else
        boolean lost = !npc.hasVehicle() && stop.filter(seat -> seat.kind == Kind.SIT && !SeatBlock.isFree(world, seat.pos)).isPresent();
        if(fallen.isEmpty() && !lost && left-- > 0 || npc.isSleeping())
            return;
        // It gets up first, as no way is found from a seat
        if(npc.hasVehicle()) {
            reset();
            return;
        }
        // Nor in the air
        if(!npc.footed())
            return;
        // First to the one who fell. Once it has been there its day says again where it belongs
        if(mourns()) {
            grave = fallen;
            stop = fallen.flatMap(spot -> Spots.reachable(npc, ring(world, npc, spot), Kind.MOURN));
            fallen = Optional.empty();
            arrived = false;
            left = stop.isPresent() ? WALK : 0;
            return;
        }
        Optional<Stop> done = arrived ? stop : Optional.empty();
        arrived = false;
        stop = choose(world, npc, activity, done);
        // With nowhere to go it soon looks again
        left = stop.isPresent() ? WALK : RETRY;
    }

    // Not the last post, which it leaves to others after its next shift too
    private void reset() {
        stop = Optional.empty();
        lap.clear();
        arrived = false;
        left = 0;
    }

    private Optional<Stop> choose(ServerWorld world, NpcEntity npc, Activity activity, Optional<Stop> done) {
        // A duty, as a lord's, has no work of its own
        if(activity != Activity.WORK || npc.identity().job().filter(job -> job.value().category() == NpcJob.Category.DUTY).isPresent())
            return Pastimes.pastime(world, npc);
        if(npc.isGuard())
            return next(world, npc);
        return done.flatMap(errand -> Errands.haul(world, npc, errand)).or(() -> Errands.errand(world, npc));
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
        Set<BlockPos> closed = Spots.taken(Spots.others(world, npc, Spots.BOUND));
        Optional<Stop> next = nextSpot(npc, closed);
        if(next.isPresent())
            return next;
        // The lap is over, also when others are at all that is left of it
        if(closed.containsAll(lap)) {
            lap.clear();
            lap.addAll(Spots.markers(world, npc, NpcBlocks.PATROL_SPOTS));
        }
        return nextPost(world, npc, closed).or(() -> nextSpot(npc, closed)).or(() -> round(world, npc));
    }

    // The nearest it has not been by that no other guard is at and it can walk to
    private Optional<Stop> nextSpot(NpcEntity npc, Set<BlockPos> closed) {
        place().ifPresent(lap::remove);
        List<BlockPos> free = lap.stream().filter(spot -> !closed.contains(spot)).sorted(Comparator.comparingDouble(spot -> spot.getSquaredDistance(npc.getBlockPos()))).limit(Spots.TRIES).toList();
        Optional<Stop> next = Spots.reachable(npc, free, Kind.PATROL);
        // Off the lap with those it cannot get to, and not looked for again in this choice
        List<BlockPos> tried = next.map(stop -> free.subList(0, free.indexOf(stop.pos()) + 1)).orElse(free);
        lap.removeAll(tried);
        closed.addAll(tried);
        return next;
    }

    // One no other guard is at, the last it had only when there is no other
    private Optional<Stop> nextPost(ServerWorld world, NpcEntity npc, Set<BlockPos> closed) {
        List<BlockPos> free = Spots.markers(world, npc, NpcBlocks.GUARD_POSTS);
        free.removeIf(found -> place().equals(Optional.of(found)) || closed.contains(found));
        Util.shuffle(free, npc.getRandom());
        if(post.isPresent() && free.remove(post.get()))
            free.add(post.get());
        Optional<Stop> next = Spots.reachable(npc, free, Kind.POST);
        if(next.isPresent())
            post = next.map(Stop::pos);
        return next;
    }

    // Floors in a loose ring round the one who fell that nobody else is bound for, those clear of the others first
    private static List<BlockPos> ring(ServerWorld world, NpcEntity npc, BlockPos centre) {
        Set<BlockPos> taken = Spots.taken(Spots.others(world, npc, Spots.BOUND));
        List<BlockPos> floors = Util.copyShuffled(BlockPos.stream(centre.add(-RING, -1, -RING), centre.add(RING, 1, RING)).map(BlockPos::toImmutable)
                .filter(spot -> !spot.isWithinDistance(centre, RING - 1) && !taken.contains(spot) && Spots.onWholeFloor(world, spot)
                        && world.getBlockState(spot).getCollisionShape(world, spot).isEmpty()), npc.getRandom());
        floors.sort(Comparator.comparing(spot -> taken.stream().anyMatch(other -> other.isWithinDistance(spot, APART))));
        return floors;
    }

    private static Optional<Stop> round(ServerWorld world, NpcEntity npc) {
        if(npc.household().underground())
            return indoors(world, npc);
        Optional<Stop> indoors = npc.getRandom().nextInt(INDOORS) == 0 ? indoors(world, npc) : Optional.empty();
        return indoors.or(() -> Spots.reachable(npc, outdoors(world, npc), Kind.ROUND));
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
    private static Optional<Stop> indoors(ServerWorld world, NpcEntity npc) {
        BlockPos own = npc.household().bed().orElseThrow();
        List<BlockPos> places = new ArrayList<>();
        for(NpcEntity other : Spots.others(world, npc, Spots.LONGEST)) {
            Optional<BlockPos> bed = other.household().bed().filter(found -> found.isWithinDistance(own, GROUNDS));
            if(bed.isPresent())
                (other.isPrisoner() ? bed : Util.getRandomOrEmpty(other.household().links(), npc.getRandom())).ifPresent(places::add);
        }
        return Util.getRandomOrEmpty(places, npc.getRandom()).map(pos -> new Stop(pos, Kind.ROUND));
    }
}
