package net.sevenstars.middleearth.features.world.settlement;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Decides when each settlement's day comes and runs due days under a time budget. A settlement's day starts at
 * its own offset into the world's day. Settlements nobody has visited for a while pause; when visited again they
 * catch up the days they missed, at most CATCH_UP_DAYS, one day per step through the same queue. Due checks can be
 * spread over several ticks with scanStep, and settlements whose saved area is still loading wait their turn.
 */
public class TickScheduler {
    public static final int DAY_TICKS = 24000;
    public static final int CATCH_UP_DAYS = 30;
    public static final long PAUSE_AFTER = 3L * 24 * 60 * 60 * 20;

    @FunctionalInterface
    public interface DayRunner {
        /** Runs one day for a settlement; false if its record no longer exists. */
        boolean run(UUID id, long day);
    }

    private final Map<UUID, SettlementSchedule.Entry> entries;
    private final Runnable markDirty;
    private final Deque<UUID> queue = new ArrayDeque<>();
    private final Set<UUID> queued = new HashSet<>();
    private final List<UUID> order = new ArrayList<>();
    private boolean orderDirty = true;
    private int cursor = 0;

    public TickScheduler(Map<UUID, SettlementSchedule.Entry> entries, Runnable markDirty) {
        this.entries = entries;
        this.markDirty = markDirty;
    }

    public static long dayAt(long timeOfDay, int offset) {
        return Math.floorDiv(timeOfDay - offset, DAY_TICKS);
    }

    public static int offsetOf(UUID id) {
        return Math.floorMod(id.hashCode(), DAY_TICKS);
    }

    public SettlementSchedule.Entry entry(UUID id) {
        return entries.get(id);
    }

    public void track(UUID id, long timeOfDay, long running) {
        if (entries.containsKey(id))
            return;
        int offset = offsetOf(id);
        entries.put(id, new SettlementSchedule.Entry(offset, dayAt(timeOfDay, offset), running, false));
        orderDirty = true;
        markDirty.run();
    }

    public void visit(UUID id, long running) {
        SettlementSchedule.Entry entry = entries.get(id);
        if (entry == null)
            return;
        entry.lastVisit = running;
        entry.paused = false;
        markDirty.run();
    }

    public int scan(long timeOfDay, long running) {
        return scanStep(timeOfDay, running, entries.size());
    }

    /** Checks the next `count` settlements in turn: pauses ones left unvisited, resyncs ones whose clock went backwards, queues the ones due. */
    public int scanStep(long timeOfDay, long running, int count) {
        if (orderDirty) {
            order.clear();
            order.addAll(entries.keySet());
            orderDirty = false;
        }
        int added = 0;
        for (int i = 0; i < count && !order.isEmpty(); i++) {
            if (cursor >= order.size())
                cursor = 0;
            UUID id = order.get(cursor++);
            SettlementSchedule.Entry entry = entries.get(id);
            if (entry == null)
                continue;
            if (!entry.paused && running - entry.lastVisit > PAUSE_AFTER) {
                entry.paused = true;
                markDirty.run();
            }
            long day = dayAt(timeOfDay, entry.offset);
            if (day < entry.lastDay) {
                entry.lastDay = day;
                markDirty.run();
            } else if (day > entry.lastDay && !entry.paused && queued.add(id)) {
                queue.addLast(id);
                added++;
            }
        }
        return added;
    }

    public int run(long timeOfDay, long budgetNanos, DayRunner runner) {
        return run(timeOfDay, budgetNanos, id -> true, runner);
    }

    /** Runs queued days, one day per settlement per step, until the budget is spent; always at least one. Settlements not ready wait for the next call. */
    public int run(long timeOfDay, long budgetNanos, Predicate<UUID> ready, DayRunner runner) {
        long start = System.nanoTime();
        int ran = 0;
        List<UUID> waiting = new ArrayList<>();
        while (!queue.isEmpty() && (ran == 0 || System.nanoTime() - start < budgetNanos)) {
            UUID id = queue.pollFirst();
            SettlementSchedule.Entry entry = entries.get(id);
            if (entry == null || entry.paused) {
                queued.remove(id);
                continue;
            }
            if (!ready.test(id)) {
                waiting.add(id);
                continue;
            }
            long day = dayAt(timeOfDay, entry.offset);
            if (day - entry.lastDay > CATCH_UP_DAYS)
                entry.lastDay = day - CATCH_UP_DAYS;
            if (entry.lastDay < day) {
                entry.lastDay++;
                ran++;
                if (!runner.run(id, entry.lastDay)) {
                    entries.remove(id);
                    queued.remove(id);
                    orderDirty = true;
                    markDirty.run();
                    continue;
                }
                markDirty.run();
            }
            if (entry.lastDay < day)
                queue.addLast(id);
            else
                queued.remove(id);
        }
        waiting.forEach(queue::addLast);
        return ran;
    }

    public int size() {
        return entries.size();
    }

    public int queued() {
        return queue.size();
    }

    public void forget(UUID id) {
        entries.remove(id);
        queue.remove(id);
        queued.remove(id);
        orderDirty = true;
        markDirty.run();
    }
}
