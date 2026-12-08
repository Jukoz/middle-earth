package net.sevenstars.middleearth.features.npcs.pathing;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.MinecraftServer;
import net.sevenstars.middleearth.features.world.performance.Performance;
import net.sevenstars.middleearth.features.world.performance.WorldProfiler;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The shared path queue. Everyday NPC path searches (routine walks, strolls and travel, bed walks, forage and hunt
 * roaming) ask take() first, and only the preset's path starts per tick go ahead, server-wide. Every NPC search counts
 * toward that total, but combat, fleeing, raids, prison and re-routing a walked path never ask, so they never wait.
 * A refused NPC is remembered for a few seconds, and while any are waiting half of each tick's starts are kept for them.
 */
public final class PathQueue {
    private static final Ledger SHARED = new Ledger();

    private PathQueue() {}

    public static void register() {
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> SHARED.clear());
    }

    /** True if this NPC may start an everyday path search now; a refusal means try again on a later think, never "unreachable". */
    public static boolean take(MobEntity npc) {
        MinecraftServer server = npc.getEntityWorld().getServer();
        if (server == null)
            return true;
        boolean granted = SHARED.take(npc.getUuid(), server.getTicks(), Performance.current().pathStartsPerTick);
        if (!granted)
            WorldProfiler.countRefusedPath();
        else if (npc.getNavigation() instanceof NpcNavigation navigation)
            navigation.prepaidTick = server.getTicks();
        return granted;
    }

    /** Called by every NPC path search; the first search after a granted take() was already counted by it. */
    static void countSearch(NpcNavigation navigation, MobEntity npc) {
        MinecraftServer server = npc.getEntityWorld().getServer();
        if (server == null)
            return;
        if (navigation.prepaidTick == server.getTicks()) {
            navigation.prepaidTick = -1;
            return;
        }
        SHARED.count(server.getTicks());
    }

    /** The queue's counting, apart from entities so tests can drive it. */
    public static final class Ledger {
        public static final int WAIT_MEMORY_TICKS = 60;

        private final Map<UUID, Integer> waiting = new HashMap<>();
        private int tick = Integer.MIN_VALUE;
        private int used = 0;
        private int waiterStarts = 0;

        public boolean take(UUID id, int now, int cap) {
            refresh(now);
            Integer waitedSince = waiting.get(id);
            int kept = waiting.isEmpty() ? 0 : Math.max(0, (cap + 1) / 2 - waiterStarts);
            boolean granted = waitedSince != null ? used < cap : used < cap - kept;
            if (granted) {
                used++;
                if (waitedSince != null) {
                    waiterStarts++;
                    waiting.remove(id);
                }
            } else if (waitedSince == null) {
                waiting.put(id, now);
            }
            return granted;
        }

        public void count(int now) {
            refresh(now);
            used++;
        }

        public int used(int now) {
            refresh(now);
            return used;
        }

        public boolean isWaiting(UUID id) {
            return waiting.containsKey(id);
        }

        public void clear() {
            waiting.clear();
            tick = Integer.MIN_VALUE;
            used = 0;
            waiterStarts = 0;
        }

        private void refresh(int now) {
            if (now == tick)
                return;
            tick = now;
            used = 0;
            waiterStarts = 0;
            waiting.values().removeIf(since -> now - since > WAIT_MEMORY_TICKS);
        }
    }
}
