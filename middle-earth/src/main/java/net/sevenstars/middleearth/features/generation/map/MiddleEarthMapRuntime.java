package net.sevenstars.middleearth.features.generation.map;

import net.minecraft.server.network.ServerPlayerEntity;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.utils.resources.FileUtils;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedBiomePool;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedCustomBiome;
import net.sevenstars.middleearth.features.generation.chunkgen.map.ImageUtils;
import org.joml.Vector2i;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public class MiddleEarthMapRuntime {
    private static volatile MiddleEarthMapRuntime instance;

    // filled from the world generation threads
    private final Map<Vector2i, MiddleEarthMapRegion> regions = new ConcurrentHashMap<>();
    // the edge image kept as each pixel's channel sum, capped where the edge value has already fallen to 0
    private byte[] edgeSums;
    private int edgeWidth, edgeHeight;
    private static final int EDGE_SUM_CAP = 64;
    private static final float[] EDGE_VALUES = new float[EDGE_SUM_CAP + 1];
    static {
        for (int sum = 0; sum <= EDGE_SUM_CAP; sum++) {
            float average = (float) sum / 3;
            if (average > 0.01f) average *= 12;
            EDGE_VALUES[sum] = Math.max(0, 1 - (average / 255));
        }
    }
    private float[] depths; // blocks, one per pixel of the depth map
    private int depthSize;
    private final MiddleEarthMapUtils middleEarthMapUtils;

    private volatile int latestValidationTick;
    private final AtomicBoolean purging = new AtomicBoolean();

    public static MiddleEarthMapRuntime getInstance() {
        MiddleEarthMapRuntime runtime = instance;
        if (runtime == null) {
            // the map's files may still be unpacking or baking on the client's first launch
            MapPreparation.awaitReady();
            synchronized (MiddleEarthMapRuntime.class) {
                runtime = instance;
                if (runtime == null) instance = runtime = new MiddleEarthMapRuntime();
            }
        }
        return runtime;
    }

    private MiddleEarthMapRuntime() {
        BufferedImage edgeImage = MiddleEarthMapGeneration.takeEdgeHeightImage();
        if(edgeImage == null) {
            String path = MiddleEarthMapConfigs.BASE_HEIGHT_PATH + MiddleEarthMapConfigs.BASE_EDGE_IMAGE_NAME;
            edgeImage = FileUtils.getInstance().getRunImage(path);
        }
        if(edgeImage != null) {
            edgeWidth = edgeImage.getWidth();
            edgeHeight = edgeImage.getHeight();
            edgeSums = new byte[edgeWidth * edgeHeight];
            int[] row = new int[edgeWidth];
            for(int z = 0; z < edgeHeight; z++) {
                edgeImage.getRGB(0, z, edgeWidth, 1, row, 0, edgeWidth);
                for(int x = 0; x < edgeWidth; x++) {
                    int rgb = row[x];
                    int sum = ((rgb >> 16) & 0xFF) + ((rgb >> 8) & 0xFF) + (rgb & 0xFF);
                    edgeSums[z * edgeWidth + x] = (byte) Math.min(EDGE_SUM_CAP, sum);
                }
            }
        }
        middleEarthMapUtils = MiddleEarthMapUtils.getInstance();
        BufferedImage depthImage = FileUtils.getInstance().getRunImage(MiddleEarthMapConfigs.BASE_HEIGHT_PATH + MiddleEarthMapConfigs.BASE_DEPTH_IMAGE_NAME);
        if(depthImage != null) {
            depthSize = depthImage.getWidth();
            depths = new float[depthSize * depthImage.getHeight()];
            for(int z = 0; z < depthImage.getHeight(); z++) {
                for(int x = 0; x < depthSize; x++) depths[z * depthSize + x] = (depthImage.getRGB(x, z) & 0xFF) / 255f * ImageUtils.MAX_DEPTH;
            }
        }
    }

    // blocks the world bottom lies below y -64, bilinear between depth map pixels, 0 outside the map
    public float getDepth(int posX, int posZ) {
        if(depths == null || !middleEarthMapUtils.isWorldCoordinateInBorder(posX, posZ)) return 0;
        float scale = middleEarthMapUtils.ratioX * MiddleEarthMapConfigs.DEPTH_STEP;
        float x = posX / scale - 0.5f;
        float z = posZ / scale - 0.5f;
        int x0 = (int) Math.floor(x);
        int z0 = (int) Math.floor(z);
        float fx = x - x0;
        float fz = z - z0;
        float top = depthAt(x0, z0) * (1 - fx) + depthAt(x0 + 1, z0) * fx;
        float bottom = depthAt(x0, z0 + 1) * (1 - fx) + depthAt(x0 + 1, z0 + 1) * fx;
        return top * (1 - fz) + bottom * fz;
    }

    private float depthAt(int x, int z) {
        int rows = depths.length / depthSize;
        return depths[Math.max(0, Math.min(rows - 1, z)) * depthSize + Math.max(0, Math.min(depthSize - 1, x))];
    }

    public MapBasedCustomBiome getBiome(int posX, int posZ) {
        if(!middleEarthMapUtils.isWorldCoordinateInBorder(posX, posZ)) return MapBasedBiomePool.defaultBiome;

        MiddleEarthMapRegion region = regionAt(posX, posZ);
        if(region == null) return MapBasedBiomePool.defaultBiome;

        return region.getBiome(imageCoordinate(posX), imageCoordinate(posZ));
    }

    private static final int OUT_OF_BORDER_RGB = new Color(35, 48, 55).getRGB();

    public int getHeightRgb(int posX, int posZ) {
        if(!middleEarthMapUtils.isWorldCoordinateInBorder(posX, posZ)){
            return OUT_OF_BORDER_RGB;
        }

        MiddleEarthMapRegion region = regionAt(posX, posZ);
        if(region == null) return OUT_OF_BORDER_RGB;

        return region.getHeightRgb(imageCoordinate(posX), imageCoordinate(posZ));
    }

    public float getEdge(int posX, int posZ) {
        posX /= middleEarthMapUtils.ratioX;
        posZ /= middleEarthMapUtils.ratioZ;
        if(!middleEarthMapUtils.isWorldCoordinateInBorder(posX, posZ)) return -0.67f;

        if(edgeSums == null) return 1.001f;
        if(posX < 0 || posZ < 0 || posX >= edgeWidth || posZ >= edgeHeight) throw new ArrayIndexOutOfBoundsException("Coordinate out of bounds!");

        return EDGE_VALUES[edgeSums[posZ * edgeWidth + posX]];
    }

    private static int imageCoordinate(int pos){
        return (int)((float)pos / MiddleEarthMapConfigs.PIXEL_WEIGHT % MiddleEarthMapConfigs.REGION_SIZE);
    }

    // last region a thread used, so a repeat lookup allocates no key. Dropped when a purge removed regions.
    private static final class LastRegion {
        int x = Integer.MIN_VALUE;
        int z;
        int epoch;
        // weak: an idle thread must not keep an evicted region's images alive
        java.lang.ref.WeakReference<MiddleEarthMapRegion> region;
        int hits;
        long windowStart;
        int built;
    }

    // resident regions, least recently used out first: a quarter of the heap at ~64 MB a region (what one costs when its
    // images stay decoded on the heap; a mapped region costs almost nothing), 16 to 256. 12 GB of heap keeps 48
    private static final int MAX_REGIONS = (int) Math.max(16, Math.min(256, Runtime.getRuntime().maxMemory() / 4 / (64L << 20)));
    // regions whose disk cache failed decode onto the heap: at most 4 (~256 MB), fewer on a small heap; losing one
    // only costs a re-decode, while the 16 the floor above allows would be ~1 GB
    private static final int HEAP_REGIONS = (int) Math.max(2, Math.min(4, Runtime.getRuntime().maxMemory() / 6 / (64L << 20)));
    private static volatile boolean heapWarned;
    // a thread loading this many regions within SCAN_WINDOW ms is walking the map: map-wide readers belong on MapSampler
    private static final int SCAN_LIMIT = 24;
    private static final long SCAN_WINDOW = 5000;
    private static final boolean STRICT_SCANS = Boolean.getBoolean("middleearth.strictMapScans");
    private static final org.slf4j.Logger SCAN_LOG = org.slf4j.LoggerFactory.getLogger("middle-earth/map");
    private static volatile boolean scanWarned;
    private final Object evictLock = new Object();

    private static final int SIDE = MiddleEarthMapConfigs.FULL_MAP_SIZE / (MiddleEarthMapConfigs.REGION_SIZE * MiddleEarthMapConfigs.PIXEL_WEIGHT);
    private final java.util.concurrent.atomic.AtomicReferenceArray<MiddleEarthMapRegion> slots = new java.util.concurrent.atomic.AtomicReferenceArray<>(SIDE * SIDE);

    private static int slot(int rx, int rz) {
        return rx >= 0 && rz >= 0 && rx < SIDE && rz < SIDE ? rx * SIDE + rz : -1;
    }

    private void clearSlot(Vector2i key, MiddleEarthMapRegion region) {
        int s = slot(key.x, key.y);
        if (s >= 0) slots.compareAndSet(s, region, null);
    }

    private static final ThreadLocal<LastRegion> LAST_REGION = ThreadLocal.withInitial(LastRegion::new);
    private final java.util.concurrent.atomic.AtomicInteger purgeEpoch = new java.util.concurrent.atomic.AtomicInteger();

    private MiddleEarthMapRegion regionAt(int posX, int posZ) {
        // truncating division twice, as getRegionByWorldCoordinate
        int regionX = posX / MiddleEarthMapConfigs.PIXEL_WEIGHT / MiddleEarthMapConfigs.REGION_SIZE;
        int regionZ = posZ / MiddleEarthMapConfigs.PIXEL_WEIGHT / MiddleEarthMapConfigs.REGION_SIZE;
        purgeRegions();
        // the map is a small grid of regions: a plain slot per region beats a per-thread lookup on every height sample
        int slot = slot(regionX, regionZ);
        if (slot >= 0) {
            MiddleEarthMapRegion fast = slots.get(slot);
            if (fast != null) {
                if ((++fast.hits & 1023) == 0) fast.lastUse = System.nanoTime();
                return fast;
            }
        }
        LastRegion last = LAST_REGION.get();
        int epoch = purgeEpoch.get();
        MiddleEarthMapRegion cached = last.region == null ? null : last.region.get();
        if (cached != null && last.x == regionX && last.z == regionZ && last.epoch == epoch) {
            // the use stamp is refreshed sparsely: a shared field written on every lookup would make threads fight over it
            if ((++last.hits & 1023) == 0) cached.lastUse = System.nanoTime();
            return cached;
        }
        MiddleEarthMapRegion region = regions.computeIfAbsent(new Vector2i(regionX, regionZ), key -> {
            noteLoad(last);
            return new MiddleEarthMapRegion(key);
        });
        region.lastUse = System.nanoTime();
        if (regions.size() > MAX_REGIONS || (!region.mapped() && heapRegions() > HEAP_REGIONS)) evict(region);
        if (slot >= 0) {
            slots.set(slot, region);
            // evicted meanwhile: don't keep it reachable from the slot
            if (regions.get(new Vector2i(regionX, regionZ)) != region) slots.compareAndSet(slot, region, null);
        }
        last.x = regionX;
        last.z = regionZ;
        last.epoch = epoch;
        last.region = new java.lang.ref.WeakReference<>(region);
        return region;
    }

    private int heapRegions() {
        int n = 0;
        for (MiddleEarthMapRegion r : regions.values()) if (!r.mapped()) n++;
        return n;
    }

    private void evict(MiddleEarthMapRegion keep) {
        synchronized (evictLock) {
            while (true) {
                boolean overall = regions.size() > MAX_REGIONS;
                boolean heap = heapRegions() > HEAP_REGIONS;
                if (!overall && !heap) return;
                if (heap && !heapWarned) {
                    heapWarned = true;
                    SCAN_LOG.warn("Map regions can't be cached to disk; keeping at most {} on the heap (~64 MB each), so far travel reloads them", HEAP_REGIONS);
                }
                Map.Entry<Vector2i, MiddleEarthMapRegion> oldest = null;
                for (Map.Entry<Vector2i, MiddleEarthMapRegion> e : regions.entrySet()) {
                    if (e.getValue() == keep) continue;
                    // over the heap budget only a heap region frees anything
                    if (heap && !overall && e.getValue().mapped()) continue;
                    if (oldest == null || e.getValue().lastUse < oldest.getValue().lastUse) oldest = e;
                }
                if (oldest == null) return;
                regions.remove(oldest.getKey(), oldest.getValue());
                clearSlot(oldest.getKey(), oldest.getValue());
                purgeEpoch.incrementAndGet();
            }
        }
    }

    private static void noteLoad(LastRegion last) {
        long now = System.currentTimeMillis();
        if (now - last.windowStart > SCAN_WINDOW) {
            last.windowStart = now;
            last.built = 0;
        }
        if (++last.built != SCAN_LIMIT) return;
        IllegalStateException scan = new IllegalStateException(("Map-wide scan: thread %s loaded %d map regions in %d s (each ~64 MB of heap). "
                + "Read map-wide through MapSampler instead.").formatted(Thread.currentThread().getName(), SCAN_LIMIT, SCAN_WINDOW / 1000));
        if (STRICT_SCANS) throw scan;
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isDevelopmentEnvironment()) SCAN_LOG.error("{}", scan.getMessage(), scan);
        else if (!scanWarned) {
            scanWarned = true;
            SCAN_LOG.warn("{}", scan.getMessage(), scan);
        }
    }

    private void purgeRegions() {
        // a read-only tick check first: a shared counter written on every lookup by every generation thread
        // was the hottest line of world generation, the threads fighting over its cache line
        int serverTick = middleEarthMapUtils.getTick();
        if(serverTick - latestValidationTick < MiddleEarthMapConfigs.BIOME_VALIDATION_TICK_DELAY) return;
        // only one generation thread purges
        if(!purging.compareAndSet(false, true)) return;

        try{
            latestValidationTick = serverTick;

            List<Vector2i> toPurge = new ArrayList<>();
            List<Vector2i> playerCoordinates = new ArrayList<>();
            // the player list belongs to the server thread, copy first
            for(ServerPlayerEntity player : new ArrayList<>(middleEarthMapUtils.getPlayers())){
                if(player == null) continue;
                playerCoordinates.add(new Vector2i(player.getBlockX(), player.getBlockZ()));
            }

            regions.forEach((key, value) -> {
                boolean hasPlayerInRange = false;
                for(Vector2i coordinate : playerCoordinates){
                    if(value.isInRange(coordinate)){
                        hasPlayerInRange = true;
                        break;
                    }
                }
                if(!hasPlayerInRange && !value.mapped())
                    toPurge.add(key);
            });

            for (Vector2i region : toPurge){
                MiddleEarthMapRegion removed = regions.remove(region);
                if (removed != null) clearSlot(region, removed);
            }
            if (!toPurge.isEmpty()) purgeEpoch.incrementAndGet();
        } catch(Exception exception){
            MiddleEarth.LOGGER.logError("%s : %s".formatted(toString(), exception.getMessage()));
        } finally {
            purging.set(false);
        }
    }
}
