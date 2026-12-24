package net.sevenstars.middleearth.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.TestContext;
import net.sevenstars.middleearth.features.generation.chunkgen.map.LoreStreams;
import net.sevenstars.middleearth.features.generation.chunkgen.map.MiddleEarthHeightMap;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The hand-drawn streams once graded against the ground: each one's profile is logged (where its tunnel opens, its water
 * there and at the end, its biggest fall, how far the hill over its tunnel is raised), and no open water may stand over
 * the ground beside it, which is what raised a stream onto a bank or out over a lake.
 */
public class LoreStreamTests {
    private static final Logger LOG = LoggerFactory.getLogger("LoreStreamTests");

    @GameTest(maxTicks = 400)
    public void streamsSitInTheGround(TestContext ctx) {
        ServerWorld me = ctx.getWorld().getServer().getWorld(DimensionRegistryME.ME_WORLD_KEY);
        if (me != null) me.getChunk(0, 0);
        else MiddleEarthHeightMap.setSeed(0L);
        for (String line : LoreStreams.describe()) LOG.info(line);
        float over = LoreStreams.highestOverGround();
        LOG.info("Highest open stream water over the ground beside it: {} ({})", over, LoreStreams.highestOverGroundWhere());
        ctx.assertTrue(over <= 0.5f, "a stream's water stands " + over + " blocks over the ground beside it");
        ctx.complete();
    }
}
