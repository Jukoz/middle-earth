package net.sevenstars.middleearth.perf;

import com.google.common.collect.MapMaker;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.storage.ChunkCompressionFormat;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.concurrent.ConcurrentMap;

/**
 * Vanilla encodes and compresses every chunk on the world's one disk thread, which can't keep up with parallel
 * generation. Chunks are compressed here on the saver threads instead, keyed by the exact save data they came from,
 * and the disk thread only writes the finished bytes (see RegionStorageWriteMixin). Bytes are laid out as a region
 * file expects them: length, compression id, data.
 */
public final class PrecompressedChunks {
    private static final ConcurrentMap<NbtCompound, byte[]> BYTES = new MapMaker().weakKeys().makeMap();

    private PrecompressedChunks() {
    }

    public static void encode(NbtCompound nbt) {
        ChunkCompressionFormat format = ChunkCompressionFormat.getCurrentFormat();
        Buffer out = new Buffer();
        out.write(0);
        out.write(0);
        out.write(0);
        out.write(0);
        out.write(format.getId());
        try (DataOutputStream data = new DataOutputStream(format.wrap(out))) {
            NbtIo.writeCompound(nbt, data);
        } catch (IOException e) {
            return; // the disk thread will encode it the vanilla way
        }
        byte[] bytes = out.bytes();
        int length = bytes.length - 4;
        bytes[0] = (byte) (length >>> 24);
        bytes[1] = (byte) (length >>> 16);
        bytes[2] = (byte) (length >>> 8);
        bytes[3] = (byte) length;
        BYTES.put(nbt, bytes);
    }

    public static byte[] take(NbtCompound nbt) {
        return BYTES.remove(nbt);
    }

    private static final class Buffer extends ByteArrayOutputStream {
        Buffer() {
            super(16384);
        }

        byte[] bytes() {
            return buf.length == count ? buf : java.util.Arrays.copyOf(buf, count);
        }
    }
}
