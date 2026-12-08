package net.sevenstars.middleearth.features.world.save;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtSizeTracker;
import net.minecraft.util.Util;
import net.minecraft.util.math.ChunkPos;
import net.sevenstars.middleearth.MiddleEarth;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Records saved in one file per 512x512-block area plus an index. Changed areas are rewritten on Minecraft's IO
 * thread. Areas the index says are empty never touch the disk; others load on first use, or in the background when
 * asked for with ready(), which tick code uses so the server thread never waits on a file. Server thread only.
 */
public class RegionRecordStore<T> {
    private static final int AREA_SHIFT = 9;
    private static final String INDEX_FILE = "index.dat";

    private final Path dir;
    private final Codec<T> codec;
    private final DynamicOps<NbtElement> ops;
    private final Function<T, UUID> idOf;
    private final Function<T, Long> areaOf;

    private final Map<Long, Area<T>> areas = new HashMap<>();
    private final Map<UUID, Long> index = new HashMap<>();
    private final Map<Long, Integer> counts = new HashMap<>();
    private final Map<Long, CompletableFuture<Area<T>>> loading = new HashMap<>();
    private boolean indexDirty = false;
    private CompletableFuture<Void> writing = CompletableFuture.completedFuture(null);

    private static final class Area<T> {
        final Map<UUID, T> records = new LinkedHashMap<>();
        boolean dirty = false;
    }

    public RegionRecordStore(Path dir, Codec<T> codec, DynamicOps<NbtElement> ops, Function<T, UUID> idOf, Function<T, int[]> blockXZ) {
        this.dir = dir;
        this.codec = codec;
        this.ops = ops;
        this.idOf = idOf;
        this.areaOf = record -> {
            int[] xz = blockXZ.apply(record);
            return areaKey(xz[0], xz[1]);
        };
        readIndex();
    }

    public static long areaKey(int blockX, int blockZ) {
        return ChunkPos.toLong(blockX >> AREA_SHIFT, blockZ >> AREA_SHIFT);
    }

    public @Nullable T get(UUID id) {
        Long key = index.get(id);
        return key == null ? null : area(key).records.get(id);
    }

    public Collection<T> inArea(int blockX, int blockZ) {
        return Collections.unmodifiableCollection(area(areaKey(blockX, blockZ)).records.values());
    }

    /** True if the area around this block is in memory; otherwise starts loading it in the background. */
    public boolean ready(int blockX, int blockZ) {
        return ready(areaKey(blockX, blockZ));
    }

    /** True if this record's area is in memory, or the record doesn't exist; otherwise starts loading the area. */
    public boolean readyFor(UUID id) {
        Long key = index.get(id);
        return key == null || ready(key);
    }

    /** Takes in areas that finished loading in the background. Call once a tick. */
    public void poll() {
        if (loading.isEmpty())
            return;
        Iterator<Map.Entry<Long, CompletableFuture<Area<T>>>> it = loading.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            if (entry.getValue().isDone()) {
                areas.putIfAbsent(entry.getKey(), entry.getValue().join());
                it.remove();
            }
        }
    }

    public Set<UUID> ids() {
        return Collections.unmodifiableSet(index.keySet());
    }

    public void put(T record) {
        UUID id = idOf.apply(record);
        long key = areaOf.apply(record);
        Long old = index.get(id);
        if (old != null && old != key) {
            Area<T> from = area(old);
            from.records.remove(id);
            from.dirty = true;
        }
        Area<T> to = area(key);
        to.records.put(id, record);
        to.dirty = true;
        if (!Objects.equals(old, key)) {
            index.put(id, key);
            if (old != null)
                counts.merge(old, -1, Integer::sum);
            counts.merge(key, 1, Integer::sum);
            indexDirty = true;
        }
    }

    public void markChanged(UUID id) {
        Long key = index.get(id);
        if (key != null)
            area(key).dirty = true;
    }

    public void remove(UUID id) {
        Long key = index.remove(id);
        if (key == null)
            return;
        Area<T> area = area(key);
        area.records.remove(id);
        area.dirty = true;
        counts.merge(key, -1, Integer::sum);
        indexDirty = true;
    }

    public int save(boolean wait) {
        List<Map.Entry<Path, NbtCompound>> files = new ArrayList<>();
        for (var entry : areas.entrySet()) {
            Area<T> area = entry.getValue();
            if (!area.dirty)
                continue;
            files.add(Map.entry(areaFile(entry.getKey()), encode(area)));
            area.dirty = false;
        }
        int written = files.size();
        if (indexDirty) {
            files.add(Map.entry(dir.resolve(INDEX_FILE), encodeIndex()));
            indexDirty = false;
        }
        if (!files.isEmpty())
            writing = writing.thenRunAsync(() -> files.forEach(f -> write(f.getKey(), f.getValue())), Util.getIoWorkerExecutor());
        if (wait)
            writing.join();
        return written;
    }

    private boolean ready(long key) {
        if (areas.containsKey(key))
            return true;
        if (counts.getOrDefault(key, 0) <= 0 && !loading.containsKey(key)) {
            areas.put(key, new Area<>());
            return true;
        }
        loading.computeIfAbsent(key, k -> CompletableFuture.supplyAsync(() -> readArea(k), Util.getIoWorkerExecutor()));
        return false;
    }

    private Area<T> area(long key) {
        Area<T> area = areas.get(key);
        if (area != null)
            return area;
        CompletableFuture<Area<T>> pending = loading.remove(key);
        area = pending != null ? pending.join() : counts.getOrDefault(key, 0) <= 0 ? new Area<>() : readArea(key);
        areas.put(key, area);
        return area;
    }

    private Path areaFile(long key) {
        return dir.resolve("r." + ChunkPos.getPackedX(key) + "." + ChunkPos.getPackedZ(key) + ".dat");
    }

    private NbtCompound encode(Area<T> area) {
        NbtList list = new NbtList();
        for (T record : area.records.values())
            codec.encodeStart(ops, record)
                    .resultOrPartial(e -> MiddleEarth.LOGGER.logError("Couldn't save record " + idOf.apply(record) + ": " + e))
                    .ifPresent(list::add);
        NbtCompound nbt = new NbtCompound();
        nbt.put("records", list);
        return nbt;
    }

    private Area<T> readArea(long key) {
        Area<T> area = new Area<>();
        NbtCompound nbt = read(areaFile(key));
        if (nbt == null)
            return area;
        for (NbtElement element : nbt.getListOrEmpty("records"))
            codec.parse(ops, element)
                    .resultOrPartial(e -> MiddleEarth.LOGGER.logError("Couldn't load a record in " + areaFile(key) + ": " + e))
                    .ifPresent(record -> area.records.put(idOf.apply(record), record));
        return area;
    }

    private NbtCompound encodeIndex() {
        NbtCompound nbt = new NbtCompound();
        index.forEach((id, key) -> nbt.putLong(id.toString(), key));
        return nbt;
    }

    private void readIndex() {
        NbtCompound nbt = read(dir.resolve(INDEX_FILE));
        if (nbt == null)
            return;
        for (String id : nbt.getKeys())
            nbt.getLong(id).ifPresent(key -> {
                index.put(UUID.fromString(id), key);
                counts.merge(key, 1, Integer::sum);
            });
    }

    private static @Nullable NbtCompound read(Path file) {
        if (!Files.exists(file))
            return null;
        try {
            return NbtIo.readCompressed(file, NbtSizeTracker.ofUnlimitedBytes());
        } catch (IOException e) {
            MiddleEarth.LOGGER.logError("Couldn't read " + file, e);
            return null;
        }
    }

    // Writes beside, then swaps in, so a crash never leaves a half file
    private static void write(Path file, NbtCompound nbt) {
        try {
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            NbtIo.writeCompressed(nbt, temp);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            MiddleEarth.LOGGER.logError("Couldn't write " + file, e);
        }
    }
}
