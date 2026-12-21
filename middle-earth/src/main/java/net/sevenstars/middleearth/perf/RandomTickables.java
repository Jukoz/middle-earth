package net.sevenstars.middleearth.perf;

import net.minecraft.block.BlockState;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.Palette;
import net.minecraft.world.chunk.PalettedContainer;
import net.sevenstars.middleearth.mixin.perf.PalettedContainerDataAccessor;

/**
 * Vanilla random-ticks a section by reading the block at 3 random spots and ticking the ones that tick. In a 960-block
 * world of forests that is mostly reads that hit nothing. Each ticked section instead keeps a bit per position that
 * random-ticks; a random spot hits when its number (0..4095) is below the count, and then the hit lands on that-numbered
 * ticking position. Each spot still hits with chance count/4096 and every ticking position is equally likely, so ticks
 * happen exactly as often and where they would. -Dmiddleearth.randomTickMap=false keeps vanilla's reads.
 */
public final class RandomTickables {
    public static final boolean ENABLED = PerfSettings.flag("randomTickMap", true);

    public interface Holder {
        long[] middleearth$tickables();

        void middleearth$setTickables(long[] bits);

        int middleearth$tickableCount();

        void middleearth$setTickableCount(int count);
    }

    private RandomTickables() {
    }

    public static boolean ticks(BlockState state) {
        return state.hasRandomTicks() || state.getFluidState().hasRandomTicks();
    }

    /** The section's map, built on first use. */
    public static long[] of(ChunkSection section) {
        Holder holder = (Holder) section;
        long[] bits = holder.middleearth$tickables();
        if (bits != null) return bits;
        bits = new long[64];
        int count = scan(section, bits);
        holder.middleearth$setTickableCount(count);
        holder.middleearth$setTickables(bits);
        return bits;
    }

    // Palette entries are tested once, then the packed storage is walked in index order (y << 8 | z << 4 | x)
    @SuppressWarnings("unchecked")
    private static int scan(ChunkSection section, long[] bits) {
        PalettedContainer.Data<BlockState> data = (PalettedContainer.Data<BlockState>)
                ((PalettedContainerDataAccessor) section.getBlockStateContainer()).middleearth$data();
        Palette<BlockState> palette = data.palette();
        int size = palette.getSize();
        int[] state = {0, 0}; // position, count
        if (size <= 256) {
            boolean[] ticking = new boolean[size];
            boolean any = false;
            for (int id = 0; id < size; id++) any |= ticking[id] = ticks(palette.get(id));
            if (!any) return 0;
            data.storage().forEach(id -> {
                int i = state[0]++;
                if (id < size && ticking[id]) {
                    bits[i >> 6] |= 1L << (i & 63);
                    state[1]++;
                }
            });
        } else {
            data.storage().forEach(id -> {
                int i = state[0]++;
                if (ticks(palette.get(id))) {
                    bits[i >> 6] |= 1L << (i & 63);
                    state[1]++;
                }
            });
        }
        return state[1];
    }

    /** Position index (y << 8 | z << 4 | x) of the n-th ticking position. */
    public static int nth(long[] bits, int n) {
        for (int w = 0; w < 64; w++) {
            int inWord = Long.bitCount(bits[w]);
            if (n < inWord) {
                // the n-th set bit by halving the word (6 steps), not by clearing up to 63 bits one at a time: the old
                // loop was a fifth of the server thread
                long word = bits[w];
                int pos = 0;
                for (int s = 32; s > 0; s >>= 1) {
                    int low = Long.bitCount(word & ((1L << s) - 1));
                    if (n >= low) {
                        n -= low;
                        word >>>= s;
                        pos += s;
                    }
                }
                return (w << 6) | pos;
            }
            n -= inWord;
        }
        return -1;
    }

    public static void update(ChunkSection section, int x, int y, int z, BlockState before, BlockState after) {
        Holder holder = (Holder) section;
        long[] bits = holder.middleearth$tickables();
        if (bits == null) return;
        boolean was = ticks(before), is = ticks(after);
        if (was == is) return;
        int i = y << 8 | z << 4 | x;
        if (is) bits[i >> 6] |= 1L << (i & 63);
        else bits[i >> 6] &= ~(1L << (i & 63));
        holder.middleearth$setTickableCount(holder.middleearth$tickableCount() + (is ? 1 : -1));
    }
}
