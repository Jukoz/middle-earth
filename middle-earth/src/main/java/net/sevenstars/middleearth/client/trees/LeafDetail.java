package net.sevenstars.middleearth.client.trees;

import it.unimi.dsi.fastutil.longs.Long2LongMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.client.settings.MeOptions;


/**
 * Leaf detail by distance. Up close leaves keep the full see-through look with the faces between touching leaves;
 * further out those inner faces go; far out leaves draw solid and hide what lies behind a forest. Each change happens
 * across a band rather than at a line: inside a band every leaf block rolls a fixed per-position number against how far
 * into the band it sits, so the switch thins in block by block. The choice is made when a 16-block section's mesh is
 * built, so sections touching a band are rebuilt (a few per tick, nearest first) each time the camera has moved them
 * REFRESH blocks nearer or further. Only active while the player keeps Cutout Leaves on; with it off vanilla already
 * draws every leaf the far way.
 */
public final class LeafDetail {
    private static final boolean ENABLED = !"false".equals(System.getProperty("middleearth.leafRings"));
    // ring radii (blocks) come from Video Settings (MeOptions, which the FPS governor may lower) each tick; the -D
    // properties, when set, override them for testing
    private static final String NEAR_OVERRIDE = System.getProperty("middleearth.leafNear");
    private static final String FAR_OVERRIDE = System.getProperty("middleearth.leafFar");
    private static volatile double near = 16 * 3, far = 16 * 8;
    private static final double BAND = 16; // half-width of each fade band, in blocks
    private static final double REFRESH = 10; // camera movement (blocks) before a section in a band is redone
    private static final double SECTION_REACH = 14; // centre of a section to its furthest block
    private static final int RETRY_TICKS = 100;
    // rebuild pace comes from the Leaf Detail Speed setting; the -D properties override it
    private static final Integer REBUILDS_OVERRIDE = Integer.getInteger("middleearth.leafRebuildsPerTick");
    private static final Integer QUEUE_OVERRIDE = Integer.getInteger("middleearth.leafQueueRoom");

    private static volatile boolean active;
    private static volatile double cameraX, cameraY, cameraZ;

    // section -> how far it was from the camera when built (blocks * 16, shifted left one), or a pending mark: tick << 1 | 1.
    // Written by the section builders, read on the client thread; every access holds its lock
    private static final Long2LongOpenHashMap BUILT = new Long2LongOpenHashMap();

    static {
        BUILT.defaultReturnValue(-1);
    }
    private static long tick;

    private static final ThreadLocal<Build> BUILD = new ThreadLocal<>();

    private LeafDetail() {
    }

    public static void register() {
        if (!ENABLED) return;
        ClientTickEvents.END_CLIENT_TICK.register(LeafDetail::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clear());
        ClientChunkEvents.CHUNK_UNLOAD.register((world, chunk) -> {
            int cx = chunk.getPos().x, cz = chunk.getPos().z;
            int bottom = world.getBottomSectionCoord(), top = world.getTopSectionCoord();
            synchronized (BUILT) {
                if (BUILT.isEmpty()) return;
                for (int sy = bottom; sy <= top; sy++) BUILT.remove(ChunkSectionPos.asLong(cx, sy, cz));
            }
        });
    }

    private static void clear() {
        synchronized (BUILT) {
            BUILT.clear();
            BUILT.trim();
        }
    }

    /** The section being meshed on this thread, with the camera it is meshed for and the block being drawn. */
    public static final class Build {
        final long section;
        final double distance, x, y, z;
        final double near = LeafDetail.near, far = LeafDetail.far; // one section uses one set of rings throughout
        final BlockPos.Mutable block = new BlockPos.Mutable();
        boolean leaves, atLeaves;

        Build(long section, double distance, double x, double y, double z) {
            this.section = section;
            this.distance = distance;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public BlockPos block() {
            return block;
        }

        public boolean atLeaves() {
            return atLeaves;
        }

        private double distanceTo(BlockPos pos) {
            double dx = pos.getX() + 0.5 - x, dy = pos.getY() + 0.5 - y, dz = pos.getZ() + 0.5 - z;
            return Math.sqrt(dx * dx + dy * dy + dz * dz);
        }
    }

    public static Build current() {
        return BUILD.get();
    }

    /** Starts meshing a section; returns its Build (null when leaf detail is off) so the caller can skip the ThreadLocal per block. */
    public static Build beginSection(ChunkSectionPos pos) {
        if (!active) return null;
        double x = cameraX, y = cameraY, z = cameraZ;
        Build build = new Build(pos.asLong(), sectionDistance(pos.getSectionX(), pos.getSectionY(), pos.getSectionZ(), x, y, z), x, y, z);
        BUILD.set(build);
        return build;
    }

    public static void endSection() {
        Build build = BUILD.get();
        if (build == null) return;
        BUILD.remove();
        synchronized (BUILT) {
            if (build.leaves) BUILT.put(build.section, ((long) (build.distance * 16)) << 1);
            else BUILT.remove(build.section);
        }
    }

    public static void atBlock(Build build, BlockPos pos) {
        if (build != null) build.block.set(pos);
    }

    public static void atState(Build build, BlockState state) {
        if (build != null) build.atLeaves = state.getBlock() instanceof LeavesBlock;
    }

    /** Whether the leaf at pos drops its faces against other leaves. */
    public static boolean hidesInnerFaces(Build build, BlockPos pos) {
        build.leaves = true;
        return roll(pos, 0x9E3779B97F4A7C15L) < fade(build.distanceTo(pos), build.near);
    }

    /** Whether the leaf at pos draws solid (and so hides what is behind it). */
    public static boolean solid(Build build, BlockPos pos) {
        build.leaves = true;
        return roll(pos, 0xC2B2AE3D27D4EB4FL) < fade(build.distanceTo(pos), build.far);
    }

    public static BlockRenderLayer leafLayer(Build build, BlockPos pos) {
        return solid(build, pos) ? BlockRenderLayer.SOLID : BlockRenderLayer.CUTOUT;
    }

    // 0 before the band around edge, 1 past it, a straight ramp across it
    private static double fade(double distance, double edge) {
        return MathHelper.clamp((distance - (edge - BAND)) / (2 * BAND), 0, 1);
    }

    // A fixed number in [0, 1) for a block position, the same every time the section is rebuilt
    private static double roll(BlockPos pos, long salt) {
        long h = pos.asLong() * salt;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 11) * 0x1.0p-53;
    }

    private static double sectionDistance(int sx, int sy, int sz, double x, double y, double z) {
        double dx = sx * 16 + 8 - x, dy = sy * 16 + 8 - y, dz = sz * 16 + 8 - z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    // Whether any block of a section whose centre has been between these distances sits in a band
    private static boolean touchesBand(double from, double to) {
        return touchesBand(from, to, near, far);
    }

    private static boolean touchesBand(double from, double to, double nearEdge, double farEdge) {
        double low = Math.min(from, to) - SECTION_REACH, high = Math.max(from, to) + SECTION_REACH;
        return (high > nearEdge - BAND && low < nearEdge + BAND) || (high > farEdge - BAND && low < farEdge + BAND);
    }

    // Picks up a ring change from the settings; sections that sat in an old band or sit in a new one are re-queued
    // (nearest first, at the usual rate), so a governor step under load never rebuilds everything at once
    private static void readRings() {
        double newNear = 16 * (NEAR_OVERRIDE != null ? Double.parseDouble(NEAR_OVERRIDE) : MeOptions.leafNearChunks());
        double newFar = 16 * (FAR_OVERRIDE != null ? Double.parseDouble(FAR_OVERRIDE) : MeOptions.leafFarChunks());
        newFar = Math.max(newFar, newNear);
        double oldNear = near, oldFar = far;
        if (newNear == oldNear && newFar == oldFar) return;
        near = newNear;
        far = newFar;
        ringsChanged = true;
        long expired = (Math.max(0, tick - RETRY_TICKS) << 1) | 1;
        synchronized (BUILT) {
            for (ObjectIterator<Long2LongMap.Entry> it = BUILT.long2LongEntrySet().fastIterator(); it.hasNext(); ) {
                Long2LongMap.Entry entry = it.next();
                long value = entry.getLongValue();
                if ((value & 1) != 0) continue;
                double built = (value >>> 1) / 16.0;
                if (touchesBand(built, built, oldNear, oldFar) || touchesBand(built, built, newNear, newFar)) entry.setValue(expired);
            }
        }
    }

    private static void tick(MinecraftClient client) {
        tick++;
        boolean cutout = client.options.getCutoutLeaves().getValue();
        if (client.world == null || client.worldRenderer == null || !cutout) {
            active = false;
            clear();
            dueCount = 0;
            scanX = Double.NaN;
            return;
        }
        Vec3d camera = client.gameRenderer.getCamera().getCameraPos();
        cameraX = camera.x;
        cameraY = camera.y;
        cameraZ = camera.z;
        active = true;
        readRings();

        // the whole map is looked over only once the camera has moved SCAN_STEP blocks, the rings have changed, or
        // RESCAN_TICKS have passed (new sections, retries), since a great forest holds tens of thousands of sections.
        // Between scans the due list it left, nearest first, is worked through
        double mx = camera.x - scanX, my = camera.y - scanY, mz = camera.z - scanZ;
        if (ringsChanged || !(mx * mx + my * my + mz * mz < SCAN_STEP * SCAN_STEP) || tick - scanTick >= RESCAN_TICKS) scan(client, camera);
        if (dueNext >= dueCount) return;
        // leaf rebuilds only use the builder's spare room: while it has new land waiting (flying or riding into
        // unbuilt chunks) they hold back so new sections come first
        var builder = client.worldRenderer.getChunkBuilder();
        int perTick = REBUILDS_OVERRIDE != null ? REBUILDS_OVERRIDE : MeOptions.leafRebuildsPerTick();
        int room = QUEUE_OVERRIDE != null ? QUEUE_OVERRIDE : MeOptions.leafQueueRoom();
        int budget = builder == null ? perTick : Math.min(perTick, room - builder.getScheduledTaskCount());
        for (; budget > 0 && dueNext < dueCount; dueNext++) {
            long section = dueSections[(int) dueOrder[dueNext]];
            synchronized (BUILT) {
                // built again or scheduled since the scan: no longer due
                if (BUILT.get(section) != dueValues[(int) dueOrder[dueNext]]) continue;
                BUILT.put(section, (tick << 1) | 1);
            }
            client.worldRenderer.scheduleChunkRender(ChunkSectionPos.unpackX(section), ChunkSectionPos.unpackY(section), ChunkSectionPos.unpackZ(section));
            budget--;
        }
    }

    private static final double SCAN_STEP = 2;
    private static final int RESCAN_TICKS = 40;
    private static double scanX = Double.NaN, scanY, scanZ;
    private static long scanTick;
    private static boolean ringsChanged;
    // the last scan's due sections (with the BUILT value each had), and their order nearest first: distance * 16 in
    // the high bits, the index in the low 32
    private static long[] dueSections = new long[256], dueValues = new long[256], dueOrder = new long[256];
    private static int dueCount, dueNext;

    private static void scan(MinecraftClient client, Vec3d camera) {
        scanX = camera.x;
        scanY = camera.y;
        scanZ = camera.z;
        scanTick = tick;
        ringsChanged = false;
        dueCount = 0;
        dueNext = 0;
        double keep = (client.options.getClampedViewDistance() + 2) * 16 * 1.8;
        double keepSq = keep * keep;
        synchronized (BUILT) {
            scanLocked(camera, keepSq);
        }
        java.util.Arrays.sort(dueOrder, 0, dueCount);
    }

    private static void scanLocked(Vec3d camera, double keepSq) {
        for (ObjectIterator<Long2LongMap.Entry> it = BUILT.long2LongEntrySet().fastIterator(); it.hasNext(); ) {
            Long2LongMap.Entry entry = it.next();
            long section = entry.getLongKey();
            long value = entry.getLongValue();
            double dx = ChunkSectionPos.unpackX(section) * 16 + 8 - camera.x, dy = ChunkSectionPos.unpackY(section) * 16 + 8 - camera.y,
                    dz = ChunkSectionPos.unpackZ(section) * 16 + 8 - camera.z;
            double sq = dx * dx + dy * dy + dz * dz;
            if (sq > keepSq) {
                it.remove();
                continue;
            }
            double distance = Math.sqrt(sq);
            if ((value & 1) != 0) {
                if (tick - (value >>> 1) < RETRY_TICKS) continue;
            } else {
                double built = (value >>> 1) / 16.0;
                if (Math.abs(distance - built) < REFRESH || !touchesBand(built, distance)) continue;
            }
            if (dueCount == dueSections.length) {
                dueSections = java.util.Arrays.copyOf(dueSections, dueCount * 2);
                dueValues = java.util.Arrays.copyOf(dueValues, dueCount * 2);
                dueOrder = java.util.Arrays.copyOf(dueOrder, dueCount * 2);
            }
            dueSections[dueCount] = section;
            dueValues[dueCount] = value;
            dueOrder[dueCount] = (long) (distance * 16) << 32 | dueCount;
            dueCount++;
        }
    }
}
