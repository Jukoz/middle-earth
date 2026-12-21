package net.sevenstars.middleearth.features.generation.chunkgen.map;

import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapConfigs;
import net.sevenstars.middleearth.features.generation.map.MapPreparation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;

// The ReliefModel's height grid (world y per cell, whole map), read from <map data>/relief/relief.u16 with
// relief.txt ("width height yScale"), unpacked from the jar by ReliefPack. On unless -Dmiddleearth.relief=false; it then replaces the 8-bit land channel and
// the runtime mountain exponent, ridges and Mount Doom shaping. Rivers, noise and landforms still apply on top.
public final class ReliefLayer {
    private static final Logger LOGGER = LoggerFactory.getLogger("middle-earth/relief");
    public static final boolean ENABLED = !"false".equals(System.getProperty("middleearth.relief"));
    private static final Path DIR = Path.of(MiddleEarthMapConfigs.MOD_DATA, "relief");
    private static volatile ShortGrid grid;

    private ReliefLayer() {
    }

    private record ShortGrid(int w, int h, float yScale, float blocksPerCell, ByteBuffer data) {
        float at(int i, int k) {
            i = Math.max(0, Math.min(w - 1, i));
            k = Math.max(0, Math.min(h - 1, k));
            return (data.getShort((k * w + i) * 2) & 0xFFFF) / yScale;
        }
    }

    private static ShortGrid grid() {
        ShortGrid g = grid;
        if (g != null) return g;
        // the relief is built on the client's first launch while the window is up
        MapPreparation.awaitReady();
        synchronized (ReliefLayer.class) {
            if (grid != null) return grid;
            try {
                List<String> meta = Files.readAllLines(DIR.resolve("relief.txt"));
                String[] t = meta.get(0).trim().split("\\s+");
                int w = Integer.parseInt(t[0]), h = Integer.parseInt(t[1]);
                float yScale = Float.parseFloat(t[2]);
                ByteBuffer data;
                try (FileChannel ch = FileChannel.open(DIR.resolve("relief.u16"), StandardOpenOption.READ)) {
                    data = ch.map(FileChannel.MapMode.READ_ONLY, 0, (long) w * h * 2).order(ByteOrder.LITTLE_ENDIAN);
                }
                grid = new ShortGrid(w, h, yScale, (float) MiddleEarthMapConfigs.FULL_MAP_SIZE / w, data);
                LOGGER.info("Relief layer {}x{} at {} blocks per cell from {}", w, h, grid.blocksPerCell(), DIR.toAbsolutePath());
            } catch (IOException | RuntimeException e) {
                throw new IllegalStateException("middleearth.relief is on but " + DIR.toAbsolutePath() + " can't be read", e);
            }
            return grid;
        }
    }

    private static volatile ShortGrid lift;
    private static volatile boolean liftRead;

    // how far painted water stands above its biome's level at a block: the lifted Rhovanion basin (Nen Hithoel, the
    // Great River above Rauros). From <map data>/relief/waterlift.u16 + waterlift.txt; 0 everywhere without them
    public static float waterLift(int x, int z) {
        if (!ENABLED) return 0;
        if (!liftRead) {
            MapPreparation.awaitReady();
            synchronized (ReliefLayer.class) {
                if (!liftRead) {
                    try {
                        Path txt = DIR.resolve("waterlift.txt");
                        if (Files.exists(txt)) {
                            String[] t = Files.readAllLines(txt).get(0).trim().split("\\s+");
                            int w = Integer.parseInt(t[0]), h = Integer.parseInt(t[1]);
                            try (FileChannel ch = FileChannel.open(DIR.resolve("waterlift.u16"), StandardOpenOption.READ)) {
                                lift = new ShortGrid(w, h, Float.parseFloat(t[2]), (float) MiddleEarthMapConfigs.FULL_MAP_SIZE / w,
                                        ch.map(FileChannel.MapMode.READ_ONLY, 0, (long) w * h * 2).order(ByteOrder.LITTLE_ENDIAN));
                            }
                            LOGGER.info("Water lift {}x{} from {}", w, h, DIR.toAbsolutePath());
                        }
                    } catch (IOException | RuntimeException e) {
                        LOGGER.error("Water lift can't be read, painted water keeps its biome level", e);
                    }
                    liftRead = true;
                }
            }
        }
        ShortGrid g = lift;
        if (g == null) return 0;
        float fx = x / g.blocksPerCell() - 0.5f, fz = z / g.blocksPerCell() - 0.5f;
        int i = (int) Math.floor(fx), k = (int) Math.floor(fz);
        float ax = fx - i, az = fz - k;
        float top = g.at(i, k) + (g.at(i + 1, k) - g.at(i, k)) * ax;
        float bottom = g.at(i, k + 1) + (g.at(i + 1, k + 1) - g.at(i, k + 1)) * ax;
        return top + (bottom - top) * az;
    }

    private static volatile ShortGrid surf;
    private static volatile boolean surfRead;
    private static it.unimi.dsi.fastutil.ints.IntOpenHashSet surfFalls;

    private static ShortGrid surfGrid() {
        if (!ENABLED) return null;
        if (!surfRead) {
            MapPreparation.awaitReady();
            synchronized (ReliefLayer.class) {
                if (!surfRead) {
                    try {
                        Path txt = DIR.resolve("riversurf.txt");
                        if (Files.exists(txt)) {
                            String[] t = Files.readAllLines(txt).get(0).trim().split("\\s+");
                            int w = Integer.parseInt(t[0]), h = Integer.parseInt(t[1]);
                            it.unimi.dsi.fastutil.ints.IntOpenHashSet falls = new it.unimi.dsi.fastutil.ints.IntOpenHashSet();
                            Path f = DIR.resolve("riversurf_falls.txt");
                            if (Files.exists(f)) for (String l : Files.readAllLines(f)) if (!l.isBlank()) falls.add(Integer.parseInt(l.trim()));
                            surfFalls = falls;
                            try (FileChannel ch = FileChannel.open(DIR.resolve("riversurf.u16"), StandardOpenOption.READ)) {
                                surf = new ShortGrid(w, h, Float.parseFloat(t[2]), (float) MiddleEarthMapConfigs.FULL_MAP_SIZE / w,
                                        ch.map(FileChannel.MapMode.READ_ONLY, 0, (long) w * h * 2).order(ByteOrder.LITTLE_ENDIAN));
                            }
                            LOGGER.info("River surface {}x{} ({} falls cells) from {}", w, h, falls.size(), DIR.toAbsolutePath());
                        }
                    } catch (IOException | RuntimeException e) {
                        LOGGER.error("River surface can't be read, rivers level themselves at load", e);
                    }
                    surfRead = true;
                }
            }
        }
        return surf;
    }

    public static boolean hasRiverSurface() {
        return surfGrid() != null;
    }

    // the graded river's water surface baked offline (relative to DIRT_HEIGHT), NaN more than 3 cells off a graded river.
    // Bilinear between graded cells, so a steep reach falls as a cascade; at falls cells (canonical falls and the drops
    // between level pools, 2 blocks or more) it steps sharply.
    public static float riverSurface(int x, int z) {
        ShortGrid g = surfGrid();
        if (g == null) return Float.NaN;
        float fx = x / g.blocksPerCell() - 0.5f, fz = z / g.blocksPerCell() - 0.5f;
        int i = (int) Math.floor(fx), k = (int) Math.floor(fz);
        float ax = fx - i, az = fz - k, sum = 0, weight = 0, lo = Float.MAX_VALUE, hi = -Float.MAX_VALUE;
        boolean falls = false;
        for (int c = 0; c < 4; c++) {
            int ci = i + (c & 1), ck = k + (c >> 1);
            if (ci < 0 || ck < 0 || ci >= g.w() || ck >= g.h()) continue;
            float v = g.at(ci, ck);
            if (v <= 0) continue;
            lo = Math.min(lo, v);
            hi = Math.max(hi, v);
            float w = ((c & 1) == 1 ? ax : 1 - ax) * ((c >> 1) == 1 ? az : 1 - az);
            sum += w * v;
            weight += w;
        }
        int ownI = Math.floorDiv(x, (int) g.blocksPerCell()), ownK = Math.floorDiv(z, (int) g.blocksPerCell());
        if (hi - lo >= 2) for (int c = 0; c < 4 && !falls; c++) {
            int ci = i + (c & 1), ck = k + (c >> 1);
            if (ci >= 0 && ck >= 0 && ci < g.w() && ck < g.h()) falls = surfFalls.contains(ck * g.w() + ci);
        }
        if (falls && weight > 1e-3f) {
            // a canonical fall steps sharply, but along the smooth surface's contour, not around 32-block cells: each column
            // takes whichever corner level the bilinear surface lies nearest, so the drop runs as one curved lip
            float smooth = sum / weight, snap = Float.NaN, gap = Float.MAX_VALUE;
            for (int c = 0; c < 4; c++) {
                int ci = i + (c & 1), ck = k + (c >> 1);
                if (ci < 0 || ck < 0 || ci >= g.w() || ck >= g.h()) continue;
                float v = g.at(ci, ck);
                if (v > 0 && Math.abs(v - smooth) < gap) {
                    gap = Math.abs(v - smooth);
                    snap = v;
                }
            }
            return snap - net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator.DIRT_HEIGHT;
        }
        if (weight > 1e-3f) return sum / weight - net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator.DIRT_HEIGHT;
        float best = Float.NaN;
        int bestD = Integer.MAX_VALUE;
        for (int dk = -3; dk <= 3; dk++)
            for (int di = -3; di <= 3; di++) {
                int ci = ownI + di, ck = ownK + dk;
                if (ci < 0 || ck < 0 || ci >= g.w() || ck >= g.h() || di * di + dk * dk >= bestD) continue;
                float v = g.at(ci, ck);
                if (v > 0) {
                    bestD = di * di + dk * dk;
                    best = v;
                }
            }
        return Float.isNaN(best) ? best : best - net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator.DIRT_HEIGHT;
    }

    // relief height at a block, relative to DIRT_HEIGHT like the land channel; bilinear between cell centres
    public static float height(int x, int z) {
        ShortGrid g = grid();
        float fx = x / g.blocksPerCell() - 0.5f, fz = z / g.blocksPerCell() - 0.5f;
        int i = (int) Math.floor(fx), k = (int) Math.floor(fz);
        float ax = fx - i, az = fz - k;
        float top = g.at(i, k) + (g.at(i + 1, k) - g.at(i, k)) * ax;
        float bottom = g.at(i, k + 1) + (g.at(i + 1, k + 1) - g.at(i, k + 1)) * ax;
        return top + (bottom - top) * az - net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator.DIRT_HEIGHT;
    }
}
