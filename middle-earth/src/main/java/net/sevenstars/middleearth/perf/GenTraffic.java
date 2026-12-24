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
                       Supplier<? extends CompletableFuture<?>> work, CompletableFuture<Object> result, int[] cls) {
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

    // every live instance (one per Middle-earth world), read by the core budget
    private static final java.util.Set<GenTraffic> ALL = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    private volatile int lastSaves, lastSaveLimit;

    // Distance classes for the core budget: near (a player is waiting on it, including the ring its neighbours need),
    // ahead (lookahead and the edge just past it) and far (pre-generation and anything else nobody is near).
    public static final int NEAR = 0, AHEAD = 1, FAR = 2;
    private static final java.util.concurrent.atomic.AtomicIntegerArray CLASS_RUNNING = new java.util.concurrent.atomic.AtomicIntegerArray(3);
    // permits per class from the core budget, or null while it only watches (then lanes tune themselves as before)
    private static volatile int[] permits;
    private volatile int viewDistance = 12;
    private volatile int[] waitingByClass = new int[3];

    /** From the core budget: how many steps of each distance class may run at once; null hands control back. */
    public static void permits(int[] byClass) {
        permits = byClass;
    }

    private int classOf(Job job) {
        return classFor(nearestPlayer(job.x, job.z), viewDistance, job.kind);
    }

    // how far out from a finished chunk each step must be done, by target status index, from the game's own
    // generation dependencies (structure starts reach furthest: references read every start within 8 chunks)
    private static volatile int[] reach;

    private static int reach(int kind) {
        int[] r = reach;
        if (r == null) {
            java.util.List<net.minecraft.world.chunk.ChunkStatus> all = net.minecraft.world.chunk.ChunkStatus.createOrderedList();
            net.minecraft.world.chunk.ChunkGenerationStep full = net.minecraft.world.chunk.ChunkGenerationSteps.GENERATION
                    .get(net.minecraft.world.chunk.ChunkStatus.FULL);
            r = new int[all.size()];
            for (net.minecraft.world.chunk.ChunkStatus s : all) r[s.getIndex()] = Math.max(0, full.getAdditionalLevel(s));
            reach = r;
        }
        int widest = 0;
        for (int v : r) widest = Math.max(widest, v);
        return kind >= 0 && kind < r.length ? r[kind] : widest;
    }

    /**
     * A step's distance class from its chunk's distance to the nearest player (in chunks), the view distance and the
     * step's target status index. Near reaches as far as that step is needed for every chunk in view to finish (the
     * game's dependency reach for the status, plus one chunk for the loaded edge), so the edge of view never waits on
     * a squeezed class; ahead is the next 9 chunks out, where lookahead asks; far is anything beyond.
     */
    public static int classFor(long distance, int view, int kind) {
        int near = view + 1 + reach(kind);
        return distance <= near ? NEAR : distance <= near + 9 ? AHEAD : FAR;
    }

    public GenTraffic(Executor executor) {
        this.executor = executor;
        synchronized (ALL) {
            ALL.add(this);
        }
    }

    /**
     * Summed over every world: steps running, steps waiting, lanes open, saves in flight, save limit; then steps running
     * by distance class (near, ahead, far) and steps waiting by distance class.
     */
    public static int[] totals() {
        int[] t = new int[11];
        synchronized (ALL) {
            for (GenTraffic g : ALL) {
                synchronized (g) {
                    t[0] += g.running;
                    t[1] += g.waiting.size();
                }
                t[2] += g.lanes;
                t[3] += g.lastSaves;
                t[4] = Math.max(t[4], g.lastSaveLimit);
                int[] w = g.waitingByClass;
                for (int c = 0; c < 3; c++) t[8 + c] += w[c];
            }
        }
        for (int c = 0; c < 3; c++) t[5 + c] = CLASS_RUNNING.get(c);
        return t;
    }

    public static int maxLanes() {
        return MAX_LANES;
    }

    /** Runs work on the pool once its claim is free and a lane opens; the returned future completes with work's result. */
    @SuppressWarnings("unchecked")
    public <T> CompletableFuture<T> submit(int kind, int x, int z, int radius, Supplier<CompletableFuture<T>> work) {
        CompletableFuture<Object> result = new CompletableFuture<>();
        long key = (nearestPlayer(x, z) - 2L * kind) * 1000L + System.currentTimeMillis() / 2;
        synchronized (this) {
            waiting.add(new Job(kind, x, z, radius, key, seq++, work, result, new int[]{-1}));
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
                int[] p = permits;
                int cls = classOf(job);
                if (p != null && CLASS_RUNNING.get(cls) >= p[cls]) continue;
                // a job may not take chunks that an earlier, blocked job is waiting for
                if (overlapsAny(job, blocked) || !tryClaim(job)) {
                    if (job.radius > 0) blocked.add(job);
                    continue;
                }
                it.remove();
                waitingByKind[job.kind]--;
                runningByKind[job.kind]++;
                running++;
                job.cls[0] = cls;
                CLASS_RUNNING.incrementAndGet(cls);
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
            if (job.cls[0] >= 0) CLASS_RUNNING.decrementAndGet(job.cls[0]);
            doneByKind[job.kind]++;
            costNanos[job.kind] += (took - costNanos[job.kind]) / 16;
        }
        dispatch();
    }

    /** Main thread, once per world tick. */
    public void tick(ServerWorld world, int savesInFlight, int saveLimit) {
        if (++ticks % 10 != 0) return;
        lastSaves = savesInFlight;
        lastSaveLimit = saveLimit;
        List<ServerPlayerEntity> list = world.getPlayers();
        long[] snapshot = new long[list.size()];
        for (int i = 0; i < snapshot.length; i++) snapshot[i] = list.get(i).getChunkPos().toLong();
        players = snapshot;

        viewDistance = world.getServer().getPlayerManager().getViewDistance();
        int waitingNow;
        int[] byClass = new int[3];
        int counted = 0;
        synchronized (this) {
            waitingNow = waiting.size();
            // demand by distance class for the core budget; past 4096 jobs the rest are taken to split the same way
            for (Job job : waiting) {
                if (counted++ >= 4096) break;
                byClass[classOf(job)]++;
            }
        }
        if (waitingNow > 4096) for (int c = 0; c < 3; c++) byClass[c] = (int) ((long) byClass[c] * waitingNow / 4096);
        waitingByClass = byClass;
        double tickMs = world.getServer().getAverageNanosPerTick() / 1_000_000.0;
        boolean late = tickMs > LATE_TICK_MS;
        boolean savesBehind = savesInFlight > saveLimit * 3 / 4;
        double old = oldGenAfterGc();
        memoryTight = old > 0.75;
        int[] p = permits;
        int l = lanes;
        // under the core budget the lanes are its permits (late ticks and the save backlog are its inputs); otherwise
        // they tune themselves from those signals as before. A nearly full heap halves them either way.
        if (p != null) l = Math.max(1, p[NEAR] + p[AHEAD] + p[FAR]);
        if (old > 0.90) l = Math.max(1, l / 2);
        else if (p == null && (late || savesBehind)) l = Math.max(MIN_LANES, l - 2);
        else if (p == null && waitingNow > l) l = Math.min(MAX_LANES, l + 1);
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
