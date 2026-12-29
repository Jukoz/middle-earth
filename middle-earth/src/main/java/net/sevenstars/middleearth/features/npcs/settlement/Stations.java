package net.sevenstars.middleearth.features.npcs.settlement;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

// Where a trade is worked: found round the bed, never saved
public class Stations {
    // Blocks from the bed to the nearest station, and from that one to the others worked with it
    private static final int REACH = 32, WORKPLACE = 8;
    // Squared blocks from a station at which it is worked: beside it, corners and one at head height included. An animal is tended over the gate
    private static final int BESIDE = 3, OVER_GATE = 4;

    // The nearest it can walk to, and those around it
    static List<BlockPos> workplace(ServerWorld world, NpcEntity npc, NpcJob.Work work) {
        BlockPos bed = npc.household().bed().orElseThrow();
        List<BlockPos> workplace = work.stalls() ? workplace(npc, work, stalls(world, npc, bed)) : List.of();
        return workplace.isEmpty() ? workplace(npc, work, around(world, bed, work)) : workplace;
    }

    private static List<BlockPos> workplace(NpcEntity npc, NpcJob.Work work, List<BlockPos> stations) {
        return reachable(npc, work, stations).map(first -> stations.stream().filter(station -> station.isWithinDistance(first, WORKPLACE)).toList()).orElse(List.of());
    }

    // The first of a few
    static Optional<BlockPos> reachable(NpcEntity npc, NpcJob.Work work, List<BlockPos> stations) {
        return stations.stream().limit(Spots.TRIES).filter(station -> {
            Path path = npc.getNavigation().findPathTo(station, 1, Spots.LONGEST);
            return path != null && path.getEnd() != null && path.getEnd().getBlockPos().getSquaredDistance(station) <= (work.stalls() ? OVER_GATE : BESIDE);
        }).findFirst();
    }

    // Nearest first, but for those walled in, as ore in the rock is
    private static List<BlockPos> around(ServerWorld world, BlockPos bed, NpcJob.Work work) {
        List<BlockPos> found = new ArrayList<>();
        ChunkPos.stream(new ChunkPos(bed.add(-REACH, 0, -REACH)), new ChunkPos(bed.add(REACH, 0, REACH))).filter(chunk -> world.isChunkLoaded(chunk.x, chunk.z))
                .forEach(chunk -> world.getChunk(chunk.x, chunk.z).forEachBlockMatchingPredicate(state -> state.isIn(work.station()), (pos, state) -> {
                    if(pos.isWithinDistance(bed, REACH) && isOpen(world, pos))
                        found.add(pos.toImmutable());
                }));
        found.sort(Comparator.comparingDouble(bed::getSquaredDistance));
        return found;
    }

    private static boolean isOpen(World world, BlockPos station) {
        for(Direction side : Direction.values()) {
            BlockPos beside = station.offset(side);
            if(side != Direction.DOWN && world.isPosLoaded(beside) && !world.getBlockState(beside).isOpaqueFullCube())
                return true;
        }
        return false;
    }

    // The cells the site's animals stand in
    private static List<BlockPos> stalls(ServerWorld world, NpcEntity npc, BlockPos bed) {
        return world.getEntitiesByClass(AnimalEntity.class, new Box(bed).expand(REACH), animal -> animal.isAlive() && npc.household().refuge().filter(site -> !site.within(animal)).isEmpty())
                .stream().map(Entity::getBlockPos).sorted(Comparator.comparingDouble(bed::getSquaredDistance)).toList();
    }

    // Still to be worked: a block can be gone, and an animal have walked off, which its worker sees when it gets there
    static boolean stands(NpcJob.Work work, BlockState state) {
        return work.stalls() || state.isIn(work.station());
    }
}
