package net.sevenstars.middleearth.features.world.settlement;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.world.performance.WorldProfiler;
import net.sevenstars.middleearth.features.world.save.WorldState;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The daily settlement tick. Every server tick counts toward the world's running time. The due check walks a
 * twentieth of each schedule per tick, so every settlement is checked once a second; each player is checked for
 * visits once every 5 seconds, a slice of players per tick, which also starts loading the save areas around them.
 * Queued days run within about 1 ms a tick on a server or 0.5 ms in singleplayer. Later steps add what a day does
 * through onDay.
 */
public final class SettlementTicks {
    @FunctionalInterface
    public interface DayListener {
        void onDay(ServerWorld world, SettlementRecord record, long day);
    }

    private static final int SCAN_INTERVAL = 20;
    private static final int VISIT_INTERVAL = 100;
    private static final int OUTPOST_VISIT_RANGE = 64;
    private static final long SERVER_BUDGET = 1_000_000;
    private static final long SINGLEPLAYER_BUDGET = 500_000;

    private static final List<DayListener> LISTENERS = new CopyOnWriteArrayList<>();
    private static final Map<RegistryKey<World>, TickScheduler> SCHEDULERS = new HashMap<>();

    private SettlementTicks() {}

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(SettlementTicks::trackExisting);
        ServerTickEvents.END_SERVER_TICK.register(SettlementTicks::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            SCHEDULERS.clear();
            StoreSync.clear();
        });
    }

    public static void onDay(DayListener listener) {
        LISTENERS.add(listener);
    }

    public static TickScheduler scheduler(ServerWorld world) {
        return SCHEDULERS.computeIfAbsent(world.getRegistryKey(), key -> {
            SettlementSchedule schedule = SettlementSchedule.get(world);
            return new TickScheduler(schedule.entries(), schedule::markDirty);
        });
    }

    public static long timeOfDay(MinecraftServer server) {
        return server.getOverworld().getTimeOfDay();
    }

    public static void track(ServerWorld world, SettlementRecord record) {
        scheduler(world).track(record.id(), timeOfDay(world.getServer()), WorldState.get(world.getServer()).running());
    }

    /** Runs days for one settlement straight away, outside the schedule; for the debug command. */
    public static void forceDays(ServerWorld world, SettlementRecord record, int days) {
        SettlementSchedule.Entry entry = scheduler(world).entry(record.id());
        long day = entry == null ? TickScheduler.dayAt(timeOfDay(world.getServer()), 0) : entry.lastDay;
        for (int i = 0; i < days; i++)
            runDay(world, record, day);
    }

    private static void trackExisting(MinecraftServer server) {
        long time = timeOfDay(server);
        long running = WorldState.get(server).running();
        for (ServerWorld world : server.getWorlds()) {
            TickScheduler scheduler = scheduler(world);
            for (UUID id : Settlements.ids(world))
                scheduler.track(id, time, running);
        }
    }

    private static void tick(MinecraftServer server) {
        long start = WorldProfiler.begin();
        WorldState state = WorldState.get(server);
        state.advanceRunning();
        long running = state.running();
        long time = timeOfDay(server);
        int ticks = server.getTicks();
        Settlements.tick(server);
        visits(server, running, ticks % VISIT_INTERVAL);
        long budget = server.isDedicated() ? SERVER_BUDGET : SINGLEPLAYER_BUDGET;
        for (ServerWorld world : server.getWorlds()) {
            TickScheduler scheduler = scheduler(world);
            scheduler.scanStep(time, running, Math.ceilDiv(scheduler.size(), SCAN_INTERVAL));
            long left = budget - (System.nanoTime() - start);
            if (left <= 0)
                break;
            scheduler.run(time, left, id -> Settlements.readyFor(world, id), (id, day) -> {
                SettlementRecord record = Settlements.get(world, id);
                if (record == null)
                    return false;
                runDay(world, record, day);
                return true;
            });
        }
        WorldProfiler.end(WorldProfiler.WorldSystem.SETTLEMENTS, start);
    }

    private static void runDay(ServerWorld world, SettlementRecord record, long day) {
        for (DayListener listener : LISTENERS)
            listener.onDay(world, record, day);
    }

    private static void visits(MinecraftServer server, long running, int slice) {
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (Math.floorMod(player.getUuid().hashCode(), VISIT_INTERVAL) != slice)
                continue;
            ServerWorld world = (ServerWorld) player.getEntityWorld();
            BlockPos pos = player.getBlockPos();
            if (!Settlements.areasReady(world, pos.getX(), pos.getZ()))
                continue;
            TickScheduler scheduler = scheduler(world);
            SettlementRecord claim = Settlements.claimAt(world, pos.getX(), pos.getZ());
            if (claim != null) {
                scheduler.visit(claim.id(), running);
                StoreSync.maybeSync(world, claim);
            }
            for (SettlementRecord record : Settlements.nearby(world, pos.getX(), pos.getZ()))
                if (record.kind() == SettlementType.Kind.OUTPOST
                        && record.center().getSquaredDistance(pos.getX(), record.center().getY(), pos.getZ()) <= OUTPOST_VISIT_RANGE * OUTPOST_VISIT_RANGE)
                    scheduler.visit(record.id(), running);
        }
    }
}
