package net.sevenstars.middleearth.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.TestContext;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;
import net.sevenstars.middleearth.perf.coldsave.RegenTiming;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Runs the chunk rebuild timing ({@link RegenTiming}, also "/middle_earth coldsaves timing") and checks that it measured
 * something. It records; it never fails on a slow figure. The gametest server has no Middle-earth world, so there it
 * skips; the dedicated-server run gives the real numbers.
 */
public class ColdRegenTimingTests {
    @GameTest(maxTicks = 60000)
    public void fixedOrderRegenTiming(TestContext context) {
        ServerWorld world = context.getWorld().getServer().getWorld(DimensionRegistryME.ME_WORLD_KEY);
        if (world == null) {
            net.sevenstars.middleearth.MiddleEarth.LOGGER.logWarn("Skipped: no Middle-earth world on this test server");
            context.complete();
            return;
        }
        await(context, RegenTiming.run(world));
    }

    private static void await(TestContext context, CompletableFuture<List<String>> run) {
        context.waitAndRun(20, () -> {
            if (!run.isDone()) {
                await(context, run);
                return;
            }
            List<String> lines = run.join();
            context.assertTrue(!lines.isEmpty(), "at least one site measured");
            context.complete();
        });
    }
}
