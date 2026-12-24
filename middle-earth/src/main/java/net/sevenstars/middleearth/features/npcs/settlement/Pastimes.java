package net.sevenstars.middleearth.features.npcs.settlement;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.block.special.SeatBlock;
import net.sevenstars.middleearth.features.npcs.NpcBlocks;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.Refuge;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

// Where a resident spends its free time: on a seat, or standing about with others in the middle of its site
public class Pastimes {
    // One time in this many it has no plan and strolls, and of the rest one in this many it stands about
    private static final int STROLLS = 4, STANDS = 3;
    // Blocks round the middle they stand in, the fire of a camp or a village's square
    private static final int SQUARE = 6;
    private static final int SAMPLES = 24;
    // Blocks from somebody seated that count as beside them
    private static final int COMPANY = 4;
    // Blocks from the bed it goes for a seat in the rain
    private static final int INDOORS = 8;

    static Optional<Duties.Stop> pastime(ServerWorld world, NpcEntity npc) {
        if(npc.getRandom().nextInt(STROLLS) == 0)
            return Optional.empty();
        Optional<Duties.Stop> stands = npc.getRandom().nextInt(STANDS) == 0 ? square(world, npc) : Optional.empty();
        return stands.or(() -> seat(world, npc)).or(() -> square(world, npc));
    }

    // A free one. Every other time first those beside somebody seated, which can be out of its reach
    private static Optional<Duties.Stop> seat(ServerWorld world, NpcEntity npc) {
        BlockPos bed = npc.household().bed().orElseThrow();
        Set<BlockPos> taken = Duties.taken(world, npc);
        Map<Boolean, List<BlockPos>> seats = Duties.markers(world, npc, NpcBlocks.SEATS).stream().collect(Collectors.partitioningBy(taken::contains));
        List<BlockPos> free = seats.get(false);
        free.removeIf(seat -> !SeatBlock.isFree(world, seat) || world.isRaining() && !seat.isWithinDistance(bed, INDOORS));
        Util.shuffle(free, npc.getRandom());
        if(npc.getRandom().nextBoolean())
            free.sort(Comparator.comparing(seat -> seats.get(true).stream().noneMatch(other -> other.isWithinDistance(seat, COMPANY))));
        return Duties.reachable(npc, free, Duties.Kind.SIT);
    }

    // The first piece of a site is the one the others are built round. Underground its top is no floor of the site's
    static Optional<Duties.Stop> square(ServerWorld world, NpcEntity npc) {
        StructureStart site = Duties.site(world, npc);
        if(!site.hasChildren() || world.isRaining() || npc.household().refuge().filter(Refuge::underground).isPresent())
            return Optional.empty();
        List<BlockPos> floors = Errands.columns(world, npc.getRandom(), site.getChildren().getFirst().getBoundingBox().getCenter(), SQUARE, SAMPLES).stream()
                .filter(spot -> Errands.onWholeFloor(world, spot)).toList();
        return Duties.reachable(npc, floors, Duties.Kind.MEET);
    }
}
