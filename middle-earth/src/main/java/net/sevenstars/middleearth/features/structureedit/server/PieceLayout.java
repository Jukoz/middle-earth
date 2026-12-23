package net.sevenstars.middleearth.features.structureedit.server;

import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

class PieceLayout {
    // Where a template goes, before any of it is in the world
    record Placement(Identifier template, BlockPos origin, BlockRotation rotation, BlockBox box) {
        Placement moved(int x, int y, int z) {
            return new Placement(template, origin.add(x, y, z), rotation, box.offset(x, y, z));
        }
    }

    static BlockBox boundsOf(List<Placement> pieces) {
        return BlockBox.encompass(pieces.stream().map(Placement::box).toList()).orElseThrow();
    }

    // Each group goes straight out from the middle until the gap is free around it, the nearest first. A cellar stays under its house, lifted off by the gap
    static List<Placement> spread(List<Placement> assembled, int gap) {
        Vec3d middle = levelCenter(assembled);
        List<List<Placement>> outward = attached(assembled).stream()
                .sorted(Comparator.comparingDouble(group -> levelCenter(group).squaredDistanceTo(middle))).toList();
        List<BlockBox> settled = new ArrayList<>();
        List<Placement> spread = new ArrayList<>();
        for(List<Placement> group : outward) {
            BlockBox bounds = boundsOf(group);
            Vec3i move = wayOut(bounds, levelCenter(group).subtract(middle).normalize(), settled, gap);
            settled.add(bounds.offset(move.getX(), 0, move.getZ()));
            List<Placement> rising = group.stream().sorted(Comparator.comparingInt(piece -> piece.box().getMinY())).toList();
            int[] lifts = liftsOf(rising, gap);
            for(int i = 0; i < lifts.length; i++)
                spread.add(rising.get(i).moved(move.getX(), lifts[i], move.getZ()));
        }
        return spread;
    }

    private static Vec3d levelCenter(List<Placement> pieces) {
        BlockPos center = boundsOf(pieces).getCenter();
        return new Vec3d(center.getX(), 0, center.getZ());
    }

    private static Vec3i wayOut(BlockBox bounds, Vec3d outward, List<BlockBox> settled, int gap) {
        // In the very middle no side is outward
        Vec3d direction = outward.equals(Vec3d.ZERO) ? new Vec3d(1, 0, 0) : outward;
        for(int step = 0; ; step++) {
            Vec3i move = new Vec3i((int) Math.round(direction.x * step), 0, (int) Math.round(direction.z * step));
            BlockBox room = bounds.offset(move.getX(), 0, move.getZ()).expand(gap);
            if(settled.stream().noneMatch(box -> shareGround(room, box)))
                return move;
        }
    }

    // Lowest first. Two pieces of a group can also reach into each other, held together by a third
    private static int[] liftsOf(List<Placement> rising, int gap) {
        int[] lifts = new int[rising.size()];
        for(int i = 0; i < lifts.length; i++) {
            BlockBox box = rising.get(i).box();
            for(int j = 0; j < i; j++) {
                BlockBox under = rising.get(j).box();
                if(shareGround(box, under))
                    lifts[i] = Math.max(lifts[i], lifts[j] + Math.max(0, under.getMaxY() + 1 - box.getMinY()) + gap);
            }
        }
        return lifts;
    }

    private static boolean shareGround(BlockBox box, BlockBox other) {
        return box.intersectsXZ(other.getMinX(), other.getMinZ(), other.getMaxX(), other.getMaxZ());
    }

    // Pieces whose footprints overlap without touching, like a cellar under a house, move together
    private static List<List<Placement>> attached(List<Placement> pieces) {
        List<List<Placement>> groups = new ArrayList<>();
        for(Placement piece : pieces) {
            List<List<Placement>> joined = groups.stream().filter(group -> group.stream().anyMatch(other -> isStacked(piece.box(), other.box()))).toList();
            groups.removeAll(joined);
            List<Placement> merged = new ArrayList<>(List.of(piece));
            joined.forEach(merged::addAll);
            groups.add(merged);
        }
        return groups;
    }

    private static boolean isStacked(BlockBox box, BlockBox other) {
        return shareGround(box, other) && !box.intersects(other);
    }
}
