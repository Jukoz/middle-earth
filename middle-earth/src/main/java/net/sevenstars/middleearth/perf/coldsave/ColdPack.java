package net.sevenstars.middleearth.perf.coldsave;

import org.tukaani.xz.FinishableWrapperOutputStream;
import org.tukaani.xz.LZMA2InputStream;
import org.tukaani.xz.LZMA2Options;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * One region's cold chunks, packed end to end in a single file beside its .mca ("r.X.Z.mcz").
 *
 * Layout: a 16-byte header (magic, version), a table of 1024 slots (byte offset and length of each chunk's entry,
 * 0 for none), then the entries. An entry is a codec byte, the chunk's uncompressed NBT length, then the compressed
 * NBT. Unlike a region file there are no 4 KB sectors, so nothing is padded.
 *
 * A pack is written whole, once, and only ever changed afterwards by clearing a slot when the chunk is saved again
 * or deleted (the .mca then holds the live copy).
 */
public final class ColdPack {
    static final int MAGIC = 0x4D45_4350; // "MECP"
    static final int VERSION = 1;
    static final int HEADER = 16;
    static final int SLOTS = 1024;
    static final int TABLE = SLOTS * 8;
    static final byte CODEC_LZMA2 = 1;
    public static final String EXTENSION = ".mcz";

    private final Path path;
    private final int[] offsets = new int[SLOTS];
    private final int[] lengths = new int[SLOTS];

    private ColdPack(Path path) {
        this.path = path;
    }

    public Path path() {
        return path;
    }

    public static int slot(int chunkX, int chunkZ) {
        return (chunkX & 31) + (chunkZ & 31) * 32;
    }

    public static ColdPack open(Path path) throws IOException {
        ColdPack pack = new ColdPack(path);
        try (FileChannel channel = FileChannel.open(path, StandardOpenOption.READ)) {
            ByteBuffer head = ByteBuffer.allocate(HEADER + TABLE);
            while (head.hasRemaining() && channel.read(head) >= 0) {
                // read until the table is in
            }
            head.flip();
            if (head.remaining() < HEADER + TABLE || head.getInt() != MAGIC) throw new IOException("Not a cold pack: " + path);
            int version = head.getInt();
            if (version != VERSION) throw new IOException("Cold pack " + path + " has unknown version " + version);
            head.position(HEADER);
            for (int i = 0; i < SLOTS; i++) {
                pack.offsets[i] = head.getInt();
                pack.lengths[i] = head.getInt();
            }
        }
        return pack;
    }

    public synchronized boolean has(int slot) {
        return offsets[slot] != 0;
    }

    public synchronized int liveCount() {
        int n = 0;
        for (int o : offsets) if (o != 0) n++;
        return n;
    }

    /**
     * The chunk's uncompressed NBT, or null if this pack doesn't hold it. Only the compressed bytes are read here; they are
     * decompressed as the caller parses the stream, on its thread, as the game does with a region file's own compression.
     */
    public DataInputStream read(int slot) throws IOException {
        byte[] entry = readEntry(slot);
        if (entry == null) return null;
        ByteBuffer in = ByteBuffer.wrap(entry);
        if (in.get() != CODEC_LZMA2) throw new IOException("Unknown cold chunk codec in " + path + " at slot " + slot);
        int raw = in.getInt();
        return new DataInputStream(new java.io.BufferedInputStream(
                new LZMA2InputStream(new java.io.ByteArrayInputStream(entry, 5, entry.length - 5), dictSize(raw)), 16384));
    }

    /** The raw entry (codec, length, compressed bytes), for carrying a chunk into a rebuilt pack unchanged. */
    public byte[] readEntry(int slot) throws IOException {
        int offset, length;
        synchronized (this) {
            offset = offsets[slot];
            length = lengths[slot];
        }
        if (offset == 0) return null;
        byte[] entry = new byte[length];
        try (FileChannel channel = FileChannel.open(path, StandardOpenOption.READ)) {
            ByteBuffer buf = ByteBuffer.wrap(entry);
            long at = offset;
            while (buf.hasRemaining()) {
                int n = channel.read(buf, at);
                if (n < 0) throw new IOException("Cold pack " + path + " is truncated at slot " + slot);
                at += n;
            }
        }
        return entry;
    }

    /** Clears a slot in memory and on disk; the chunk now lives in the .mca again. */
    public void clear(int slot) throws IOException {
        synchronized (this) {
            if (offsets[slot] == 0) return;
            offsets[slot] = 0;
            lengths[slot] = 0;
        }
        try (FileChannel channel = FileChannel.open(path, StandardOpenOption.WRITE)) {
            channel.write(ByteBuffer.allocate(8), HEADER + slot * 8L);
            channel.force(false);
        }
    }

    static byte[] decode(byte[] entry) throws IOException {
        ByteBuffer in = ByteBuffer.wrap(entry);
        byte codec = in.get();
        int raw = in.getInt();
        if (codec != CODEC_LZMA2) throw new IOException("Unknown cold chunk codec " + codec);
        byte[] out = new byte[raw];
        try (InputStream lz = new LZMA2InputStream(new java.io.ByteArrayInputStream(entry, 5, entry.length - 5), dictSize(raw))) {
            int at = 0;
            while (at < raw) {
                int n = lz.read(out, at, raw - at);
                if (n < 0) throw new IOException("Cold chunk is shorter than its stated " + raw + " bytes");
                at += n;
            }
        }
        return out;
    }

    static byte[] encode(byte[] nbt) throws IOException {
        LZMA2Options options = new LZMA2Options(6);
        options.setDictSize(dictSize(nbt.length));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(nbt.length / 4 + 64);
        bytes.write(CODEC_LZMA2);
        bytes.write(ByteBuffer.allocate(4).putInt(nbt.length).array());
        try (OutputStream lz = options.getOutputStream(new FinishableWrapperOutputStream(bytes))) {
            lz.write(nbt);
        }
        return bytes.toByteArray();
    }

    // the window never needs to be larger than the chunk itself; the decoder works out the same size from the length
    private static int dictSize(int raw) {
        return Math.max(LZMA2Options.DICT_SIZE_MIN, Math.min(1 << 23, Integer.highestOneBit(Math.max(raw, 1)) << 1));
    }

    /** Writes a whole pack from entries already encoded (null for an empty slot). */
    static void write(Path path, byte[][] entries) throws IOException {
        ByteBuffer table = ByteBuffer.allocate(HEADER + TABLE);
        table.putInt(MAGIC).putInt(VERSION).putLong(0);
        long offset = HEADER + TABLE;
        for (byte[] e : entries) {
            if (e == null) {
                table.putInt(0).putInt(0);
                continue;
            }
            if (offset > Integer.MAX_VALUE - e.length) throw new IOException("Cold pack would pass 2 GB: " + path);
            table.putInt((int) offset).putInt(e.length);
            offset += e.length;
        }
        table.flip();
        try (FileChannel channel = FileChannel.open(path, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            while (table.hasRemaining()) channel.write(table);
            for (byte[] e : entries) {
                if (e == null) continue;
                ByteBuffer b = ByteBuffer.wrap(e);
                while (b.hasRemaining()) channel.write(b);
            }
            channel.force(true);
        }
    }
}
