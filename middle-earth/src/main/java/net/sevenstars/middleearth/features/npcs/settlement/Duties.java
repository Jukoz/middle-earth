package net.sevenstars.middleearth.features.npcs.settlement;

import net.minecraft.block.BedBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.ai.brain.Activity;
import net.minecraft.entity.ai.pathing.MobNavigation;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.poi.PointOfInterest;
import net.minecraft.world.poi.PointOfInterestStorage;
import net.minecraft.world.poi.PointOfInterestType;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.npcs.NpcBlocks;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;
import net.sevenstars.middleearth.features.npcs.Refuge;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJobs;
import net.sevenstars.middleearth.utils.BlockTagsME;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

// Where a guard or one with no station goes in its work hours, one place after another. It moves on when it has been there a while, not by the clock
// A guard shares its site's marks with the others there: it stands at a post nobody has, goes by the patrol spots and takes another post. With no marks it walks the grounds and the walls and looks in on somebody's work or cell. Anybody else forages or finds a chore about the house
public class Duties {
    // Seconds at a place, and the longest on the way to one
    private static final int POST_STAY = 50, ROUND_STAY = 8, PATROL_STAY = 4, CHORE_STAY = 25;
    private static final int WALK = 150;
    // Blocks round the bed it goes on its rounds, the whole grounds where no structure says how far they go
    private static final int GROUNDS = 32;
    private static final int CHORE_REACH = 16, CHORE_HEIGHT = 5;
    private static final int CHORE_SAMPLES = 400;
    private static final int SPOT_SAMPLES = 128;
    // Spots a way is looked for to, each a search
    private static final int TRIES = 4;
    // Longest way to one, in blocks, and how far from the bed a mark can be. One further off is gone to from a spot between
    private static final int LONGEST = 96;
    // One round in this many is indoors
    private static final int INDOORS = 4;

    // On guard it sees as far as it may take an enemy on, 32 without
    private static final EntityAttributeModifier WATCHFUL = new EntityAttributeModifier(MiddleEarth.id("watchful"), NpcSchedule.GUARD_SIGHT_RADIUS - 32, EntityAttributeModifier.Operation.ADD_VALUE);

    private Optional<BlockPos> place = Optional.empty();
    // The patrol spots it has not been by since its last post
    private final List<BlockPos> lap = new ArrayList<>();
    private Optional<BlockPos> post = Optional.empty();
    private boolean guarding, arrived, marked;
    private int left, stay;

    public static boolean guards(NpcEntity npc) {
        return npc.isFighter() && npc.identity().job().isEmpty();
    }

    // The place for now. Empty off duty and when it finds none
    public Optional<BlockPos> place() {
        return place;
    }

    // Whether that is a mark, and not a place it found
    public boolean marked() {
        return marked && place.isPresent();
    }

    // On its shift, a fight in it included
    public boolean guarding() {
        return guarding;
    }

    // Once a second. A fight stops the count, so it goes back to where it was
    public void update(ServerWorld world, NpcEntity npc) {
        if(npc.getTarget() != null)
            return;
        boolean guards = guards(npc), working = NpcSchedule.activity(npc) == Activity.WORK;
        guard(npc, guards && working);
        if(!working) {
            place = Optional.empty();
            lap.clear();
            left = 0;
            return;
        }
        // Its trade's stations go by the clock, and a lord or a prisoner has nowhere to be
        if(!guards && (!npc.household().links().isEmpty() || npc.identity().job().filter(job -> job.value().category() == NpcJob.Category.DUTY).isPresent()))
            return;
        if(!arrived && place.filter(npc.getPositionTarget()::equals).isPresent() && npc.isInPositionTargetRange()) {
            arrived = true;
            left = stay;
        }
        // No way is found from a bed or in the air
        if(left-- > 0 || npc.isSleeping() || !npc.isOnGround() && !npc.isTouchingWater())
            return;
        arrived = false;
        place = guards ? next(world, npc) : chore(world, npc);
        // With nowhere to go it soon looks again
        left = place.isPresent() ? WALK : ROUND_STAY;
    }

    private void guard(NpcEntity npc, boolean on) {
        if(guarding == on)
            return;
        guarding = on;
        EntityAttributeInstance range = npc.getAttributeInstance(EntityAttributes.FOLLOW_RANGE);
        if(on)
            range.updateModifier(WATCHFUL);
        else
            range.removeModifier(WATCHFUL);
    }

    private Optional<BlockPos> next(ServerWorld world, NpcEntity npc) {
        marked = true;
        Optional<BlockPos> next = nextSpot(world, npc);
        if(next.isPresent())
            return next;
        lap.clear();
        lap.addAll(marks(world, npc, NpcBlocks.PATROL_SPOTS));
        next = nextPost(world, npc).or(() -> nextSpot(world, npc));
        if(next.isPresent())
            return next;
        marked = false;
        stay = ROUND_STAY;
        return round(world, npc);
    }

    // The nearest it has not been by that no other guard is at and it can walk to
    private Optional<BlockPos> nextSpot(ServerWorld world, NpcEntity npc) {
        stay = PATROL_STAY;
        place.ifPresent(lap::remove);
        List<BlockPos> free = lap.stream().filter(spot -> !taken(world, npc, spot)).sorted(Comparator.comparingDouble(spot -> spot.getSquaredDistance(npc.getBlockPos()))).toList();
        Optional<BlockPos> next = reachable(npc, free);
        // With those before it, which it cannot get to
        next.ifPresent(spot -> lap.removeAll(free.subList(0, free.indexOf(spot) + 1)));
        return next;
    }

    // One no other guard is at, the last it had only when there is no other
    private Optional<BlockPos> nextPost(ServerWorld world, NpcEntity npc) {
        List<BlockPos> free = marks(world, npc, NpcBlocks.GUARD_POSTS);
        free.removeIf(found -> place.equals(Optional.of(found)) || taken(world, npc, found));
        Util.shuffle(free, npc.getRandom());
        post.filter(free::remove).ifPresent(free::add);
        Optional<BlockPos> next = reachable(npc, free);
        if(next.isPresent()) {
            post = next;
            stay = POST_STAY;
        }
        return next;
    }

    // Each such marker of its site
    private static List<BlockPos> marks(ServerWorld world, NpcEntity npc, PointOfInterestType kind) {
        BlockPos bed = npc.household().bed().orElseThrow();
        StructureStart site = world.getStructureAccessor().getStructureContaining(bed, entry -> true);
        return world.getPointOfInterestStorage().getInCircle(type -> type.value() == kind, bed, LONGEST, PointOfInterestStorage.OccupationStatus.ANY).map(PointOfInterest::getPos)
                // By column: a road follows the ground out of its box
                .filter(pos -> world.isPosLoaded(pos) && (!site.hasChildren() || site.getBoundingBox().intersectsXZ(pos.getX(), pos.getZ(), pos.getX(), pos.getZ()))).collect(Collectors.toList());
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
