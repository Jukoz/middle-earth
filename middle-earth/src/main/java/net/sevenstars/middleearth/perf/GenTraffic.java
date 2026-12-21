package net.sevenstars.middleearth.perf;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ChunkTicketType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ChunkPos;
import net.sevenstars.middleearth.MiddleEarth;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryPoolMXBean;
import java.lang.management.MemoryType;
import java.lang.management.MemoryUsage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

/**
 * Air traffic control for parallel world generation in the Middle-earth dimension.
 * <ul>
 * <li>Claims: a step claims every chunk it may write (features: the 3x3 around it) and starts only when none of them is
 * claimed, so no two steps ever write the same chunk at once.</li>
 * <li>Priority: waiting steps start nearest-player first, later steps before earlier ones (finishing a chunk beats
 * starting one), and every 2 s of waiting counts as one chunk closer, so nothing waits forever.</li>
 * <li>Lanes: how many steps run at once follows the server every half second. Lanes open while work waits and ticks
 * are on time; they close when ticks run late or chunk saves pile up, handing those cores to the chunk savers.</li>
 * <li>Shares: while other kinds wait, no one kind of step may hold more than 3/4 of the lanes, so the costliest kind
 * (features) can't starve the cheap steps that feed it.</li>
 * <li>Lookahead: for players on the move, chunks just past view distance along their heading are requested early, but
 * only while the heap has room: every lookahead chunk stays loaded for a few seconds.</li>
 * </ul>
 * A full old generation after GC (over 90%) halves the lanes as a last guard; over 75% also makes unloading catch up
 * sooner (see ServerChunkLoadingManagerMixin). -Dmiddleearth.genStats=true logs every 10 s.
 */
public final class GenTraffic {
    public static ChunkTicketType LOOKAHEAD;
    /** Held 20 s: where a player is about to arrive (respawn point at death, fast-travel destination at departure). */
    public static ChunkTicketType ARRIVAL;

    public static void init() {
        LOOKAHEAD = Registry.register(Registries.TICKET_TYPE, Identifier.of(MiddleEarth.MOD_ID, "lookahead"),
                new ChunkTicketType(60L, ChunkTicketType.FOR_LOADING));
        ARRIVAL = Registry.register(Registries.TICKET_TYPE, Identifier.of(MiddleEarth.MOD_ID, "arrival"),
                new ChunkTicketType(400L, ChunkTicketType.FOR_LOADING));
    }

    /** Starts loading the land around pos now, ahead of a player who will arrive there in a few seconds. Main thread. */
    public static void preloadArrival(ServerWorld world, net.minecraft.util.math.BlockPos pos) {
        world.getChunkManager().addTicket(ARRIVAL, new ChunkPos(pos), 2);
    }

    // past 16 more lanes only add lock and memory pressure: the region files, the light engine and the main thread's
    // chunk hand-off don't scale with them
    private static final int CORES = Math.min(16, Runtime.getRuntime().availableProcessors());
    private static final int MAX_LANES = Math.max(2, CORES);
    private static final int MIN_LANES = Math.max(1, CORES / 4);
    private static final double LATE_TICK_MS = 45.0;
    private static final boolean STATS = Boolean.getBoolean("middleearth.genStats");
    private static final boolean LOOKAHEAD_ON = PerfSettings.flag("lookahead", true);
    // G1/Parallel "Old Gen", generational ZGC "Old Generation", Serial "Tenured Gen"; non-generational ZGC and
    // Shenandoah have no old pool, and are read as the whole heap after GC instead
    private static final MemoryPoolMXBean OLD_GEN = ManagementFactory.getMemoryPoolMXBeans().stream()
            .filter(pool -> pool.getType() == MemoryType.HEAP && pool.isCollectionUsageThresholdSupported()
                    && (pool.getName().contains("Old") || pool.getName().contains("Tenured")))
            .findFirst().orElse(null);

    private record Job(int kind, int x, int z, int radius, long key, long seq,
                       Supplier<? extends CompletableFuture<?>> work, CompletableFuture<Object> result) {
    }

    private static final Comparator<Job> ORDER = Comparator.comparingLong(Job::key).thenComparingLong(Job::seq);

    private final Executor executor;
    private final LongOpenHashSet claimed = new LongOpenHashSet();
    private final TreeSet<Job> waiting = new TreeSet<>(ORDER);
    private final int[] waitingByKind = new int[64];
    private final int[] runningByKind = new int[64];
    private final long[] costNanos = new long[64];
    private final long[] doneByKind = new long[64];
    private int running;
    private long seq;
    private volatile int lanes = Math.max(MIN_LANES, CORES / 2);
    private volatile long[] players = new long[0];
    private static volatile boolean memoryTight;

    public static boolean memoryTight() {
        return memoryTight;
    }

    private int ticks;
    private final Map<UUID, double[]> motion = new HashMap<>(); // last chunk x, z, smoothed dx, dz per half second
    private int lookaheadTickets;

    public GenTraffic(Executor executor) {
        this.executor = executor;
    }

    /** Runs work on the pool once its claim is free and a lane opens; the returned future completes with work's result. */
    @SuppressWarnings("unchecked")
    public <T> CompletableFuture<T> submit(int kind, int x, int z, int radius, Supplier<CompletableFuture<T>> work) {
        CompletableFuture<Object> result = new CompletableFuture<>();
        long key = (nearestPlayer(x, z) - 2L * kind) * 1000L + System.currentTimeMillis() / 2;
        synchronized (this) {
            waiting.add(new Job(kind, x, z, radius, key, seq++, work, result));
            waitingByKind[kind]++;
        }
        dispatch();
        return (CompletableFuture<T>) result;
    }

    private void dispatch() {
        List<Job> start = null;
        synchronized (this) {
            if (running >= lanes || waiting.isEmpty()) return;
            int share = Math.max(1, lanes * 3 / 4);
            List<Job> blocked = new ArrayList<>();
            int scanned = 0;
            for (Iterator<Job> it = waiting.iterator(); it.hasNext() && running < lanes && scanned++ < 256; ) {
                Job job = it.next();
                if (runningByKind[job.kind] >= share && waiting.size() > waitingByKind[job.kind]) continue;
                // a job may not take chunks that an earlier, blocked job is waiting for
                if (overlapsAny(job, blocked) || !tryClaim(job)) {
                    if (job.radius > 0) blocked.add(job);
                    continue;
                }
                it.remove();
                waitingByKind[job.kind]--;
                runningByKind[job.kind]++;
                running++;
                if (start == null) start = new ArrayList<>();
                start.add(job);
            }
        }
        if (start != null) for (Job job : start) executor.execute(() -> run(job));
    }

    private void run(Job job) {
        long start = System.nanoTime();
        CompletableFuture<?> pending;
        try {
            pending = job.work.get();
        } catch (Throwable t) {
            finish(job, start);
            job.result.completeExceptionally(t);
            return;
        }
        pending.whenComplete((value, failure) -> {
            finish(job, start);
            if (failure != null) job.result.completeExceptionally(failure);
            else job.result.complete(value);
        });
    }

    private void finish(Job job, long start) {
        long took = System.nanoTime() - start;
        synchronized (this) {
            for (int dx = -job.radius; dx <= job.radius; dx++)
                for (int dz = -job.radius; dz <= job.radius; dz++)
                    claimed.remove(ChunkPos.toLong(job.x + dx, job.z + dz));
            running--;
            runningByKind[job.kind]--;
            doneByKind[job.kind]++;
            costNanos[job.kind] += (took - costNanos[job.kind]) / 16;
        }
        dispatch();
    }

    /** Main thread, once per world tick. */
    public void tick(ServerWorld world, int savesInFlight, int saveLimit) {
        if (++ticks % 10 != 0) return;
        List<ServerPlayerEntity> list = world.getPlayers();
        long[] snapshot = new long[list.size()];
        for (int i = 0; i < snapshot.length; i++) snapshot[i] = list.get(i).getChunkPos().toLong();
        players = snapshot;

        int waitingNow;
        synchronized (this) {
            waitingNow = waiting.size();
        }
        double tickMs = world.getServer().getAverageNanosPerTick() / 1_000_000.0;
        boolean late = tickMs > LATE_TICK_MS;
        boolean savesBehind = savesInFlight > saveLimit * 3 / 4;
        double old = oldGenAfterGc();
        memoryTight = old > 0.75;
        int l = lanes;
        if (old > 0.90) l = Math.max(1, l / 2);
        else if (late || savesBehind) l = Math.max(MIN_LANES, l - 2);
        else if (waitingNow > l) l = Math.min(MAX_LANES, l + 1);
        lanes = l;

        boolean calm = !late && !savesBehind && old < 0.60 && waitingNow < l * 8;
        if (LOOKAHEAD_ON) lookahead(world, list, calm);
        dispatch();

        if (STATS && ticks % 200 == 0) {
            StringBuilder kinds = new StringBuilder();
            synchronized (this) {
                for (int k = 0; k < costNanos.length; k++)
                    if (doneByKind[k] > 0) kinds.append(" s").append(k).append('=').append(doneByKind[k]).append('/')
                            .append(costNanos[k] / 1000).append("us");
                java.util.Arrays.fill(doneByKind, 0);
            }
            MiddleEarth.LOGGER.logInfoMsg("[genStats] lanes " + l + ", running " + running + ", waiting " + waitingNow + ", tick "
                    + Math.round(tickMs) + " ms, saves " + savesInFlight + ", old gen " + Math.round(old * 100) + "%, lookahead "
                    + lookaheadTickets + ", done/cost" + kinds);
            lookaheadTickets = 0;
        }
    }

    private void lookahead(ServerWorld world, List<ServerPlayerEntity> list, boolean calm) {
        int reach = world.getServer().getPlayerManager().getViewDistance() + 2;
        Map<UUID, double[]> seen = new HashMap<>();
        for (ServerPlayerEntity player : list) {
            ChunkPos pos = player.getChunkPos();
            double[] m = motion.get(player.getUuid());
            if (m == null) m = new double[]{pos.x, pos.z, 0, 0};
            m[2] += ((pos.x - m[0]) - m[2]) / 4;
            m[3] += ((pos.z - m[1]) - m[3]) / 4;
            m[0] = pos.x;
            m[1] = pos.z;
            seen.put(player.getUuid(), m);
            double speed = Math.sqrt(m[2] * m[2] + m[3] * m[3]);
            if (!calm || speed < 0.08) continue;
            int tx = pos.x + (int) Math.round(m[2] / speed * reach);
            int tz = pos.z + (int) Math.round(m[3] / speed * reach);
            world.getChunkManager().addTicket(LOOKAHEAD, new ChunkPos(tx, tz), 0);
            lookaheadTickets++;
        }
        motion.keySet().retainAll(seen.keySet());
        motion.putAll(seen);
    }

    private long nearestPlayer(int x, int z) {
        long best = 64;
        for (long p : players) best = Math.min(best, Math.max(Math.abs(ChunkPos.getPackedX(p) - x), Math.abs(ChunkPos.getPackedZ(p) - z)));
        return best;
    }

    private static double oldGenAfterGc() {
        Runtime rt = Runtime.getRuntime();
        MemoryUsage usage = OLD_GEN != null ? OLD_GEN.getCollectionUsage() : null;
        if (usage != null) return (double) usage.getUsed() / (usage.getMax() > 0 ? usage.getMax() : rt.maxMemory());
        // no old pool: every heap pool's size after its last collection, against the whole heap
        long afterGc = 0;
        boolean any = false;
        for (MemoryPoolMXBean pool : ManagementFactory.getMemoryPoolMXBeans()) {
            if (pool.getType() != MemoryType.HEAP) continue;
            MemoryUsage u = pool.getCollectionUsage();
            if (u == null) continue;
            afterGc += u.getUsed();
            any = true;
        }
        if (any && afterGc > 0) return (double) afterGc / rt.maxMemory();
        return (double) (rt.totalMemory() - rt.freeMemory()) / rt.maxMemory();
    }

    private boolean tryClaim(Job job) {
        for (int dx = -job.radius; dx <= job.radius; dx++)
            for (int dz = -job.radius; dz <= job.radius; dz++)
                if (claimed.contains(ChunkPos.toLong(job.x + dx, job.z + dz))) return false;
        for (int dx = -job.radius; dx <= job.radius; dx++)
            for (int dz = -job.radius; dz <= job.radius; dz++)
                claimed.add(ChunkPos.toLong(job.x + dx, job.z + dz));
        return true;
    }

    private static boolean overlapsAny(Job job, List<Job> others) {
        for (Job other : others) {
            int reach = job.radius + other.radius;
            if (Math.abs(job.x - other.x) <= reach && Math.abs(job.z - other.z) <= reach) return true;
        }
        return false;
    }
}
