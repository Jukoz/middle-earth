package net.sevenstars.middleearth.mapbundle;

import net.sevenstars.middleearth.features.generation.map.MapBundleCodec;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;
import java.util.zip.CRC32;

/**
 * Build tool behind the packMapBundle and checkMapBundle tasks; not part of the mod.
 *
 * pack <bake folder> <map image> <map data version> <bundle>: packs a finished bake's biomes/ and heights/ images
 * into a bundle (format in MapBundleCodec). Refuses a bake that is missing images or was stopped part way.
 *
 * check <bundle> <reference folder> <scratch folder>: unpacks the bundle into the scratch folder as the mod does, then
 * compares every image with the reference bake pixel by pixel (getRGB).
 *
 * compare <reference folder> <other folder>: the same comparison between two map data folders.
 */
public final class MapBundlePacker {
    // keeps the bundle below the size a git host takes without large-file storage
    private static final long MAX_BUNDLE = 50L * 1000 * 1000;
    private static final int PRESET = 9;
    private static final long TASK_BYTES = 800L << 20;

    public static void main(String[] args) throws Exception {
        switch (args.length > 0 ? args[0] : "") {
            case "pack" -> pack(Path.of(args[1]), Path.of(args[2]), args[3], Path.of(args[4]));
            case "check" -> check(Path.of(args[1]), Path.of(args[2]), Path.of(args[3]));
            case "compare" -> System.exit(compare(Path.of(args[1]), Path.of(args[2])) ? 0 : 1);
            default -> throw new IllegalArgumentException("usage: pack|check|compare ...");
        }
    }

    private static void pack(Path bake, Path map, String version, Path out) throws Exception {
        List<String> paths = bakeImages(bake);
        long start = System.nanoTime();
        int threads = (int) Math.max(1, Math.min(Runtime.getRuntime().availableProcessors(), Runtime.getRuntime().maxMemory() / TASK_BYTES));
        System.out.printf("Packing %d images from %s on %d threads%n", paths.size(), bake, threads);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        List<Future<Object[]>> jobs = new ArrayList<>();
        for (String p : paths) jobs.add(pool.submit(() -> encode(bake, p)));
        List<MapBundleCodec.Entry> entries = new ArrayList<>();
        List<byte[]> payloads = new ArrayList<>();
        long[] byDir = new long[3];
        try {
            for (int i = 0; i < jobs.size(); i++) {
                Object[] r = jobs.get(i).get();
                MapBundleCodec.Entry e = (MapBundleCodec.Entry) r[0];
                entries.add(e);
                payloads.add((byte[]) r[1]);
                byDir[e.path().startsWith("biomes/") ? 0 : e.path().startsWith("heights/base/") ? 1 : 2] += e.length();
                if ((i + 1) % 50 == 0 || i + 1 == jobs.size())
                    System.out.printf("  %d/%d, %d s%n", i + 1, jobs.size(), (System.nanoTime() - start) / 1_000_000_000L);
            }
        } finally {
            pool.shutdownNow();
        }
        MapBundleCodec.Header header = new MapBundleCodec.Header(version, crc(map), entries);
        Files.createDirectories(out.getParent());
        Path tmp = out.resolveSibling(out.getFileName() + ".part");
        try (DataOutputStream o = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(tmp), 1 << 16))) {
            MapBundleCodec.writeHeader(o, header);
            for (byte[] p : payloads) o.write(p);
        }
        long size = Files.size(tmp);
        if (size >= MAX_BUNDLE) {
            Files.delete(tmp);
            throw new IllegalStateException("the bundle came out at %d bytes, over the %d byte limit for a committed file".formatted(size, MAX_BUNDLE));
        }
        Files.move(tmp, out, StandardCopyOption.REPLACE_EXISTING);
        // one bundle ships: the game only reads the one named for its data version
        try (Stream<Path> old = Files.list(out.getParent())) {
            for (Path p : old.filter(p -> p.toString().endsWith(".mebundle") && !p.equals(out)).toList()) {
                Files.delete(p);
                System.out.println("Removed old bundle " + p);
            }
        }
        System.out.printf("Wrote %s: %d bytes (biomes %d, heights/base %d, heights/i_* %d) from %d bytes of PNG in %d s%n", out, size,
                byDir[0], byDir[1], byDir[2], header.pngBytes(), (System.nanoTime() - start) / 1_000_000_000L);
    }

    /** biome images as palettes, region heights as deltas; the few base images get whichever packs smaller */
    private static Object[] encode(Path bake, String path) throws IOException {
        Path file = bake.resolve(path);
        BufferedImage image = ImageIO.read(file.toFile());
        if (image == null) throw new IOException("unreadable image " + file);
        int w = image.getWidth(), h = image.getHeight();
        int[] argb = image.getRGB(0, 0, w, h, null, 0, w);
        boolean alpha = image.getColorModel().hasAlpha();
        image = null;
        byte kind = MapBundleCodec.DELTA;
        byte[] best = null;
        if (path.startsWith("biomes/") || path.startsWith("heights/base/")) {
            best = MapBundleCodec.encode(argb, w, h, MapBundleCodec.PALETTE, PRESET, true);
            if (best != null) kind = MapBundleCodec.PALETTE;
        }
        if (best == null || path.startsWith("heights/base/")) {
            byte[] delta = MapBundleCodec.encode(argb, w, h, MapBundleCodec.DELTA, PRESET, true);
            if (best == null || delta.length < best.length) {
                best = delta;
                kind = MapBundleCodec.DELTA;
            }
        }
        return new Object[]{new MapBundleCodec.Entry(path, kind, w, h, alpha, Files.size(file), best.length), best};
    }

    /** every image of a complete bake, in a fixed order; fails on anything missing or half-written */
    private static List<String> bakeImages(Path bake) throws IOException {
        if (!Files.isDirectory(bake.resolve("biomes")) || !Files.isDirectory(bake.resolve("heights")))
            throw new IllegalStateException("no finished map bake in " + bake + ": launch the game once (runServer) with this map data version to bake it, then pack again");
        List<String> out = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(bake.resolve("biomes")); Stream<Path> walk2 = Files.walk(bake.resolve("heights"))) {
            List<Path> all = new ArrayList<>(walk.filter(Files::isRegularFile).toList());
            all.addAll(walk2.filter(Files::isRegularFile).toList());
            for (Path p : all) {
                String rel = bake.relativize(p).toString().replace('\\', '/');
                if (!rel.endsWith(".png")) throw new IllegalStateException("unfinished bake: " + p + " (let the bake complete, then pack again)");
                out.add(rel);
            }
        }
        int top = -1;
        for (int i = 0; Files.isDirectory(bake.resolve("biomes/i_" + i)); i++) {
            top = i;
            expect(bake, "biomes/i_" + i, 1 << (2 * i));
        }
        if (top < 0) throw new IllegalStateException("no biome images in " + bake);
        expect(bake, "heights/i_" + top, 1 << (2 * top));
        for (String base : new String[]{"base_height.png", "base_edge.png", "base_depth.png"})
            if (!Files.isRegularFile(bake.resolve("heights/base/" + base))) throw new IllegalStateException("unfinished bake: no heights/base/" + base + " in " + bake);
        out.sort(String::compareTo);
        return out;
    }

    private static void expect(Path bake, String dir, int count) throws IOException {
        Path d = bake.resolve(dir);
        long n;
        try (Stream<Path> s = Files.isDirectory(d) ? Files.list(d) : Stream.empty()) {
            n = s.filter(p -> p.toString().endsWith(".png")).count();
        }
        if (n != count) throw new IllegalStateException("unfinished bake: %s has %d of %d images".formatted(d, n, count));
    }

    private static long crc(Path file) throws IOException {
        CRC32 crc = new CRC32();
        crc.update(Files.readAllBytes(file));
        return crc.getValue();
    }

    private static void check(Path bundle, Path reference, Path scratch) throws Exception {
        long start = System.nanoTime();
        try (InputStream raw = Files.newInputStream(bundle); DataInputStream in = new DataInputStream(new java.io.BufferedInputStream(raw, 1 << 16))) {
            MapBundleCodec.Header header = MapBundleCodec.readHeader(in);
            if (header == null) throw new IllegalStateException(bundle + " is not a map bundle");
            System.out.printf("Bundle %s: %d entries for %s, map CRC %08x%n", bundle, header.entries().size(), header.dataVersion(), header.mapCrc());
            ExecutorService pool = Executors.newFixedThreadPool(Math.min(8, Runtime.getRuntime().availableProcessors()));
            List<Future<?>> jobs = new ArrayList<>();
            for (MapBundleCodec.Entry e : header.entries()) {
                byte[] payload = in.readNBytes(e.length());
                Path target = scratch.resolve(e.path());
                jobs.add(pool.submit(() -> {
                    MapBundleCodec.writePng(MapBundleCodec.decode(e, payload), target);
                    return null;
                }));
            }
            for (Future<?> f : jobs) f.get();
            pool.shutdown();
            if (in.read() != -1) throw new IllegalStateException("trailing bytes after the last payload");
        }
        System.out.printf("Unpacked in %d ms%n", (System.nanoTime() - start) / 1_000_000L);
        if (!compare(reference, scratch)) System.exit(1);
    }

    /** every PNG under the reference's biomes/ and heights/ against the other folder, by getRGB, plus extra files */
    private static boolean compare(Path reference, Path other) throws Exception {
        List<String> ref = new ArrayList<>(), oth = new ArrayList<>();
        for (String sub : new String[]{"biomes", "heights"}) {
            collect(reference, sub, ref);
            collect(other, sub, oth);
        }
        List<String> missing = new ArrayList<>(ref), extra = new ArrayList<>(oth);
        missing.removeAll(oth);
        extra.removeAll(ref);
        ExecutorService pool = Executors.newFixedThreadPool(Math.min(8, Runtime.getRuntime().availableProcessors()));
        List<Future<String>> jobs = new ArrayList<>();
        for (String p : ref) {
            if (missing.contains(p)) continue;
            jobs.add(pool.submit(() -> {
                BufferedImage a = ImageIO.read(reference.resolve(p).toFile()), b = ImageIO.read(other.resolve(p).toFile());
                if (a.getWidth() != b.getWidth() || a.getHeight() != b.getHeight()) return p + ": size differs";
                int w = a.getWidth(), h = a.getHeight();
                int[] pa = a.getRGB(0, 0, w, h, null, 0, w), pb = b.getRGB(0, 0, w, h, null, 0, w);
                if (!Arrays.equals(pa, pb)) {
                    int bad = 0;
                    for (int i = 0; i < pa.length; i++) if (pa[i] != pb[i]) bad++;
                    return p + ": " + bad + " pixels differ";
                }
                return a.getColorModel().hasAlpha() != b.getColorModel().hasAlpha() ? p + ": alpha channel differs" : null;
            }));
        }
        int compared = 0;
        List<String> bad = new ArrayList<>();
        for (Future<String> f : jobs) {
            String r = f.get();
            compared++;
            if (r != null) bad.add(r);
        }
        pool.shutdown();
        System.out.printf("Compared %d of %d reference images with %s: %d differ, %d missing, %d extra%n", compared, ref.size(), other, bad.size(), missing.size(), extra.size());
        bad.forEach(s -> System.out.println("  DIFF " + s));
        missing.forEach(s -> System.out.println("  MISSING " + s));
        extra.forEach(s -> System.out.println("  EXTRA " + s));
        return bad.isEmpty() && missing.isEmpty() && extra.isEmpty();
    }

    private static void collect(Path root, String sub, List<String> out) throws IOException {
        if (!Files.isDirectory(root.resolve(sub))) return;
        try (Stream<Path> walk = Files.walk(root.resolve(sub))) {
            walk.filter(Files::isRegularFile).forEach(p -> out.add(root.relativize(p).toString().replace('\\', '/')));
        }
    }
}
