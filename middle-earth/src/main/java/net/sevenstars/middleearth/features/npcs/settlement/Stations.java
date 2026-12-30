package net.sevenstars.middleearth.features.npcs.settlement;

import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJobs;
import net.sevenstars.middleearth.features.npcs.pathing.NpcPathNodeMaker;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

// Where a resident works its trade: found round the bed, never saved
public class Stations {
    // Blocks from the bed to the nearest station, and from that one to the others worked with it
    private static final int REACH = 32, WORKPLACE = 8;

    // The blocks it works at this shift, empty until it looks for them
    private List<BlockPos> workplace = List.of();
    // Stations passed over at the next look, as it could walk to none of those before
    private int skipped;

    void clear() {
        workplace = List.of();
    }

    // An animal for a stables master, or else a block
    Optional<Duties.Stop> next(ServerWorld world, NpcEntity npc, NpcJob.Work work) {
        // Animals walk about, so they are looked for each time
        Optional<Duties.Stop> animal = npc.identity().job().filter(job -> job.matchesKey(NpcJobs.STABLES_MASTER)).isPresent() ? choose(world, npc, nearest(npc, stalls(world, npc)), Duties.Kind.TEND) : Optional.empty();
        return animal.or(() -> block(world, npc, work));
    }

    // With none left it looks for a new workplace the next time
    private Optional<Duties.Stop> block(ServerWorld world, NpcEntity npc, NpcJob.Work work) {
        if(workplace.isEmpty()) {
            List<BlockPos> found = around(world, npc.bed(), work);
            workplace = nearest(npc, found.stream().skip(skipped).toList());
            if(workplace.isEmpty())
                skipped = skipped + Spots.TRIES < found.size() ? skipped + Spots.TRIES : 0;
        }
        Optional<Duties.Stop> next = choose(world, npc, workplace.stream().filter(station -> world.getBlockState(station).isIn(work.station())).toList(), Duties.Kind.TRADE);
        if(next.isEmpty())
            clear();
        return next;
    }

    // The nearest it can walk to, and those around it
    private static List<BlockPos> nearest(NpcEntity npc, List<BlockPos> stations) {
        return firstPath(npc, stations).map(Path::getTarget).map(first -> stations.stream().filter(station -> station.isWithinDistance(first, WORKPLACE)).toList()).orElse(List.of());
    }

    // One nobody else is bound for if there is any, or the same one again
    private static Optional<Duties.Stop> choose(ServerWorld world, NpcEntity npc, List<BlockPos> workplace, Duties.Kind kind) {
        Set<BlockPos> taken = Spots.taken(Spots.others(world, npc));
        List<BlockPos> stations = Util.copyShuffled(workplace.stream(), npc.getRandom());
        stations.sort(Comparator.comparing((BlockPos station) -> taken.contains(station)).thenComparing(station -> npc.duties().place().filter(station::equals).isPresent()));
        return firstPath(npc, stations).map(path -> new Duties.Stop(path.getTarget(), kind));
    }

    // To where it would count as being at the station, which vanilla's own test does not say of corners and one at head height
    private static Optional<Path> firstPath(NpcEntity npc, List<BlockPos> stations) {
        return Spots.firstPath(npc, stations, 1, path -> path.getEnd() != null && NpcSchedule.atStation(feet(npc, path.getEnd().getBlockPos()), path.getTarget()));
    }

    // The cell its feet are in there, which on a dirt path or a slab is the one below the node
    private static BlockPos feet(NpcEntity npc, BlockPos node) {
        return BlockPos.ofFloored(node.getX() + 0.5, NpcPathNodeMaker.floorY(npc.getEntityWorld(), node, npc.getStepHeight()), node.getZ() + 0.5);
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

    // The cells the site's animals stand in, nearest first
    private static List<BlockPos> stalls(ServerWorld world, NpcEntity npc) {
        BlockPos bed = npc.bed();
        Optional<BlockBox> grounds = Spots.grounds(world, bed);
        return world.getEntitiesByClass(AnimalEntity.class, new Box(bed).expand(REACH), animal -> animal.isAlive() && grounds.filter(box -> !Spots.isOn(box, animal.getBlockPos())).isEmpty())
                .stream().map(Entity::getBlockPos).sorted(Comparator.comparingDouble(bed::getSquaredDistance)).toList();
    }
}
