package net.sevenstars.middleearth.features.npcs.settlement;

import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import net.sevenstars.middleearth.block.special.SeatBlock;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.utils.ItemTagsME;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

// Where a resident spends its free time: on a seat, or standing about with others in the middle of its site
// Its habits go by its bed and stay the same: a favourite seat and meal, and which of the two it would rather do
public class Pastimes {
    // One time in this many it has no plan and strolls, and one resident in this many would rather stand about
    private static final int STROLLS = 4, STANDS = 3;
    // One time in this many it does the other for once
    private static final int CHANGES = 5;
    // Blocks round the middle they stand in, the fire of a camp or a village's square
    private static final int SQUARE = 6;
    private static final int SAMPLES = 24;
    // Blocks from somebody that count as beside them
    private static final int COMPANY = 4;
    // Blocks from the bed it goes for a seat in the rain: further off it would get wet on the way
    private static final int INDOORS = 8;

    static Optional<Duties.Stop> pastime(ServerWorld world, NpcEntity npc) {
        if(npc.getRandom().nextInt(STROLLS) == 0)
            return Optional.empty();
        boolean stands = habits(npc).nextInt(STANDS) == 0 ^ npc.getRandom().nextInt(CHANGES) == 0;
        return stands ? stand(world, npc).or(() -> sit(world, npc)) : sit(world, npc).or(() -> stand(world, npc));
    }

    private static Random habits(NpcEntity npc) {
        return Random.create(MathHelper.hashCode(npc.bed()));
    }

    private static Optional<Duties.Stop> stand(ServerWorld world, NpcEntity npc) {
        return Spots.reachable(npc, square(world, npc), Duties.Kind.MEET);
    }

    // Every other time with something to eat
    private static Optional<Duties.Stop> sit(ServerWorld world, NpcEntity npc) {
        Optional<Item> meal = npc.getRandom().nextBoolean() ? Optional.empty() : Registries.ITEM.getRandomEntry(ItemTagsME.NPC_MEALS, habits(npc)).map(RegistryEntry::value);
        List<BlockPos> seats = seats(world, npc);
        // With no way to its favourites any other will do
        return Spots.reachable(npc, seats, Duties.Kind.SIT).or(() -> Spots.reachable(npc, Util.copyShuffled(seats.stream().skip(Spots.TRIES), npc.getRandom()), Duties.Kind.SIT)).map(stop -> new Duties.Stop(stop.pos(), stop.kind(), meal));
    }

    private static List<BlockPos> seats(ServerWorld world, NpcEntity npc) {
        BlockPos bed = npc.bed();
        boolean rains = Spots.rains(world, npc);
        List<BlockPos> seats = Spots.seats(world, npc);
        seats.removeIf(seat -> rains && (!seat.isWithinDistance(bed, INDOORS) || world.hasRain(seat.up())));
        return free(world, npc, seats).stream().filter(seat -> SeatBlock.isFree(world, seat)).toList();
    }

    // Floors in the middle of its site: its first piece is the one the others are built round. Underground the top of that is no floor of the site's
    static List<BlockPos> square(ServerWorld world, NpcEntity npc) {
        Optional<StructureStart> site = Spots.site(world, npc.bed());
        if(site.isEmpty() || npc.household().underground() || Spots.rains(world, npc))
            return List.of();
        List<BlockPos> floors = Spots.columns(world, npc.getRandom(), site.get().getChildren().getFirst().getBoundingBox().getCenter(), SQUARE, SAMPLES);
        return free(world, npc, floors).stream().filter(spot -> Spots.onWholeFloor(world, spot) && !Spots.bare(world, spot.down())).toList();
    }

    // Those nobody else is bound for, in its own order of liking. Every other time the ones beside somebody at leisure come first, which can be out of its reach
    private static List<BlockPos> free(ServerWorld world, NpcEntity npc, List<BlockPos> spots) {
        List<NpcEntity> others = Spots.others(world, npc);
        Set<BlockPos> taken = Spots.taken(others);
        BlockPos bed = npc.bed();
        List<BlockPos> free = spots.stream().filter(spot -> !taken.contains(spot)).sorted(Comparator.comparingLong(spot -> MathHelper.hashCode(spot.subtract(bed)))).collect(Collectors.toList());
        if(npc.getRandom().nextBoolean()) {
            List<BlockPos> company = others.stream().filter(other -> other.duties().atLeisure()).flatMap(other -> other.duties().place().stream()).toList();
            free.sort(Comparator.comparing(spot -> company.stream().noneMatch(other -> other.isWithinDistance(spot, COMPANY))));
        }
        return free;
    }
}
