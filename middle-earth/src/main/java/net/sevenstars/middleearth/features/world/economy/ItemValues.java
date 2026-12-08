package net.sevenstars.middleearth.features.world.economy;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.item.Item;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.features.world.registry.WorldRegistries;
import net.sevenstars.middleearth.item.ResourceItemsME;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;

/**
 * Every item's base value in copper, resolved from the item_value data at server start and datapack reload, plus each
 * faction's cheap and dear goods from faction_trade. Hand-set item entries beat hand-set tag entries, which beat
 * computed ones. Coins are worth 1, 12 and 240 copper but are money, not goods.
 */
public final class ItemValues {
    public record Lists(Set<Item> cheap, Set<Item> dear) {
        static final Lists NONE = new Lists(Set.of(), Set.of());
    }

    public static final ItemValues EMPTY = new ItemValues(Map.of(), Map.of(), Set.of(), Map.of());
    private static ItemValues current = EMPTY;

    private final Map<Item, Double> hand;
    private final Map<Item, Double> computed;
    private final Set<Item> unsellable;
    private final Map<Identifier, Lists> factions;

    public ItemValues(Map<Item, Double> hand, Map<Item, Double> computed, Set<Item> unsellable, Map<Identifier, Lists> factions) {
        this.hand = Map.copyOf(hand);
        this.computed = Map.copyOf(computed);
        this.unsellable = Set.copyOf(unsellable);
        this.factions = Map.copyOf(factions);
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> current = load(server.getRegistryManager()));
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> current = load(server.getRegistryManager()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> current = EMPTY);
    }

    public static ItemValues get() {
        return current;
    }

    public OptionalDouble value(Item item) {
        long coin = coinValue(item);
        if (coin > 0)
            return OptionalDouble.of(coin);
        Double value = hand.get(item);
        if (value == null)
            value = computed.get(item);
        return value == null ? OptionalDouble.empty() : OptionalDouble.of(value);
    }

    /** Valued, not a coin and not on an unsellable list. */
    public boolean tradable(Item item) {
        return coinValue(item) == 0 && !unsellable.contains(item) && value(item).isPresent();
    }

    public boolean unsellable(Item item) {
        return unsellable.contains(item);
    }

    public Map<Item, Double> hand() {
        return hand;
    }

    public Lists lists(Identifier faction) {
        return factions.getOrDefault(faction, Lists.NONE);
    }

    public static long coinValue(Item item) {
        if (item == ResourceItemsME.COPPER_COIN)
            return 1;
        if (item == ResourceItemsME.SILVER_COIN)
            return Coins.COPPER_PER_SILVER;
        if (item == ResourceItemsME.GOLD_COIN)
            return Coins.COPPER_PER_GOLD;
        return 0;
    }

    public static ItemValues load(DynamicRegistryManager registries) {
        Map<Item, Double> computed = new HashMap<>(), tagged = new HashMap<>(), named = new HashMap<>();
        Set<Item> unsellable = new HashSet<>();
        var files = new ArrayList<>(registries.getOrThrow(WorldRegistries.ITEM_VALUE).getEntrySet());
        files.sort(Comparator.comparing(e -> e.getKey().getValue()));
        for (var file : files) {
            ItemValueList list = file.getValue();
            list.values().forEach((selector, value) -> {
                Map<Item, Double> into = list.computed() ? computed : selector.startsWith("#") ? tagged : named;
                select(selector).forEach(item -> into.put(item, value));
            });
            list.unsellable().forEach(selector -> unsellable.addAll(select(selector)));
        }
        tagged.putAll(named);
        Map<Identifier, Lists> factions = new HashMap<>();
        for (FactionTrade trade : registries.getOrThrow(WorldRegistries.FACTION_TRADE)) {
            Lists old = factions.getOrDefault(trade.faction(), Lists.NONE);
            Set<Item> cheap = new HashSet<>(old.cheap()), dear = new HashSet<>(old.dear());
            trade.cheap().forEach(selector -> cheap.addAll(select(selector)));
            trade.dear().forEach(selector -> dear.addAll(select(selector)));
            factions.put(trade.faction(), new Lists(Set.copyOf(cheap), Set.copyOf(dear)));
        }
        return new ItemValues(tagged, computed, unsellable, factions);
    }

    /** The items an "id" or "#tag" selector names; unknown ones name nothing. */
    public static List<Item> select(String selector) {
        List<Item> items = new ArrayList<>();
        if (selector.startsWith("#")) {
            Identifier id = Identifier.tryParse(selector.substring(1));
            if (id != null)
                Registries.ITEM.iterateEntries(TagKey.of(RegistryKeys.ITEM, id)).forEach(entry -> items.add(entry.value()));
        } else {
            Identifier id = Identifier.tryParse(selector);
            if (id != null && Registries.ITEM.containsId(id))
                items.add(Registries.ITEM.get(id));
        }
        return items;
    }

    /** Why a selector names nothing, or null if it is fine. */
    public static @Nullable String checkSelector(String selector) {
        if (selector.startsWith("#")) {
            Identifier id = Identifier.tryParse(selector.substring(1));
            if (id == null || Registries.ITEM.getOptional(TagKey.of(RegistryKeys.ITEM, id)).isEmpty())
                return "unknown item tag " + selector;
            return null;
        }
        Identifier id = Identifier.tryParse(selector);
        return id == null || !Registries.ITEM.containsId(id) ? "unknown item " + selector : null;
    }
}
