package net.sevenstars.middleearth.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.nbt.NbtOps;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.features.world.save.RegionRecordStore;
import net.sevenstars.middleearth.features.world.save.WorldSaves;
import net.sevenstars.middleearth.features.world.save.WorldState;
import net.sevenstars.middleearth.features.world.settlement.SettlementRecord;
import net.sevenstars.middleearth.features.world.settlement.SettlementSchedule;
import net.sevenstars.middleearth.features.world.settlement.SettlementType;
import net.sevenstars.middleearth.features.world.settlement.TickScheduler;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** World Update stage 1b tests: the daily settlement tick. */
public class DailyTickTests {
    private static final int DAY = TickScheduler.DAY_TICKS;
    private static final long LOTS = Long.MAX_VALUE;

    @GameTest
    public void settlementsTickAtTheirOwnTime(TestContext context) {
        Map<UUID, SettlementSchedule.Entry> entries = new HashMap<>();
        UUID early = UUID.randomUUID(), late = UUID.randomUUID();
        entries.put(early, new SettlementSchedule.Entry(1000, 0, 0, false));
        entries.put(late, new SettlementSchedule.Entry(13000, 0, 0, false));
        TickScheduler scheduler = new TickScheduler(entries, () -> {});
        List<UUID> ran = new ArrayList<>();
        context.assertEquals(1, scheduler.scan(DAY + 1000, 0), "due at 1000 into day 1");
        scheduler.run(DAY + 1000, LOTS, (id, day) -> ran.add(id));
        context.assertEquals(List.of(early), ran, "only the early settlement ran");
        context.assertEquals(1, scheduler.scan(DAY + 13000, 0), "due at 13000 into day 1");
        scheduler.run(DAY + 13000, LOTS, (id, day) -> ran.add(id));
        context.assertEquals(List.of(early, late), ran, "then the late one");
        context.complete();
    }

    @GameTest
    public void dueDaysSpreadOverTicks(TestContext context) {
        Map<UUID, SettlementSchedule.Entry> entries = new HashMap<>();
        for (int i = 0; i < 200; i++)
            entries.put(UUID.randomUUID(), new SettlementSchedule.Entry(0, 0, 0, false));
        TickScheduler scheduler = new TickScheduler(entries, () -> {});
        scheduler.scan(DAY, 0);
        context.assertEquals(1, scheduler.run(DAY, 0, (id, day) -> true), "a spent budget still runs one");
        context.assertEquals(199, scheduler.queued(), "the rest wait");
        int total = 1, calls = 1;
        while (scheduler.queued() > 0) {
            total += scheduler.run(DAY, 50_000, (id, day) -> true);
            calls++;
        }
        context.assertEquals(200, total, "every settlement ran once");
        context.assertTrue(calls > 1, "spread over several ticks");
        context.complete();
    }

    @GameTest
    public void unvisitedPauseThenCatchUp(TestContext context) {
        Map<UUID, SettlementSchedule.Entry> entries = new HashMap<>();
        UUID id = UUID.randomUUID();
        entries.put(id, new SettlementSchedule.Entry(0, 0, 0, false));
        TickScheduler scheduler = new TickScheduler(entries, () -> {});
        long running = TickScheduler.PAUSE_AFTER + 1;
        context.assertEquals(0, scheduler.scan(50L * DAY, running), "nothing queued once paused");
        context.assertTrue(entries.get(id).paused, "paused after 3 days unvisited");
        scheduler.visit(id, running);
        scheduler.scan(50L * DAY, running);
        List<Long> days = new ArrayList<>();
        while (scheduler.queued() > 0)
            scheduler.run(50L * DAY, LOTS, (i, day) -> days.add(day));
        context.assertEquals(TickScheduler.CATCH_UP_DAYS, days.size(), "catch-up capped");
        context.assertEquals(21L, days.getFirst(), "first caught-up day");
        context.assertEquals(50L, days.getLast(), "last caught-up day");
        context.complete();
    }

    @GameTest
    public void timeJumpsRunEachMissedDayOnce(TestContext context) {
        Map<UUID, SettlementSchedule.Entry> entries = new HashMap<>();
        UUID id = UUID.randomUUID();
        entries.put(id, new SettlementSchedule.Entry(0, 0, 0, false));
        TickScheduler scheduler = new TickScheduler(entries, () -> {});
        List<Long> days = new ArrayList<>();
        scheduler.scan(5L * DAY, 0);
        scheduler.scan(5L * DAY, 0);
        while (scheduler.queued() > 0)
            scheduler.run(5L * DAY, LOTS, (i, day) -> days.add(day));
        context.assertEquals(List.of(1L, 2L, 3L, 4L, 5L), days, "days after a jump of five");
        context.complete();
    }

    @GameTest
    public void backwardsTimeRunsNothing(TestContext context) {
        Map<UUID, SettlementSchedule.Entry> entries = new HashMap<>();
        UUID id = UUID.randomUUID();
        entries.put(id, new SettlementSchedule.Entry(0, 10, 0, false));
        TickScheduler scheduler = new TickScheduler(entries, () -> {});
        context.assertEquals(0, scheduler.scan(3L * DAY, 0), "nothing due after going back");
        context.assertEquals(3L, entries.get(id).lastDay, "resynced to the new day");
        scheduler.scan(4L * DAY, 0);
        List<Long> days = new ArrayList<>();
        scheduler.run(4L * DAY, LOTS, (i, day) -> days.add(day));
        context.assertEquals(List.of(4L), days, "the next day runs normally");
        context.complete();
    }

    @GameTest
    public void goneRecordsLeaveTheSchedule(TestContext context) {
        Map<UUID, SettlementSchedule.Entry> entries = new HashMap<>();
        UUID id = UUID.randomUUID();
        entries.put(id, new SettlementSchedule.Entry(0, 0, 0, false));
        TickScheduler scheduler = new TickScheduler(entries, () -> {});
        scheduler.scan(3L * DAY, 0);
        scheduler.run(3L * DAY, LOTS, (i, day) -> false);
        context.assertTrue(!entries.containsKey(id), "entry removed");
        context.assertEquals(0, scheduler.queued(), "queue empty");
        context.complete();
    }

    @GameTest
    public void dueChecksSpreadOverTicks(TestContext context) {
        Map<UUID, SettlementSchedule.Entry> entries = new HashMap<>();
        for (int i = 0; i < 100; i++)
            entries.put(UUID.randomUUID(), new SettlementSchedule.Entry(0, 0, 0, false));
        TickScheduler scheduler = new TickScheduler(entries, () -> {});
        context.assertEquals(5, scheduler.scanStep(DAY, 0, 5), "one slice queues five");
        int total = 5;
        for (int i = 1; i < 20; i++)
            total += scheduler.scanStep(DAY, 0, 5);
        context.assertEquals(100, total, "twenty slices cover everyone once");
        context.assertEquals(0, scheduler.scanStep(DAY, 0, 5), "nothing queued twice");
        context.complete();
    }

    @GameTest
    public void settlementsWaitForTheirArea(TestContext context) {
        Map<UUID, SettlementSchedule.Entry> entries = new HashMap<>();
        UUID loaded = UUID.randomUUID(), loading = UUID.randomUUID();
        entries.put(loaded, new SettlementSchedule.Entry(0, 0, 0, false));
        entries.put(loading, new SettlementSchedule.Entry(0, 0, 0, false));
        TickScheduler scheduler = new TickScheduler(entries, () -> {});
        scheduler.scan(DAY, 0);
        List<UUID> ran = new ArrayList<>();
        scheduler.run(DAY, LOTS, id -> id.equals(loaded), (id, day) -> ran.add(id));
        context.assertEquals(List.of(loaded), ran, "only the loaded one ran");
        context.assertEquals(0L, entries.get(loading).lastDay, "the waiting one kept its day");
        scheduler.run(DAY, LOTS, id -> true, (id, day) -> ran.add(id));
        context.assertEquals(List.of(loaded, loading), ran, "it runs once its area is in");
        context.complete();
    }

    @GameTest(maxTicks = 100)
    public void areasLoadInTheBackground(TestContext context) {
        var dir = WorldSaves.dir(context.getWorld().getServer(), "gametest_areas_" + System.nanoTime());
        RegionRecordStore<SettlementRecord> store = open(dir);
        SettlementRecord record = record(100, 100);
        store.put(record);
        store.save(true);
        RegionRecordStore<SettlementRecord> cold = open(dir);
        context.assertTrue(cold.ready(5000, 5000), "an area with no records is ready at once");
        context.assertTrue(cold.readyFor(UUID.randomUUID()), "an unknown record needs nothing loaded");
        context.assertTrue(!cold.ready(100, 100), "a saved area starts loading instead of blocking");
        context.waitAndRun(10, () -> {
            cold.poll();
            context.assertTrue(cold.ready(100, 100), "loaded after a few ticks");
            context.assertEquals(record, cold.get(record.id()), "the record came back");
            context.complete();
        });
    }

    private static RegionRecordStore<SettlementRecord> open(java.nio.file.Path dir) {
        return new RegionRecordStore<>(dir, SettlementRecord.CODEC, NbtOps.INSTANCE, SettlementRecord::id,
                r -> new int[]{r.center().getX(), r.center().getZ()});
    }

    private static SettlementRecord record(int x, int z) {
        return new SettlementRecord(UUID.randomUUID(), Identifier.of("middle-earth", "gundabad_camp"), Identifier.of("middle-earth", "gundabad_camp"),
                "Test", Identifier.of("middle-earth", "hobgoblin_tribes.gundabad"), SettlementType.Kind.SETTLEMENT, 0, new BlockPos(x, 64, z), Map.of("guard", 2), false);
    }

    @GameTest
    public void runningTimeCounts(TestContext context) {
        WorldState state = WorldState.get(context.getWorld().getServer());
        long before = state.running();
        context.waitAndRun(5, () -> {
            context.assertTrue(state.running() >= before + 5, "running time advanced: " + (state.running() - before));
            context.complete();
        });
    }
}
