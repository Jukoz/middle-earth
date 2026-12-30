package net.sevenstars.middleearth.features.npcs.settlement;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.Tameable;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJobs;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.stream.Stream;

// Where a resident with no trade, or no station for it, finds something to do. All of it is only acted: nothing is picked, felled, caught or shot
public class Errands {
    // Blocks from its prey a hunter stops at
    private static final int SHOT = 8;
    // Blocks from the bed it goes out on the land, and about the house
    private static final int REACH = 48, HOUSE = 16, HOUSE_HEIGHT = 5;
    private static final int SAMPLES = 400;
    // Blocks of open water it casts over, and the most the water lies below the bank
    private static final int CAST = 3, BANK = 2;

    // The errands, each with where it can be done. Not to fish in a fountain, which is part of a building
    private static final Map<Duties.Kind, BiFunction<ServerWorld, NpcEntity, List<BlockPos>>> PLACES = Map.of(
            Duties.Kind.CHORE, Errands::chores,
            Duties.Kind.GATHER, (world, npc) -> land(world, npc).filter(top -> Duties.Kind.GATHER.isDoneTo(world.getBlockState(top))).toList(),
            Duties.Kind.CHOP, (world, npc) -> land(world, npc).map(top -> trunk(world, top)).flatMap(Optional::stream).toList(),
            Duties.Kind.FISH, (world, npc) -> land(world, npc).filter(top -> bank(world, top) && Spots.site(world, top).isEmpty()).toList(),
            Duties.Kind.HUNT, (world, npc) -> Util.copyShuffled(prey(world, npc, new Box(npc.bed()).expand(REACH)).stream().map(Entity::getBlockPos), npc.getRandom()),
            Duties.Kind.MEET, Pastimes::square);

    // The first kind, in a random order but for a woodcutter, who goes for a tree before anything else, with any place here that nobody else is bound for. If it can walk to none of the few it tries it looks again later, as each try is a path search
    static Optional<Duties.Stop> errand(ServerWorld world, NpcEntity npc) {
        // In the rain only about the house
        Set<Duties.Kind> kinds = Spots.rains(world, npc) ? Set.of(Duties.Kind.CHORE) : PLACES.keySet();
        Set<BlockPos> taken = Spots.taken(Spots.others(world, npc));
        List<Duties.Kind> order = Util.copyShuffled(kinds.stream(), npc.getRandom());
        boolean woodcutter = npc.identity().job().filter(job -> job.matchesKey(NpcJobs.WOODCUTTER)).isPresent();
        if(woodcutter && order.remove(Duties.Kind.CHOP))
            order.addFirst(Duties.Kind.CHOP);
        for(Duties.Kind kind : order) {
            List<BlockPos> places = PLACES.get(kind).apply(world, npc).stream().filter(place -> !taken.contains(place)).toList();
            if(places.isEmpty())
                continue;
            if(kind != Duties.Kind.HUNT) {
                Optional<Duties.Stop> found = Spots.reachable(npc, places, kind);
                // A woodcutter would try the same trees across the river all day
                if(found.isEmpty() && woodcutter && kind == Duties.Kind.CHOP)
                    continue;
                return found;
            }
            // It stands where its prey is in range, which somebody else can be bound for
            return Spots.firstPath(npc, places, SHOT, Path::reachesTarget).map(path -> new Duties.Stop(path.getEnd().getBlockPos(), kind)).filter(stop -> !taken.contains(stop.pos()));
        }
        return Optional.empty();
    }

    // Home with what the errand done brought in
    static Optional<Duties.Stop> haul(World world, NpcEntity npc, Duties.Stop done) {
        BlockState state = world.getBlockState(done.pos());
        Optional<Item> load = switch(done.kind()) {
            case GATHER, CHOP -> Optional.of(state.getBlock().asItem()).filter(item -> done.kind().isDoneTo(state) && item != Items.AIR);
            case FISH -> water(world, done.pos()).map(level -> Items.COD);
            case CHORE, HUNT, HAUL, MEET, MOURN, SIT, TRADE, TEND, ROUND -> Optional.empty();
        };
        return load.map(item -> new Duties.Stop(npc.bed(), Duties.Kind.HAUL, Optional.of(item)));
    }

    private static List<BlockPos> chores(ServerWorld world, NpcEntity npc) {
        BlockPos bed = npc.bed();
        List<BlockPos> chores = new ArrayList<>();
        for(BlockPos pos : BlockPos.iterateRandomly(npc.getRandom(), SAMPLES, bed.getX() - HOUSE, bed.getY() - HOUSE_HEIGHT, bed.getZ() - HOUSE, bed.getX() + HOUSE, bed.getY() + HOUSE_HEIGHT, bed.getZ() + HOUSE))
            if(world.isPosLoaded(pos) && Duties.Kind.CHORE.isDoneTo(world.getBlockState(pos)) && !world.hasRain(pos.up()))
                chores.add(pos.toImmutable());
        return chores;
    }

    private static Stream<BlockPos> land(ServerWorld world, NpcEntity npc) {
        return Spots.columns(world, npc.getRandom(), npc.bed(), REACH, SAMPLES).stream();
    }

    // The foot of a tree: logs with leaves over them, which a house's have not
    private static Optional<BlockPos> trunk(World world, BlockPos top) {
        BlockPos log = top.down();
        if(!Duties.Kind.CHOP.isDoneTo(world.getBlockState(log)) || world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, top).getY() <= top.getY())
            return Optional.empty();
        while(Duties.Kind.CHOP.isDoneTo(world.getBlockState(log.down())) && Spots.bare(world, log.down()))
            log = log.down();
        return Optional.of(log);
    }

    private static boolean bank(World world, BlockPos top) {
        return water(world, top).isPresent() && Spots.onWholeFloor(world, top);
    }

    // Where a line cast from the bank comes down
    public static Optional<BlockPos> water(World world, BlockPos bank) {
        for(int drop = 1; drop <= BANK; drop++) {
            BlockPos level = bank.down(drop);
            for(Direction side : Direction.Type.HORIZONTAL)
                if(open(world, level, side))
                    return Optional.of(level.offset(side, CAST));
        }
        return Optional.empty();
    }

    private static boolean open(World world, BlockPos level, Direction side) {
        for(int i = 1; i <= CAST; i++) {
            BlockPos pos = level.offset(side, i);
            if(!world.getFluidState(pos).isIn(FluidTags.WATER) || !world.getBlockState(pos.up()).isAir())
                return false;
        }
        return true;
    }

    // Game out on the land. Not the site's own animals, nor any kind that is tamed or ridden
    public static List<AnimalEntity> prey(ServerWorld world, NpcEntity npc, Box box) {
        Optional<BlockBox> grounds = Spots.grounds(world, npc.bed());
        return world.getEntitiesByClass(AnimalEntity.class, box, animal -> animal.isAlive() && !(animal instanceof Tameable) && !animal.isLeashed()
                && !animal.hasPassengers() && grounds.filter(site -> Spots.isOn(site, animal.getBlockPos())).isEmpty());
    }
}
