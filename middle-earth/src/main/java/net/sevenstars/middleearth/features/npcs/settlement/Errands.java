package net.sevenstars.middleearth.features.npcs.settlement;

import net.minecraft.entity.Entity;
import net.minecraft.entity.Tameable;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.utils.BlockTagsME;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

// Where a resident with no station finds something to do. All of it is only acted: nothing is picked, felled, caught or shot
public class Errands {
    private static final List<Duties.Kind> KINDS = List.of(Duties.Kind.CHORE, Duties.Kind.GATHER, Duties.Kind.CHOP, Duties.Kind.FISH, Duties.Kind.HUNT, Duties.Kind.MEET);
    // Blocks from its prey a hunter stops at
    private static final int SHOT = 8;
    // Blocks from the bed it goes out on the land, and about the house
    private static final int REACH = 48, HOUSE = 16, HOUSE_HEIGHT = 5;
    private static final int SAMPLES = 400;
    // Blocks of open water it casts over, and the most the water lies below the bank
    private static final int CAST = 3, BANK = 2;

    // The first kind, in a random order, with any place here. If it can walk to none of the few it tries it looks again later, as each try is a path search
    // After some it first goes home with what it found
    static Optional<Duties.Stop> errand(ServerWorld world, NpcEntity npc, Optional<Duties.Stop> last) {
        Optional<Item> found = last.map(stop -> found(world, stop)).filter(item -> item != Items.AIR);
        if(found.isPresent())
            return Optional.of(new Duties.Stop(npc.household().bed().orElseThrow(), Duties.Kind.HAUL, found.get()));
        for(Duties.Kind kind : Util.copyShuffled(KINDS.stream(), npc.getRandom())) {
            if(kind == Duties.Kind.MEET) {
                Optional<Duties.Stop> square = Pastimes.square(world, npc);
                if(square.isPresent())
                    return square;
                continue;
            }
            List<BlockPos> places = places(kind, world, npc);
            if(places.isEmpty())
                continue;
            if(kind != Duties.Kind.HUNT)
                return Duties.reachable(npc, places, kind);
            // It stands where its prey is in range
            return Duties.firstPath(npc, places, SHOT).map(path -> new Duties.Stop(path.getEnd().getBlockPos(), kind));
        }
        return Optional.empty();
    }

    private static Item found(World world, Duties.Stop stop) {
        return switch(stop.kind()) {
            case GATHER, CHOP -> world.getBlockState(stop.pos()).getBlock().asItem();
            case FISH -> Items.COD;
            default -> Items.AIR;
        };
    }

    private static List<BlockPos> places(Duties.Kind kind, ServerWorld world, NpcEntity npc) {
        BlockPos bed = npc.household().bed().orElseThrow();
        return switch(kind) {
            case CHORE -> chores(world, npc.getRandom(), bed);
            case GATHER -> land(world, npc, bed).filter(top -> world.getBlockState(top).isIn(BlockTagsME.NPC_FORAGE)).toList();
            case CHOP -> land(world, npc, bed).map(top -> trunk(world, top)).flatMap(Optional::stream).toList();
            case FISH -> land(world, npc, bed).filter(top -> bank(world, top)).toList();
            case HUNT -> Util.copyShuffled(prey(npc, new Box(bed).expand(REACH)).stream().map(Entity::getBlockPos), npc.getRandom());
            case POST, PATROL, ROUND, HAUL, SIT, MEET -> throw new IllegalArgumentException(kind + " is no errand");
        };
    }

    private static List<BlockPos> chores(ServerWorld world, Random random, BlockPos bed) {
        List<BlockPos> chores = new ArrayList<>();
        for(BlockPos pos : BlockPos.iterateRandomly(random, SAMPLES, bed.getX() - HOUSE, bed.getY() - HOUSE_HEIGHT, bed.getZ() - HOUSE, bed.getX() + HOUSE, bed.getY() + HOUSE_HEIGHT, bed.getZ() + HOUSE))
            if(world.isPosLoaded(pos) && world.getBlockState(pos).isIn(BlockTagsME.NPC_CHORES))
                chores.add(pos.toImmutable());
        return chores;
    }

    private static Stream<BlockPos> land(ServerWorld world, NpcEntity npc, BlockPos bed) {
        return columns(world, npc.getRandom(), bed, REACH, SAMPLES).stream();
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

    // The foot of a tree: logs with leaves over them, which a house's have not
    private static Optional<BlockPos> trunk(World world, BlockPos top) {
        BlockPos log = top.down();
        if(!world.getBlockState(log).isIn(BlockTags.LOGS) || world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, top).getY() <= top.getY())
            return Optional.empty();
        while(world.getBlockState(log.down()).isIn(BlockTags.LOGS) && bare(world, log.down()))
            log = log.down();
        return Optional.of(log);
    }

    // Not sunk in the ground
    private static boolean bare(World world, BlockPos log) {
        return Direction.Type.HORIZONTAL.stream().map(log::offset).anyMatch(side -> world.getBlockState(side).getCollisionShape(world, side).isEmpty());
    }

    private static boolean bank(World world, BlockPos top) {
        return water(world, top).isPresent() && onWholeFloor(world, top);
    }

    // The position is the cell stood in
    public static boolean onWholeFloor(World world, BlockPos pos) {
        return world.getBlockState(pos.down()).isSideSolidFullSquare(world, pos.down(), Direction.UP);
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
    public static List<AnimalEntity> prey(NpcEntity npc, Box box) {
        return npc.getEntityWorld().getEntitiesByClass(AnimalEntity.class, box, animal -> animal.isAlive() && !(animal instanceof Tameable) && !animal.isLeashed()
                && !animal.hasPassengers() && npc.household().refuge().filter(site -> site.within(animal)).isEmpty());
    }
}
