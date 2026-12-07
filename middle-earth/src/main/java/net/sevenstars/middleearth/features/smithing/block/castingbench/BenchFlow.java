package net.sevenstars.middleearth.features.smithing.block.castingbench;

import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.features.smithing.block.crucible.CrucibleMould;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * How a pour spreads through a group: the stream lands in the cavity nearest the middle of the bench poured on, and the
 * metal runs out from there through the moulds and along the channels into the other benches, one cell at a time.
 * Each cell's arrival is its step count from the landing cell, the same on server and client.
 */
public final class BenchFlow {
    /** Cells the metal runs per tick. */
    public static final float SPEED = 0.4F;
    // (mould, shape poured on) -> each member's offset from the bench poured on -> arrival steps by cell, -1 if dry
    private static final Map<String, Map<BlockPos, int[]>> CACHE = new ConcurrentHashMap<>();

    private BenchFlow() {}

    /** Arrival steps by cell (z * 16 + x) for the member {@code offset} from the bench poured on, of {@code source} shape. */
    public static int[] arrival(CrucibleMould mould, BenchShape source, BlockPos offset) {
        int[] out = CACHE.computeIfAbsent(mould.asString() + "/" + source.asString(), k -> build(mould, source)).get(offset);
        return out != null ? out : new int[256];
    }

    /** Ticks after the pour until the last cell of that member is reached. */
    public static int fillTicks(CrucibleMould mould, BenchShape source, BlockPos offset) {
        int last = 0;
        for (int steps : arrival(mould, source, offset)) last = Math.max(last, steps);
        return (int) Math.ceil(last / SPEED);
    }

    /** Where the stream lands on a bench of this shape, in pixels from its north-west corner (x, z). */
    public static float[] landing(CrucibleMould mould, BenchShape shape) {
        int cell = landing(BenchCells.liquid(mould, shape));
        return new float[]{cell % 16 + 0.5F, cell / 16 + 0.5F};
    }

    private static Map<BlockPos, int[]> build(CrucibleMould mould, BenchShape source) {
        List<BlockPos> members = source.members(BlockPos.ORIGIN);
        int minX = members.stream().mapToInt(BlockPos::getX).min().orElse(0), minZ = members.stream().mapToInt(BlockPos::getZ).min().orElse(0);
        int w = 16 * (members.stream().mapToInt(BlockPos::getX).max().orElse(0) - minX + 1);
        int h = 16 * (members.stream().mapToInt(BlockPos::getZ).max().orElse(0) - minZ + 1);
        boolean[] wet = new boolean[w * h];
        for (BlockPos m : members) {
            boolean[] cells = BenchCells.liquid(mould, source.at(BlockPos.ORIGIN, m));
            for (int i = 0; i < 256; i++) if (cells[i]) wet[index(m, i, minX, minZ, w)] = true;
        }
        int[] steps = new int[w * h];
        java.util.Arrays.fill(steps, -1);
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        int start = landing(BenchCells.liquid(mould, source));
        int first = index(BlockPos.ORIGIN, start, minX, minZ, w);
        steps[first] = 0;
        queue.add(first);
        while (!queue.isEmpty()) {
            int c = queue.poll(), x = c % w, z = c / w;
            int[] next = {x > 0 ? c - 1 : -1, x < w - 1 ? c + 1 : -1, z > 0 ? c - w : -1, z < h - 1 ? c + w : -1};
            for (int n : next) {
                if (n >= 0 && wet[n] && steps[n] < 0) {
                    steps[n] = steps[c] + 1;
                    queue.add(n);
                }
            }
        }
        Map<BlockPos, int[]> out = new HashMap<>();
        for (BlockPos m : members) {
            int[] cells = new int[256];
            for (int i = 0; i < 256; i++) cells[i] = steps[index(m, i, minX, minZ, w)];
            out.put(m, cells);
        }
        return out;
    }

    private static int index(BlockPos member, int cell, int minX, int minZ, int w) {
        return (16 * (member.getZ() - minZ) + cell / 16) * w + 16 * (member.getX() - minX) + cell % 16;
    }

    // the wet cell nearest the bench's middle, where the stream lands
    private static int landing(boolean[] cells) {
        int best = 0;
        float near = Float.MAX_VALUE;
        for (int i = 0; i < 256; i++) {
            float dx = i % 16 - 7.5F, dz = i / 16 - 7.5F, d = dx * dx + dz * dz;
            if (cells[i] && d < near) {
                near = d;
                best = i;
            }
        }
        return best;
    }
}
