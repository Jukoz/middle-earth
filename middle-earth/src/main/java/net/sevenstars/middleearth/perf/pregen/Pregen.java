package net.sevenstars.middleearth.perf.pregen;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ChunkTicketType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.ChunkPos;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;
import net.sevenstars.middleearth.perf.GenTraffic;
import net.sevenstars.middleearth.perf.PerfSettings;
import net.sevenstars.middleearth.perf.coldsave.ColdSaveCompat;
import net.sevenstars.middleearth.perf.coldsave.ColdSaves;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Locale;

/**
 * Pre-generation for dedicated servers: builds the terrain of the zones players go to (see PregenZones) ahead of time,
 * in the background, so they arrive on finished chunks instead of waiting for new terrain.
 *  - Chunks are visited in a fixed order (PregenWalk); one already on disk (in its region file or a cold pack) or
 *    already loaded is skipped.
 *  - Each chunk is asked for through the normal generation path with a ticket of its own, which is dropped as soon as
 *    the chunk is finished, so the game saves and unloads it as usual.
 *  - It only uses spare capacity: no new chunks while more players are online than pregenMaxPlayers, while ticks
 *    average over pregenMaxTickMs, while memory is tight, or while finished chunks wait to be saved. With nobody
 *    online it runs at full speed (pregenFullSpeedWhenEmpty).
 *  - Its tickets reset the empty-server pause timer, so the server stays awake while it works and may pause again
 *    once it is done or paused.
 *  - Progress is saved in the world folder (data/middle-earth_pregen.json), so a restart resumes where it stopped.
 */
public final class Pregen {
    private static final int MAX_PLAYERS = PerfSettings.number("pregenMaxPlayers", 20);
    private static final int MAX_TICK_MS = PerfSettings.number("pregenMaxTickMs", 40);
    private static final boolean FULL_SPEED_EMPTY = PerfSettings.flag("pregenFullSpeedWhenEmpty", true);
    private static final int CORES = Math.max(1, Runtime.getRuntime().availableProcessors());
    // finished chunks still loaded beyond what players hold: past this, saving has fallen behind and new chunks wait
    private static final int SAVE_SLACK = 2048;
    /** On disk, a finished Middle-earth chunk takes about this much (measured on our build). */
    public static final long BYTES_PER_CHUNK = 11_700;
    /** Chunks a second at full speed on an 8-core server (measured), scaled by core count for estimates. */
    public static final double CHUNKS_PER_SECOND_8_CORES = 87;

    public static ChunkTicketType TICKET;

    private static State state;
    private static PregenWalk walk;
    private static List<PregenZones.Zone> zones;
    private static int inFlight;
    private static final it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet asked = new it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet();
    private static final it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue retry = new it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue();
    private static int baselineLoaded = -1;
    private static String holding = "";
    private static long lastDone, lastSample;
    private static double rate;
    private static final Long2ObjectOpenHashMap<BitSet> regionHeaders = new Long2ObjectOpenHashMap<>();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** What is saved between runs. */
    static final class State {
        boolean running, finished;
        int maxTier;
        String zones;
        int zone, ring, step;
        long done, skipped, total;
        long activeMillis;
        // chunks asked for but not finished when progress was saved: asked for again first on resume
        long[] pending = new long[0];
    }

    private Pregen() {
    }

    public static void register() {
        TICKET = Registry.register(Registries.TICKET_TYPE, MiddleEarth.id("pregen"),
                new ChunkTicketType(ChunkTicketType.NO_EXPIRATION, ChunkTicketType.FOR_LOADING | ChunkTicketType.RESETS_IDLE_TIMEOUT));
        ServerLifecycleEvents.SERVER_STARTED.register(Pregen::resume);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (state != null) save(server);
            state = null;
            walk = null;
            inFlight = 0;
        });
        ServerTickEvents.END_SERVER_TICK.register(Pregen::tick);
    }

    public static ServerWorld world(MinecraftServer server) {
        return server.getWorld(DimensionRegistryME.ME_WORLD_KEY);
    }

    // ---- commands ----

    /** What a run up to maxTier would cover: chunks, disk and time at full speed on this machine. */
    public static Estimate estimate(MinecraftServer server, int maxTier) {
        List<PregenZones.Zone> list = PregenZones.load(server, maxTier);
        long chunks = PregenWalk.count(list);
        double perSecond = CHUNKS_PER_SECOND_8_CORES * Math.min(CORES, 16) / 8.0;
        long free = -1;
        try {
            free = Files.getFileStore(server.getSavePath(WorldSavePath.ROOT)).getUsableSpace();
        } catch (IOException ignored) {
            // unknown
        }
        return new Estimate(maxTier, list.size(), chunks, chunks * BYTES_PER_CHUNK, chunks / perSecond / 3600.0, free);
    }

    public record Estimate(int maxTier, int zones, long chunks, long bytes, double hoursFullSpeed, long freeBytes) {
        public boolean enoughDisk() {
            return freeBytes < 0 || bytes < freeBytes * 0.9;
        }
    }

    /** Starts a new run over the zones up to maxTier, replacing any earlier progress. */
    public static void start(MinecraftServer server, int maxTier, long total) {
        state = new State();
        state.running = true;
        state.maxTier = maxTier;
        state.total = total;
        prepare(server, PregenZones.load(server, maxTier));
        state.zones = PregenZones.fingerprint(zones);
        save(server);
        kick(server);
    }

    public static boolean pause(MinecraftServer server) {
        if (state == null || !state.running) return false;
        state.running = false;
        holding = "paused";
        save(server);
        return true;
    }

    public static boolean unpause(MinecraftServer server) {
        if (state == null || state.running || state.finished || walk == null) return false;
        state.running = true;
        save(server);
        kick(server);
        return true;
    }

    public static boolean stop(MinecraftServer server) {
        if (state == null) return false;
        state = null;
        walk = null;
        try {
            Files.deleteIfExists(stateFile(server));
        } catch (IOException ignored) {
            // an old file is replaced by the next start
        }
        return true;
    }

    public static List<String> status() {
        List<String> out = new ArrayList<>();
        if (state == null) {
            out.add("Pre-generation: not running");
            return out;
        }
        long left = Math.max(0, state.total - state.done - state.skipped);
        out.add(String.format(Locale.ROOT, "Pre-generation (tiers up to %d): %s", state.maxTier,
                state.running ? (holding.isEmpty() ? "running" : holding) : state.finished ? "finished" : "paused"));
        out.add(String.format(Locale.ROOT, "%,d of %,d chunks done (%.1f%%), %,d already there, %d in progress",
                state.done + state.skipped, state.total, state.total == 0 ? 100.0 : 100.0 * (state.done + state.skipped) / state.total,
                state.skipped, inFlight));
        if (zones != null && state.zone < zones.size()) out.add("Now in: " + zones.get(state.zone).name());
        out.add(rate > 0
                ? String.format(Locale.ROOT, "%.1f chunks/s, about %s left at this pace", rate, hours(left / rate))
                : "Speed: measuring");
        return out;
    }

    static String hours(double seconds) {
        if (seconds < 3600) return Math.max(1, Math.round(seconds / 60)) + " min";
        return String.format(Locale.ROOT, "%.1f h", seconds / 3600);
    }

    // ---- the work ----

    /** For the gametests: a run over the given zones only (not resumed after a restart). */
    public static void startWith(MinecraftServer server, List<PregenZones.Zone> only) {
        state = new State();
        state.running = true;
        state.total = PregenWalk.count(only);
        prepare(server, only);
        state.zones = PregenZones.fingerprint(zones);
        kick(server);
    }

    private static void prepare(MinecraftServer server, List<PregenZones.Zone> list) {
        zones = list;
        walk = new PregenWalk(zones, state.zone, state.ring, state.step);
        regionHeaders.clear();
        inFlight = 0;
        asked.clear();
        retry.clear();
        if (state.pending != null) for (long p : state.pending) retry.enqueue(p);
        baselineLoaded = -1;
        holding = "";
        lastSample = 0;
        rate = 0;
    }

    // fill the first chunks straight away: their tickets wake a paused server, whose ticks (and this tick handler) had stopped
    private static void kick(MinecraftServer server) {
        tick(server);
    }

    private static void resume(MinecraftServer server) {
        if (!server.isDedicated()) return;
        State saved = load(server);
        if (saved == null) return;
        state = saved;
        boolean wasRunning = state.running;
        prepare(server, PregenZones.load(server, state.maxTier));
        if (!PregenZones.fingerprint(zones).equals(state.zones)) {
            MiddleEarth.LOGGER.logWarn("Pre-generation zones changed since the last run; starting their walk again from the beginning");
            state.zone = state.ring = state.step = 0;
            state.done = state.skipped = 0;
            state.total = PregenWalk.count(zones);
            state.zones = PregenZones.fingerprint(zones);
            walk = new PregenWalk(zones, 0, 0, 0);
        }
        state.running = wasRunning;
        if (wasRunning) MiddleEarth.LOGGER.logInfoMsg("Pre-generation resumes: " + String.join("; ", status()));
    }

    private static void tick(MinecraftServer server) {
        if (state == null || walk == null) return;
        ServerWorld world = world(server);
        if (world == null) return;
        long now = System.currentTimeMillis();
        if (lastSample == 0) {
            lastSample = now;
            lastDone = state.done;
        } else if (now - lastSample >= 10_000) {
            double measured = (state.done - lastDone) * 1000.0 / (now - lastSample);
            rate = rate == 0 ? measured : rate * 0.7 + measured * 0.3;
            if (state.running) state.activeMillis += now - lastSample;
            lastSample = now;
            lastDone = state.done;
        }
        if (server.getTicks() % 600 == 0) save(server);
        if (!state.running) return;

        int players = server.getPlayerManager().getCurrentPlayerCount();
        int loaded = world.getChunkManager().getLoadedChunkCount();
        if (baselineLoaded < 0 || inFlight == 0 && loaded < baselineLoaded) baselineLoaded = loaded;
        double tickMs = server.getAverageNanosPerTick() / 1_000_000.0;
        if (players > MAX_PLAYERS) {
            holding = "waiting: " + players + " players online (limit " + MAX_PLAYERS + ")";
            return;
        }
        if (tickMs > MAX_TICK_MS) {
            holding = String.format(Locale.ROOT, "waiting: ticks are slow (%.0f ms)", tickMs);
            return;
        }
        if (GenTraffic.memoryTight()) {
            holding = "waiting: memory is tight";
            return;
        }
        if (loaded > baselineLoaded + inFlight + SAVE_SLACK) {
            holding = "waiting: saves catching up";
            return;
        }
        holding = "";

        int target = players == 0 && FULL_SPEED_EMPTY ? CORES * 8 : Math.max(2, CORES * 2);
        for (int started = 0; inFlight < target && started < 32; ) {
            if (!retry.isEmpty()) {
                long again = retry.dequeueLong();
                request(server, world, new ChunkPos(again));
                started++;
                continue;
            }
            long next = walk.next();
            state.zone = walk.zone();
            state.ring = walk.ring();
            state.step = walk.step();
            if (next == PregenWalk.END) {
                if (inFlight == 0) finish(server);
                return;
            }
            int x = ChunkPos.getPackedX(next), z = ChunkPos.getPackedZ(next);
            if (world.getChunkManager().isChunkLoaded(x, z) || onDisk(server, x, z)) {
                state.skipped++;
                continue;
            }
            request(server, world, new ChunkPos(x, z));
            started++;
        }
    }

    private static void request(MinecraftServer server, ServerWorld world, ChunkPos pos) {
        inFlight++;
        asked.add(pos.toLong());
        world.getChunkManager().addChunkLoadingTicket(TICKET, pos, 0).whenComplete((chunk, error) -> server.execute(() -> {
            world.getChunkManager().removeTicket(TICKET, pos, 0);
            inFlight = Math.max(0, inFlight - 1);
            asked.remove(pos.toLong());
            if (state == null) return;
            if (error != null) MiddleEarth.LOGGER.logWarn("Pre-generation of chunk " + pos + " failed: " + error);
            else state.done++;
        }));
    }

    private static void finish(MinecraftServer server) {
        MiddleEarth.LOGGER.logInfoMsg(String.format(Locale.ROOT, "Pre-generation finished: %,d chunks generated, %,d already there",
                state.done, state.skipped));
        state.running = false;
        state.finished = true;
        holding = "finished";
        save(server);
    }

    // a chunk in its region file (read from the file's location table, once per region per run) or in a cold pack.
    // A chunk saved after its region's table was read counts as missing: it is asked for again, and the game simply
    // loads it from disk, so the only cost is that load.
    private static boolean onDisk(MinecraftServer server, int x, int z) {
        Path dir = regionDir(server);
        int rx = x >> 5, rz = z >> 5;
        BitSet present = regionHeaders.computeIfAbsent(ChunkPos.toLong(rx, rz), key -> readHeader(dir.resolve("r." + rx + "." + rz + ".mca")));
        if (present.get((x & 31) + (z & 31) * 32)) return true;
        return ColdSaveCompat.active() && ColdSaves.has(dir, new ChunkPos(x, z));
    }

    private static BitSet readHeader(Path mca) {
        BitSet present = new BitSet(1024);
        if (!Files.exists(mca)) return present;
        try (FileChannel channel = FileChannel.open(mca, StandardOpenOption.READ)) {
            ByteBuffer header = ByteBuffer.allocate(4096);
            while (header.hasRemaining() && channel.read(header) > 0) {
                // the location table
            }
            for (int i = 0; i + 4 <= header.position(); i += 4) if (header.getInt(i) != 0) present.set(i / 4);
        } catch (IOException ignored) {
            // unreadable: treated as empty, so its chunks are asked for and the game reads them as it would anyway
        }
        return present;
    }

    static Path regionDir(MinecraftServer server) {
        Identifier id = DimensionRegistryME.ME_WORLD_KEY.getValue();
        return server.getSavePath(WorldSavePath.ROOT).resolve("dimensions").resolve(id.getNamespace()).resolve(id.getPath()).resolve("region");
    }

    // ---- saved progress ----

    private static Path stateFile(MinecraftServer server) {
        return server.getSavePath(WorldSavePath.ROOT).resolve("data").resolve("middle-earth_pregen.json");
    }

    private static void save(MinecraftServer server) {
        if (state == null) return;
        state.pending = asked.toLongArray();
        Path file = stateFile(server);
        try {
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temp, GSON.toJson(state));
            Files.move(temp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            MiddleEarth.LOGGER.logWarn("Pre-generation progress couldn't be saved: " + e);
        }
    }

    private static State load(MinecraftServer server) {
        Path file = stateFile(server);
        if (!Files.exists(file)) return null;
        try {
            return GSON.fromJson(Files.readString(file), State.class);
        } catch (Exception e) {
            MiddleEarth.LOGGER.logWarn("Pre-generation progress in " + file + " can't be read; nothing resumed: " + e);
            return null;
        }
    }

    /** For the gametests: whether a run is going, and how far it got. */
    public static boolean running() {
        return state != null && state.running;
    }

    public static long done() {
        return state == null ? 0 : state.done + state.skipped;
    }
}
