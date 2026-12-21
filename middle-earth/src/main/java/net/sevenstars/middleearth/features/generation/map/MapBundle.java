package net.sevenstars.middleearth.features.generation.map;

import net.sevenstars.middleearth.MiddleEarth;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.CRC32;

/**
 * Unpacks the map bundled in the jar (assets/middle-earth/map_bundle/<map data version>.mebundle, made by the build's
 * packMapBundle task) into the map data folder on first launch, so the biome and height images need no bake. Only
 * images not already there are written, each whole through a temp file, so an interrupted unpack resumes. A jar
 * without a bundle, or with one made for another map image or data version, leaves the bake to build everything;
 * the bake also fills in whatever a failed unpack left out.
 */
final class MapBundle {
    static final String RESOURCE = "/assets/%s/map_bundle/%s.mebundle".formatted(MiddleEarth.MOD_ID, MiddleEarthMapConfigs.MAP_DATA_VERSION);
    // heap one unpack task holds: the decoded image, the xz window and the PNG writer's buffers
    private static final long TASK_BYTES = 160L << 20;
    private static final long DISK_MARGIN = 64L << 20;

    enum Result { NO_BUNDLE, PRESENT, UNPACKED, FAILED }

    private MapBundle() {
    }

    static Result unpack() {
        InputStream raw = MapBundle.class.getResourceAsStream(RESOURCE);
        if (raw == null) return Result.NO_BUNDLE;
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(raw, 1 << 16))) {
            MapBundleCodec.Header header = MapBundleCodec.readHeader(in);
            if (header == null || !header.dataVersion().equals(MiddleEarthMapConfigs.MAP_DATA_VERSION) || header.mapCrc() != mapCrc()) {
                MiddleEarth.LOGGER.logDebugMsg("Bundled map " + RESOURCE + " was made for another map; it is not used");
                return Result.NO_BUNDLE;
            }
            Path root = Path.of(MiddleEarthMapConfigs.MOD_DATA);
            long needed = DISK_MARGIN;
            int missing = 0;
            for (MapBundleCodec.Entry e : header.entries()) {
                if (present(root.resolve(e.path()))) continue;
                missing++;
                needed += e.pngBytes();
            }
            if (missing == 0) return Result.PRESENT;
            Files.createDirectories(root);
            long free = Files.getFileStore(root).getUsableSpace();
            if (free < needed)
                throw new IllegalStateException("Middle-earth needs %d MB of free disk space to unpack its map into %s, only %d MB is free"
                        .formatted(needed >> 20, root, free >> 20));
            unpack(in, header, root, missing);
            return Result.UNPACKED;
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            MiddleEarth.LOGGER.logError("Couldn't unpack the bundled map; building the rest of it instead", e);
            return Result.FAILED;
        }
    }

    private static void unpack(DataInputStream in, MapBundleCodec.Header header, Path root, int missing) throws Exception {
        Runtime rt = Runtime.getRuntime();
        long headroom = rt.maxMemory() - (rt.totalMemory() - rt.freeMemory());
        int threads = (int) Math.max(1, Math.min(Math.min(rt.availableProcessors(), missing), headroom / TASK_BYTES));
        MiddleEarth.LOGGER.logInfoMsg("Unpacking bundled map (first launch only): %d images on %d threads, %d MB heap"
                .formatted(missing, threads, rt.maxMemory() >> 20));
        MapPreparation.stage(MapPreparation.UNPACK, null, 0, missing);
        AtomicInteger names = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(threads, r -> {
            Thread t = new Thread(r, "ME map unpack " + names.incrementAndGet());
            t.setDaemon(true);
            return t;
        });
        ExecutorCompletionService<Void> done = new ExecutorCompletionService<>(pool);
        long started = System.nanoTime(), logged = started;
        try {
            // payloads are read in order (the jar stream can't seek) and decoded on the pool; together they are a few tens of MB
            for (MapBundleCodec.Entry e : header.entries()) {
                Path target = root.resolve(e.path());
                if (present(target)) {
                    in.skipNBytes(e.length());
                    continue;
                }
                byte[] payload = in.readNBytes(e.length());
                if (payload.length != e.length()) throw new IOException("bundled map is cut off at " + e.path());
                done.submit(() -> {
                    MapBundleCodec.writePng(MapBundleCodec.decode(e, payload), target);
                    return null;
                });
            }
            for (int i = 1; i <= missing; i++) {
                Future<Void> f = done.take();
                try {
                    f.get();
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    if (cause instanceof OutOfMemoryError)
                        throw new IllegalStateException(("Middle-earth ran out of memory unpacking its map with %d MB of heap. "
                                + "Give Minecraft at least 2 GB (-Xmx2G); the unpack resumes from the images already written.")
                                .formatted(rt.maxMemory() >> 20), cause);
                    throw cause instanceof Exception x ? x : new IOException(cause);
                }
                MapPreparation.stage(MapPreparation.UNPACK, null, i, missing);
                long now = System.nanoTime();
                if (now - logged > 5_000_000_000L || i == missing) {
                    logged = now;
                    long elapsed = (now - started) / 1_000_000_000L;
                    MiddleEarth.LOGGER.logInfoMsg("Unpacking bundled map: %d/%d (%d%%), %d s so far, about %d s left"
                            .formatted(i, missing, i * 100 / missing, elapsed, elapsed * (missing - i) / i));
                }
            }
        } finally {
            pool.shutdownNow();
        }
    }

    /** CRC32 of the map image in the jar, which every baked image derives from */
    private static long mapCrc() throws IOException {
        try (InputStream in = MapBundle.class.getResourceAsStream("/" + MiddleEarthMapConfigs.INITIAL_IMAGE)) {
            if (in == null) throw new IOException("map image missing from the jar");
            CRC32 crc = new CRC32();
            byte[] buf = new byte[1 << 16];
            for (int n; (n = in.read(buf)) > 0; ) crc.update(buf, 0, n);
            return crc.getValue();
        }
    }

    private static boolean present(Path p) {
        File f = p.toFile();
        return f.isFile() && f.length() > 0;
    }
}
