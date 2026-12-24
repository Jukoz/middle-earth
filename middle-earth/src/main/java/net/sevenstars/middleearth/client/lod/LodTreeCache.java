package net.sevenstars.middleearth.client.lod;

import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.parts.TreeParts;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.lang.ref.WeakReference;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReferenceArray;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * The real trees of chunks the client has loaded, so far tiles show the trees that actually grew instead of the
 * biome's estimate. A loaded chunk is read on the client thread from the top down only (the motion-blocking heightmap,
 * then down through leaves to the trunk's foot), within a time budget per frame; grouping into trees happens on a
 * worker. Each tree is packed into two longs (its place and size, then its leaves and where its crown starts); lists are kept per chunk in 32x32-chunk regions, persisted per world or
 * server under data/me/lod/trees/<id>/r.<rx>.<rz>.bin, loaded lazily by the tile builders, saved off-thread now and
 * then and on disconnect, and let go again once the camera is past the rings that read them. Entries are swapped whole, so tile builders read them safely while the worker writes.
 */
@Environment(EnvType.CLIENT)
final class LodTreeCache {
    private static final int REGION = 32;
    private static final int MAGIC = 0x4D455452, VERSION = 5;
    private static final int MAX_DEPTH = 96;
    private static final int MAX_QUEUE = 4096;
    private static final long SCAN_BUDGET_NS = 300_000;
    private static final long SAVE_EVERY_NS = 60_000_000_000L;
    private static final short NONE = Short.MIN_VALUE;
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("ME long views");

    private static final class Region {
        final AtomicReferenceArray<long[]> chunks = new AtomicReferenceArray<>(REGION * REGION);
        final AtomicReferenceArray<long[]> built = new AtomicReferenceArray<>(REGION * REGION);
        final AtomicReferenceArray<int[]> crowns = new AtomicReferenceArray<>(REGION * REGION);
        volatile boolean dirty;
    }

    // stands in for a region with no file, so far-off tiles never allocate a region each
    private static final Region EMPTY = new Region();
    private static final Map<Long, Region> regions = new ConcurrentHashMap<>();
    private static volatile Path dir;
    private static volatile int generation;
    private static final ConcurrentLinkedQueue<Long> changed = new ConcurrentLinkedQueue<>();
    private static final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "ME long view tree cache");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    });

    // the last save handed to the worker on disconnect, waited for (bounded) at JVM exit
    private static volatile Future<?> pendingSave;
    // the world a disconnect closed: never re-attached in the frame or two it may still render
    private static volatile WeakReference<ClientWorld> closedWorld = new WeakReference<>(null);
    // also written by close(), which may run on the network thread; everything else below is client thread only
    private static volatile ClientWorld world;
    private static boolean seed;
    private static final LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
    private static final LongOpenHashSet queued = new LongOpenHashSet();
    private static final LongOpenHashSet scanned = new LongOpenHashSet();
    private static final BlockPos.Mutable cursor = new BlockPos.Mutable();
    private static long lastSave = System.nanoTime();
    private static final long EVICT_EVERY_NS = 5_000_000_000L;
    private static final int EVICT_MARGIN = 2;
    private static long lastEvict = System.nanoTime();
    private static boolean registered;

    private record Snapshot(short[] top, short[] trunk, byte[] flags, int[] log, int[] leaf, short[] leafLow, long[] built) {
    }

    private static final byte TOP_LEAF = 1, TOP_LOG = 2, SAW_LEAVES = 4;

    private LodTreeCache() {
    }

    // one tree: x 4 | z 4 | y + 2048 12 | height 8 | crown width 6 | log raw id 20 bits
    static int x(long t) {
        return (int) (t & 15);
    }

    static int z(long t) {
        return (int) (t >>> 4 & 15);
    }

    static int y(long t) {
        return (int) (t >>> 8 & 0xFFF) - 2048;
    }

    static int height(long t) {
        return (int) (t >>> 20 & 0xFF);
    }

    static int width(long t) {
        return (int) (t >>> 28 & 0x3F);
    }

    static int log(long t) {
        return (int) (t >>> 34 & 0xFFFFF);
    }

    // the second long: leaf block raw id 20 bits | crown base over the foot 8
    static int leaf(long l) {
        return (int) (l & 0xFFFFF);
    }

    static int crownBase(long l) {
        return (int) (l >>> 20 & 0xFF);
    }

    private static long packLeaf(int leaf, int crownBase) {
        return (leaf & 0xFFFFF) | (long) Math.max(0, Math.min(255, crownBase)) << 20;
    }

    private static long pack(int x, int z, int y, int height, int width, int log) {
        return (x & 15) | (long) (z & 15) << 4 | (long) ((y + 2048) & 0xFFF) << 8 | (long) Math.min(255, height) << 20
                | (long) Math.min(63, width) << 28 | (long) (log & 0xFFFFF) << 34;
    }

    /** Hooked in with the long views' draw. */
    static void register() {
        if (registered) return;
        registered = true;
        ClientChunkEvents.CHUNK_LOAD.register(LodTreeCache::onLoad);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> close());
        Runtime.getRuntime().addShutdownHook(new Thread(LodTreeCache::flushOnExit, "ME long view tree cache flush"));
    }

    // leaves; and logs, wood and the shaped wood procedural trees are built of (TreeParts), counted as their log
    private static boolean isLeaf(BlockState s) {
        return net.sevenstars.middleearth.perf.StateFlags.isLeaf(s);
    }

    private static boolean isLog(BlockState s) {
        return net.sevenstars.middleearth.perf.StateFlags.isTreeWood(s);
    }

    private static int logId(BlockState s) {
        Block log = TreeParts.isTreePart(s) ? TreeParts.logForPart(s.getBlock()) : null;
        return Registries.BLOCK.getRawId(log != null ? log : s.getBlock());
    }

    // vines, hanging moss and roots, lichen and other things with nothing to stand on: never a built column, and the
    // scan looks through them for what stands below
    private static boolean hangsLoose(BlockState s) {
        return net.sevenstars.middleearth.perf.StateFlags.hangsLoose(s);
    }

    private static boolean hangsLoose(int raw) {
        return raw != 0 && hangsLoose(Registries.BLOCK.get(raw).getDefaultState());
    }

    // one built column: x 4 | z 4 | top y + 2048 12 | top block raw id 20 bits | wall block raw id 20 bits (0: as the top)
    static int bx(long b) {
        return (int) (b & 15);
    }

    static int bz(long b) {
        return (int) (b >>> 4 & 15);
    }

    static int by(long b) {
        return (int) (b >>> 8 & 0xFFF) - 2048;
    }

    static int bblock(long b) {
        return (int) (b >>> 20 & 0xFFFFF);
    }

    static int bwall(long b) {
        int w = (int) (b >>> 40 & 0xFFFFF);
        return w == 0 ? bblock(b) : w;
    }

    private static long packBuilt(int x, int z, int y, int block, int wall) {
        return (x & 15) | (long) (z & 15) << 4 | (long) ((y + 2048) & 0xFFF) << 8 | (long) (block & 0xFFFFF) << 20
                | (long) (wall & 0xFFFFF) << 40;
    }

    /** Any thread: the chunk's built columns (walls, towers, roofs standing above the ground the long views draw), or null. */
    static long[] built(int cx, int cz) {
        Region r = region(cx >> 5, cz >> 5, false);
        return r == null || r == EMPTY ? null : r.built.get((cz & 31) * REGION + (cx & 31));
    }

    // ground as the long views draw it, and blocks that are not built: soil, sand, stone, snow and ice
    private static boolean natural(BlockState s) {
        return net.sevenstars.middleearth.perf.StateFlags.isNatural(s);
    }

    // one crown column of a tree, over the trunk's foot: dx + 8 5 | dz + 8 5 | lowest leaf 8 | top 8 (a log top counts)
    static int cdx(int c) {
        return (c & 31) - 8;
    }

    static int cdz(int c) {
        return (c >>> 5 & 31) - 8;
    }

    static int clow(int c) {
        return c >>> 10 & 0xFF;
    }

    static int ctop(int c) {
        return c >>> 18 & 0xFF;
    }

    private static int packColumn(int dx, int dz, int low, int top) {
        return (dx + 8 & 31) | (dz + 8 & 31) << 5 | Math.max(0, Math.min(255, low)) << 10 | Math.max(0, Math.min(255, top)) << 18;
    }

    /** Any thread: the chunk's tree crowns in the order of get()'s trees, each a column count then its columns; or null. */
    static int[] crowns(int cx, int cz) {
        Region r = region(cx >> 5, cz >> 5, false);
        return r == null || r == EMPTY ? null : r.crowns.get((cz & 31) * REGION + (cx & 31));
    }

    /** Any thread: the chunk's trees as pairs of longs, an empty array for a chunk seen without trees, null for one never seen. */
    static long[] get(int cx, int cz) {
        Region r = region(cx >> 5, cz >> 5, false);
        return r == null || r == EMPTY ? null : r.chunks.get((cz & 31) * REGION + (cx & 31));
    }

    /** Render thread: chunks whose tree list changed since the last call (packed ChunkPos), or null. */
    static Long pollChanged() {
        return changed.poll();
    }

    private static void onLoad(ClientWorld w, WorldChunk chunk) {
        if (!LodRenderer.ENABLED || !DimensionRegistryME.isInMiddleEarth(w)) return;
        if (w != world) switchWorld(w);
        long pos = chunk.getPos().toLong();
        if (scanned.contains(pos) || !queued.add(pos)) return;
        if (queue.size() >= MAX_QUEUE) queued.remove(queue.dequeueLong());
        queue.enqueue(pos);
    }

    /** Render thread, every frame: reads queued chunks within a small time budget and saves now and then. */
    static void tick(ClientWorld w) {
        if (w != world) switchWorld(w);
        if (dir == null) return;
        if (seed) seedLoaded(w);
        long now = System.nanoTime();
        if (now - lastSave > SAVE_EVERY_NS) {
            lastSave = now;
            saveAsync();
        }
        if (now - lastEvict > EVICT_EVERY_NS) {
            lastEvict = now;
            evictFar();
        }
        if (queue.isEmpty()) return;
        if (!LodTrees.ready()) {
            if (LodTrees.absent()) {
                queue.clear();
                queued.clear();
            }
            return;
        }
        long end = now + SCAN_BUDGET_NS;
        int gen = generation;
        do {
            long pos = queue.dequeueLong();
            queued.remove(pos);
            int cx = ChunkPos.getPackedX(pos), cz = ChunkPos.getPackedZ(pos);
            WorldChunk chunk = w.getChunkManager().getChunk(cx, cz, ChunkStatus.FULL, false);
            if (chunk == null) continue;
            scanned.add(pos);
            Snapshot s = snapshot(chunk);
            worker.execute(() -> process(gen, cx, cz, s));
        } while (!queue.isEmpty() && System.nanoTime() < end);
    }

    // per column: its top, and where the top is leaves or a log, down through the crown to the first solid block;
    // a trunk is logs standing right on that block
    private static Snapshot snapshot(WorldChunk chunk) {
        short[] top = new short[256], trunk = new short[256];
        byte[] flags = new byte[256];
        int[] log = new int[256], leafId = new int[256];
        short[] leafLow = new short[256];
        int bx = chunk.getPos().getStartX(), bz = chunk.getPos().getStartZ(), bottom = chunk.getBottomY();
        // built columns: a block that is not ground, not a tree and not a plant standing two or more blocks above the
        // ground the long views draw there, so towers, walls and roofs keep their shape from afar
        LongArrayList built = new LongArrayList();
        for (int lz = 0; lz < 16; lz++) {
            for (int lx = 0; lx < 16; lx++) {
                // the client only has the motion-blocking heightmap: step down through leaves to what stands under them
                int y = chunk.sampleHeightmap(Heightmap.Type.MOTION_BLOCKING, lx, lz);
                BlockState s = chunk.getBlockState(cursor.set(bx + lx, y, bz + lz));
                for (int d = 0; d < 40 && (isLeaf(s) || s.isAir() || hangsLoose(s)) && y > bottom; d++) s = chunk.getBlockState(cursor.setY(--y));
                if (s.isAir() || hangsLoose(s) || !s.getFluidState().isEmpty() || isLeaf(s) || isLog(s) || TreeParts.isTreePart(s) || natural(s)) continue;
                if (y < LodTiles.groundTop(bx + lx, bz + lz) + 1) continue;
                // the wall under a roof: the first solid block of another kind a few blocks down, for the far sides
                int wall = 0;
                for (int d = 1; d <= 5 && wall == 0; d++) {
                    BlockState w = chunk.getBlockState(cursor.set(bx + lx, y - d, bz + lz));
                    if (!w.isAir() && w.getBlock() != s.getBlock() && w.getFluidState().isEmpty() && !isLeaf(w) && !hangsLoose(w)) wall = Registries.BLOCK.getRawId(w.getBlock());
                }
                built.add(packBuilt(lx, lz, y, Registries.BLOCK.getRawId(s.getBlock()), wall));
            }
        }
        for (int lz = 0; lz < 16; lz++) {
            for (int lx = 0; lx < 16; lx++) {
                int i = lz * 16 + lx;
                int y = chunk.sampleHeightmap(Heightmap.Type.MOTION_BLOCKING, lx, lz);
                top[i] = (short) y;
                trunk[i] = NONE;
                leafLow[i] = NONE;
                BlockState s = chunk.getBlockState(cursor.set(bx + lx, y, bz + lz));
                boolean leaf = isLeaf(s), isLog = !leaf && isLog(s);
                if (!leaf && !isLog) continue;
                if (leaf) {
                    leafId[i] = Registries.BLOCK.getRawId(s.getBlock());
                    leafLow[i] = (short) y;
                }
                byte f = leaf ? TOP_LEAF : TOP_LOG;
                boolean onLog = isLog;
                int logId = isLog ? logId(s) : 0;
                for (int d = 1; d < MAX_DEPTH && y - d > bottom; d++) {
                    s = chunk.getBlockState(cursor.setY(y - d));
                    if (isLeaf(s)) {
                        f |= SAW_LEAVES;
                        onLog = false;
                        if (leafId[i] == 0) leafId[i] = Registries.BLOCK.getRawId(s.getBlock());
                        leafLow[i] = (short) (y - d);
                    } else if (isLog(s)) {
                        onLog = true;
                        logId = logId(s);
                    } else if (s.isAir() || !s.blocksMovement()) {
                        onLog = false;
                    } else {
                        if (onLog) {
                            trunk[i] = (short) (y - d + 1);
                            log[i] = logId;
                        }
                        break;
                    }
                }
                flags[i] = f;
            }
        }
        return new Snapshot(top, trunk, flags, log, leafId, leafLow, built.toLongArray());
    }

    // trunk columns become trees (a 2x2 trunk is one); the crown's top and spread come from the columns around it
    private static void process(int gen, int cx, int cz, Snapshot s) {
        if (gen != generation) return;
        boolean[] used = new boolean[256];
        LongArrayList found = new LongArrayList();
        it.unimi.dsi.fastutil.ints.IntArrayList feet = new it.unimi.dsi.fastutil.ints.IntArrayList();
        for (int i = 0; i < 256; i++) {
            if (s.trunk()[i] == NONE || used[i]) continue;
            int lx = i & 15, lz = i >> 4, foot = s.trunk()[i];
            used[i] = true;
            for (int k = 1; k < 4; k++) {
                int jx = lx + (k & 1), jz = lz + (k >> 1);
                if (jx > 15 || jz > 15) continue;
                int j = jz * 16 + jx;
                if (s.trunk()[j] != NONE && s.log()[j] == s.log()[i] && Math.abs(s.trunk()[j] - foot) <= 1) used[j] = true;
            }
            int crown = -1, low = Integer.MAX_VALUE;
            boolean leafy = false;
            Map<Integer, Integer> leaves = new HashMap<>();
            for (int dz = -3; dz <= 3; dz++) {
                for (int dx = -3; dx <= 3; dx++) {
                    int jx = lx + dx, jz = lz + dz;
                    if (jx < 0 || jz < 0 || jx > 15 || jz > 15) continue;
                    int j = jz * 16 + jx;
                    byte f = s.flags()[j];
                    if ((f & (TOP_LEAF | SAW_LEAVES)) != 0) {
                        leafy = true;
                        if (s.leaf()[j] != 0) leaves.merge(s.leaf()[j], Math.abs(dx) <= 1 && Math.abs(dz) <= 1 ? 3 : 1, Integer::sum);
                        // where the crown starts: the lowest leaf near the trunk, above its foot
                        if (Math.abs(dx) <= 2 && Math.abs(dz) <= 2 && s.leafLow()[j] != NONE && s.leafLow()[j] > foot) low = Math.min(low, s.leafLow()[j]);
                    }
                    if ((f & (TOP_LEAF | TOP_LOG)) != 0 && s.top()[j] >= foot && (Math.abs(dx) <= 1 && Math.abs(dz) <= 1 || (f & TOP_LEAF) != 0))
                        crown = Math.max(crown, s.top()[j]);
                }
            }
            int height = crown + 1 - foot;
            if (!leafy || height < LodTrees.MIN_TREE_HEIGHT) continue;
            int[] reach = new int[4];
            for (int side = 0; side < 4; side++) {
                int sx = side == 0 ? 1 : side == 1 ? -1 : 0, sz = side == 2 ? 1 : side == 3 ? -1 : 0;
                for (int k = 1; k <= 8; k++) {
                    int jx = lx + sx * k, jz = lz + sz * k;
                    if (jx < 0 || jz < 0 || jx > 15 || jz > 15) break;
                    int j = jz * 16 + jx;
                    if (s.trunk()[j] != NONE && !used[j]) break;
                    if ((s.flags()[j] & TOP_LEAF) == 0 || s.top()[j] < foot + 2) break;
                    reach[side] = k;
                }
            }
            // crowns are taken as symmetric, so a tree at the chunk's edge keeps its width
            int width = Math.max(1 + 2 * Math.max(reach[0], reach[1]), 1 + 2 * Math.max(reach[2], reach[3]));
            int leafBlock = 0, most = 0;
            for (Map.Entry<Integer, Integer> e : leaves.entrySet()) if (e.getValue() > most) {
                most = e.getValue();
                leafBlock = e.getKey();
            }
            found.add(pack(lx, lz, foot, height, width, s.log()[i]));
            feet.add(i | foot + 2048 << 8);
            found.add(packLeaf(leafBlock, low == Integer.MAX_VALUE ? height / 2 : low - foot));
        }
        long[] list = found.toLongArray();
        int[] crowns = crowns(s, feet);
        int idx = (cz & 31) * REGION + (cx & 31);
        Region r = region(cx >> 5, cz >> 5, true);
        if (r == null || gen != generation) return;
        long[] old = r.chunks.get(idx), oldBuilt = r.built.get(idx);
        long[] built = s.built().length > 0 ? s.built() : null;
        if (old != null && Arrays.equals(old, list) && Arrays.equals(oldBuilt, built) && Arrays.equals(r.crowns.get(idx), crowns)) return;
        r.chunks.set(idx, list);
        r.built.set(idx, built);
        r.crowns.set(idx, crowns);
        r.dirty = true;
        changed.add(ChunkPos.toLong(cx, cz));
    }

    // each leafy column goes to the nearest trunk within 8 blocks that it stands over; a crown cut off by the chunk's
    // edge is filled out by mirroring its columns across the trunk, as the width is taken symmetric
    private static int[] crowns(Snapshot s, it.unimi.dsi.fastutil.ints.IntArrayList feet) {
        int trees = feet.size();
        if (trees == 0) return new int[0];
        it.unimi.dsi.fastutil.ints.IntArrayList[] cols = new it.unimi.dsi.fastutil.ints.IntArrayList[trees];
        for (int k = 0; k < trees; k++) cols[k] = new it.unimi.dsi.fastutil.ints.IntArrayList();
        for (int j = 0; j < 256; j++) {
            if ((s.flags()[j] & (TOP_LEAF | SAW_LEAVES)) == 0) continue;
            int jx = j & 15, jz = j >> 4, best = -1, bestD = 65;
            for (int k = 0; k < trees; k++) {
                int f = feet.getInt(k), i = f & 255, foot = (f >> 8) - 2048;
                int dx = jx - (i & 15), dz = jz - (i >> 4), d = dx * dx + dz * dz;
                if (d < bestD && s.top()[j] > foot) {
                    bestD = d;
                    best = k;
                }
            }
            if (best < 0) continue;
            int f = feet.getInt(best), i = f & 255, foot = (f >> 8) - 2048;
            int low = s.leafLow()[j] != NONE ? s.leafLow()[j] - foot : s.top()[j] - foot;
            cols[best].add(packColumn(jx - (i & 15), jz - (i >> 4), low, s.top()[j] - foot));
        }
        it.unimi.dsi.fastutil.ints.IntArrayList out = new it.unimi.dsi.fastutil.ints.IntArrayList();
        for (int k = 0; k < trees; k++) {
            int i = feet.getInt(k) & 255, lx = i & 15, lz = i >> 4;
            it.unimi.dsi.fastutil.ints.IntOpenHashSet have = new it.unimi.dsi.fastutil.ints.IntOpenHashSet();
            for (int c : cols[k]) have.add(cdx(c) + 8 | cdz(c) + 8 << 5);
            int n = cols[k].size();
            for (int q = 0; q < n; q++) {
                int c = cols[k].getInt(q);
                for (int m = 1; m < 4; m++) {
                    int dx = (m & 1) != 0 ? -cdx(c) : cdx(c), dz = (m & 2) != 0 ? -cdz(c) : cdz(c);
                    // only where the mirror image falls outside the chunk, where the real columns could not be read
                    boolean outX = (m & 1) != 0 && (lx + dx < 0 || lx + dx > 15), outZ = (m & 2) != 0 && (lz + dz < 0 || lz + dz > 15);
                    if ((m & 1) != 0 && !outX || (m & 2) != 0 && !outZ) continue;
                    if (have.add(dx + 8 | dz + 8 << 5)) cols[k].add(packColumn(dx, dz, clow(c), ctop(c)));
                }
            }
            out.add(cols[k].size());
            out.addAll(cols[k]);
        }
        return out.toIntArray();
    }

    private static Region region(int rx, int rz, boolean forWrite) {
        Path d = dir;
        if (d == null) return null;
        long key = ChunkPos.toLong(rx, rz);
        Region r = regions.computeIfAbsent(key, k -> load(d, rx, rz));
        if (dir != d) {
            // the world changed while this loaded: keep the old world's region out of the new one's map
            regions.remove(key, r);
            return null;
        }
        if (r == EMPTY && forWrite) r = regions.compute(key, (k, v) -> v == null || v == EMPTY ? new Region() : v);
        return r;
    }

    private static Path file(Path d, int rx, int rz) {
        return d.resolve("r." + rx + "." + rz + ".bin");
    }

    private static Region load(Path d, int rx, int rz) {
        Path f = file(d, rx, rz);
        if (!Files.exists(f)) return EMPTY;
        Region r = new Region();
        try (DataInputStream in = new DataInputStream(new GZIPInputStream(Files.newInputStream(f)))) {
            if (in.readInt() != MAGIC) return EMPTY;
            int version = in.readInt();
            if (version < 2 || version > VERSION) return EMPTY;
            int[] palette = new int[in.readInt()];
            for (int i = 0; i < palette.length; i++) {
                Identifier id = Identifier.tryParse(in.readUTF());
                palette[i] = id != null && Registries.BLOCK.containsId(id) ? Registries.BLOCK.getRawId(Registries.BLOCK.get(id)) : 0;
            }
            int entries = in.readInt();
            for (int e = 0; e < entries; e++) {
                int idx = in.readShort() & 0x3FF;
                long[] list = new long[(in.readShort() & 0xFFFF) * 2];
                for (int t = 0; t < list.length; t += 2) {
                    int xz = in.readByte() & 0xFF, y = in.readShort(), h = in.readByte() & 0xFF, w = in.readByte() & 0xFF, p = in.readShort() & 0xFFFF;
                    int lp = in.readShort() & 0xFFFF, cb = in.readByte() & 0xFF;
                    list[t] = pack(xz & 15, xz >> 4, y, h, w, p < palette.length ? palette[p] : 0);
                    list[t + 1] = packLeaf(lp < palette.length ? palette[lp] : 0, cb);
                }
                r.chunks.set(idx, list);
                if (version >= 3) {
                    int n = in.readShort() & 0xFFFF;
                    if (n > 0) {
                        long[] b = new long[n];
                        for (int k = 0; k < n; k++) {
                            int xz = in.readByte() & 0xFF, y = in.readShort(), p = in.readShort() & 0xFFFF;
                            int wp = version >= 4 ? in.readShort() & 0xFFFF : 0xFFFF;
                            b[k] = packBuilt(xz & 15, xz >> 4, y, p < palette.length ? palette[p] : 0, wp < palette.length ? palette[wp] : 0);
                        }
                        // older scans counted hanging plants as built columns
                        b = java.util.Arrays.stream(b).filter(v -> !hangsLoose(bblock(v))).toArray();
                        if (b.length > 0) r.built.set(idx, b);
                    }
                }
                if (version >= 5) {
                    int[] c = new int[in.readInt()];
                    for (int k = 0; k < c.length; k++) c[k] = in.readInt();
                    r.crowns.set(idx, c);
                }
            }
        } catch (IOException | RuntimeException e) {
            LOG.warn("Long view tree cache {} unreadable", f, e);
        }
        return r;
    }

    private static void save(Path d, long key, Region r) {
        if (!r.dirty || r == EMPTY) return;
        r.dirty = false;
        Path f = file(d, ChunkPos.getPackedX(key), ChunkPos.getPackedZ(key));
        Map<Integer, Integer> paletteIndex = new HashMap<>();
        List<String> palette = new ArrayList<>();
        int entries = 0;
        long[][] lists = new long[REGION * REGION][];
        long[][] builtLists = new long[REGION * REGION][];
        for (int i = 0; i < lists.length; i++) {
            lists[i] = r.chunks.get(i);
            if (lists[i] == null) continue;
            entries++;
            builtLists[i] = r.built.get(i);
            List<Integer> raws = new ArrayList<>();
            for (int t = 0; t < lists[i].length; t += 2) {
                raws.add(log(lists[i][t]));
                raws.add(leaf(lists[i][t + 1]));
            }
            if (builtLists[i] != null) for (long b : builtLists[i]) { raws.add(bblock(b)); raws.add(bwall(b)); }
            for (int raw : raws) {
                paletteIndex.computeIfAbsent(raw, k -> {
                    Block b = Registries.BLOCK.get(k);
                    palette.add(Registries.BLOCK.getId(b).toString());
                    return palette.size() - 1;
                });
            }
        }
        try {
            Files.createDirectories(d);
            Path tmp = f.resolveSibling(f.getFileName() + ".tmp");
            try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(Files.newOutputStream(tmp)))) {
                out.writeInt(MAGIC);
                out.writeInt(VERSION);
                out.writeInt(palette.size());
                for (String s : palette) out.writeUTF(s);
                out.writeInt(entries);
                for (int i = 0; i < lists.length; i++) {
                    if (lists[i] == null) continue;
                    out.writeShort(i);
                    out.writeShort(lists[i].length / 2);
                    for (int k = 0; k < lists[i].length; k += 2) {
                        long t = lists[i][k], l = lists[i][k + 1];
                        out.writeByte(x(t) | z(t) << 4);
                        out.writeShort(y(t));
                        out.writeByte(height(t));
                        out.writeByte(width(t));
                        out.writeShort(paletteIndex.get(log(t)));
                        out.writeShort(paletteIndex.get(leaf(l)));
                        out.writeByte(crownBase(l));
                    }
                    long[] b = builtLists[i];
                    out.writeShort(b == null ? 0 : b.length);
                    if (b != null) for (long e : b) {
                        out.writeByte(bx(e) | bz(e) << 4);
                        out.writeShort(by(e));
                        out.writeShort(paletteIndex.get(bblock(e)));
                        out.writeShort(paletteIndex.get(bwall(e)));
                    }
                    int[] c = r.crowns.get(i);
                    out.writeInt(c == null ? 0 : c.length);
                    if (c != null) for (int e : c) out.writeInt(e);
                }
            }
            try {
                Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomic) {
                Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            r.dirty = true;
            LOG.warn("Long view tree cache {} not saved", f, e);
        }
    }

    private static void saveAsync() {
        Path d = dir;
        if (d == null) return;
        Map<Long, Region> snapshot = new HashMap<>(regions);
        worker.execute(() -> snapshot.forEach((k, r) -> save(d, k, r)));
    }

    // Regions past the rings that read real trees and buildings (the tiles below CARD_LEVELS), plus a margin, are let
    // go so a long ride doesn't keep every region it passed. Saved and dropped on the worker, the only thread that
    // writes regions, so nothing lands in one between its save and its removal; a tile that later asks loads the file.
    private static void evictFar() {
        Path d = dir;
        if (d == null || regions.isEmpty()) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.gameRenderer == null) return;
        net.minecraft.util.math.Vec3d cam = client.gameRenderer.getCamera().getCameraPos();
        int level = LodTiles.CARD_LEVELS - 1;
        int reach = client.options.getClampedViewDistance() * 16 + 64 * ((2 << level) - 1) + LodTiles.tileSize(level);
        int keep = Math.floorDiv(reach, REGION * 16) + EVICT_MARGIN;
        int rx = Math.floorDiv((int) Math.floor(cam.x), REGION * 16), rz = Math.floorDiv((int) Math.floor(cam.z), REGION * 16);
        List<Map.Entry<Long, Region>> far = new ArrayList<>();
        for (Map.Entry<Long, Region> e : regions.entrySet()) {
            long k = e.getKey();
            if (Math.max(Math.abs(ChunkPos.getPackedX(k) - rx), Math.abs(ChunkPos.getPackedZ(k) - rz)) > keep) far.add(Map.entry(k, e.getValue()));
        }
        if (far.isEmpty()) return;
        int gen = generation;
        worker.execute(() -> {
            for (Map.Entry<Long, Region> e : far) {
                if (gen != generation || dir != d) return;
                save(d, e.getKey(), e.getValue());
                if (!e.getValue().dirty) regions.remove(e.getKey(), e.getValue());
            }
        });
    }

    private static void switchWorld(ClientWorld w) {
        saveAsync();
        generation++;
        regions.clear();
        changed.clear();
        queue.clear();
        queued.clear();
        scanned.clear();
        world = w;
        dir = w != null && w != closedWorld.get() && DimensionRegistryME.isInMiddleEarth(w) ? directory(w) : null;
        seed = dir != null;
    }

    // chunks that loaded before the scanner was hooked in (or before this world was attached) never fire CHUNK_LOAD
    // again: queue every loaded chunk around the player once
    private static void seedLoaded(ClientWorld w) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;
        seed = false;
        ChunkPos c = client.player.getChunkPos();
        int r = Math.min(31, client.options.getClampedViewDistance() + 1);   // (2r + 1)^2 stays under MAX_QUEUE
        for (int dz = -r; dz <= r; dz++) {
            for (int dx = -r; dx <= r; dx++) {
                int cx = c.x + dx, cz = c.z + dz;
                long pos = ChunkPos.toLong(cx, cz);
                if (scanned.contains(pos) || queued.contains(pos) || w.getChunkManager().getChunk(cx, cz, ChunkStatus.FULL, false) == null) continue;
                if (queue.size() >= MAX_QUEUE) queued.remove(queue.dequeueLong());
                queued.add(pos);
                queue.enqueue(pos);
            }
        }
    }

    // Fabric may call this on the network thread (channelInactive), so it touches only thread-safe state and hands the
    // save to the worker without waiting; the client thread drops its own queues when it next sees the world change
    private static void close() {
        Path d = dir;
        ClientWorld w = world;
        if (w != null) closedWorld = new WeakReference<>(w);
        generation++;
        dir = null;
        Map<Long, Region> snapshot = new HashMap<>(regions);
        regions.clear();
        changed.clear();
        world = null;
        if (d != null) pendingSave = worker.submit(() -> snapshot.forEach((k, r) -> save(d, k, r)));
    }

    // JVM exit: the worker is a daemon, so wait (at most 5 s) for the last save, or save what is still open
    private static void flushOnExit() {
        Path d = dir;
        Future<?> f = pendingSave;
        if (d != null) {
            Map<Long, Region> snapshot = new HashMap<>(regions);
            f = worker.submit(() -> snapshot.forEach((k, r) -> save(d, k, r)));
        }
        if (f == null) return;
        try {
            f.get(5, TimeUnit.SECONDS);
        } catch (Exception e) {
            LOG.warn("Long view tree cache save at exit failed", e);
        }
    }

    private static Path directory(ClientWorld w) {
        MinecraftClient client = MinecraftClient.getInstance();
        String id;
        if (client.getServer() != null) {
            Path save = client.getServer().getSavePath(WorldSavePath.ROOT).toAbsolutePath().normalize();
            id = "world_" + save.getFileName();
        } else if (client.getCurrentServerEntry() != null) {
            id = "server_" + client.getCurrentServerEntry().address;
        } else {
            return null;
        }
        id = (id + "_" + w.getRegistryKey().getValue().getPath()).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_");
        return FabricLoader.getInstance().getGameDir().resolve("data/me/lod/trees").resolve(id);
    }
}
