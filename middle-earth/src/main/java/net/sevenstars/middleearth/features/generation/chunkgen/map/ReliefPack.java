package net.sevenstars.middleearth.features.generation.chunkgen.map;

import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapConfigs;
import net.sevenstars.middleearth.features.generation.map.MapPreparation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.tukaani.xz.XZInputStream;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.zip.CRC32;

/**
 * Builds <map data>/relief from the pack in the jar (assets/middle-earth/relief) once, before the map bakes, so play
 * reads relief.u16 as before. The pack holds the relief at 16-block cells, exact quarter-block detail where water
 * needs it (graded rivers, lifted basins, shores), the hand-sculpted places exact at 8-block cells, and a texture
 * layer for everything else: patches of real mountain detail laid by tile, turned to the slope, scaled by a stored
 * RMS map. All fixed, so every world gets the same land. A stamp file holds the pack id; a newer pack rebuilds.
 */
public final class ReliefPack {
    private static final Logger LOGGER = LoggerFactory.getLogger("middle-earth/relief");
    private static final String RES = "/assets/middle-earth/relief/";
    private static final Path DIR = Path.of(MiddleEarthMapConfigs.MOD_DATA, "relief");
    private static final String STAMP = "pack.id";
    private static final long NEEDED = 1700L << 20; // relief.u16, the side grids and the coarse scratch file, with a margin
    private static final int P = 64, T = 32, FEATHER = 16;
    private static final double[] CR_E = {-0.0234375, 0.2265625, 0.8671875, -0.0703125};
    private static final double[] CR_O = {-0.0703125, 0.8671875, 0.2265625, -0.0234375};
    private static final double[] WIN = new double[P];

    static {
        for (int i = 0; i < P; i++) {
            double s = StrictMath.sin(Math.PI * (i + 0.5) / P);
            WIN[i] = s * s;
        }
    }

    private ReliefPack() {
    }

    public static void ensure() {
        if (!ReliefLayer.ENABLED) return;
        try (InputStream idIn = ReliefPack.class.getResourceAsStream(RES + STAMP)) {
            if (idIn == null) {
                LOGGER.info("No relief pack in the jar; using {} as it is", DIR.toAbsolutePath());
                return;
            }
            String id = new String(idIn.readAllBytes(), StandardCharsets.UTF_8).trim();
            Path stamp = DIR.resolve(STAMP);
            if (Files.exists(stamp) && Files.readString(stamp).trim().equals(id) && Files.exists(DIR.resolve("relief.u16"))) return;
            Files.createDirectories(DIR);
            long free = Files.getFileStore(DIR).getUsableSpace();
            if (free < NEEDED) throw new IOException("the terrain data needs %d MB of free disk space, only %d MB is free".formatted(NEEDED >> 20, free >> 20));
            long start = System.nanoTime();
            LOGGER.info("Building the Middle-earth terrain (first launch only, about a minute)...");
            MapPreparation.stage(MapPreparation.TERRAIN, null, 0, 100);
            List<String> files;
            try (InputStream in = res("files.txt")) {
                files = new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().map(String::trim).filter(s -> !s.isEmpty()).toList();
            }
            List<String> coarse = new ArrayList<>(), detail = new ArrayList<>(), crops = new ArrayList<>();
            for (String f : files) {
                if (f.startsWith("coarse_")) coarse.add(f);
                else if (f.startsWith("detail_")) detail.add(f);
                else if (f.startsWith("crop_")) crops.add(f);
                else if (f.endsWith(".xz") && !f.startsWith("amp") && !f.startsWith("lib")) unxz(f, f.substring(0, f.length() - 3));
                else if (!f.endsWith(".xz") && !f.equals("texture.txt")) copy(f, f);
            }
            build(coarse, detail, crops);
            Files.writeString(stamp, id);
            LOGGER.info("Terrain built in {} s", (System.nanoTime() - start) / 1_000_000_000L);
        } catch (IOException | RuntimeException | InterruptedException | java.util.concurrent.ExecutionException e) {
            throw new IllegalStateException("Couldn't build the Middle-earth terrain into " + DIR.toAbsolutePath(), e);
        }
    }

    private static void progress(int percent) {
        LOGGER.info("Terrain {}%", percent);
        MapPreparation.stage(MapPreparation.TERRAIN, null, percent, 100);
    }

    private static InputStream res(String name) throws IOException {
        InputStream in = ReliefPack.class.getResourceAsStream(RES + name);
        if (in == null) throw new IOException(name + " missing from the relief pack");
        return new BufferedInputStream(in, 1 << 16);
    }

    private static void copy(String from, String to) throws IOException {
        Path tmp = DIR.resolve(to + ".part");
        try (InputStream in = res(from)) {
            Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
        }
        Files.move(tmp, DIR.resolve(to), StandardCopyOption.REPLACE_EXISTING);
    }

    private static void unxz(String from, String to) throws IOException {
        Path tmp = DIR.resolve(to + ".part");
        try (InputStream in = new XZInputStream(res(from))) {
            Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
        }
        Files.move(tmp, DIR.resolve(to), StandardCopyOption.REPLACE_EXISTING);
    }

    private static byte[] unxzBytes(String name) throws IOException {
        try (InputStream in = new XZInputStream(res(name))) {
            return in.readAllBytes();
        }
    }

    private record Header(int kind, int x0, int z0, int w, int rows, int quant, long crc) {
    }

    private static Header header(DataInputStream in, String name) throws IOException {
        byte[] magic = in.readNBytes(4);
        if (!"MERB".equals(new String(magic, StandardCharsets.US_ASCII))) throw new IOException(name + " isn't a relief pack file");
        int version = in.readInt();
        if (version != 2) throw new IOException(name + " has pack version " + version);
        Header h = new Header(in.readInt(), in.readInt(), in.readInt(), in.readInt(), in.readInt(), in.readInt(), in.readInt() & 0xFFFFFFFFL);
        in.readInt();
        return h;
    }

    // a predictor-coded grid (coarse band or crop): calls row(k, values) for each decoded row of 1/64-block heights
    private interface RowSink {
        void row(Header h, int k, int[] values) throws IOException;
    }

    private static Header decodeGrid(String name, RowSink sink) throws IOException {
        try (DataInputStream head = new DataInputStream(res(name))) {
            Header h = header(head, name);
            DataInputStream in = new DataInputStream(new BufferedInputStream(new XZInputStream(head), 1 << 20));
            int w = h.w;
            int[] prev = new int[w], cur = new int[w], out = new int[w];
            byte[] raw = new byte[w * 2], check = new byte[w * 2];
            CRC32 crc = new CRC32();
            for (int k = 0; k < h.rows; k++) {
                in.readFully(raw);
                for (int i = 0; i < w; i++) {
                    int d = (short) ((raw[i * 2] & 0xFF) | (raw[i * 2 + 1] << 8));
                    int p;
                    if (k == 0) p = i == 0 ? 0 : cur[i - 1];
                    else p = i == 0 ? prev[0] : cur[i - 1] + prev[i] - prev[i - 1];
                    cur[i] = p + d;
                    int v = cur[i] * h.quant;
                    out[i] = v;
                    check[i * 2] = (byte) v;
                    check[i * 2 + 1] = (byte) (v >>> 8);
                }
                crc.update(check);
                sink.row(h, k, out);
                int[] t = prev; prev = cur; cur = t;
            }
            if (crc.getValue() != h.crc) throw new IOException(name + " failed its check");
            return h;
        }
    }

    private static void build(List<String> coarseFiles, List<String> detailFiles, List<String> cropFiles)
            throws IOException, InterruptedException, java.util.concurrent.ExecutionException {
        int n = MiddleEarthMapConfigs.FULL_MAP_SIZE / 8, cn = n / 2;
        // the 16-block grid, decoded into a scratch file so the heap never holds it
        Path coarsePath = DIR.resolve("coarse.tmp");
        try (FileChannel ch = FileChannel.open(coarsePath, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.READ, StandardOpenOption.WRITE)) {
            MappedByteBuffer coarse = ch.map(FileChannel.MapMode.READ_WRITE, 0, (long) cn * cn * 2);
            coarse.order(ByteOrder.LITTLE_ENDIAN);
            int done = 0;
            for (String f : coarseFiles) {
                decodeGridInto(f, coarse, cn);
                progress(++done * 30 / coarseFiles.size());
            }
            byte[] ampBytes = unxzBytes("amp.u8.xz");
            String[] tex = new String(res("texture.txt").readAllBytes(), StandardCharsets.UTF_8).trim().split("\\s+");
            int an = Integer.parseInt(tex[0]), libCount = Integer.parseInt(tex[1]), seed = Integer.parseInt(tex[3]);
            byte[] lib = unxzBytes("lib.i8.xz");
            if (an * an != ampBytes.length || lib.length != libCount * P * P) throw new IOException("texture layer size mismatch");

            Path outPath = DIR.resolve("relief.u16.part");
            try (FileChannel oc = FileChannel.open(outPath, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.READ, StandardOpenOption.WRITE)) {
                // one mapping per band of rows keeps each under 2 GB
                int threads = Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() - 1));
                ExecutorService pool = Executors.newFixedThreadPool(threads, r -> {
                    Thread t = new Thread(r, "ME terrain build");
                    t.setDaemon(true);
                    return t;
                });
                try {
                    int bandNo = 0;
                    for (String f : detailFiles) {
                        try (DataInputStream head = new DataInputStream(res(f))) {
                            Header h = header(head, f);
                            byte[] det = new XZInputStream(head).readAllBytes();
                            if (det.length != h.w * h.rows) throw new IOException(f + " is short");
                            CRC32 crc = new CRC32();
                            crc.update(det);
                            if (crc.getValue() != h.crc) throw new IOException(f + " failed its check");
                            MappedByteBuffer out = oc.map(FileChannel.MapMode.READ_WRITE, (long) h.z0 * n * 2, (long) h.rows * n * 2);
                            out.order(ByteOrder.LITTLE_ENDIAN);
                            List<Future<?>> jobs = new ArrayList<>();
                            int slice = 64;
                            for (int s = 0; s < h.rows; s += slice) {
                                int r0 = s, r1 = Math.min(h.rows, s + slice);
                                jobs.add(pool.submit(() -> {
                                    fillRows(coarse, cn, n, h.z0, r0, r1, det, h.quant, ampBytes, an, lib, libCount, seed, out);
                                    return null;
                                }));
                            }
                            for (Future<?> j : jobs) j.get();
                            out.force();
                        }
                        progress(30 + ++bandNo * 60 / detailFiles.size());
                    }
                } finally {
                    pool.shutdown();
                }
                for (String f : cropFiles) pasteCrop(f, oc, n);
                progress(100);
            }
            Files.move(outPath, DIR.resolve("relief.u16"), StandardCopyOption.REPLACE_EXISTING);
            Files.writeString(DIR.resolve("relief.txt"), n + " " + n + " 64\n");
        } finally {
            System.gc(); // drops the scratch mapping so Windows lets the file go
            try {
                Files.deleteIfExists(coarsePath);
            } catch (IOException e) {
                coarsePath.toFile().deleteOnExit();
            }
        }
    }

    private static void decodeGridInto(String name, MappedByteBuffer coarse, int cn) throws IOException {
        decodeGrid(name, (h, k, values) -> {
            if (h.w != cn) throw new IOException(name + " is " + h.w + " wide, not " + cn);
            long base = ((long) (h.z0 + k) * cn) * 2;
            for (int i = 0; i < cn; i++) coarse.putShort((int) (base + i * 2L), (short) values[i]);
        });
    }

    private static double c(MappedByteBuffer coarse, int cn, int x, int z) {
        x = Math.max(0, Math.min(cn - 1, x));
        z = Math.max(0, Math.min(cn - 1, z));
        return (coarse.getShort((int) (((long) z * cn + x) * 2)) & 0xFFFF) / 64.0;
    }

    // Catmull-Rom 2x of the 16-block grid: the vertical pass for fine row k, one value per coarse column
    private static void column(MappedByteBuffer coarse, int cn, int k, double[] col) {
        int ck = k >> 1;
        double[] wz = (k & 1) == 0 ? CR_E : CR_O;
        int oz = (k & 1) == 0 ? -2 : -1;
        for (int x = 0; x < cn; x++) {
            double s = 0;
            for (int a = 0; a < 4; a++) s += wz[a] * c(coarse, cn, x, ck + oz + a);
            col[x] = s;
        }
    }

    // ...and the horizontal pass at fine cell i
    private static double up(double[] col, int cn, int i) {
        int ci = i >> 1;
        double[] wx = (i & 1) == 0 ? CR_E : CR_O;
        int ox = (i & 1) == 0 ? -2 : -1;
        double s = 0;
        for (int b = 0; b < 4; b++) s += wx[b] * col[Math.max(0, Math.min(cn - 1, ci + ox + b))];
        return s;
    }

    private static int hash(int tx, int tz, int seed) {
        int h = (tx * 73856093) ^ (tz * 19349663) ^ seed;
        h ^= h >>> 16;
        h *= 0x45d9f3b;
        h ^= h >>> 16;
        return h;
    }

    private static double amp(byte[] amp, int an, int i, int k) {
        double u = (i + 0.5) / 16 - 0.5, v = (k + 0.5) / 16 - 0.5;
        int x = (int) Math.floor(u), z = (int) Math.floor(v);
        double fx = u - x, fz = v - z;
        return (lerp(a(amp, an, x, z), a(amp, an, x + 1, z), fx) * (1 - fz) + lerp(a(amp, an, x, z + 1), a(amp, an, x + 1, z + 1), fx) * fz) / 4.0;
    }

    private static double a(byte[] amp, int an, int x, int z) {
        return amp[Math.max(0, Math.min(an - 1, z)) * an + Math.max(0, Math.min(an - 1, x))] & 0xFF;
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private static double sample(byte[] lib, int patch, double u, double v) {
        u = Math.max(0, Math.min(P - 1.001, u));
        v = Math.max(0, Math.min(P - 1.001, v));
        int i = (int) u, j = (int) v;
        double fu = u - i, fv = v - j;
        int o = patch * P * P;
        double p00 = lib[o + j * P + i], p10 = lib[o + j * P + i + 1], p01 = lib[o + (j + 1) * P + i], p11 = lib[o + (j + 1) * P + i + 1];
        return (p00 * (1 - fu) * (1 - fv) + p10 * fu * (1 - fv) + p01 * (1 - fu) * fv + p11 * fu * fv) / 32.0;
    }

    // rows r0..r1 of a detail band starting at fine row z0: exact detail where stored, the texture layer elsewhere
    private static void fillRows(MappedByteBuffer coarse, int cn, int n, int z0, int r0, int r1, byte[] det, int quant,
                                 byte[] ampMap, int an, byte[] lib, int libCount, int seed, MappedByteBuffer out) {
        double[] acc = new double[n], ws = new double[n], col = new double[cn];
        for (int r = r0; r < r1; r++) {
            int k = z0 + r;
            java.util.Arrays.fill(acc, 0);
            java.util.Arrays.fill(ws, 0);
            for (int tz = Math.floorDiv(k, T) * T - T; tz <= k; tz += T) {
                int lz = k - tz;
                if (lz < 0 || lz >= P) continue;
                for (int tx = -T; tx < n; tx += T) {
                    int h = hash(tx, tz, seed);
                    int patch = Integer.remainderUnsigned(h, libCount);
                    int cx = (tx + T) / 2, cz = (tz + T) / 2;
                    double gx = c(coarse, cn, cx + 6, cz) - c(coarse, cn, cx - 6, cz);
                    double gz = c(coarse, cn, cx, cz + 6) - c(coarse, cn, cx, cz - 6);
                    double ang = StrictMath.atan2(gz, gx), cs = StrictMath.cos(ang), sn = StrictMath.sin(ang);
                    double flip = ((h >>> 20) & 1) == 1 ? -1 : 1;
                    double dv = lz + 0.5 - P / 2.0, wz = WIN[lz];
                    for (int lx = 0; lx < P; lx++) {
                        int i = tx + lx;
                        if (i < 0 || i >= n) continue;
                        double du = lx + 0.5 - P / 2.0;
                        double su = cs * du + sn * dv + P / 2.0 - 0.5;
                        double sv = flip * (-sn * du + cs * dv) + P / 2.0 - 0.5;
                        double w = WIN[lx] * wz;
                        acc[i] += w * sample(lib, patch, su, sv);
                        ws[i] += w * w;
                    }
                }
            }
            column(coarse, cn, k, col);
            int base = r * n;
            for (int i = 0; i < n; i++) {
                double h = up(col, cn, i);
                byte d = det[base + i];
                if (d != (byte) -128) h += d / (double) quant;
                else h += acc[i] / Math.sqrt(Math.max(ws[i], 1e-9)) * amp(ampMap, an, i, k);
                int v = (int) Math.round(h * 64);
                out.putShort((r * n + i) * 2, (short) Math.max(0, Math.min(65535, v)));
            }
        }
    }

    // a hand-sculpted place, exact, blended into the built ground over its outer FEATHER cells
    private static void pasteCrop(String name, FileChannel oc, int n) throws IOException {
        int[] box = new int[4];
        boolean[] mapped = {false};
        MappedByteBuffer[] out = {null};
        try (DataInputStream head = new DataInputStream(res(name))) {
            Header h = header(head, name);
            box[0] = h.x0; box[1] = h.z0; box[2] = h.w; box[3] = h.rows;
        }
        decodeGrid(name, (hh, k, values) -> {
            if (!mapped[0]) {
                out[0] = oc.map(FileChannel.MapMode.READ_WRITE, (long) box[1] * n * 2, (long) box[3] * n * 2);
                out[0].order(ByteOrder.LITTLE_ENDIAN);
                mapped[0] = true;
            }
            for (int i = 0; i < box[2]; i++) {
                int edge = Math.min(Math.min(i, box[2] - 1 - i), Math.min(k, box[3] - 1 - k));
                double t = Math.min(1, (edge + 0.5) / FEATHER);
                int at = (k * n + box[0] + i) * 2;
                double built = out[0].getShort(at) & 0xFFFF;
                out[0].putShort(at, (short) Math.round(built + (values[i] - built) * t));
            }
        });
        if (out[0] != null) out[0].force();
    }
}
