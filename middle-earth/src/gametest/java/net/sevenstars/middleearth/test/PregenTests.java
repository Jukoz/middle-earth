package net.sevenstars.middleearth.test;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.storage.StorageIoWorker;
import net.sevenstars.middleearth.perf.pregen.Pregen;
import net.sevenstars.middleearth.perf.pregen.PregenWalk;
import net.sevenstars.middleearth.perf.pregen.PregenZones;

import java.util.List;

/**
 * Pre-generation:
 *  - the walk visits every chunk of every zone exactly once (overlaps only in the first zone that covers them), starts
 *    at the first zone's centre, and picks up exactly where it was saved;
 *  - a small run in the Middle-earth world generates every chunk of its zone onto disk, pausing and resuming midway.
 */
public class PregenTests {
    private static final List<PregenZones.Zone> OVERLAPPING = List.of(
            new PregenZones.Zone("a", 1, 0, 0, 5),
            new PregenZones.Zone("b", 1, 6, 0, 4),
            new PregenZones.Zone("c", 2, 100, 100, 0));

    @GameTest
    public void walkCoversEveryChunkOnceAndResumes(TestContext context) {
        LongArrayList order = new LongArrayList();
        PregenWalk walk = new PregenWalk(OVERLAPPING, 0, 0, 0);
        for (long next = walk.next(); next != PregenWalk.END; next = walk.next()) order.add(next);

        LongOpenHashSet expected = new LongOpenHashSet();
        for (PregenZones.Zone z : OVERLAPPING) {
            for (int dz = -z.radius(); dz <= z.radius(); dz++) {
                for (int dx = -z.radius(); dx <= z.radius(); dx++) {
                    if (dx * dx + dz * dz <= z.radius() * z.radius()) expected.add(ChunkPos.toLong(z.chunkX() + dx, z.chunkZ() + dz));
                }
            }
        }
        context.assertEquals(expected.size(), new LongOpenHashSet(order).size(), "no chunk visited twice");
        context.assertEquals(expected.size(), order.size(), "every chunk of every zone visited");
        context.assertTrue(expected.containsAll(order), "nothing outside the zones");
        context.assertEquals(ChunkPos.toLong(0, 0), order.getLong(0), "starts at the first zone's centre");
        context.assertEquals(ChunkPos.toLong(100, 100), order.getLong(order.size() - 1), "a radius-0 zone is its centre chunk");
        context.assertEquals((long) order.size(), PregenWalk.count(OVERLAPPING), "count matches the walk");

        // stop at every point and pick up again: the rest comes out the same
        for (int stopAt = 0; stopAt < order.size(); stopAt += 7) {
            PregenWalk first = new PregenWalk(OVERLAPPING, 0, 0, 0);
            for (int i = 0; i < stopAt; i++) first.next();
            PregenWalk resumed = new PregenWalk(OVERLAPPING, first.zone(), first.ring(), first.step());
            for (int i = stopAt; i < order.size(); i++) {
                long got = resumed.next();
                if (got != order.getLong(i)) {
                    context.assertTrue(false, "resumed after " + stopAt + " chunks, chunk " + i + " differs");
                    return;
                }
            }
            context.assertEquals(PregenWalk.END, resumed.next(), "a resumed walk ends where the whole one does");
        }
        context.complete();
    }

    @GameTest(maxTicks = 6000)
    public void smallRunGeneratesItsZone(TestContext context) {
        ServerWorld world = Pregen.world(context.getWorld().getServer());
        if (world == null) {
            // the gametest server's world has no Middle-earth dimension; this test only means something in one that does
            net.sevenstars.middleearth.MiddleEarth.LOGGER.logWarn("Skipped: no Middle-earth world on this test server");
            context.complete();
            return;
        }
        // well away from anything the other tests generate
        List<PregenZones.Zone> zone = List.of(new PregenZones.Zone("test", 1, 3000, 2500, 3));
        long total = PregenWalk.count(zone);
        Pregen.startWith(world.getServer(), zone);
        waitFor(context, 0, () -> Pregen.done() >= total / 3 || !Pregen.running(), () -> {
            boolean pausedMidway = Pregen.pause(world.getServer());
            if (pausedMidway) context.assertTrue(Pregen.status().get(0).contains("paused"), "status shows the pause");
            context.waitAndRun(40, () -> {
                context.assertFalse(Pregen.running(), "stays paused");
                context.waitAndRun(40, () -> {
                    if (pausedMidway) context.assertTrue(Pregen.unpause(world.getServer()), "resumes");
                    waitFor(context, 0, () -> !Pregen.running(), () -> {
                        context.assertEquals(total, Pregen.done(), "every chunk of the zone done");
                        world.getChunkManager().save(true);
                        StorageIoWorker worker = (StorageIoWorker) world.getChunkManager().chunkLoadingManager.getWorker();
                        worker.completeAll(true).join();
                        PregenWalk walk = new PregenWalk(zone, 0, 0, 0);
                        for (long next = walk.next(); next != PregenWalk.END; next = walk.next()) {
                            ChunkPos pos = new ChunkPos(next);
                            String status = worker.readChunkData(pos).join().map(nbt -> nbt.getString("Status", "")).orElse("missing");
                            context.assertTrue(status.endsWith("full"), "chunk " + pos + " is finished on disk (status " + status + ")");
                        }
                        Pregen.stop(world.getServer());
                        context.complete();
                    });
                });
            });
        });
    }

    // checks every 20 ticks, for up to 5000 ticks
    private static void waitFor(TestContext context, int waited, java.util.function.BooleanSupplier until, Runnable next) {
        context.waitAndRun(20, () -> {
            if (until.getAsBoolean()) next.run();
            else if (waited > 5000) context.assertTrue(false, "pre-generation never got there");
            else waitFor(context, waited + 20, until, next);
        });
    }
}
