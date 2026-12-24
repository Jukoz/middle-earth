package net.sevenstars.middleearth.features.npcs.settlement;

import net.minecraft.block.BedBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.ai.brain.Activity;
import net.minecraft.entity.ai.pathing.MobNavigation;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;
import net.sevenstars.middleearth.features.npcs.Refuge;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJobs;
import net.sevenstars.middleearth.utils.BlockTagsME;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

// Where a guard or one with no station goes in its work hours, one place after another. It moves on when it has been there a while, not by the clock
// A guard stands at a post, walks its route once round and goes to the next post. With neither it walks the grounds and the walls and looks in on somebody's work or cell. Anybody else forages or finds a chore about the house
public class Duties {
    // Seconds at a place, and the longest on the way to one
    private static final int POST_STAY = 50, ROUND_STAY = 8, ROUTE_STAY = 4, CHORE_STAY = 25;
    private static final int WALK = 150;
    // Blocks round the bed it goes on its rounds, the whole grounds where no structure says how far they go. A chase starts from there, and its ring is round the bed
    private static final int GROUNDS = 32;
    private static final int CHORE_REACH = 16, CHORE_HEIGHT = 5;
    private static final int CHORE_SAMPLES = 400;
    private static final int SPOT_SAMPLES = 128;
    // Spots a way is looked for to, each a search
    private static final int TRIES = 4;
    // Longest way to one, in blocks
    private static final int LONGEST = 96;
    // One round in this many is indoors
    private static final int INDOORS = 4;

    private Optional<BlockPos> place = Optional.empty();
    // What is left of the way round
    private final Deque<BlockPos> lap = new ArrayDeque<>();
    private boolean arrived;
    private int left, stay;
    private int post = -1;

    public static boolean guards(NpcEntity npc) {
        return npc.isFighter() && npc.identity().job().isEmpty();
    }

    // The place for now. Empty off duty and when it finds none
    public Optional<BlockPos> place() {
        return place;
    }

    // Once a second. A fight stops the count, so it goes back to where it was
    public void update(ServerWorld world, NpcEntity npc) {
        if(npc.getTarget() != null)
            return;
        if(NpcSchedule.activity(npc) != Activity.WORK) {
            place = Optional.empty();
            lap.clear();
            left = 0;
            return;
        }
        boolean guards = guards(npc);
        List<BlockPos> posts = npc.household().links();
        // Its trade's stations go by the clock, and a lord or a prisoner has nowhere to be
        if(!guards && (!posts.isEmpty() || npc.identity().job().filter(job -> job.value().category() == NpcJob.Category.DUTY).isPresent()))
            return;
        if(!arrived && place.filter(npc.getPositionTarget()::equals).isPresent() && npc.isInPositionTargetRange()) {
            arrived = true;
            left = stay;
        }
        if(left-- > 0)
            return;
        arrived = false;
        left = WALK;
        place = guards ? next(world, npc) : chore(world, npc);
    }

    private Optional<BlockPos> next(ServerWorld world, NpcEntity npc) {
        List<BlockPos> posts = npc.household().links(), route = npc.household().route();
        stay = ROUTE_STAY;
        Optional<BlockPos> point = nextPoint(npc);
        if(point.isPresent())
            return point;
        if(!route.isEmpty())
            startLap(world, npc, route);
        stay = POST_STAY;
        // Without a post it rests where the lap starts
        if(posts.isEmpty())
            point = nextPoint(npc);
        // Its only post, with a round between
        else if(posts.size() > 1 || !route.isEmpty() || !place.equals(Optional.of(posts.getFirst())))
            point = Optional.of(nextPost(world, npc, posts));
        if(point.isPresent())
            return point;
        stay = ROUND_STAY;
        return round(world, npc);
    }

    // The next on the way round that it can walk to
    private Optional<BlockPos> nextPoint(NpcEntity npc) {
        while(!lap.isEmpty()) {
            Optional<BlockPos> point = reachable(npc, List.of(lap.poll()));
            if(point.isPresent())
                return point;
        }
        return Optional.empty();
    }

    // Once round from the nearest point that no other guard is at
    private void startLap(ServerWorld world, NpcEntity npc, List<BlockPos> route) {
        BlockPos start = route.stream().filter(point -> !taken(world, npc, point)).min(Comparator.comparingDouble(point -> point.getSquaredDistance(npc.getBlockPos()))).orElse(route.getFirst());
        int from = route.indexOf(start);
        lap.addAll(route.subList(from, route.size()));
        lap.addAll(route.subList(0, from));
    }

    // The next that no other guard is at or on its way to, if there is one
    private BlockPos nextPost(ServerWorld world, NpcEntity npc, List<BlockPos> posts) {
        post = post < 0 ? npc.getRandom().nextInt(posts.size()) : post + 1;
        for(int i = 0; i < posts.size() && taken(world, npc, posts.get(post % posts.size())); i++)
            post++;
        post %= posts.size();
        return posts.get(post);
    }

    private static boolean taken(ServerWorld world, NpcEntity npc, BlockPos place) {
        return !world.getEntitiesByClass(NpcEntity.class, new Box(place).expand(LONGEST), other -> other != npc && place.equals(other.getPositionTarget())).isEmpty();
    }

    private static Optional<BlockPos> round(ServerWorld world, NpcEntity npc) {
        boolean underground = npc.household().refuge().filter(Refuge::underground).isPresent();
        if(underground || npc.getRandom().nextInt(INDOORS) == 0) {
            Optional<BlockPos> indoors = Util.getRandomOrEmpty(others(world, npc), npc.getRandom());
            if(underground || indoors.isPresent())
                return indoors;
        }
        return reachable(npc, outdoors(world, npc));
    }

    // Open to the sky inside the ring round the site. Every other time the highest first, which are its walls where a way leads up
    private static List<BlockPos> outdoors(ServerWorld world, NpcEntity npc) {
        BlockPos bed = npc.household().bed().orElseThrow();
        Optional<Refuge> site = npc.household().refuge();
        BlockPos centre = site.map(ring -> BlockPos.ofFloored(ring.centre())).orElse(bed);
        int radius = site.map(ring -> MathHelper.ceil(ring.radius())).orElse(GROUNDS);
        Random random = npc.getRandom();
        List<BlockPos> spots = new ArrayList<>();
        for(int i = 0; i < SPOT_SAMPLES; i++) {
            BlockPos column = centre.add(random.nextBetween(-radius, radius), 0, random.nextBetween(-radius, radius));
            if(!world.isPosLoaded(column))
                continue;
            BlockPos spot = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, column);
            // A whole floor, which most roofs are not
            if(spot.isWithinDistance(bed, GROUNDS) && world.getBlockState(spot.down()).isSideSolidFullSquare(world, spot.down(), Direction.UP))
                spots.add(spot);
        }
        if(random.nextBoolean())
            spots.sort((a, b) -> b.getY() - a.getY());
        return spots;
    }

    // A station of each resident near its bed, so a field does not outweigh the rest, and the prisoners
    private static List<BlockPos> others(ServerWorld world, NpcEntity npc) {
        BlockPos own = npc.household().bed().orElseThrow();
        List<BlockPos> places = new ArrayList<>();
        for(BlockPos bed : Residents.record(world).keySet()) {
            if(bed.equals(own) || !bed.isWithinDistance(own, GROUNDS) || !world.isPosLoaded(bed))
                continue;
            BlockEntity blockEntity = world.getBlockEntity(bed);
            BedTag tag = blockEntity == null ? null : blockEntity.getAttached(Residents.BED_TAG);
            if(tag == null)
                continue;
            if(tag.job().filter(NpcJobs.PRISONER::equals).isPresent())
                places.add(bed);
            else
                Util.getRandomOrEmpty(tag.links(bed, blockEntity.getCachedState().get(BedBlock.FACING)), npc.getRandom()).ifPresent(places::add);
        }
        return places;
    }

    private Optional<BlockPos> chore(ServerWorld world, NpcEntity npc) {
        BlockPos bed = npc.household().bed().orElseThrow();
        stay = CHORE_STAY;
        List<BlockPos> chores = new ArrayList<>();
        for(BlockPos pos : BlockPos.iterateRandomly(npc.getRandom(), CHORE_SAMPLES, bed.getX() - CHORE_REACH, bed.getY() - CHORE_HEIGHT, bed.getZ() - CHORE_REACH,
                bed.getX() + CHORE_REACH, bed.getY() + CHORE_HEIGHT, bed.getZ() + CHORE_REACH))
            if(world.isPosLoaded(pos) && world.getBlockState(pos).isIn(BlockTagsME.NPC_CHORES))
                chores.add(pos.toImmutable());
        return reachable(npc, chores);
    }

    private static Optional<BlockPos> reachable(NpcEntity npc, List<BlockPos> places) {
        // As the walk home looks: vanilla moves a solid target up to the first free cell above, which can be another floor
        if(!(npc.getNavigation() instanceof MobNavigation navigation))
            return Optional.empty();
        navigation.setSkipRetarget(true);
        Optional<BlockPos> found = places.stream().limit(TRIES).filter(place -> {
            Path path = navigation.findPathTo(place, 1, LONGEST);
            return path != null && path.reachesTarget();
        }).findFirst();
        navigation.setSkipRetarget(false);
        return found;
    }
}
