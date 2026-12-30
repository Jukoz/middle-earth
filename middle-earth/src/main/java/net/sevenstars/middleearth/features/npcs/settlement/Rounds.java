package net.sevenstars.middleearth.features.npcs.settlement;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructurePiece;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;
import net.sevenstars.middleearth.features.npcs.Refuge;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

// Where a guard walks: open to the sky inside the ring round its site, or in the halls of an underground one
class Rounds {
    private static final int SAMPLES = 128;

    static Optional<Duties.Stop> round(ServerWorld world, NpcEntity npc) {
        BlockPos bed = npc.household().bed().orElseThrow();
        List<BlockPos> cells = npc.household().underground() ? halls(world, npc.getRandom(), bed) : openGround(world, npc, bed);
        // A whole floor, which most roofs are not
        List<BlockPos> spots = cells.stream().filter(spot -> spot.isWithinDistance(bed, NpcSchedule.HOME_RADIUS) && Spots.onWholeFloor(world, spot)).toList();
        return Spots.reachable(npc, spots, Duties.Kind.ROUND);
    }

    private static List<BlockPos> openGround(ServerWorld world, NpcEntity npc, BlockPos bed) {
        Optional<Refuge> site = npc.household().refuge();
        BlockPos centre = site.map(ring -> BlockPos.ofFloored(ring.centre())).orElse(bed);
        int radius = site.map(ring -> MathHelper.ceil(ring.radius())).orElse(NpcSchedule.HOME_RADIUS);
        List<BlockPos> cells = Spots.columns(world, npc.getRandom(), centre, radius, SAMPLES);
        // Every other time the highest first, which are its walls where a way leads up
        if(npc.getRandom().nextBoolean())
            cells.sort(Comparator.comparingInt(BlockPos::getY).reversed());
        return cells;
    }

    // Random cells under cover in the rooms of its site round the bed, each let down to what is below it, every room as likely whatever its size
    private static List<BlockPos> halls(ServerWorld world, Random random, BlockPos bed) {
        BlockBox reach = new BlockBox(bed).expand(NpcSchedule.HOME_RADIUS);
        List<BlockBox> rooms = Spots.site(world, bed).stream().flatMap(start -> start.getChildren().stream()).map(StructurePiece::getBoundingBox).filter(reach::intersects).toList();
        if(rooms.isEmpty())
            return List.of();
        List<BlockPos> cells = new ArrayList<>();
        for(int i = 0; i < SAMPLES; i++) {
            BlockBox room = Util.getRandom(rooms, random);
            BlockPos cell = new BlockPos(random.nextBetween(room.getMinX(), room.getMaxX()), random.nextBetween(room.getMinY(), room.getMaxY()), random.nextBetween(room.getMinZ(), room.getMaxZ()));
            if(!world.isPosLoaded(cell) || !Spots.isClear(world, cell))
                continue;
            while(cell.getY() > room.getMinY() && Spots.isClear(world, cell.down()))
                cell = cell.down();
            if(Refuge.covered(world, cell))
                cells.add(cell);
        }
        return cells;
    }
}
