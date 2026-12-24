package net.sevenstars.middleearth.perf.coldsave;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMaps;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.util.math.ChunkPos;
import net.sevenstars.middleearth.MiddleEarth;

import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/**
 * Where cold chunks live once a region has been packed (see ColdPack), and the hooks that keep the region files and
 * the packs consistent:
 *  - a chunk the .mca doesn't hold is looked up in the region's pack;
 *  - saving or deleting a chunk clears it from the pack, so the .mca copy is the only live one;
 *  - any access to a region while it is being packed calls the packing off, so the .mca is never deleted under a
 *    reader or writer.
 * Reading packs is always on, whatever the setting, so a world packed once stays whole if packing is switched off.
 */
public final class ColdSaves {
    private static final Map<Path, Dir> DIRS = new ConcurrentHashMap<>();
    private static volatile boolean anyPacking;

    private ColdSaves() {
    }

    /** One region folder: which regions have a pack, and the packs opened lately. */
    private static final class Dir {
        final Path path;
        final LongSet packed = new LongOpenHashSet();
        final Map<Long, ColdPack> open = new LinkedHashMap<>(64, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Long, ColdPack> eldest) {
                return size() > 128;
            }
        };
        final Long2ObjectMap<Job> jobs = Long2ObjectMaps.synchronize(new Long2ObjectOpenHashMap<>());

        Dir(Path path) {
            this.path = path;
            try (Stream<Path> files = Files.list(path)) {
                files.forEach(f -> {
                    String name = f.getFileName().toString();
                    long key = regionKeyOf(name, ColdPack.EXTENSION);
                    if (key != Long.MIN_VALUE) packed.add(key);
                });
            } catch (IOException e) {
                // a folder that doesn't exist yet has no packs
            }
        }
    }

    /** A region being packed; set aborted from any thread that touches the region meanwhile. */
    static final class Job {
        final Path dir;
        final int regionX, regionZ;
        volatile boolean aborted;

        Job(Path dir, int regionX, int regionZ) {
            this.dir = dir;
            this.regionX = regionX;
            this.regionZ = regionZ;
        }
    }

    private static Dir dir(Path path) {
        return DIRS.computeIfAbsent(path.toAbsolutePath().normalize(), Dir::new);
    }

    static Path packPath(Path dir, int regionX, int regionZ) {
        return dir.resolve("r." + regionX + "." + regionZ + ColdPack.EXTENSION);
    }

    /** "r.X.Z<ext>" to a region key, or Long.MIN_VALUE for any other file. */
    static long regionKeyOf(String name, String extension) {
        if (!name.startsWith("r.") || !name.endsWith(extension)) return Long.MIN_VALUE;
        String[] parts = name.substring(2, name.length() - extension.length()).split("\\.");
        if (parts.length != 2) return Long.MIN_VALUE;
        try {
            return ChunkPos.toLong(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
        } catch (NumberFormatException e) {
            return Long.MIN_VALUE;
        }
    }

    private static ColdPack pack(Path dirPath, int regionX, int regionZ) {
        Dir d = dir(dirPath);
        long key = ChunkPos.toLong(regionX, regionZ);
        synchronized (d) {
            if (!d.packed.contains(key)) return null;
            ColdPack pack = d.open.get(key);
            if (pack != null) return pack;
            try {
                pack = ColdPack.open(packPath(d.path, regionX, regionZ));
            } catch (IOException e) {
                MiddleEarth.LOGGER.logError("Cold chunk pack for region " + regionX + ", " + regionZ + " in " + d.path + " can't be read: " + e);
                return null;
            }
            d.open.put(key, pack);
            return pack;
        }
    }

    /** The chunk's NBT from its region's pack, for a chunk the .mca file doesn't hold; null if there is none. */
    public static DataInputStream read(Path regionFile, ChunkPos pos) {
        ColdPack pack = pack(regionFile.getParent(), pos.getRegionX(), pos.getRegionZ());
        if (pack == null) return null;
        try {
            return pack.read(ColdPack.slot(pos.x, pos.z));
        } catch (IOException e) {
            MiddleEarth.LOGGER.logError("Cold chunk " + pos + " can't be read from " + pack.path() + ": " + e);
            return null;
        }
    }

    /** Whether a pack holds the chunk (for anything that checks what is already on disk, such as pre-generation). */
    public static boolean has(Path regionDir, ChunkPos pos) {
        ColdPack pack = pack(regionDir, pos.getRegionX(), pos.getRegionZ());
        return pack != null && pack.has(ColdPack.slot(pos.x, pos.z));
    }

    /** The chunk is being saved or deleted in the .mca: its packed copy is stale from now on. */
    public static void forget(Path regionFile, ChunkPos pos) {
        Path dirPath = regionFile.getParent();
        ColdPack pack = pack(dirPath, pos.getRegionX(), pos.getRegionZ());
        if (pack == null) return;
        int slot = ColdPack.slot(pos.x, pos.z);
        if (!pack.has(slot)) return;
        try {
            pack.clear(slot);
            if (pack.liveCount() == 0) dropPack(dirPath, pos.getRegionX(), pos.getRegionZ());
        } catch (IOException e) {
            MiddleEarth.LOGGER.logError("Cold chunk " + pos + " couldn't be cleared from " + pack.path() + ": " + e);
        }
    }

    /** Called on every region file lookup: calls off the packing of that region, if it is being packed. */
    public static void touch(Path dirPath, int regionX, int regionZ) {
        if (!anyPacking) return;
        Dir d = DIRS.get(dirPath.toAbsolutePath().normalize());
        if (d == null) return;
        Job job = d.jobs.get(ChunkPos.toLong(regionX, regionZ));
        if (job != null) job.aborted = true;
    }

    static Job begin(Path dirPath, int regionX, int regionZ) {
        Dir d = dir(dirPath);
        Job job = new Job(d.path, regionX, regionZ);
        d.jobs.put(ChunkPos.toLong(regionX, regionZ), job);
        anyPacking = true;
        return job;
    }

    static void end(Job job) {
        Dir d = dir(job.dir);
        d.jobs.remove(ChunkPos.toLong(job.regionX, job.regionZ));
        boolean any = false;
        for (Dir other : DIRS.values()) any |= !other.jobs.isEmpty();
        anyPacking = any;
    }

    /** A freshly written pack replaces the region's old one (if any). */
    static void installed(Path dirPath, int regionX, int regionZ) {
        Dir d = dir(dirPath);
        long key = ChunkPos.toLong(regionX, regionZ);
        synchronized (d) {
            d.open.remove(key);
            d.packed.add(key);
        }
    }

    static void dropPack(Path dirPath, int regionX, int regionZ) throws IOException {
        Dir d = dir(dirPath);
        long key = ChunkPos.toLong(regionX, regionZ);
        synchronized (d) {
            d.open.remove(key);
            d.packed.remove(key);
        }
        Files.deleteIfExists(packPath(d.path, regionX, regionZ));
    }

    /** Lists a region folder's packs afresh and forgets the open ones, as at a server start (packing jobs are kept). */
    public static void reload(Path dirPath) {
        Dir d = dir(dirPath);
        Dir listed = new Dir(d.path);
        synchronized (d) {
            d.open.clear();
            d.packed.clear();
            d.packed.addAll(listed.packed);
        }
    }

    /** The packs in a folder, as region keys. */
    static long[] packedRegions(Path dirPath) {
        Dir d = dir(dirPath);
        synchronized (d) {
            return d.packed.toLongArray();
        }
    }

    static ColdPack packFor(Path dirPath, int regionX, int regionZ) {
        return pack(dirPath, regionX, regionZ);
    }
}
