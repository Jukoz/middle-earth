package net.sevenstars.middleearth.perf;

import net.minecraft.world.chunk.ChunkNibbleArray;

/**
 * A light section is 16 layers of 16x16 values (128 bytes each). In a tall world most layers of most sections are one
 * value throughout (open sky, solid dark, an even glow), so a published section keeps only the layers that vary plus
 * one value per uniform layer. Such a compact section is never written: vanilla copies a published section before
 * changing it, and the copy shares the layers until its first write expands it (see ChunkNibbleArrayMixin).
 * -Dmiddleearth.lightLayers=false keeps full arrays.
 */
public final class LightLayers {
    public static final boolean ENABLED = PerfSettings.flag("lightLayers", true);
    private static final int LAYER = 128;

    public interface Compact {
        byte[][] middleearth$layers();

        byte[] middleearth$layerValues();

        void middleearth$setLayers(byte[][] layers, byte[] values);
    }

    private LightLayers() {
    }

    /** A compact copy of array, or array itself when it has no full data or too few uniform layers to pay. */
    public static ChunkNibbleArray compact(ChunkNibbleArray array) {
        // without the light-sharing switch the arrays have no layer storage, so they stay full
        if (!ENABLED || !(array instanceof Compact c) || array.isArrayUninitialized() || c.middleearth$layers() != null) return array;
        byte[] bytes = array.asByteArray();
        byte[][] layers = new byte[16][];
        byte[] values = new byte[16];
        int kept = 0;
        for (int y = 0; y < 16; y++) {
            int from = y * LAYER;
            byte first = bytes[from];
            boolean uniform = (first & 15) == ((first >> 4) & 15);
            for (int i = from + 1; uniform && i < from + LAYER; i++) uniform = bytes[i] == first;
            if (uniform) {
                values[y] = (byte) (first & 15);
            } else {
                layers[y] = java.util.Arrays.copyOfRange(bytes, from, from + LAYER);
                kept++;
            }
        }
        if (kept > 8) return array;
        ChunkNibbleArray compact = new ChunkNibbleArray();
        ((Compact) compact).middleearth$setLayers(layers, values);
        return compact;
    }

    public static int get(byte[][] layers, byte[] values, int index) {
        byte[] layer = layers[index >> 8];
        if (layer == null) return values[index >> 8];
        return layer[(index & 255) >> 1] >> ((index & 1) << 2) & 15;
    }

    public static byte[] expand(byte[][] layers, byte[] values) {
        byte[] bytes = new byte[16 * LAYER];
        for (int y = 0; y < 16; y++) {
            if (layers[y] != null) System.arraycopy(layers[y], 0, bytes, y * LAYER, LAYER);
            else java.util.Arrays.fill(bytes, y * LAYER, (y + 1) * LAYER, (byte) (values[y] | values[y] << 4));
        }
        return bytes;
    }
}
