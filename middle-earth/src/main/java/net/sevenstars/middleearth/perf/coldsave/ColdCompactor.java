package net.sevenstars.middleearth.perf.coldsave;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.ChunkGenerationSteps;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.storage.ChunkCompressionFormat;
import net.minecraft.world.storage.RegionBasedStorage;
import net.minecraft.world.storage.RegionFile;
import net.minecraft.world.storage.StorageIoWorker;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;
import net.sevenstars.middleearth.mixin.coldsave.RegionBasedStorageAccessor;
import net.sevenstars.middleearth.mixin.coldsave.StorageIoWorkerAccessor;
import net.sevenstars.middleearth.perf.PerfSettings;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.FileTime;
import java.util.ArrayDeque;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

/**
 * Packs the Middle-earth dimension's cold regions while the server is idle, with no change to any block:
 *  - a region nobody has saved into for a while (coldAfterHours) and that no player is near (coldKeepRegions) is a
 *    candidate;
 *  - its chunks lose their light (the game relights a chunk saved without it as it loads) and their heightmaps (rebuilt
 *    from the blocks on load), and are compressed with LZMA2 into one pack with no sector padding (see ColdPack);
 *  - an unfinished chunk is dropped only if it holds nothing a later generator couldn't stand in for: no blocks yet and
 *    no structure start, with no chunk that has blocks within the widest write reach of any generation step (see
 *    droppable). Regenerated, it comes out as any never-saved chunk would, even after an update changes the terrain;
 *  - the .mca is deleted only once its pack is safely on disk, and only if nothing touched the region meanwhile.
 *
 * Opt-in through config/middle-earth/performance.properties (coldSaves=true). The overworld is never packed, and
 * nothing is packed beside a mod that replaces chunk storage (see ColdSaveCompat).
 *
 * Tools that read region files themselves (MCA Selector, Optimize World, backups that copy only *.mca) don't see
 * packed chunks; /middle_earth coldsaves expand writes them all back first.
 */
public final class ColdCompactor {
    private static final boolean ENABLED = PerfSettings.flag("coldSaves", false);
    private static final long COLD_AFTER_MS = Math.max(1, PerfSettings.number("coldAfterHours", 72)) * 3_600_000L;
    private static final int KEEP_REGIONS = Math.max(1, PerfSettings.number("coldKeepRegions", 2));
    // packing waits while a tick takes longer than this
    private static final double BUSY_TICK_MS = 25;
    public static final String TOOLS_WARNING = "MCA Selector, Optimize World and backups that copy only *.mca files don't see packed (.mcz) chunks: run /middle_earth coldsaves expand before using them";

    // read once from the generation steps, which mods may widen: the first status whose step writes blocks, and the
    // widest reach of any step's writes into neighbouring chunks
    private static final class Steps {
        static final ChunkStatus FIRST_WRITING;
        static final int REACH;

        static {
            ChunkStatus first = null;
            int reach = 1;
            for (ChunkStatus s : ChunkStatus.createOrderedList()) {
                int r = ChunkGenerationSteps.GENERATION.get(s).blockStateWriteRadius();
                if (r >= 0 && first == null) first = s;
                reach = Math.max(reach, r);
            }
            // no writing step found: treat every chunk as written, so nothing is dropped
            FIRST_WRITING = first != null ? first : ChunkStatus.EMPTY;
            REACH = reach;
        }
    }

    /** Test hook: given the region key, run on the disk thread just before that region's pack is committed. Always null in play. */
    public static volatile java.util.function.LongConsumer beforeCommit;

    private static final ExecutorService PACKER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "ME cold chunk packer");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    });

    private static final ArrayDeque<Path> candidates = new ArrayDeque<>();
    private static long listedAt;
    private static volatile ColdSaves.Job running;
    // regions found unpackable this run (oversized external chunks, unknown compression), not tried again until restart
    private static final it.unimi.dsi.fastutil.longs.LongOpenHashSet skipped = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();

    // what this server run has done, for /middle_earth coldsaves status
    static volatile int regionsPacked, chunksPacked, chunksDropped, aborts;
    static volatile long bytesBefore, bytesAfter;
    static volatile String last = "nothing yet";

    private ColdCompactor() {
    }

    public static void register() {
        if (!ColdSaveCompat.active()) {
            ServerLifecycleEvents.SERVER_STARTED.register(ColdCompactor::warnUnreadable);
            return;
        }
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            ServerWorld world = world(server);
            if (world != null) cleanLeftovers(regionDir(world));
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            ColdSaves.Job job = running;
            if (job != null) job.aborted = true;
        });
        if (ENABLED) ServerTickEvents.END_SERVER_TICK.register(ColdCompactor::tick);
    }

    public static boolean enabled() {
        return ENABLED && ColdSaveCompat.active();
    }

    public static ServerWorld world(MinecraftServer server) {
        return server.getWorld(DimensionRegistryME.ME_WORLD_KEY);
    }

    // the dimension's region folder found from the save layout alone, for when the storage hooks aren't applied
    private static Path plainRegionDir(MinecraftServer server) {
        Identifier id = DimensionRegistryME.ME_WORLD_KEY.getValue();
        return server.getSavePath(WorldSavePath.ROOT).resolve("dimensions").resolve(id.getNamespace()).resolve(id.getPath()).resolve("region");
    }

    // beside a mod that replaces chunk storage, packed chunks can't be read: say so plainly if there are any
    private static void warnUnreadable(MinecraftServer server) {
        long packs;
        try (Stream<Path> files = Files.list(plainRegionDir(server))) {
            packs = files.filter(f -> f.getFileName().toString().endsWith(ColdPack.EXTENSION)).count();
        } catch (IOException e) {
            return;
        }
        if (packs == 0) return;
        MiddleEarth.LOGGER.logError("!!! " + packs + " Middle-earth regions are stored as cold packs (.mcz), which can't be read while "
                + ColdSaveCompat.STORAGE_REPLACED_BY + " replaces chunk storage. Their chunks will look ungenerated and would be "
                + "generated afresh if visited. Remove " + ColdSaveCompat.STORAGE_REPLACED_BY + ", start the world and run "
                + "/middle_earth coldsaves expand, then add it back. Don't explore those regions until then. !!!");
    }

    static StorageIoWorker worker(ServerWorld world) {
        return (StorageIoWorker) world.getChunkManager().chunkLoadingManager.getWorker();
    }

    static RegionBasedStorage storage(ServerWorld world) {
        return ((StorageIoWorkerAccessor) worker(world)).middleearth$coldStorage();
    }

    static Path regionDir(ServerWorld world) {
        return ((RegionBasedStorageAccessor) (Object) storage(world)).middleearth$coldDirectory();
    }

    /** Deletes packs written by a run that stopped before committing them (done at every start). */
    public static void cleanLeftovers(Path dir) {
        try (Stream<Path> files = Files.list(dir)) {
            files.filter(f -> f.getFileName().toString().endsWith(ColdPack.EXTENSION + ".tmp")).forEach(f -> {
                try {
                    Files.deleteIfExists(f);
                } catch (IOException ignored) {
                    // tried again next start
                }
            });
        } catch (IOException ignored) {
            // no region folder yet
        }
    }

    private static void tick(MinecraftServer server) {
        if (running != null || server.getTicks() % 100 != 0) return;
        if (server.getAverageNanosPerTick() / 1_000_000.0 > BUSY_TICK_MS) return;
        ServerWorld world = world(server);
        if (world == null) return;
        Path dir = regionDir(world);
        long now = System.currentTimeMillis();
        if (candidates.isEmpty()) {
            if (now - listedAt < 600_000) return;
            listedAt = now;
            try (Stream<Path> files = Files.list(dir)) {
                files.filter(f -> f.getFileName().toString().endsWith(".mca")).forEach(candidates::add);
            } catch (IOException e) {
                return;
            }
        }
        for (int tries = 0; tries < 16 && !candidates.isEmpty(); tries++) {
            Path mca = candidates.poll();
            long key = ColdSaves.regionKeyOf(mca.getFileName().toString(), ".mca");
            boolean skip;
            synchronized (skipped) {
                skip = skipped.contains(key);
            }
            if (key == Long.MIN_VALUE || skip) continue;
            int rx = ChunkPos.getPackedX(key), rz = ChunkPos.getPackedZ(key);
            if (playerNear(world, rx, rz)) continue;
            try {
                FileTime touched = Files.getLastModifiedTime(mca);
                if (now - touched.toMillis() < COLD_AFTER_MS) continue;
            } catch (IOException e) {
                continue;
            }
            pack(world, rx, rz);
            return;
        }
    }

    private static boolean playerNear(ServerWorld world, int rx, int rz) {
        for (ServerPlayerEntity p : world.getPlayers()) {
            int px = Math.floorDiv(p.getBlockX(), 512), pz = Math.floorDiv(p.getBlockZ(), 512);
            if (Math.abs(px - rx) <= KEEP_REGIONS && Math.abs(pz - rz) <= KEEP_REGIONS) return true;
        }
        return false;
    }

    // a chunk of the region in memory is hot, whatever its file's age
    private static boolean anyLoaded(ServerWorld world, int rx, int rz) {
        for (int z = 0; z < 32; z++) {
            for (int x = 0; x < 32; x++) {
                if (world.getChunkManager().isChunkLoaded(rx * 32 + x, rz * 32 + z)) return true;
            }
        }
        return false;
    }

    /** Packs one region now, whatever its age; never one with chunks in memory, nor one read or saved meanwhile. */
    public static CompletableFuture<String> pack(ServerWorld world, int rx, int rz) {
        if (!ColdSaveCompat.active()) return CompletableFuture.completedFuture("nothing is packed while " + ColdSaveCompat.STORAGE_REPLACED_BY + " replaces chunk storage");
        if (running != null) return CompletableFuture.completedFuture("another region is being packed; try again shortly");
        if (anyLoaded(world, rx, rz)) return CompletableFuture.completedFuture("region " + rx + ", " + rz + " has chunks in memory; left as it was");
        StorageIoWorker worker = worker(world);
        StorageIoWorkerAccessor io = (StorageIoWorkerAccessor) worker;
        RegionBasedStorageAccessor storage = (RegionBasedStorageAccessor) (Object) io.middleearth$coldStorage();
        Path dir = storage.middleearth$coldDirectory();
        ColdSaves.Job job = ColdSaves.begin(dir, rx, rz);
        running = job;
        CompletableFuture<String> done = new CompletableFuture<>();
        // 1. on the disk thread: nothing waiting to be saved there, and its region file closed
        io.<Boolean>middleearth$coldRun(() -> {
            try {
                for (ChunkPos pending : io.middleearth$coldPending().keySet()) {
                    if (pending.getRegionX() == rx && pending.getRegionZ() == rz) return false;
                }
                RegionFile open = storage.middleearth$coldOpenFiles().remove(ChunkPos.toLong(rx, rz));
                if (open != null) open.close();
                return true;
            } catch (Exception e) {
                MiddleEarth.LOGGER.logWarn("Cold packing couldn't close region " + rx + ", " + rz + ": " + e);
                return false;
            }
        }).thenApplyAsync(ready -> !ready || job.aborted ? null : net.sevenstars.middleearth.perf.cpu.CoreBudget.PACKING.run(() -> {
            // 2. on the packer thread, holding the core budget's packing permit: read, strip and compress into a pack
            if (!ready || job.aborted) return null;
            try {
                return build(job);
            } catch (Exception e) {
                MiddleEarth.LOGGER.logWarn("Cold packing of region " + rx + ", " + rz + " failed, left as it was: " + e);
                return null;
            }
        }), PACKER).thenCompose(built -> {
            // 3. on the disk thread again: swap the pack in, unless the region was touched meanwhile
            if (built == null) return CompletableFuture.completedFuture((String) null);
            return io.<String>middleearth$coldRun(() -> commit(job, built));
        }).whenComplete((result, error) -> {
            ColdSaves.end(job);
            running = null;
            if (job.aborted) aborts++;
            String message = error != null ? "failed: " + error : result != null ? result : "region " + rx + ", " + rz + " left as it was";
            last = message;
            done.complete(message);
        });
        return done;
    }

    private record Built(Path temp, int packed, int dropped, long before, long after) {
    }

    private static Built build(ColdSaves.Job job) throws IOException {
        Path dir = job.dir;
        int rx = job.regionX, rz = job.regionZ;
        Path mca = dir.resolve("r." + rx + "." + rz + ".mca");
        byte[][] raw = Files.exists(mca) ? readRegion(mca, rx, rz) : new byte[ColdPack.SLOTS][];
        if (raw == null) {
            synchronized (skipped) {
                skipped.add(ChunkPos.toLong(rx, rz));
            }
            return null;
        }
        ColdPack old = ColdSaves.packFor(dir, rx, rz);
        // how far each chunk got, and whether it holds a structure start: needed before any unfinished chunk can be dropped
        ChunkStatus[] stage = new ChunkStatus[ColdPack.SLOTS];
        boolean[] starts = new boolean[ColdPack.SLOTS];
        NbtCompound[] chunks = new NbtCompound[ColdPack.SLOTS];
        for (int s = 0; s < ColdPack.SLOTS; s++) {
            if (job.aborted) return null;
            if (raw[s] != null) {
                chunks[s] = NbtIo.readCompound(new DataInputStream(new ByteArrayInputStream(raw[s])));
                raw[s] = null;
                stage[s] = status(chunks[s]);
                starts[s] = hasStructureStart(chunks[s]);
            } else if (old != null && old.has(s)) {
                // packed earlier: counted as finished, so its neighbours are never dropped on its account
                stage[s] = ChunkStatus.FULL;
            }
        }
        byte[][] entries = new byte[ColdPack.SLOTS][];
        int packed = 0, dropped = 0;
        long after = 0;
        for (int s = 0; s < ColdPack.SLOTS; s++) {
            if (job.aborted) return null;
            if (chunks[s] == null) {
                if (old != null && old.has(s)) {
                    entries[s] = old.readEntry(s);
                    if (entries[s] != null) {
                        packed++;
                        after += entries[s].length;
                    }
                }
                continue;
            }
            NbtCompound nbt = chunks[s];
            chunks[s] = null;
            if (droppable(s, stage, starts)) {
                dropped++;
                continue;
            }
            strip(nbt);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(32768);
            try (DataOutputStream out = new DataOutputStream(bytes)) {
                NbtIo.writeCompound(nbt, out);
            }
            entries[s] = ColdPack.encode(bytes.toByteArray());
            packed++;
            after += entries[s].length;
        }
        long before = (Files.exists(mca) ? Files.size(mca) : 0) + (old != null ? Files.size(old.path()) : 0);
        Path temp = dir.resolve("r." + rx + "." + rz + ColdPack.EXTENSION + ".tmp");
        if (packed > 0) {
            ColdPack.write(temp, entries);
            after = Files.size(temp);
        } else {
            after = 0;
            temp = null;
        }
        return new Built(temp, packed, dropped, before, after);
    }

    // a status this game doesn't know counts as finished, so nothing near it is dropped
    private static ChunkStatus status(NbtCompound nbt) {
        Identifier id = Identifier.tryParse(nbt.getString("Status", ""));
        return id != null && Registries.CHUNK_STATUS.containsId(id) ? Registries.CHUNK_STATUS.get(id) : ChunkStatus.FULL;
    }

    private static boolean hasStructureStart(NbtCompound nbt) {
        NbtCompound starts = nbt.getCompoundOrEmpty("structures").getCompoundOrEmpty("starts");
        for (String key : starts.getKeys()) {
            if (!"INVALID".equals(starts.getCompoundOrEmpty(key).getString("id", ""))) return true;
        }
        return false;
    }

    /** The widest reach of any generation step's writes into neighbouring chunks (at least 1). */
    public static int writeReach() {
        return Steps.REACH;
    }

    /** The first generation status whose step writes blocks. */
    public static ChunkStatus firstWritingStatus() {
        return Steps.FIRST_WRITING;
    }

    /**
     * Whether a region's chunk can be left out of its pack: it holds no blocks yet and no structure start, and no chunk
     * within the widest write reach holds blocks, so nothing anywhere depends on what it holds and regenerating it is
     * the same as generating it for the first time. Chunks in another region can't be seen from here, so a chunk
     * within that reach of the region's edge always stays. stage[s] is how far slot s got (null for no chunk);
     * starts[s] whether it holds a structure start.
     */
    public static boolean droppable(int slot, ChunkStatus[] stage, boolean[] starts) {
        ChunkStatus first = Steps.FIRST_WRITING;
        int r = Steps.REACH;
        if (stage[slot] == null || starts[slot] || !stage[slot].isEarlierThan(first)) return false;
        int x = slot & 31, z = slot >> 5;
        if (x < r || z < r || x > 31 - r || z > 31 - r) return false;
        for (int dz = -r; dz <= r; dz++) {
            for (int dx = -r; dx <= r; dx++) {
                ChunkStatus near = stage[(x + dx) + (z + dz) * 32];
                if (near != null && !near.isEarlierThan(first)) return false;
            }
        }
        return true;
    }

    // light is rebuilt as the chunk loads (it is saved as not lit) and heightmaps are rebuilt from the blocks
    private static void strip(NbtCompound nbt) {
        NbtList sections = nbt.getListOrEmpty("sections");
        for (int i = 0; i < sections.size(); i++) {
            NbtElement e = sections.get(i);
            if (e instanceof NbtCompound section) {
                section.remove("BlockLight");
                section.remove("SkyLight");
            }
        }
        nbt.putBoolean("isLightOn", false);
        nbt.remove("Heightmaps");
    }

    /** Each chunk's uncompressed NBT bytes from a region file, or null if the region can't be packed. */
    private static byte[][] readRegion(Path mca, int rx, int rz) throws IOException {
        byte[][] out = new byte[ColdPack.SLOTS][];
        try (FileChannel channel = FileChannel.open(mca, StandardOpenOption.READ)) {
            ByteBuffer header = ByteBuffer.allocate(4096);
            while (header.hasRemaining() && channel.read(header, header.position()) > 0) {
                // read the location table
            }
            header.flip();
            if (header.remaining() < 4096) return out;
            for (int s = 0; s < ColdPack.SLOTS; s++) {
                int loc = header.getInt(s * 4);
                if (loc == 0) continue;
                long offset = (long) (loc >>> 8) * 4096;
                int sectors = loc & 0xFF;
                ByteBuffer data = ByteBuffer.allocate(sectors * 4096);
                while (data.hasRemaining()) {
                    int n = channel.read(data, offset + data.position());
                    if (n < 0) break;
                }
                data.flip();
                if (data.remaining() < 5) continue;
                int length = data.getInt();
                byte flags = data.get();
                // a chunk kept in its own external file, or in a format this game doesn't know: leave the region alone
                if ((flags & 0x80) != 0) return null;
                ChunkCompressionFormat format = ChunkCompressionFormat.get(flags);
                if (format == null || length - 1 > data.remaining() || length <= 1) return null;
                try (InputStream in = format.wrap(new ByteArrayInputStream(data.array(), data.position(), length - 1))) {
                    out[s] = in.readAllBytes();
                }
            }
        }
        return out;
    }

    private static String commit(ColdSaves.Job job, Built built) {
        int rx = job.regionX, rz = job.regionZ;
        try {
            java.util.function.LongConsumer hook = beforeCommit;
            if (hook != null) hook.accept(ChunkPos.toLong(rx, rz));
            if (job.aborted) {
                if (built.temp != null) Files.deleteIfExists(built.temp);
                return null;
            }
            Path pack = ColdSaves.packPath(job.dir, rx, rz);
            if (built.temp != null) {
                Files.move(built.temp, pack, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                syncDir(job.dir);
                ColdSaves.installed(job.dir, rx, rz);
            } else {
                ColdSaves.dropPack(job.dir, rx, rz);
            }
            // from here the pack holds every chunk; a crash before this delete leaves both, and the .mca copy wins
            Files.deleteIfExists(job.dir.resolve("r." + rx + "." + rz + ".mca"));
            syncDir(job.dir);
            regionsPacked++;
            chunksPacked += built.packed;
            chunksDropped += built.dropped;
            bytesBefore += built.before;
            bytesAfter += built.after;
            String message = "region " + rx + ", " + rz + ": " + built.packed + " chunks packed, " + built.dropped + " unfinished dropped, "
                    + kb(built.before) + " -> " + kb(built.after);
            MiddleEarth.LOGGER.logInfoMsg("Cold chunks: " + message);
            return message;
        } catch (Exception e) {
            MiddleEarth.LOGGER.logError("Cold packing of region " + rx + ", " + rz + " couldn't be finished: " + e);
            return null;
        }
    }

    // makes a rename or delete in the folder itself durable where the system allows it (not on Windows, which can't
    // open a folder as a file; its file system journals renames itself)
    private static void syncDir(Path dir) {
        try (FileChannel channel = FileChannel.open(dir, StandardOpenOption.READ)) {
            channel.force(true);
        } catch (IOException | UnsupportedOperationException ignored) {
            // best effort
        }
    }

    /** What packing has done since the server started, for /middle_earth coldsaves status. */
    public static java.util.List<String> status(ServerWorld world) {
        if (!ColdSaveCompat.active()) {
            return java.util.List.of("Cold saves: off while " + ColdSaveCompat.STORAGE_REPLACED_BY + " replaces chunk storage; any packed regions can't be read until it is removed and they are expanded");
        }
        Path dir = regionDir(world);
        long[] packs = ColdSaves.packedRegions(dir);
        long onDisk = 0;
        for (long key : packs) {
            try {
                onDisk += Files.size(ColdSaves.packPath(dir, ChunkPos.getPackedX(key), ChunkPos.getPackedZ(key)));
            } catch (IOException ignored) {
                // a pack removed since the list was made
            }
        }
        return java.util.List.of(
                "Cold saves: " + (ENABLED ? "packing on (cold after " + COLD_AFTER_MS / 3_600_000L + " h, kept within " + KEEP_REGIONS + " regions of players)" : "packing off; packed regions still read"),
                "Packs: " + packs.length + " regions, " + kb(onDisk) + " on disk",
                "This run: " + regionsPacked + " regions, " + chunksPacked + " chunks packed, " + chunksDropped + " unfinished dropped, "
                        + kb(bytesBefore) + " -> " + kb(bytesAfter) + ", " + aborts + " called off",
                "Last: " + last,
                TOOLS_WARNING);
    }

    static String kb(long bytes) {
        return (bytes + 512) / 1024 + " KB";
    }

    /** Writes every packed chunk of the dimension back into normal region files, one region per disk-thread turn. */
    public static CompletableFuture<String> expandAll(ServerWorld world) {
        if (!ColdSaveCompat.active()) return CompletableFuture.completedFuture("can't expand while " + ColdSaveCompat.STORAGE_REPLACED_BY + " replaces chunk storage; remove it first");
        StorageIoWorkerAccessor io = (StorageIoWorkerAccessor) worker(world);
        RegionBasedStorageAccessor storage = (RegionBasedStorageAccessor) (Object) io.middleearth$coldStorage();
        Path dir = storage.middleearth$coldDirectory();
        CompletableFuture<Integer> chain = CompletableFuture.completedFuture(0);
        for (long key : ColdSaves.packedRegions(dir)) {
            int rx = ChunkPos.getPackedX(key), rz = ChunkPos.getPackedZ(key);
            chain = chain.thenCompose(sum -> io.<Integer>middleearth$coldRun(() -> sum + expand(io, storage, dir, rx, rz)));
        }
        return chain.thenApply(n -> n + " cold chunks written back to region files");
    }

    private static int expand(StorageIoWorkerAccessor io, RegionBasedStorageAccessor storage, Path dir, int rx, int rz) {
        ColdPack pack = ColdSaves.packFor(dir, rx, rz);
        if (pack == null) return 0;
        int n = 0;
        for (int s = 0; s < ColdPack.SLOTS; s++) {
            if (!pack.has(s)) continue;
            ChunkPos pos = new ChunkPos(rx * 32 + (s & 31), rz * 32 + (s >> 5));
            // a newer copy waiting to be saved wins; it clears the packed one when it lands
            if (io.middleearth$coldPending().containsKey(pos)) continue;
            try (DataInputStream in = pack.read(s)) {
                if (in == null) continue;
                // saving it clears it from the pack (ColdRegionFileMixin), and the last one removes the pack
                storage.middleearth$coldWrite(pos, NbtIo.readCompound(in));
                n++;
            } catch (Exception e) {
                MiddleEarth.LOGGER.logError("Cold chunk " + pos + " couldn't be written back: " + e);
            }
        }
        return n;
    }
}
