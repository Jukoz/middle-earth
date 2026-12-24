package net.sevenstars.middleearth.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.test.TestContext;
import net.sevenstars.middleearth.perf.memory.MemoryGovernor.Policy;

/**
 * The memory governor's decisions apart from the JVM: calm only after ten quiet seconds, load ending calm at once,
 * and the headroom floor (live heap plus max(512 MB, 25%), within the ceiling) that the G1 free ratio must keep.
 */
public class MemoryGovernorTests {
    private static final long MB = 1L << 20, GB = 1L << 30;

    @GameTest
    public void calmWaitsAndLoadEndsIt(TestContext context) {
        Policy policy = new Policy();
        for (int s = 1; s < 10; s++) context.assertFalse(policy.step(false), "calm after only " + s + " quiet seconds");
        context.assertTrue(policy.step(false), "not calm after ten quiet seconds");
        context.assertFalse(policy.step(true), "still calm under load");
        for (int s = 1; s < 10; s++) context.assertFalse(policy.step(false), "calm again after only " + s + " quiet seconds");
        context.assertTrue(policy.step(false), "not calm again after ten quiet seconds");
        policy.reset();
        context.assertFalse(policy.calm(), "still calm after a reset");
        context.complete();
    }

    @GameTest
    public void floorKeepsTheMargin(TestContext context) {
        long ceiling = 6 * GB;
        context.assertTrue(Policy.floor(1 * GB, ceiling) == 1 * GB + 512 * MB, "a small heap keeps 512 MB spare");
        context.assertTrue(Policy.floor(4 * GB, ceiling) == 5 * GB, "a large heap keeps a quarter spare");
        context.assertTrue(Policy.floor(5 * GB + 512 * MB, ceiling) == ceiling, "the floor went past the ceiling");
        context.complete();
    }

    @GameTest
    public void freeRatioNeverShrinksBelowTheFloor(TestContext context) {
        long ceiling = 8 * GB;
        for (long live = 64 * MB; live <= ceiling; live += 64 * MB) {
            int max = Policy.maxFreeRatio(live, ceiling);
            int min = Policy.minFreeRatio(max);
            context.assertTrue(max >= 10 && max <= 70, "ratio " + max + " out of range at " + live / MB + " MB live");
            context.assertTrue(min <= max && min <= 40, "min ratio " + min + " above max " + max);
            // G1 shrinks to no less than live / (1 - max / 100); that must still cover the floor (or the 70% cap)
            long kept = (long) (live / (1 - max / 100.0));
            long floor = Policy.floor(live, ceiling);
            context.assertTrue(max == 70 || kept >= floor - MB, "at " + live / MB + " MB live G1 could shrink to "
                    + kept / MB + " MB, under the floor of " + floor / MB + " MB");
        }
        context.assertTrue(Policy.maxFreeRatio(0, ceiling) == 70, "no reading should keep the default");
        context.complete();
    }
}
