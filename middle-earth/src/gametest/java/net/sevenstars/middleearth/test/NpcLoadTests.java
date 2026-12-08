package net.sevenstars.middleearth.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.entity.EntitiesME;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.ai.NpcDetail;
import net.sevenstars.middleearth.features.npcs.ai.NpcDetail.Band;
import net.sevenstars.middleearth.features.npcs.pathing.PathQueue;
import net.sevenstars.middleearth.features.world.performance.Performance;
import net.sevenstars.middleearth.features.world.performance.PerformancePreset;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** World Update stage 1e tests: NPC detail by distance and the shared path queue. */
public class NpcLoadTests {
    @GameTest
    public void bandsFollowThePreset(TestContext context) {
        PerformancePreset standard = PerformancePreset.STANDARD;
        context.assertEquals(Band.FULL, NpcDetail.byDistance(48 * 48, standard), "full detail out to 48");
        context.assertEquals(Band.REDUCED, NpcDetail.byDistance(48.1 * 48.1, standard), "reduced past 48");
        context.assertEquals(Band.REDUCED, NpcDetail.byDistance(96 * 96, standard), "reduced out to 96");
        context.assertEquals(Band.HELD, NpcDetail.byDistance(96.1 * 96.1, standard), "held past 96");
        context.assertEquals(Band.HELD, NpcDetail.byDistance(Double.MAX_VALUE, standard), "held with no player at all");
        context.assertEquals(Band.REDUCED, NpcDetail.byDistance(40 * 40, PerformancePreset.LOW), "Low: reduced past 32");
        context.assertEquals(Band.FULL, NpcDetail.byDistance(60 * 60, PerformancePreset.HIGH), "High: full out to 64");
        context.complete();
    }

    @GameTest
    public void exceptionsAndLeadersDecideFirst(TestContext context) {
        PerformancePreset standard = PerformancePreset.STANDARD;
        context.assertEquals(Band.FULL, NpcDetail.choose(500 * 500, standard, true, null), "a fight is full detail anywhere");
        context.assertEquals(Band.FULL, NpcDetail.choose(500 * 500, standard, true, Band.HELD), "an exception beats the leader's band");
        context.assertEquals(Band.REDUCED, NpcDetail.choose(10 * 10, standard, false, Band.REDUCED), "a follower keeps to its leader's band");
        context.assertEquals(Band.HELD, NpcDetail.choose(10 * 10, standard, false, Band.HELD), "a held leader holds its party");
        context.complete();
    }

    @GameTest
    public void queueCapsStartsEachTick(TestContext context) {
        PathQueue.Ledger ledger = new PathQueue.Ledger();
        int granted = 0;
        for (int i = 0; i < 12; i++)
            if (ledger.take(UUID.randomUUID(), 0, 8))
                granted++;
        context.assertEquals(8, granted, "8 starts in one tick");
        context.assertTrue(ledger.take(UUID.randomUUID(), 1, 8), "a new tick has fresh starts");
        context.complete();
    }

    @GameTest
    public void refusedNpcsGoFirst(TestContext context) {
        PathQueue.Ledger ledger = new PathQueue.Ledger();
        List<UUID> refused = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            UUID id = UUID.randomUUID();
            if (!ledger.take(id, 0, 8))
                refused.add(id);
        }
        context.assertEquals(4, refused.size(), "4 refused on the first tick");
        context.assertTrue(ledger.isWaiting(refused.getFirst()), "a refused npc is remembered");
        int newcomers = 0;
        for (int i = 0; i < 8; i++)
            if (ledger.take(UUID.randomUUID(), 1, 8))
                newcomers++;
        context.assertEquals(4, newcomers, "half the starts are kept while npcs wait");
        for (UUID id : refused)
            context.assertTrue(ledger.take(id, 1, 8), "a waiting npc gets a kept start");
        context.assertTrue(!ledger.isWaiting(refused.getFirst()), "a served npc stops waiting");
        context.complete();
    }

    @GameTest
    public void unqueuedSearchesCountButNeverWait(TestContext context) {
        PathQueue.Ledger ledger = new PathQueue.Ledger();
        for (int i = 0; i < 9; i++)
            ledger.count(0);
        context.assertEquals(9, ledger.used(0), "combat and re-routing searches go past the cap");
        context.assertTrue(!ledger.take(UUID.randomUUID(), 0, 8), "but they use up the everyday starts");
        context.complete();
    }

    @GameTest
    public void waitersAreForgotten(TestContext context) {
        PathQueue.Ledger ledger = new PathQueue.Ledger();
        for (int i = 0; i < 8; i++)
            ledger.take(UUID.randomUUID(), 0, 8);
        UUID late = UUID.randomUUID();
        context.assertTrue(!ledger.take(late, 0, 8), "refused when full");
        ledger.used(PathQueue.Ledger.WAIT_MEMORY_TICKS + 1);
        context.assertTrue(!ledger.isWaiting(late), "an npc that never came back is dropped");
        int granted = 0;
        for (int i = 0; i < 8; i++)
            if (ledger.take(UUID.randomUUID(), PathQueue.Ledger.WAIT_MEMORY_TICKS + 1, 8))
                granted++;
        context.assertEquals(8, granted, "with nobody waiting no starts are kept back");
        context.complete();
    }

    // Other tests may leave mock players about, so the expected band comes from the real nearest distance
    @GameTest(maxTicks = 60)
    public void npcBandFollowsDistanceUntilAttacked(TestContext context) {
        NpcEntity npc = context.spawnEntity(EntitiesME.NPC, new BlockPos(1, 2, 1));
        // A classless npc removes itself where no biome gives it one, and a monster-group mob with no player near despawns
        npc.prepareNpcIdentifier(Identifier.of("middle-earth", "longbeards.erebor.militia"));
        npc.setPersistent();
        context.runAtTick(25, () -> {
            context.assertTrue(npc.isAlive(), "the npc is still there");
            Band expected = NpcDetail.byDistance(NpcDetail.nearestPlayerSquared(npc), Performance.current());
            context.assertEquals(expected, npc.getDetail(), "band from the nearest player's distance");
            if (expected == Band.HELD)
                context.assertTrue(npc.getNavigation().isIdle(), "a held npc doesn't walk");
            // What a hit from a living attacker records, shields or not
            npc.setAttacker(context.spawnEntity(EntityType.ZOMBIE, new BlockPos(3, 2, 3)));
        });
        context.runAtTick(27, () -> {
            context.assertEquals(Band.FULL, npc.getDetail(), "being attacked brings full detail at once");
            context.complete();
        });
    }
}
