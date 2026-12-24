package net.sevenstars.middleearth.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.test.TestContext;
import net.sevenstars.middleearth.perf.cpu.Allocation;

import java.util.Arrays;

import static net.sevenstars.middleearth.perf.cpu.Allocation.BACKGROUND;
import static net.sevenstars.middleearth.perf.cpu.Allocation.CATCH_UP;
import static net.sevenstars.middleearth.perf.cpu.Allocation.IDLE;
import static net.sevenstars.middleearth.perf.cpu.Allocation.URGENT;

/**
 * The core budget's arithmetic: permits stay within the budget (urgent work may borrow one), minimums are met,
 * classes are served in order, pressure comes off the lower classes first, the reserve leaves the main threads
 * their cores, and world generation's near class covers every step a chunk in view needs to finish.
 */
public class CoreBudgetTests {
    // mesh (urgent), gen (urgent, min 1), saves (catch-up), lod (background), packing (idle)
    private static final int[] NEED = {URGENT, URGENT, CATCH_UP, BACKGROUND, IDLE};
    private static final int[] MIN = {0, 1, 0, 0, 0};
    private static final int[] MAX = {4, 16, 4, 3, 1};

    @GameTest
    public void permitsStayInsideTheBudget(TestContext context) {
        java.util.Random random = new java.util.Random(7);
        for (int round = 0; round < 2000; round++) {
            int budget = 1 + random.nextInt(24);
            int pressure = random.nextInt(budget + 1);
            int[] demand = new int[NEED.length];
            for (int i = 0; i < demand.length; i++) demand[i] = random.nextInt(MAX[i] + 3);
            int[] grant = Allocation.allocate(budget, pressure, NEED, MIN, MAX, demand);
            int total = Arrays.stream(grant).sum();
            context.assertTrue(total <= budget + 1, "round " + round + ": " + total + " permits for a budget of " + budget);
            for (int i = 0; i < grant.length; i++) {
                context.assertTrue(grant[i] <= MAX[i], "round " + round + ": consumer " + i + " over its maximum");
                context.assertTrue(grant[i] >= Math.min(MIN[i], budget), "round " + round + ": consumer " + i + " under its minimum");
                context.assertTrue(grant[i] <= Math.max(MIN[i], demand[i]), "round " + round + ": consumer " + i + " given more than it asked for");
            }
            if (total == budget + 1) {
                context.assertTrue(grant[0] + grant[1] > 0, "round " + round + ": only urgent work borrows above the budget");
            }
        }
        context.complete();
    }

    @GameTest
    public void classesAreServedInOrder(TestContext context) {
        // 6 cores, everyone wants everything: urgent fills first, idle gets nothing
        int[] grant = Allocation.allocate(6, 0, NEED, MIN, MAX, new int[]{4, 4, 4, 3, 1});
        context.assertTrue(grant[0] + grant[1] == 7, "urgent work takes the whole budget, plus the one permit it may borrow: " + Arrays.toString(grant));
        context.assertTrue(grant[2] + grant[3] == 0, "nothing left for catch-up or background: " + Arrays.toString(grant));
        context.assertTrue(grant[4] == 0, "idle work waits: " + Arrays.toString(grant));

        // plenty of room: everyone gets their demand
        grant = Allocation.allocate(20, 0, NEED, MIN, MAX, new int[]{2, 3, 1, 2, 1});
        context.assertTrue(Arrays.equals(grant, new int[]{2, 3, 1, 2, 1}), "room for all: " + Arrays.toString(grant));

        // two urgent consumers split the budget (and the borrowed permit) by unmet demand, not first come first served
        grant = Allocation.allocate(4, 0, NEED, new int[5], MAX, new int[]{4, 4, 0, 0, 0});
        context.assertTrue(grant[0] + grant[1] == 5 && Math.abs(grant[0] - grant[1]) <= 1, "urgent work shares evenly: " + Arrays.toString(grant));
        context.complete();
    }

    @GameTest
    public void pressureComesOffTheLowerClassesFirst(TestContext context) {
        // a budget of 9 fits every demand exactly, so any pressure has to take permits from someone
        int[] demand = {2, 2, 2, 2, 1};
        int[] calm = Allocation.allocate(9, 0, NEED, MIN, MAX, demand);
        int[] one = Allocation.allocate(9, 1, NEED, MIN, MAX, demand);
        int[] three = Allocation.allocate(9, 3, NEED, MIN, MAX, demand);
        int[] all = Allocation.allocate(9, 10, NEED, MIN, MAX, demand);
        context.assertTrue(Arrays.equals(calm, demand), "calm: everyone served " + Arrays.toString(calm));
        context.assertTrue(one[4] == 0 && one[3] == 2, "pressure 1 takes the idle permit first: " + Arrays.toString(one));
        context.assertTrue(three[4] == 0 && three[3] == 0 && three[2] == 2, "pressure 3 then takes background: " + Arrays.toString(three));
        context.assertTrue(all[0] == 2 && all[1] == 2, "urgent work keeps its permits under any pressure: " + Arrays.toString(all));
        context.assertTrue(all[2] + all[3] + all[4] == 0, "full pressure leaves the rest nothing: " + Arrays.toString(all));
        context.complete();
    }

    @GameTest
    public void edgeOfViewNeverDependsOnASqueezedClass(TestContext context) {
        // every step a chunk in view needs before it can finish must count as near, out to the game's own dependency
        // reach for that step; structure starts in particular reach at least 8 chunks past the edge
        net.minecraft.world.chunk.ChunkGenerationStep full = net.minecraft.world.chunk.ChunkGenerationSteps.GENERATION
                .get(net.minecraft.world.chunk.ChunkStatus.FULL);
        for (int view : new int[]{2, 8, 12, 32}) {
            for (net.minecraft.world.chunk.ChunkStatus status : net.minecraft.world.chunk.ChunkStatus.createOrderedList()) {
                int needed = view + Math.max(0, full.getAdditionalLevel(status));
                int kind = status.getIndex();
                for (int d = 0; d <= needed; d++) {
                    context.assertTrue(net.sevenstars.middleearth.perf.GenTraffic.classFor(d, view, kind) == net.sevenstars.middleearth.perf.GenTraffic.NEAR,
                            status.getId() + " at " + d + " chunks (view " + view + ") counts as near");
                }
            }
            int starts = net.minecraft.world.chunk.ChunkStatus.STRUCTURE_STARTS.getIndex();
            context.assertTrue(net.sevenstars.middleearth.perf.GenTraffic.classFor(view + 8, view, starts) == net.sevenstars.middleearth.perf.GenTraffic.NEAR,
                    "structure starts 8 past the edge are near (view " + view + ")");
            int fullKind = net.minecraft.world.chunk.ChunkStatus.FULL.getIndex();
            context.assertTrue(net.sevenstars.middleearth.perf.GenTraffic.classFor(view + 2, view, fullKind) == net.sevenstars.middleearth.perf.GenTraffic.AHEAD,
                    "finished chunks just past view are ahead (view " + view + ")");
            context.assertTrue(net.sevenstars.middleearth.perf.GenTraffic.classFor(view + 11, view, fullKind) == net.sevenstars.middleearth.perf.GenTraffic.FAR,
                    "finished chunks well past view are far (view " + view + ")");
        }
        context.complete();
    }

    @GameTest
    public void reserveLeavesTheMainThreadsTheirCores(TestContext context) {
        context.assertTrue(Allocation.budget(8, true, true, -1) == 5, "singleplayer on 8 cores: render, server and system kept");
        context.assertTrue(Allocation.budget(8, false, true, -1) == 6, "dedicated server on 8 cores");
        context.assertTrue(Allocation.budget(4, true, true, -1) == 2, "singleplayer on 4 cores keeps no system core");
        context.assertTrue(Allocation.budget(2, true, true, -1) == 1, "never below one worker core");
        context.assertTrue(Allocation.budget(16, true, true, 4) == 12, "a set reserve replaces the automatic one");
        context.complete();
    }
}
