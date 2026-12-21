package net.sevenstars.middleearth.features.world.settlement;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.special.structureManager.marker.MarkerKind;
import net.sevenstars.middleearth.features.npcs.classes.data.StationKind;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJobs;
import net.sevenstars.middleearth.features.world.economy.Prices;
import net.sevenstars.middleearth.features.world.performance.Performance;
import net.sevenstars.middleearth.features.world.registry.WorldRegistries;
import net.sevenstars.middleearth.features.world.save.WorldState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * What a settlement's day does: living residents no player is near enough to watch make their goods into the stores
 * copy (written into loaded chests by StoreSync), as long as the survey found where their job works; everyone eats one food,
 * tax comes in (less the faction's tithe), upkeep goes out (paid by the faction unless a player is steward),
 * timed effects count down, trade nudges fade and prosperity moves toward its target. Outposts only keep their strength.
 */
public final class SettlementDays {
    public enum Title { DEFENCELESS, WEAK, GUARDED, STRONG, FORTIFIED }

    public record Outcome(long production, long income, long tithe, long upkeep, boolean factionPaid, int eaten, int deserted) {
        static final Outcome NONE = new Outcome(0, 0, 0, 0, true, 0, 0);
    }

    public record Parts(int food, int jobs, int safety, int housing, int tax, int unpaid, int effects) {
        public int total() {
            return Math.clamp(food + jobs + safety + housing + tax + unpaid + effects, 0, 100);
        }
    }

    private SettlementDays() {}

    public static void register() {
        SettlementTicks.onDay(SettlementDays::onDay);
    }

    /** The record's numbers, starting them if it has none: prosperity from the rules, treasury worth some days of upkeep. */
    public static SettlementEconomy economyOf(SettlementRecord record, SettlementRules rules) {
        if (record.economy() == null)
            record.setEconomy(SettlementEconomy.start(rules, (long) rules.money().startDays() * upkeep(record, rules)));
        return record.economy();
    }

    private static void onDay(ServerWorld world, SettlementRecord record, long day) {
        MinecraftServer server = world.getServer();
        boolean loaded = world.isChunkLoaded(record.center().getX() >> 4, record.center().getZ() >> 4);
        Registry<JobOutput> outputs = server.getRegistryManager().getOrThrow(WorldRegistries.JOB_OUTPUT);
        Outcome outcome = runDay(record, Settlements.typeOf(server, record), SettlementRules.get(server),
                job -> outputs.get(MiddleEarth.id(job)), job -> canWork(server, record, job), isAttended(world, record));
        WorldState.get(server).addTithe(record.faction(), outcome.tithe());
        if (loaded)
            StoreSync.sync(world, record);
        Settlements.markChanged(world, record);
    }

    public static Outcome runDay(SettlementRecord record, @Nullable SettlementType type, SettlementRules rules,
                                 Function<String, @Nullable JobOutput> outputs, boolean attended) {
        return runDay(record, type, rules, outputs, job -> true, attended);
    }

    /**
     * attended: a player is near enough that the residents run their routines (full or reduced detail), so their own
     * work fills the stores and the tick adds none. working: whether a job has its workplace here.
     */
    public static Outcome runDay(SettlementRecord record, @Nullable SettlementType type, SettlementRules rules,
                                 Function<String, @Nullable JobOutput> outputs, Predicate<String> working, boolean attended) {
        SettlementEconomy economy = economyOf(record, rules);
        Prices.fade(economy, rules);
        if (record.kind() == SettlementType.Kind.OUTPOST)
            return Outcome.NONE;
        SettlementRules.Upkeep up = rules.upkeep();
        boolean stewarded = record.hasPlayerSteward();
        boolean idle = stewarded && economy.unpaidDays >= up.idleDay();

        long production = 0;
        if (!idle)
            for (var resident : record.residents().entrySet()) {
                JobOutput output = outputs.apply(resident.getKey());
                if (output == null || !working.test(resident.getKey()))
                    continue;
                production += (long) output.value() * resident.getValue();
                if (!attended)
                    output.items().forEach((item, count) -> economy.change(item, count * resident.getValue()));
            }

        int eaten = eat(economy, record.residentCount());

        long income = Math.round(production * economy.taxRate / 100.0 * scale(economy.prosperity, rules));
        long tithe = income * rules.money().tithe() / 100;
        economy.treasury += income - tithe;

        long upkeep = upkeep(record, rules);
        int deserted = 0;
        if (!stewarded) {
            economy.unpaidDays = 0;
        } else if (economy.treasury >= upkeep) {
            economy.treasury -= upkeep;
            economy.unpaidDays = 0;
        } else {
            economy.unpaidDays++;
            if (economy.unpaidDays >= up.desertDay() && (economy.unpaidDays - up.desertDay()) % up.desertEvery() == 0)
                deserted = desert(record, rules);
        }
        economy.lastIncome = income - tithe;
        economy.lastUpkeep = upkeep;

        int target = target(record, type, rules).total();
        if (Math.abs(target - economy.target) >= rules.prosperity().rapidJump())
            economy.rapidDays = rules.prosperity().rapidDays();
        else if (economy.rapidDays > 0)
            economy.rapidDays--;
        economy.target = target;
        int step = rules.prosperity().step();
        economy.prosperity = Math.clamp(economy.prosperity + Math.clamp(target - economy.prosperity, -step, step), 0, 100);

        List<SettlementEconomy.Effect> left = new ArrayList<>();
        for (SettlementEconomy.Effect effect : economy.effects)
            if (effect.days() > 1)
                left.add(new SettlementEconomy.Effect(effect.id(), effect.value(), effect.days() - 1));
        economy.effects.clear();
        economy.effects.addAll(left);
        return new Outcome(production, income, tithe, upkeep, !stewarded, eaten, deserted);
    }

    public static boolean isAttended(ServerWorld world, SettlementRecord record) {
        double range = Performance.current().reducedDetailRange;
        for (var player : world.getPlayers())
            if (!player.isSpectator() && player.squaredDistanceTo(record.center().toCenterPos()) <= range * range)
                return true;
        return false;
    }

    /** A job with stations or markers works only if the survey found one; open-air jobs (hunter, miner) always do. */
    public static boolean canWork(MinecraftServer server, SettlementRecord record, String job) {
        return !record.residentsCounted() || hasWorkplace(server, job, record.staff().workplaces());
    }

    public static boolean hasWorkplace(MinecraftServer server, String job, Collection<String> workplaces) {
        NpcJob found = NpcJobs.get(server.getRegistryManager(), MiddleEarth.id(job));
        if (found == null)
            found = NpcJobs.get(MiddleEarth.id(job));
        return found == null || worksWith(found.stations().stream().map(StationKind::asString).toList(),
                found.stationMarkers().stream().map(MarkerKind::asString).toList(), workplaces);
    }

    public static boolean worksWith(List<String> stations, List<String> markers, Collection<String> workplaces) {
        if (stations.isEmpty() && markers.isEmpty())
            return true;
        return stations.stream().anyMatch(workplaces::contains) || markers.stream().anyMatch(workplaces::contains);
    }

    public static Parts target(SettlementRecord record, @Nullable SettlementType type, SettlementRules rules) {
        SettlementEconomy economy = economyOf(record, rules);
        SettlementRules.Target t = rules.target();
        int residents = record.residentCount();
        int food = residents == 0 ? t.foodMax() : (int) (t.foodMax() * Math.min(1.0, foodCount(economy) / (double) residents / t.foodDays()));
        int expected = type == null ? 0 : type.staffingAt(record.stage()).values().stream().mapToInt(Integer::intValue).sum();
        if (record.beds() > 0)
            expected = Math.min(expected, record.beds());
        int jobs = expected == 0 ? t.jobsMax() : (int) (t.jobsMax() * Math.min(1.0, residents / (double) expected));
        int safety = t.safetyByTitle().getOrDefault(title(record, rules).name().toLowerCase(java.util.Locale.ROOT), 0);
        double neededSpare = residents * t.housingSpareShare();
        int housing = record.beds() == 0 || neededSpare <= 0 ? 0
                : (int) (t.housingMax() * Math.clamp((record.beds() - residents) / neededSpare, 0.0, 1.0));
        int rate = economy.taxRate;
        int tax = rate < t.taxNeutral() ? Math.min(t.lowTaxCap(), (t.taxNeutral() - rate) * t.taxStep()) : -(rate - t.taxNeutral()) * t.taxStep();
        int unpaid = economy.unpaidDays > 0 ? t.unpaidUpkeep() : 0;
        int effects = economy.effects.stream().mapToInt(SettlementEconomy.Effect::value).sum();
        return new Parts(food, jobs, safety, housing, tax, unpaid, effects);
    }

    public static int strength(SettlementRecord record, SettlementRules rules) {
        SettlementRules.Strength s = rules.strength();
        int points = 0;
        boolean captain = false;
        for (var resident : record.residents().entrySet()) {
            if (s.guardJobs().contains(resident.getKey()))
                points += s.guard() * resident.getValue();
            else if (s.captainJobs().contains(resident.getKey()))
                captain = true;
        }
        return points + (captain ? s.captain() : 0);
    }

    public static Title title(SettlementRecord record, SettlementRules rules) {
        List<Integer> expected = rules.strength().expected();
        double share = strength(record, rules) / (double) expected.get(Math.clamp(record.stage(), 0, expected.size() - 1));
        List<Double> shares = rules.strength().titleShares();
        for (int i = 0; i < shares.size(); i++)
            if (share < shares.get(i))
                return Title.values()[i];
        return Title.FORTIFIED;
    }

    public static long upkeep(SettlementRecord record, SettlementRules rules) {
        SettlementRules.Upkeep up = rules.upkeep();
        SettlementRules.Strength s = rules.strength();
        long total = 0;
        for (var resident : record.residents().entrySet()) {
            String job = resident.getKey();
            int each = s.guardJobs().contains(job) ? up.guard() : s.captainJobs().contains(job) ? up.captain()
                    : up.skilledJobs().contains(job) ? up.skilled() : up.everyday();
            total += (long) each * resident.getValue();
        }
        if (record.kind() == SettlementType.Kind.SETTLEMENT)
            total += up.overhead().get(Math.clamp(record.stage(), 0, up.overhead().size() - 1));
        return total;
    }

    public static String band(int prosperity, SettlementRules rules) {
        String[] names = {"Poor", "Modest", "Comfortable", "Prosperous", "Rich"};
        List<Integer> edges = rules.prosperity().bands();
        for (int i = 0; i < edges.size(); i++)
            if (prosperity < edges.get(i))
                return names[i];
        return names[Math.min(edges.size(), names.length - 1)];
    }

    /** From scale_min at 0 prosperity to scale_max at 100: tax yield, trader stock and purses use it. */
    public static double scale(int prosperity, SettlementRules rules) {
        return rules.prosperity().scaleMin() + (rules.prosperity().scaleMax() - rules.prosperity().scaleMin()) * prosperity / 100.0;
    }

    public static String trend(SettlementEconomy economy) {
        if (economy.target == economy.prosperity)
            return "Stable";
        String word = economy.target > economy.prosperity ? "Increasing" : "Falling";
        return economy.rapidDays > 0 ? word + " rapidly" : word;
    }

    public static int foodCount(SettlementEconomy economy) {
        int total = 0;
        for (var entry : economy.stores.entrySet())
            if (isFood(entry.getKey()))
                total += entry.getValue();
        return total;
    }

    private static boolean isFood(Identifier id) {
        return Registries.ITEM.containsId(id) && Registries.ITEM.get(id).getComponents().contains(DataComponentTypes.FOOD);
    }

    // Biggest piles first, one food per resident; whatever is short simply goes uneaten
    private static int eat(SettlementEconomy economy, int residents) {
        List<Map.Entry<Identifier, Integer>> foods = new ArrayList<>();
        for (var entry : economy.stores.entrySet())
            if (isFood(entry.getKey()))
                foods.add(Map.entry(entry.getKey(), entry.getValue()));
        foods.sort(Map.Entry.<Identifier, Integer>comparingByValue(Comparator.reverseOrder()));
        int eaten = 0;
        for (var food : foods) {
            int take = Math.min(food.getValue(), residents - eaten);
            economy.change(food.getKey(), -take);
            eaten += take;
            if (eaten >= residents)
                break;
        }
        return eaten;
    }

    private static int desert(SettlementRecord record, SettlementRules rules) {
        for (String job : rules.strength().guardJobs())
            if (record.residents().getOrDefault(job, 0) > 0) {
                record.changeResident(job, -1);
                return 1;
            }
        return 0;
    }
}
