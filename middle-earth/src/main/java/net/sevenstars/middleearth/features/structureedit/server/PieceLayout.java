package net.sevenstars.middleearth.features.structureedit.server;

import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

class PieceLayout {
    private static final double FIRST_SPREAD = 1.5;
    private static final double SPREAD_STEP = 0.25;
    private static final double MAXIMUM_SPREAD = 6;

    // Where a template goes, before any of it is in the world
    record Placement(Identifier template, BlockPos origin, BlockRotation rotation, BlockBox box) {
        Placement moved(int x, int y, int z) {
            return new Placement(template, origin.add(x, y, z), rotation, box.offset(x, y, z));
        }
    }

    static BlockBox boundsOf(List<Placement> pieces) {
        return BlockBox.encompass(pieces.stream().map(Placement::box).toList()).orElseThrow();
    }

    // Moves groups outward from the middle until none are within the gap. A cellar stays under its house, lifted off by the gap
    static List<Placement> spread(List<Placement> assembled, int gap) {
        List<List<Placement>> groups = attached(assembled);
        List<BlockBox> bounds = groups.stream().map(PieceLayout::boundsOf).toList();
        BlockPos middle = boundsOf(assembled).getCenter();
        int[] movesX = new int[groups.size()];
        int[] movesZ = new int[groups.size()];
        List<BlockBox> moved = new ArrayList<>(bounds);
        boolean apart = tooClose(moved, gap) < 0;
        for(double factor = FIRST_SPREAD; factor <= MAXIMUM_SPREAD && !apart; factor += SPREAD_STEP) {
            for(int i = 0; i < bounds.size(); i++) {
                BlockPos center = bounds.get(i).getCenter();
                movesX[i] = (int) Math.round((center.getX() - middle.getX()) * (factor - 1));
                movesZ[i] = (int) Math.round((center.getZ() - middle.getZ()) * (factor - 1));
                moved.set(i, bounds.get(i).offset(movesX[i], 0, movesZ[i]));
            }
            apart = tooClose(moved, gap) < 0;
        }
        if(!apart)
            settle(moved, movesX, gap);
        List<Placement> spread = new ArrayList<>();
        for(int i = 0; i < groups.size(); i++) {
            List<Placement> rising = groups.get(i).stream().sorted(Comparator.comparingInt(piece -> piece.box().getMinY())).toList();
            int[] lifts = liftsOf(rising, gap);
            for(int j = 0; j < lifts.length; j++)
                spread.add(rising.get(j).moved(movesX[i], lifts[j], movesZ[i]));
        }
        return spread;
    }

    // Still too close after the biggest spread: later groups slide along x until clear of the earlier ones
    private static void settle(List<BlockBox> moved, int[] movesX, int gap) {
        List<BlockBox> settled = new ArrayList<>();
        for(int i = 0; i < moved.size(); i++) {
            settled.add(moved.get(i));
            int other;
            while((other = tooClose(settled, gap)) >= 0 && other < i) {
                int shift = settled.get(other).getMaxX() + gap + 1 - settled.get(i).getMinX();
                movesX[i] += shift;
                settled.set(i, settled.get(i).offset(shift, 0, 0));
            }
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
        int[] group = new int[pieces.size()];
        for(int i = 0; i < group.length; i++)
            group[i] = i;
        for(int i = 0; i < pieces.size(); i++) {
            BlockBox box = pieces.get(i).box();
            for(int j = i + 1; j < pieces.size(); j++) {
                BlockBox other = pieces.get(j).box();
                if(shareGround(box, other) && !box.intersects(other)) {
                    int from = group[j];
                    int to = group[i];
                    for(int k = 0; k < group.length; k++) {
                        if(group[k] == from)
                            group[k] = to;
                    }
                }
            }
        }
        Map<Integer, List<Placement>> groups = new LinkedHashMap<>();
        for(int i = 0; i < pieces.size(); i++)
            groups.computeIfAbsent(group[i], key -> new ArrayList<>()).add(pieces.get(i));
        return new ArrayList<>(groups.values());
    }

    // Earlier of the first two boxes within the gap, or -1
    private static int tooClose(List<BlockBox> boxes, int gap) {
        for(int i = 0; i < boxes.size(); i++) {
            BlockBox box = boxes.get(i).expand(gap);
            for(int j = i + 1; j < boxes.size(); j++) {
                if(shareGround(box, boxes.get(j)))
                    return i;
            }
        }
        return -1;
    }
}
