package net.sevenstars.middleearth.features.world.event;

import java.util.*;
import java.util.function.Consumer;

/**
 * Routes player actions to global listeners (deeds, witnesses) and per-player ones (quests).
 * Sources check wants() before building an event. Server thread only.
 */
public final class WorldEventBus {
    private static final EnumMap<WorldEventType, List<Consumer<WorldEvent>>> GLOBAL = new EnumMap<>(WorldEventType.class);
    private static final Map<UUID, EnumMap<WorldEventType, List<Consumer<WorldEvent>>>> PER_PLAYER = new HashMap<>();
    private static final int[] PLAYER_COUNTS = new int[WorldEventType.values().length];

    public interface Subscription {
        void cancel();
    }

    private WorldEventBus() {}

    public static Subscription listen(WorldEventType type, Consumer<WorldEvent> listener) {
        GLOBAL.computeIfAbsent(type, t -> new ArrayList<>()).add(listener);
        return () -> {
            List<Consumer<WorldEvent>> list = GLOBAL.get(type);
            if (list != null)
                list.remove(listener);
        };
    }

    public static Subscription subscribe(UUID player, WorldEventType type, Consumer<WorldEvent> listener) {
        List<Consumer<WorldEvent>> list = PER_PLAYER.computeIfAbsent(player, p -> new EnumMap<>(WorldEventType.class))
                .computeIfAbsent(type, t -> new ArrayList<>());
        if (list.isEmpty())
            PLAYER_COUNTS[type.ordinal()]++;
        list.add(listener);
        return () -> {
            var byType = PER_PLAYER.get(player);
            List<Consumer<WorldEvent>> current = byType == null ? null : byType.get(type);
            if (current != null && current.remove(listener) && current.isEmpty()) {
                byType.remove(type);
                PLAYER_COUNTS[type.ordinal()]--;
            }
        };
    }

    public static void forget(UUID player) {
        var byType = PER_PLAYER.remove(player);
        if (byType != null)
            byType.keySet().forEach(type -> PLAYER_COUNTS[type.ordinal()]--);
    }

    public static void clearPlayers() {
        PER_PLAYER.clear();
        Arrays.fill(PLAYER_COUNTS, 0);
    }

    public static boolean wants(WorldEventType type, UUID player) {
        List<Consumer<WorldEvent>> global = GLOBAL.get(type);
        if (global != null && !global.isEmpty())
            return true;
        if (PLAYER_COUNTS[type.ordinal()] == 0)
            return false;
        var byType = PER_PLAYER.get(player);
        return byType != null && byType.containsKey(type);
    }

    public static void fire(WorldEvent event) {
        List<Consumer<WorldEvent>> global = GLOBAL.get(event.type());
        if (global != null)
            for (Consumer<WorldEvent> listener : List.copyOf(global))
                listener.accept(event);
        var byType = PER_PLAYER.get(event.player().getUuid());
        List<Consumer<WorldEvent>> own = byType == null ? null : byType.get(event.type());
        if (own != null)
            for (Consumer<WorldEvent> listener : List.copyOf(own))
                listener.accept(event);
    }
}
