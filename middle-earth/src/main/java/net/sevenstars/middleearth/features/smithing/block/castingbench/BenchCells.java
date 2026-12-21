package net.sevenstars.middleearth.features.smithing.block.castingbench;

import net.minecraft.util.math.Direction;
import net.sevenstars.middleearth.features.smithing.block.crucible.CrucibleMould;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The molten cells of a bench's top, by z * 16 + x from its north-west corner: each mould's cavities (several pieces
 * joined by gates: 9 nuggets, 4 ingots, 2 of the rest; the nugget mould one column west) and one feeder channel per
 * joined side, from the edge to the nearest cavity: in line with, and as wide as, a gate running that way if the mould
 * has one, else on the row (or column) shortest for both benches together. A 2x2 bench links to both its neighbours.
 */
public final class BenchCells {
    private static final Map<CrucibleMould, String> CELLS = Map.of(
        CrucibleMould.NUGGET, "32428292d2e233435363738393a3b3c3d3e384858637478797d7e738485868788898a8b8c8d8e8898a8b3c4c8c9cdcec3d4d5d6d7d8d9dadbdcddded",
        CrucibleMould.INGOT, "243444546494a4b4c4d42535455565758595a5b5c5d576867787788879892a3a4a5a6a7a8a9aaabacada2b3b4b5b6b9babbbcbdb",
        CrucibleMould.ROD, "2232425262728292a2b2c2d22333435363738393a3b3c3d37484758576867787788879897a8a7b8b2c3c4c5c6c7c8c9cacbcccdc2d3d4d5d6d7d8d9dadbdcddd",
        CrucibleMould.ARMOR_PLATE, "22324252627223334353637324344454647425354555657526364656667627374757677787788898a8b8c8d88999a9b9c9d98a9aaabacada8b9babbbcbdb8c9cacbcccdc8d9dadbdcddd",
        CrucibleMould.LARGE_ROD, "425262728292a2b2c2d233435363738393a3b3c32434445464748494a4b4758576867787788879897a8a4b5b6b7b8b9babbbcbdb3c4c5c6c7c8c9cacbccc2d3d4d5d6d7d8d9dadbd");
    // the gates between pieces: molten while liquid, drained grooves once set
    private static final Map<CrucibleMould, String> GATES = Map.of(
        CrucibleMould.NUGGET, "536373a3b3c3848586586878a8b8c8898a8b5d6d7dadbdcd",
        CrucibleMould.INGOT, "758576867787788879897a8a",
        CrucibleMould.ROD, "7484758576867787788879897a8a7b8b",
        CrucibleMould.ARMOR_PLATE, "77877888",
        CrucibleMould.LARGE_ROD, "758576867787788879897a8a");
    private static final Map<CrucibleMould, List<int[]>> PIECES = new EnumMap<>(CrucibleMould.class),
        PIECES_MIRRORED = new EnumMap<>(CrucibleMould.class);
    private static final Map<CrucibleMould, boolean[]> GATE_CELLS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Map<CrucibleMould, Map<BenchShape, boolean[]>> LIQUID = new EnumMap<>(CrucibleMould.class);

    private BenchCells() {}

    public static boolean[] cavities(CrucibleMould mould) {
        return decode(CELLS.get(mould), mould);
    }

    /** The plates lie mirrored east-west on a bench joined on just one of its west and north sides: a 2x2's make an X. */
    public static boolean mirrored(CrucibleMould mould, BenchShape shape) {
        return mould == CrucibleMould.ARMOR_PLATE && shape.joined(Direction.WEST) != shape.joined(Direction.NORTH);
    }

    public static boolean[] cavities(CrucibleMould mould, BenchShape shape) {
        return mirrored(mould, shape) ? flip(cavities(mould)) : cavities(mould);
    }

    private static boolean[] flip(boolean[] cells) {
        boolean[] out = new boolean[256];
        for (int i = 0; i < 256; i++) out[i / 16 * 16 + 15 - i % 16] = cells[i];
        return out;
    }

    private static boolean[] decode(String s, CrucibleMould mould) {
        int shift = mould == CrucibleMould.NUGGET ? -1 : 0;
        boolean[] out = new boolean[256];
        for (int i = 0; i < s.length(); i += 2) out[Character.digit(s.charAt(i + 1), 16) * 16 + Character.digit(s.charAt(i), 16) + shift] = true;
        return out;
    }

    public static boolean gate(CrucibleMould mould, BenchShape shape, int cell) {
        if (mirrored(mould, shape)) cell = cell / 16 * 16 + 15 - cell % 16;
        return GATE_CELLS.computeIfAbsent(mould, m -> decode(GATES.get(m), m))[cell];
    }

    /** How many pieces one bench casts in this mould. */
    public static int capacity(CrucibleMould mould) {
        return pieces(mould).size();
    }

    /** Each piece's cells: the cavities less the gates, split where they don't touch, north-west first. */
    public static synchronized List<int[]> pieces(CrucibleMould mould, BenchShape shape) {
        if (!mirrored(mould, shape)) return pieces(mould);
        return PIECES_MIRRORED.computeIfAbsent(mould, m -> pieces(m).stream()
            .map(p -> java.util.Arrays.stream(p).map(c -> c / 16 * 16 + 15 - c % 16).toArray()).toList());
    }

    public static synchronized List<int[]> pieces(CrucibleMould mould) {
        return PIECES.computeIfAbsent(mould, m -> {
            boolean[] solid = cavities(m), gate = decode(GATES.get(m), m), seen = new boolean[256];
            List<int[]> out = new ArrayList<>();
            for (int start = 0; start < 256; start++) {
                if (!solid[start] || gate[start] || seen[start]) continue;
                List<Integer> piece = new ArrayList<>();
                ArrayDeque<Integer> todo = new ArrayDeque<>(List.of(start));
                seen[start] = true;
                while (!todo.isEmpty()) {
                    int c = todo.pop();
                    piece.add(c);
                    int x = c % 16;
                    for (int n : new int[]{x < 15 ? c + 1 : -1, x > 0 ? c - 1 : -1, c + 16, c - 16}) {
                        if (n < 0 || n > 255 || !solid[n] || gate[n] || seen[n]) continue;
                        seen[n] = true;
                        todo.push(n);
                    }
                }
                out.add(piece.stream().mapToInt(Integer::intValue).toArray());
            }
            return List.copyOf(out);
        });
    }

    /** The cavities and this bench's channels, all molten while a pour is liquid. */
    public static boolean[] liquid(CrucibleMould mould, BenchShape shape) {
        return LIQUID.computeIfAbsent(mould, m -> new HashMap<>()).computeIfAbsent(shape, s -> build(mould, s));
    }

    private static boolean[] build(CrucibleMould mould, BenchShape shape) {
        boolean[] c = cavities(mould, shape), out = c.clone();
        for (Direction side : Direction.Type.HORIZONTAL) {
            if (!shape.joined(side)) continue;
            boolean[] other = cavities(mould, neighbour(shape, side));
            // in line with, and as wide as, a gate running the feeder's way; any single line if the mould has none
            List<int[]> bands = aligned(mould, shape, side);
            if (bands.isEmpty()) for (int k = 0; k < 16; k++) bands.add(new int[]{k});
            int[] best = null;
            int bestLength = Integer.MAX_VALUE;
            float bestMiddle = Float.MAX_VALUE;
            for (int[] band : bands) {
                int a = 0, o = 0;
                float middle = 0;
                for (int k : band) {
                    int fa = feeder(c, side, k, null), fo = feeder(other, side.getOpposite(), k, null);
                    a = fa < 0 || a < 0 ? -1 : Math.max(a, fa);
                    o = fo < 0 || o < 0 ? -1 : Math.max(o, fo);
                    middle += k;
                }
                if (a < 0 || o < 0) continue;
                middle = Math.abs(middle / band.length - 7.5F);
                if (a + o < bestLength || a + o == bestLength && middle < bestMiddle) {
                    best = band;
                    bestLength = a + o;
                    bestMiddle = middle;
                }
            }
            if (best != null) for (int k : best) feeder(c, side, k, out);
        }
        return out;
    }

    // the row bands (east/west feeders) or column bands (north/south) of this bench's gates, longer that way than across
    private static List<int[]> aligned(CrucibleMould mould, BenchShape shape, Direction side) {
        boolean[] gate = new boolean[256], seen = new boolean[256];
        for (int i = 0; i < 256; i++) gate[i] = gate(mould, shape, i);
        boolean rows = side.getAxis() == Direction.Axis.X;
        java.util.TreeMap<Integer, int[]> out = new java.util.TreeMap<>();
        for (int start = 0; start < 256; start++) {
            if (!gate[start] || seen[start]) continue;
            int x0 = 16, x1 = -1, z0 = 16, z1 = -1;
            ArrayDeque<Integer> todo = new ArrayDeque<>(List.of(start));
            seen[start] = true;
            while (!todo.isEmpty()) {
                int c = todo.pop(), x = c % 16, z = c / 16;
                x0 = Math.min(x0, x); x1 = Math.max(x1, x); z0 = Math.min(z0, z); z1 = Math.max(z1, z);
                for (int n : new int[]{x < 15 ? c + 1 : -1, x > 0 ? c - 1 : -1, c + 16, c - 16}) {
                    if (n < 0 || n > 255 || !gate[n] || seen[n]) continue;
                    seen[n] = true;
                    todo.push(n);
                }
            }
            int w = x1 - x0 + 1, h = z1 - z0 + 1;
            if (rows ? w > h : h > w) {
                int lo = rows ? z0 : x0, hi = rows ? z1 : x1;
                out.put(lo * 16 + hi, java.util.stream.IntStream.rangeClosed(lo, hi).toArray());
            }
        }
        return new ArrayList<>(out.values());
    }

    // the shape of the bench beyond that side of one of this shape
    private static BenchShape neighbour(BenchShape shape, Direction side) {
        for (BenchShape s : BenchShape.values()) {
            boolean match = true;
            for (Direction d : Direction.Type.HORIZONTAL) {
                match &= s.joined(d) == (d == side.getOpposite() || d != side && shape.joined(d));
            }
            if (match) return s;
        }
        return BenchShape.SINGLE;
    }

    // clay cells from the side's edge along row (east/west) or column k to the first cavity, marked in out if given;
    // -1 if the line meets no cavity
    private static int feeder(boolean[] cells, Direction side, int k, boolean[] out) {
        boolean far = side == Direction.EAST || side == Direction.SOUTH, row = side.getAxis() == Direction.Axis.X;
        for (int i = 0; i < 16; i++) {
            int t = far ? 15 - i : i, cell = row ? k * 16 + t : t * 16 + k;
            if (cells[cell]) return i;
            if (out != null) out[cell] = true;
        }
        return -1;
    }
}
