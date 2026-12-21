package net.sevenstars.middleearth.features.generation.map;

import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedBiomePool;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedCustomBiome;

import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;

/**
 * The whole map's biomes on a coarse grid, one sample every STEP blocks (sample k sits on block k * STEP, which reads the
 * same pixel MiddleEarthMapRuntime.getBiome would there). For map-wide users (climate, cloud weather, far view): going
 * through the runtime would load every region's full images. Built once from subsampled reads of the region PNGs, a
 * region at a time, a few MB in all. Off the map, a missing region or an unknown colour is the default biome, as in
 * the runtime.
 */
public final class MapSampler {
    public static final int STEP = 128;

    private static volatile Grid grid;
    private static volatile long nextTry;
    private static volatile CompletableFuture<?> warming;

    private record Grid(int n, short[] index, MapBasedCustomBiome[] palette) {
        MapBasedCustomBiome at(int i, int k) {
            if (i < 0 || k < 0 || i >= n || k >= n) return MapBasedBiomePool.defaultBiome;
            return palette[index[k * n + i]];
        }
    }

    private MapSampler() {
    }

    /** true once the grid is built; map-wide users on the render thread check this instead of blocking on the build */
    public static boolean ready() {
        return grid != null;
    }

    /** builds the grid on this thread if needed; false while the map isn't baked (retried at most every 5 s) */
    public static boolean available() {
        return get() != null;
    }

    /** builds the grid off-thread if it isn't built or building */
    public static void warm() {
        if (grid != null) return;
        CompletableFuture<?> w = warming;
        if (w != null && !w.isDone()) return;
        warming = CompletableFuture.runAsync(MapSampler::get);
    }

    /** the biome at sample (i, k), block (i * STEP, k * STEP); the default biome while the map isn't baked */
    public static MapBasedCustomBiome sample(int i, int k) {
        Grid g = get();
        return g == null ? MapBasedBiomePool.defaultBiome : g.at(i, k);
    }

    /** the biome of the sample nearest a block */
    public static MapBasedCustomBiome nearest(int x, int z) {
        return sample(Math.floorDiv(x + STEP / 2, STEP), Math.floorDiv(z + STEP / 2, STEP));
    }

    /** null while the map isn't baked; building blocks the caller (a few seconds, once) */
    private static Grid get() {
        Grid g = grid;
        if (g != null) return g;
        if (!MapPreparation.isReady() || System.currentTimeMillis() < nextTry) return null;
        synchronized (MapSampler.class) {
            if (grid == null && System.currentTimeMillis() >= nextTry) {
                grid = build();
                if (grid == null) nextTry = System.currentTimeMillis() + 5000;
            }
            return grid;
        }
    }

    private static Grid build() {
        int px = MiddleEarthMapConfigs.PIXEL_WEIGHT, size = MiddleEarthMapConfigs.REGION_SIZE, step = STEP / px;
        int regions = MiddleEarthMapConfigs.FULL_MAP_SIZE / (size * px);
        int n = MiddleEarthMapConfigs.FULL_MAP_SIZE / STEP;
        String dir = MiddleEarthMapConfigs.BIOME_PATH.formatted(MiddleEarthMapConfigs.MAP_ITERATION);
        int[] rgb = new int[n * n];
        boolean[] known = new boolean[n * n];
        int[] read = new int[regions * regions];
        IntStream.range(0, regions * regions).parallel().forEach(r -> {
            int rx = r % regions, rz = r / regions;
            File f = new File(dir + MiddleEarthMapConfigs.IMAGE_NAME.formatted(rx, rz));
            if (!f.exists()) return;
            int offX = Math.floorMod(-rx * size, step), offZ = Math.floorMod(-rz * size, step);
            BufferedImage img;
            try (ImageInputStream in = ImageIO.createImageInputStream(f)) {
                Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
                if (!readers.hasNext()) return;
                ImageReader reader = readers.next();
                try {
                    reader.setInput(in, true, true);
                    ImageReadParam param = reader.getDefaultReadParam();
                    param.setSourceSubsampling(step, step, offX, offZ);
                    img = reader.read(0, param);
                } finally {
                    reader.dispose();
                }
            } catch (IOException | RuntimeException e) {
                return;
            }
            read[r] = 1;
            for (int b = 0; b < img.getHeight(); b++)
                for (int a = 0; a < img.getWidth(); a++) {
                    int i = (rx * size + offX + a * step) / step, k = (rz * size + offZ + b * step) / step;
                    if (i >= n || k >= n) continue;
                    rgb[k * n + i] = img.getRGB(a, b);
                    known[k * n + i] = true;
                }
        });
        if (IntStream.of(read).sum() == 0) return null;
        Map<MapBasedCustomBiome, Short> ids = new IdentityHashMap<>();
        List<MapBasedCustomBiome> palette = new ArrayList<>();
        Map<Integer, MapBasedCustomBiome> byColour = new java.util.HashMap<>();
        short[] index = new short[n * n];
        for (int j = 0; j < index.length; j++) {
            MapBasedCustomBiome biome = MapBasedBiomePool.defaultBiome;
            if (known[j]) {
                biome = byColour.computeIfAbsent(rgb[j], c -> {
                    try {
                        return MapBasedBiomePool.getBiomeByColor(c);
                    } catch (RuntimeException e) {
                        return MapBasedBiomePool.defaultBiome;
                    }
                });
            }
            MapBasedCustomBiome b = biome;
            index[j] = ids.computeIfAbsent(b, key -> {
                palette.add(key);
                return (short) (palette.size() - 1);
            });
        }
        return new Grid(n, index, palette.toArray(new MapBasedCustomBiome[0]));
    }
}
