package net.sevenstars.middleearth.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.test.TestContext;
import net.sevenstars.middleearth.perf.cpu.Gate;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The permit gate the chunk savers, the cold packer and the client pools wait at: with no limit nothing waits; with a limit no more than
 * that many jobs run at once; a limit of zero holds new jobs back until permits are given; raising the limit lets
 * waiting jobs go straight away; a wrapped pool follows the same permits.
 */
public class CoreBudgetGateTests {
    @GameTest
    public void gateHoldsJobsToItsPermits(TestContext context) {
        try {
            Gate gate = new Gate();
            context.assertTrue(gate.run(() -> 1) == 1, "with no limit a job runs straight away");

            gate.limit(2);
            AtomicInteger inside = new AtomicInteger(), most = new AtomicInteger();
            CountDownLatch done = new CountDownLatch(6);
            for (int i = 0; i < 6; i++) {
                Thread t = new Thread(() -> {
                    gate.run(() -> {
                        most.accumulateAndGet(inside.incrementAndGet(), Math::max);
                        sleep(40);
                        inside.decrementAndGet();
                        return null;
                    });
                    done.countDown();
                });
                t.setDaemon(true);
                t.start();
            }
            context.assertTrue(done.await(10, TimeUnit.SECONDS), "every job finishes");
            context.assertTrue(most.get() <= 2, "never more than 2 at once (saw " + most.get() + ")");

            gate.limit(0);
            CountDownLatch started = new CountDownLatch(1);
            Thread held = new Thread(() -> gate.run(() -> {
                started.countDown();
                return null;
            }));
            held.setDaemon(true);
            held.start();
            context.assertFalse(started.await(300, TimeUnit.MILLISECONDS), "a limit of zero holds a new job back");
            context.assertTrue(gate.waiting() == 1, "the held job counts as waiting");
            gate.limit(1);
            context.assertTrue(started.await(2, TimeUnit.SECONDS), "raising the limit lets it go");
            held.join(2000);
            context.assertTrue(gate.running() == 0 && gate.waiting() == 0, "every permit is back");
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        context.complete();
    }

    // a wrapped pool with more threads than permits runs no more tasks at once than the permits allow, counts the
    // tasks it is holding as waiting, and runs everything once the limit is lifted
    @GameTest
    public void wrappedPoolFollowsItsPermits(TestContext context) {
        java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(4, r -> {
            Thread t = new Thread(r, "gate test pool");
            t.setDaemon(true);
            return t;
        });
        try {
            Gate gate = new Gate();
            java.util.concurrent.ExecutorService gated = gate.wrap(pool);
            gate.limit(1);
            AtomicInteger inside = new AtomicInteger(), most = new AtomicInteger();
            CountDownLatch done = new CountDownLatch(8);
            for (int i = 0; i < 8; i++) {
                gated.execute(() -> {
                    most.accumulateAndGet(inside.incrementAndGet(), Math::max);
                    sleep(30);
                    inside.decrementAndGet();
                    done.countDown();
                });
            }
            sleep(10);
            context.assertTrue(gate.waiting() >= 5, "held tasks count as waiting (saw " + gate.waiting() + ")");
            gate.limit(Integer.MAX_VALUE);
            context.assertTrue(done.await(10, TimeUnit.SECONDS), "every task finishes");
            // a task counts down just before it hands its permit back
            for (int i = 0; i < 100 && gate.running() > 0; i++) sleep(10);
            context.assertTrue(gate.running() == 0 && gate.waiting() == 0, "every permit is back");
            // with one permit only the first task ran alone; after the limit lifted up to four could run together
            context.assertTrue(most.get() <= 4, "never more than the pool's threads at once (saw " + most.get() + ")");

            gate.limit(1);
            most.set(0);
            CountDownLatch again = new CountDownLatch(6);
            for (int i = 0; i < 6; i++) {
                gated.execute(() -> {
                    most.accumulateAndGet(inside.incrementAndGet(), Math::max);
                    sleep(20);
                    inside.decrementAndGet();
                    again.countDown();
                });
            }
            context.assertTrue(again.await(10, TimeUnit.SECONDS), "held to one permit, every task still finishes");
            context.assertTrue(most.get() == 1, "one permit, one task at a time (saw " + most.get() + ")");

            // a pool that only holds some tasks lets the others through even with no permits at all
            gate.limit(0);
            java.util.concurrent.ExecutorService picky = gate.wrap(pool, task -> task instanceof java.util.concurrent.CompletableFuture.AsynchronousCompletionTask);
            CountDownLatch free = new CountDownLatch(1);
            picky.execute(free::countDown);
            java.util.concurrent.CompletableFuture<Integer> held = java.util.concurrent.CompletableFuture.supplyAsync(() -> 1, picky);
            context.assertTrue(free.await(2, TimeUnit.SECONDS), "a task the gate doesn't hold runs at once");
            sleep(200);
            context.assertFalse(held.isDone(), "a held task waits for a permit");
            gate.limit(1);
            context.assertTrue(held.get(2, TimeUnit.SECONDS) == 1, "and runs once one is given");
        } catch (InterruptedException | java.util.concurrent.ExecutionException | java.util.concurrent.TimeoutException e) {
            throw new RuntimeException(e);
        } finally {
            pool.shutdownNow();
        }
        context.complete();
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
