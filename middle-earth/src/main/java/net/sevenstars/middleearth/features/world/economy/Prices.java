package net.sevenstars.middleearth.features.world.economy;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.world.registry.WorldRegistries;
import net.sevenstars.middleearth.features.world.settlement.JobOutput;
import net.sevenstars.middleearth.features.world.settlement.SettlementDays;
import net.sevenstars.middleearth.features.world.settlement.SettlementEconomy;
import net.sevenstars.middleearth.features.world.settlement.SettlementRecord;
import net.sevenstars.middleearth.features.world.settlement.SettlementRules;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.Function;

/**
 * A settlement's price for an item: base value x the faction's cheap/dear list x local supply x recent player trade
 * x standing x war. Buyers pay that plus the settlement's tax; sellers get sell_share of it, so the same place never
 * pays out more than it charges. Goods worth under a copper are sold in lots that come to at least one coin.
 */
public final class Prices {
    public enum Side { BUY, SELL }

    public record Parts(double base, double faction, double supply, double nudge, double standing, double war) {
        public double unit() {
            return base * faction * supply * nudge * standing * war;
        }
    }

    /** lot items change hands for copper, of which tax goes to the treasury (buying only). */
    public record Quote(Side side, int lot, long copper, long tax, Parts parts) {}

    /** Standing and war are 1.0 until reputation and warfare are built. */
    public record Inputs(ItemValues values, SettlementRules rules, Function<String, @Nullable JobOutput> outputs, double standing, double war) {
        public static Inputs of(MinecraftServer server) {
            Registry<JobOutput> outputs = server.getRegistryManager().getOrThrow(WorldRegistries.JOB_OUTPUT);
            return new Inputs(ItemValues.get(), SettlementRules.get(server), job -> outputs.get(MiddleEarth.id(job)), 1.0, 1.0);
        }
    }

    private static final double EPSILON = 1e-9;

    private Prices() {}

    public static Optional<Quote> quote(Inputs in, SettlementRecord record, Item item, Side side) {
        if (!in.values().tradable(item))
            return Optional.empty();
        SettlementRules.Pricing p = in.rules().pricing();
        SettlementEconomy economy = SettlementDays.economyOf(record, in.rules());
        ItemValues.Lists lists = in.values().lists(record.faction());
        double faction = (lists.cheap().contains(item) ? p.cheap() : 1.0) * (lists.dear().contains(item) ? p.dear() : 1.0);
        double nudge = 1.0 + economy.nudges.getOrDefault(Registries.ITEM.getId(item), 0.0);
        Parts parts = new Parts(in.values().value(item).getAsDouble(), faction, supply(record, economy, item, p, in.outputs()),
                nudge, in.standing(), in.war());
        double unit = parts.unit();
        if (side == Side.BUY) {
            int lot = unit >= 1 ? 1 : (int) Math.ceil(1 / unit - EPSILON);
            long goods = Math.max(1, Math.round(unit * lot));
            long tax = Math.round(goods * economy.taxRate / 100.0);
            return Optional.of(new Quote(side, lot, goods + tax, tax, parts));
        }
        double paid = unit * p.sellShare();
        int lot = paid >= 1 ? 1 : (int) Math.ceil(1 / paid - EPSILON);
        return Optional.of(new Quote(side, lot, (long) Math.floor(paid * lot + EPSILON), 0, parts));
    }

    /**
     * Stock against what the settlement wants: food against a week of meals for everyone, other goods against a
     * normal amount for its size; goods it makes itself count a few days' making as stock. Half the wanted amount
     * or less runs up toward scarce, twice or more down to glut, exactly enough is 1.
     */
    public static double supply(SettlementRecord record, SettlementEconomy economy, Item item, SettlementRules.Pricing p,
                                Function<String, @Nullable JobOutput> outputs) {
        Identifier id = Registries.ITEM.getId(item);
        int residents = record.residentCount();
        boolean food = item.getComponents().contains(DataComponentTypes.FOOD);
        double have = food ? SettlementDays.foodCount(economy) : economy.count(id);
        double wanted = food ? residents * (double) p.stockDays() : p.normalBase() + p.normalPerResident() * residents;
        for (var resident : record.residents().entrySet()) {
            JobOutput output = outputs.apply(resident.getKey());
            if (output != null)
                have += output.items().getOrDefault(id, 0) * resident.getValue() * (double) p.producedDays();
        }
        if (wanted <= 0)
            return 1.0;
        double ratio = have / wanted;
        return ratio <= 1 ? p.scarce() + (1 - p.scarce()) * ratio : Math.max(p.glut(), 1 + (p.glut() - 1) * (ratio - 1));
    }

    /** Player trade nudges the price: buying from the settlement makes the item a little dearer, selling to it cheaper. */
    public static void recordTrade(SettlementRecord record, SettlementRules rules, Item item, int count, Side side) {
        SettlementRules.Pricing p = rules.pricing();
        SettlementEconomy economy = SettlementDays.economyOf(record, rules);
        double change = p.nudgeStep() * count * (side == Side.BUY ? 1 : -1);
        Identifier id = Registries.ITEM.getId(item);
        economy.nudges.put(id, Math.clamp(economy.nudges.getOrDefault(id, 0.0) + change, -p.nudgeMax(), p.nudgeMax()));
    }

    /** Daily: every nudge loses nudge_fade of itself and tiny ones are dropped. */
    public static void fade(SettlementEconomy economy, SettlementRules rules) {
        double keep = 1 - rules.pricing().nudgeFade();
        economy.nudges.replaceAll((id, v) -> v * keep);
        economy.nudges.values().removeIf(v -> Math.abs(v) < 0.0005);
    }
}
