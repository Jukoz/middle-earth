package net.sevenstars.middleearth.features.world.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.world.registry.WorldRegistries;

import java.util.List;
import java.util.Map;

/** The tunable numbers behind prosperity, strength, upkeep, tax and prices, from data/middle-earth/middle-earth/settlement_rules/default.json. */
public record SettlementRules(Prosperity prosperity, Target target, Strength strength, Upkeep upkeep, Money money, Pricing pricing) {
    public static final Identifier DEFAULT_ID = MiddleEarth.id("default");

    public record Prosperity(int start, int step, int rapidJump, int rapidDays, List<Integer> bands, double scaleMin, double scaleMax) {
        static final Codec<Prosperity> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("start", 30).forGetter(Prosperity::start),
                Codec.INT.optionalFieldOf("step", 2).forGetter(Prosperity::step),
                Codec.INT.optionalFieldOf("rapid_jump", 10).forGetter(Prosperity::rapidJump),
                Codec.INT.optionalFieldOf("rapid_days", 3).forGetter(Prosperity::rapidDays),
                Codec.INT.listOf().optionalFieldOf("bands", List.of(20, 40, 60, 80)).forGetter(Prosperity::bands),
                Codec.DOUBLE.optionalFieldOf("scale_min", 0.5).forGetter(Prosperity::scaleMin),
                Codec.DOUBLE.optionalFieldOf("scale_max", 1.5).forGetter(Prosperity::scaleMax)
        ).apply(i, Prosperity::new));
        static final Prosperity DEFAULT = new Prosperity(30, 2, 10, 3, List.of(20, 40, 60, 80), 0.5, 1.5);
    }

    public record Target(int foodMax, int foodDays, int jobsMax, int safetyMax, Map<String, Integer> safetyByTitle, int housingMax,
                         double housingSpareShare, int taxNeutral, int taxStep, int lowTaxCap, int unpaidUpkeep) {
        static final Map<String, Integer> SAFETY = Map.of("defenceless", 0, "weak", 5, "guarded", 10, "strong", 15, "fortified", 20);
        static final Codec<Target> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("food_max", 20).forGetter(Target::foodMax),
                Codec.INT.optionalFieldOf("food_days", 7).forGetter(Target::foodDays),
                Codec.INT.optionalFieldOf("jobs_max", 20).forGetter(Target::jobsMax),
                Codec.INT.optionalFieldOf("safety_max", 20).forGetter(Target::safetyMax),
                Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("safety_by_title", SAFETY).forGetter(Target::safetyByTitle),
                Codec.INT.optionalFieldOf("housing_max", 15).forGetter(Target::housingMax),
                Codec.DOUBLE.optionalFieldOf("housing_spare_share", 0.25).forGetter(Target::housingSpareShare),
                Codec.INT.optionalFieldOf("tax_neutral", 10).forGetter(Target::taxNeutral),
                Codec.INT.optionalFieldOf("tax_step", 2).forGetter(Target::taxStep),
                Codec.INT.optionalFieldOf("low_tax_cap", 20).forGetter(Target::lowTaxCap),
                Codec.INT.optionalFieldOf("unpaid_upkeep", -15).forGetter(Target::unpaidUpkeep)
        ).apply(i, Target::new));
        static final Target DEFAULT = new Target(20, 7, 20, 20, SAFETY, 15, 0.25, 10, 2, 20, -15);
    }

    public record Strength(int guard, int captain, List<String> guardJobs, List<String> captainJobs, List<Integer> expected, List<Double> titleShares) {
        static final Codec<Strength> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("guard", 2).forGetter(Strength::guard),
                Codec.INT.optionalFieldOf("captain", 5).forGetter(Strength::captain),
                Codec.STRING.listOf().optionalFieldOf("guard_jobs", List.of("guard", "gate_guard", "patrol")).forGetter(Strength::guardJobs),
                Codec.STRING.listOf().optionalFieldOf("captain_jobs", List.of("lord")).forGetter(Strength::captainJobs),
                Codec.INT.listOf().optionalFieldOf("expected", List.of(8, 15, 25, 40, 60)).forGetter(Strength::expected),
                Codec.DOUBLE.listOf().optionalFieldOf("title_shares", List.of(0.25, 0.6, 1.0, 1.5)).forGetter(Strength::titleShares)
        ).apply(i, Strength::new));
        static final Strength DEFAULT = new Strength(2, 5, List.of("guard", "gate_guard", "patrol"), List.of("lord"),
                List.of(8, 15, 25, 40, 60), List.of(0.25, 0.6, 1.0, 1.5));
    }

    public record Upkeep(int everyday, int skilled, int guard, int captain, List<Integer> overhead, List<String> skilledJobs,
                         int stopWorkDay, int desertDay, int desertEvery, int idleDay) {
        static final Codec<Upkeep> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("everyday", 2).forGetter(Upkeep::everyday),
                Codec.INT.optionalFieldOf("skilled", 4).forGetter(Upkeep::skilled),
                Codec.INT.optionalFieldOf("guard", 5).forGetter(Upkeep::guard),
                Codec.INT.optionalFieldOf("captain", 24).forGetter(Upkeep::captain),
                Codec.INT.listOf().optionalFieldOf("overhead", List.of(0, 3, 6, 12, 24)).forGetter(Upkeep::overhead),
                Codec.STRING.listOf().optionalFieldOf("skilled_jobs", List.of("smith")).forGetter(Upkeep::skilledJobs),
                Codec.INT.optionalFieldOf("stop_work_day", 1).forGetter(Upkeep::stopWorkDay),
                Codec.INT.optionalFieldOf("desert_day", 3).forGetter(Upkeep::desertDay),
                Codec.INT.optionalFieldOf("desert_every", 2).forGetter(Upkeep::desertEvery),
                Codec.INT.optionalFieldOf("idle_day", 7).forGetter(Upkeep::idleDay)
        ).apply(i, Upkeep::new));
        static final Upkeep DEFAULT = new Upkeep(2, 4, 5, 24, List.of(0, 3, 6, 12, 24), List.of("smith"), 1, 3, 2, 7);
    }

    public record Money(int npcTax, int tithe, int startDays) {
        static final Codec<Money> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("npc_tax", 5).forGetter(Money::npcTax),
                Codec.INT.optionalFieldOf("tithe", 5).forGetter(Money::tithe),
                Codec.INT.optionalFieldOf("start_days", 10).forGetter(Money::startDays)
        ).apply(i, Money::new));
        static final Money DEFAULT = new Money(5, 5, 10);
    }

    public record Pricing(double cheap, double dear, double glut, double scarce, int stockDays, double normalBase, double normalPerResident,
                          int producedDays, double nudgeStep, double nudgeMax, double nudgeFade, double sellShare, Map<String, Double> markups) {
        static final Map<String, Double> MARKUPS = Map.of("crafting", 1.1, "smelting", 1.15, "stonecutting", 1.1, "smithing", 1.25);
        static final Codec<Pricing> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.DOUBLE.optionalFieldOf("cheap", 0.85).forGetter(Pricing::cheap),
                Codec.DOUBLE.optionalFieldOf("dear", 1.2).forGetter(Pricing::dear),
                Codec.DOUBLE.optionalFieldOf("glut", 0.8).forGetter(Pricing::glut),
                Codec.DOUBLE.optionalFieldOf("scarce", 1.3).forGetter(Pricing::scarce),
                Codec.INT.optionalFieldOf("stock_days", 7).forGetter(Pricing::stockDays),
                Codec.DOUBLE.optionalFieldOf("normal_base", 8.0).forGetter(Pricing::normalBase),
                Codec.DOUBLE.optionalFieldOf("normal_per_resident", 1.0).forGetter(Pricing::normalPerResident),
                Codec.INT.optionalFieldOf("produced_days", 3).forGetter(Pricing::producedDays),
                Codec.DOUBLE.optionalFieldOf("nudge_step", 0.002).forGetter(Pricing::nudgeStep),
                Codec.DOUBLE.optionalFieldOf("nudge_max", 0.05).forGetter(Pricing::nudgeMax),
                Codec.DOUBLE.optionalFieldOf("nudge_fade", 0.25).forGetter(Pricing::nudgeFade),
                Codec.DOUBLE.optionalFieldOf("sell_share", 0.6).forGetter(Pricing::sellShare),
                Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).optionalFieldOf("markups", MARKUPS).forGetter(Pricing::markups)
        ).apply(i, Pricing::new));
        static final Pricing DEFAULT = new Pricing(0.85, 1.2, 0.8, 1.3, 7, 8.0, 1.0, 3, 0.002, 0.05, 0.25, 0.6, MARKUPS);
    }

    public static final Codec<SettlementRules> CODEC = RecordCodecBuilder.create(i -> i.group(
            Prosperity.CODEC.optionalFieldOf("prosperity", Prosperity.DEFAULT).forGetter(SettlementRules::prosperity),
            Target.CODEC.optionalFieldOf("target", Target.DEFAULT).forGetter(SettlementRules::target),
            Strength.CODEC.optionalFieldOf("strength", Strength.DEFAULT).forGetter(SettlementRules::strength),
            Upkeep.CODEC.optionalFieldOf("upkeep", Upkeep.DEFAULT).forGetter(SettlementRules::upkeep),
            Money.CODEC.optionalFieldOf("money", Money.DEFAULT).forGetter(SettlementRules::money),
            Pricing.CODEC.optionalFieldOf("pricing", Pricing.DEFAULT).forGetter(SettlementRules::pricing)
    ).apply(i, SettlementRules::new));

    public static final SettlementRules DEFAULT = new SettlementRules(Prosperity.DEFAULT, Target.DEFAULT, Strength.DEFAULT, Upkeep.DEFAULT, Money.DEFAULT, Pricing.DEFAULT);

    public static SettlementRules get(MinecraftServer server) {
        SettlementRules rules = server.getRegistryManager().getOrThrow(WorldRegistries.SETTLEMENT_RULES).get(DEFAULT_ID);
        return rules == null ? DEFAULT : rules;
    }
}
