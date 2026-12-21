package net.sevenstars.middleearth.features.generation.map;

import org.tukaani.xz.LZMA2Options;
import org.tukaani.xz.XZInputStream;
import org.tukaani.xz.XZOutputStream;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The bundled map's file format, shared by the mod (MapBundle unpacks it on first launch) and the build's packer, so
 * it uses nothing but the JDK and xz. A bundle holds the baked biome and height images of one map data version, each
 * stored losslessly as what getRGB returns and rebuilt into a PNG with the same colour channels, so the map reads
 * exactly as it would from a bake.
 *
 * Layout (big endian): int MAGIC, int VERSION, UTF map data version, long CRC32 of the source map image, int entry
 * count, then per entry: UTF path under the map data folder, byte kind, int width, int height, boolean alpha channel,
 * long size of the baked PNG, int payload length; then the payloads in entry order. Each payload is its own xz stream:
 * - PALETTE: int colours, int[colours] ARGB, then a colour index per pixel (byte, or short past 256 colours);
 * - DELTA: per pixel the int ARGB minus its left neighbour's (0 before the first pixel of a row), little endian.
 */
public final class MapBundleCodec {
    public static final int MAGIC = 0x4D454D42, VERSION = 1;
    public static final byte PALETTE = 0, DELTA = 1;
    private static final int MAX_PALETTE = 1 << 16;

    private MapBundleCodec() {
    }

    public record Entry(String path, byte kind, int width, int height, boolean alpha, long pngBytes, int length) {
    }

    public record Header(String dataVersion, long mapCrc, List<Entry> entries) {
        public long pngBytes() {
            long sum = 0;
            for (Entry e : entries) sum += e.pngBytes;
            return sum;
        }
    }

    public static void writeHeader(DataOutputStream out, Header header) throws IOException {
        out.writeInt(MAGIC);
        out.writeInt(VERSION);
        out.writeUTF(header.dataVersion);
        out.writeLong(header.mapCrc);
        out.writeInt(header.entries.size());
        for (Entry e : header.entries) {
            out.writeUTF(e.path);
            out.writeByte(e.kind);
            out.writeInt(e.width);
            out.writeInt(e.height);
            out.writeBoolean(e.alpha);
            out.writeLong(e.pngBytes);
            out.writeInt(e.length);
        }
    }

    /** the header, leaving the stream at the first payload; null when the stream isn't a bundle this code reads */
    public static Header readHeader(DataInputStream in) throws IOException {
        if (in.readInt() != MAGIC || in.readInt() != VERSION) return null;
        String version = in.readUTF();
        long crc = in.readLong();
        int count = in.readInt();
        List<Entry> entries = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            String path = in.readUTF();
            if (path.startsWith("/") || path.contains("..") || path.contains("\\") || path.contains(":")) throw new IOException("bad bundle path " + path);
            entries.add(new Entry(path, in.readByte(), in.readInt(), in.readInt(), in.readBoolean(), in.readLong(), in.readInt()));
        }
        return new Header(version, crc, entries);
    }

    // ---- encoding (packer) ----

    /** the image's payload in the given kind, or null when a palette can't hold its colours; extreme is xz's -e */
    public static byte[] encode(int[] argb, int width, int height, byte kind, int preset, boolean extreme) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(1 << 20);
        LZMA2Options options = new LZMA2Options(preset);
        if (extreme) {
            options.setNiceLen(LZMA2Options.NICE_LEN_MAX);
            options.setDepthLimit(512);
        }
        options.setDictSize((int) Math.max(LZMA2Options.DICT_SIZE_MIN, Math.min(options.getDictSize(), (long) width * height * 4)));
        try (DataOutputStream out = new DataOutputStream(new java.io.BufferedOutputStream(new XZOutputStream(bytes, options), 1 << 16))) {
            if (kind == PALETTE) {
                Map<Integer, Integer> index = new HashMap<>();
                for (int c : argb) {
                    if (index.putIfAbsent(c, index.size()) == null && index.size() > MAX_PALETTE) return null;
                }
                int[] palette = new int[index.size()];
                for (Map.Entry<Integer, Integer> e : index.entrySet()) palette[e.getValue()] = e.getKey();
                out.writeInt(palette.length);
                for (int c : palette) out.writeInt(c);
                boolean wide = palette.length > 256;
                for (int c : argb) {
                    int i = index.get(c);
                    if (wide) out.writeShort(i);
                    else out.writeByte(i);
                }
            } else {
                ByteBuffer row = ByteBuffer.allocate(width * 4).order(ByteOrder.LITTLE_ENDIAN);
                for (int y = 0; y < height; y++) {
                    row.clear();
                    int prev = 0;
                    for (int x = 0; x < width; x++) {
                        int c = argb[y * width + x];
                        row.putInt(c - prev);
                        prev = c;
                    }
                    out.write(row.array(), 0, row.position());
                }
            }
        }
        return bytes.toByteArray();
    }

    // ---- decoding (mod) ----

    /** the entry's image, in the channels the baked PNG had */
    public static BufferedImage decode(Entry e, InputStream payload) throws IOException {
        BufferedImage image = new BufferedImage(e.width, e.height, e.alpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        int[] px = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
        try (DataInputStream in = new DataInputStream(new java.io.BufferedInputStream(new XZInputStream(payload), 1 << 16))) {
            if (e.kind == PALETTE) {
                int n = in.readInt();
                if (n <= 0 || n > MAX_PALETTE) throw new IOException("bad palette size " + n + " in " + e.path);
                int[] palette = new int[n];
                for (int i = 0; i < n; i++) palette[i] = in.readInt();
                boolean wide = n > 256;
                byte[] row = new byte[e.width * (wide ? 2 : 1)];
                for (int y = 0; y < e.height; y++) {
                    in.readFully(row);
                    int base = y * e.width;
                    for (int x = 0; x < e.width; x++) {
                        int i = wide ? (row[x * 2] & 0xFF) << 8 | (row[x * 2 + 1] & 0xFF) : row[x] & 0xFF;
                        if (i >= n) throw new IOException("bad palette index in " + e.path);
                        px[base + x] = palette[i];
                    }
                }
            } else if (e.kind == DELTA) {
                byte[] row = new byte[e.width * 4];
                IntBuffer ints = ByteBuffer.wrap(row).order(ByteOrder.LITTLE_ENDIAN).asIntBuffer();
                for (int y = 0; y < e.height; y++) {
                    in.readFully(row);
                    int base = y * e.width, prev = 0;
                    for (int x = 0; x < e.width; x++) {
                        prev += ints.get(x);
                        px[base + x] = prev;
                    }
                }
            } else {
                throw new IOException("unknown entry kind " + e.kind + " in " + e.path);
            }
            if (in.read() != -1) throw new IOException("trailing data in " + e.path);
        }
        return image;
    }

    public static BufferedImage decode(Entry e, byte[] payload) throws IOException {
        return decode(e, new ByteArrayInputStream(payload));
    }

    /** written whole or not at all: a temp file moved into place */
    public static void writePng(BufferedImage image, Path target) throws IOException {
        Files.createDirectories(target.getParent());
        Path tmp = target.resolveSibling(target.getFileName() + ".part");
        if (!ImageIO.write(image, "png", tmp.toFile())) throw new IOException("no PNG writer");
        try {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
