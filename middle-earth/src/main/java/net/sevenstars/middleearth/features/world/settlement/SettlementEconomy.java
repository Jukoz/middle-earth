package net.sevenstars.middleearth.features.world.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A settlement's numbers: hidden prosperity and its target, treasury in copper, tax rate, unpaid upkeep days,
 * the copy of its store chests, the item changes still to be made to those chests, timed effects and the small
 * price nudges left by recent player trade.
 */
public class SettlementEconomy {
    public record Effect(String id, int value, int days) {
        public static final Codec<Effect> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("id").forGetter(Effect::id),
                Codec.INT.fieldOf("value").forGetter(Effect::value),
                Codec.INT.fieldOf("days").forGetter(Effect::days)
        ).apply(i, Effect::new));
    }

    private static final Codec<Map<Identifier, Integer>> ITEMS = Codec.unboundedMap(Identifier.CODEC, Codec.INT);

    public static final Codec<SettlementEconomy> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("prosperity").forGetter(e -> e.prosperity),
            Codec.INT.optionalFieldOf("target", 0).forGetter(e -> e.target),
            Codec.INT.optionalFieldOf("rapid_days", 0).forGetter(e -> e.rapidDays),
            Codec.LONG.optionalFieldOf("treasury", 0L).forGetter(e -> e.treasury),
            Codec.INT.optionalFieldOf("tax_rate", 5).forGetter(e -> e.taxRate),
            Codec.INT.optionalFieldOf("unpaid_days", 0).forGetter(e -> e.unpaidDays),
            ITEMS.optionalFieldOf("stores", Map.of()).forGetter(e -> e.stores),
            ITEMS.optionalFieldOf("pending", Map.of()).forGetter(e -> e.pending),
            Effect.CODEC.listOf().optionalFieldOf("effects", List.of()).forGetter(e -> e.effects),
            Codec.LONG.optionalFieldOf("last_income", 0L).forGetter(e -> e.lastIncome),
            Codec.LONG.optionalFieldOf("last_upkeep", 0L).forGetter(e -> e.lastUpkeep),
            Codec.unboundedMap(Identifier.CODEC, Codec.DOUBLE).optionalFieldOf("nudges", Map.of()).forGetter(e -> e.nudges)
    ).apply(i, SettlementEconomy::new));

    public int prosperity;
    public int target;
    public int rapidDays;
    public long treasury;
    public int taxRate;
    public int unpaidDays;
    public final Map<Identifier, Integer> stores = new HashMap<>();
    public final Map<Identifier, Integer> pending = new HashMap<>();
    public final List<Effect> effects = new ArrayList<>();
    public long lastIncome;
    public long lastUpkeep;
    public final Map<Identifier, Double> nudges = new HashMap<>();

    public SettlementEconomy(int prosperity, int target, int rapidDays, long treasury, int taxRate, int unpaidDays,
                             Map<Identifier, Integer> stores, Map<Identifier, Integer> pending, List<Effect> effects, long lastIncome, long lastUpkeep,
                             Map<Identifier, Double> nudges) {
        this.prosperity = prosperity;
        this.target = target;
        this.rapidDays = rapidDays;
        this.treasury = treasury;
        this.taxRate = taxRate;
        this.unpaidDays = unpaidDays;
        this.stores.putAll(stores);
        this.pending.putAll(pending);
        this.effects.addAll(effects);
        this.lastIncome = lastIncome;
        this.lastUpkeep = lastUpkeep;
        this.nudges.putAll(nudges);
    }

    public static SettlementEconomy start(SettlementRules rules, long treasury) {
        return new SettlementEconomy(rules.prosperity().start(), rules.prosperity().start(), 0, treasury, rules.money().npcTax(), 0,
                Map.of(), Map.of(), List.of(), 0, 0, Map.of());
    }

    /** Adds to (or with a negative count takes from) the copy, and remembers the change for the real chests. */
    public void change(Identifier item, int count) {
        if (count == 0)
            return;
        stores.merge(item, count, Integer::sum);
        if (stores.get(item) <= 0)
            stores.remove(item);
        pending.merge(item, count, Integer::sum);
        if (pending.get(item) == 0)
            pending.remove(item);
    }

    public int count(Identifier item) {
        return stores.getOrDefault(item, 0);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof SettlementEconomy e && prosperity == e.prosperity && target == e.target && rapidDays == e.rapidDays
                && treasury == e.treasury && taxRate == e.taxRate && unpaidDays == e.unpaidDays && stores.equals(e.stores)
                && pending.equals(e.pending) && effects.equals(e.effects) && lastIncome == e.lastIncome && lastUpkeep == e.lastUpkeep
                && nudges.equals(e.nudges);
    }

    @Override
    public int hashCode() {
        return prosperity * 31 + Long.hashCode(treasury);
    }
}
