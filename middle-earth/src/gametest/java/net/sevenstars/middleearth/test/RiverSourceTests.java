package net.sevenstars.middleearth.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.TestContext;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;
import net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator;
import net.sevenstars.middleearth.features.generation.chunkgen.map.GeneratedWater;
import net.sevenstars.middleearth.features.generation.chunkgen.map.MiddleEarthHeightMap;
import net.sevenstars.middleearth.features.water.RiverFlow;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The level natural water is filled to, which water may not rise above by making new sources: every river column has
 * one above its ground, and the step from one level to the next along a river is what the rule holds back.
 */
public class RiverSourceTests {
    private static final Logger LOG = LoggerFactory.getLogger("RiverSourceTests");

    @GameTest(maxTicks = 400)
    public void riverBedsHaveAGeneratedLevel(TestContext ctx) {
        // the map regions load with the Middle-earth dimension; without it the height map needs only its seed
        ServerWorld me = ctx.getWorld().getServer().getWorld(DimensionRegistryME.ME_WORLD_KEY);
        if (me != null) me.getChunk(0, 0);
        else MiddleEarthHeightMap.setSeed(0L);
        int beds = 0, missing = 0, steps = 0;
        // a coarse sweep over a block of 5 x 4 map regions in the middle of the map (the Anduin vale and its
        // tributaries), under the per-thread region limit that stops map-wide walks through the runtime
        for (int x = 60011; x < 120000 && beds < 3000; x += 61) {
            for (int z = 48007; z < 96000 && beds < 3000; z += 61) {
                if (!RiverFlow.isRiver(MiddleEarthHeightMap.getBiomeFromMap(x, z).getBiomeKey())) continue;
                beds++;
                int level = GeneratedWater.level(x, z);
                int ground = (int) (MiddleEarthChunkGenerator.DIRT_HEIGHT + MiddleEarthHeightMap.getHeight(x, z));
                if (level == Integer.MIN_VALUE || level <= ground) missing++;
                else if (GeneratedWater.levelAround(x, z) > level) steps++;
            }
        }
        LOG.info("River columns sampled: {}, dry (no generated level): {}, at a step down: {}", beds, missing, steps);
        // a painted river band is wider than its water, so some of its columns are dry ground (vanilla rules there);
        // most must still carry the river's level, or the rule would have nothing to hold rivers to
        int wet = beds - missing;
        ctx.assertTrue(wet > 50, "too few river columns with water found: " + wet);
        ctx.assertTrue(wet * 3 >= beds, "only " + wet + " of " + beds + " river columns have a generated level");
        ctx.complete();
    }
}
