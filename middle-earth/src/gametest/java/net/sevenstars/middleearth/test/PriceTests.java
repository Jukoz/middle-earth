package net.sevenstars.middleearth.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.features.world.economy.ItemValues;
import net.sevenstars.middleearth.features.world.economy.Prices;
import net.sevenstars.middleearth.features.world.economy.ValueRollup;
import net.sevenstars.middleearth.features.world.registry.WorldDataValidator;
import net.sevenstars.middleearth.features.world.settlement.JobOutput;
import net.sevenstars.middleearth.features.world.settlement.SettlementDays;
import net.sevenstars.middleearth.features.world.settlement.SettlementEconomy;
import net.sevenstars.middleearth.features.world.settlement.SettlementRecord;
import net.sevenstars.middleearth.features.world.settlement.SettlementRules;
import net.sevenstars.middleearth.features.world.settlement.SettlementType;
import net.sevenstars.middleearth.item.ResourceItemsME;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** World Update stage 1d tests: item base values and settlement prices. */
public class PriceTests {
    private static final Identifier GUNDABAD = Identifier.of("middle-earth", "hobgoblin_tribes.gundabad");
    private static final SettlementRules RULES = SettlementRules.DEFAULT;

    @GameTest
    public void handValuesBeatComputedAndCoinsAreMoney(TestContext context) {
        ItemValues values = new ItemValues(Map.of(Items.IRON_INGOT, 5.0), Map.of(Items.IRON_INGOT, 3.0, Items.BREAD, 1.0),
                Set.of(Items.DIAMOND), Map.of());
        context.assertEquals(5.0, values.value(Items.IRON_INGOT).getAsDouble(), "hand value wins");
        context.assertEquals(1.0, values.value(Items.BREAD).getAsDouble(), "computed value used");
        context.assertTrue(!values.tradable(Items.DIRT), "no value, no trade");
        context.assertEquals(240.0, values.value(ResourceItemsME.GOLD_COIN).getAsDouble(), "a gold coin is 240 copper");
        context.assertTrue(!values.tradable(ResourceItemsME.GOLD_COIN), "coins are money, not goods");
        context.complete();
    }

    @GameTest
    public void rollUpTakesTheCheapestRecipe(TestContext context) {
        Map<String, Double> markups = Map.of("crafting", 1.1, "smelting", 1.15);
        List<ValueRollup.Step> steps = List.of(
                new ValueRollup.Step("smelting", List.of(List.of(Items.RAW_IRON)), Items.IRON_INGOT, 1),
                new ValueRollup.Step("crafting", List.of(List.of(Items.IRON_BLOCK)), Items.IRON_INGOT, 9),
                new ValueRollup.Step("crafting", nine(Items.IRON_INGOT), Items.IRON_BLOCK, 1),
                new ValueRollup.Step("crafting", List.of(List.of(Items.OAK_LOG, Items.BIRCH_LOG)), Items.OAK_PLANKS, 4));
        Map<Item, Double> computed = ValueRollup.compute(Map.of(Items.RAW_IRON, 3.0, Items.OAK_LOG, 1.0, Items.BIRCH_LOG, 2.0),
                Set.of(), steps, markups);
        context.assertEquals(3.45, computed.get(Items.IRON_INGOT), "raw iron x smelting mark-up");
        context.assertEquals(34.16, computed.get(Items.IRON_BLOCK), "9 ingots x crafting mark-up");
        context.assertEquals(0.28, computed.get(Items.OAK_PLANKS), "cheapest log / 4 x crafting mark-up");
        context.complete();
    }

    @GameTest
    public void rollUpSkipsUnvaluedAndUnsellable(TestContext context) {
        List<ValueRollup.Step> steps = List.of(
                new ValueRollup.Step("crafting", List.of(List.of(Items.DIAMOND), List.of(Items.STICK)), Items.DIAMOND_SHOVEL, 1),
                new ValueRollup.Step("crafting", List.of(List.of(Items.GOLD_INGOT)), Items.GOLD_NUGGET, 9),
                new ValueRollup.Step("crafting", List.of(List.of(Items.EMERALD)), Items.EMERALD_BLOCK, 1));
        Map<Item, Double> computed = ValueRollup.compute(Map.of(Items.DIAMOND, 60.0, Items.GOLD_INGOT, 18.0, Items.EMERALD, 30.0),
                Set.of(Items.GOLD_NUGGET, Items.EMERALD), steps, Map.of());
        context.assertTrue(!computed.containsKey(Items.DIAMOND_SHOVEL), "a stick has no value, so the shovel gets none");
        context.assertTrue(!computed.containsKey(Items.GOLD_NUGGET), "unsellable outputs are never computed");
        context.assertTrue(!computed.containsKey(Items.EMERALD_BLOCK), "unsellable inputs count as unvalued");
        context.complete();
    }

    @GameTest
    public void supplyRunsFromScarceToGlut(TestContext context) {
        SettlementRecord record = record(Map.of("labourer", 2));
        SettlementEconomy economy = SettlementDays.economyOf(record, RULES);
        context.assertEquals(1.3, supply(record, Items.BREAD), "no food at all");
        economy.change(Registries.ITEM.getId(Items.BREAD), 14);
        context.assertEquals(1.0, supply(record, Items.BREAD), "a week of meals for 2");
        economy.change(Registries.ITEM.getId(Items.APPLE), 14);
        context.assertEquals(0.8, supply(record, Items.BREAD), "two weeks of any food is a glut");
        economy.change(Registries.ITEM.getId(Items.IRON_INGOT), 5);
        context.assertEquals(1.15, supply(record, Items.IRON_INGOT), "half the normal 8 + 1 per resident");
        SettlementRecord mine = record(Map.of("miner", 2));
        SettlementDays.economyOf(mine, RULES);
        double coal = Prices.supply(mine, mine.economy(), Items.COAL, RULES.pricing(), job -> job.equals("miner")
                ? new JobOutput(Map.of(Registries.ITEM.getId(Items.COAL), 2), 6) : null);
        context.assertEquals(0.96, round(coal), "12 coal from 3 days' making against 10 wanted is a little cheap");
        context.complete();
    }

    @GameTest
    public void factionListsAndTaxMoveThePrice(TestContext context) {
        ItemValues values = new ItemValues(Map.of(Items.IRON_SWORD, 100.0, Items.BREAD, 100.0, Items.STONE, 100.0), Map.of(), Set.of(),
                Map.of(GUNDABAD, new ItemValues.Lists(Set.of(Items.IRON_SWORD), Set.of(Items.BREAD))));
        Prices.Inputs inputs = new Prices.Inputs(values, RULES, job -> null, 1.0, 1.0);
        SettlementRecord record = record(Map.of());
        SettlementEconomy economy = SettlementDays.economyOf(record, RULES);
        economy.taxRate = 10;
        economy.change(Registries.ITEM.getId(Items.IRON_SWORD), 8);
        economy.change(Registries.ITEM.getId(Items.STONE), 8);
        context.assertEquals(85.0, Prices.quote(inputs, record, Items.IRON_SWORD, Prices.Side.BUY).orElseThrow().parts().unit(), "cheap list");
        context.assertEquals(120.0, Prices.quote(inputs, record, Items.BREAD, Prices.Side.BUY).orElseThrow().parts().unit(), "dear list");
        Prices.Quote stone = Prices.quote(inputs, record, Items.STONE, Prices.Side.BUY).orElseThrow();
        context.assertEquals(10L, stone.tax(), "10% tax on 100");
        context.assertEquals(110L, stone.copper(), "price plus tax");
        context.assertEquals(60L, Prices.quote(inputs, record, Items.STONE, Prices.Side.SELL).orElseThrow().copper(), "sellers get 60%");
        context.complete();
    }

    @GameTest
    public void cheapGoodsSellInLots(TestContext context) {
        ItemValues values = new ItemValues(Map.of(Items.WHEAT, 0.25), Map.of(), Set.of(), Map.of());
        Prices.Inputs inputs = new Prices.Inputs(values, RULES, job -> null, 1.0, 1.0);
        SettlementRecord record = record(Map.of("labourer", 2));
        SettlementDays.economyOf(record, RULES).change(Registries.ITEM.getId(Items.WHEAT), 10);
        Prices.Quote buy = Prices.quote(inputs, record, Items.WHEAT, Prices.Side.BUY).orElseThrow();
        Prices.Quote sell = Prices.quote(inputs, record, Items.WHEAT, Prices.Side.SELL).orElseThrow();
        context.assertEquals(4, buy.lot(), "4 wheat for a copper");
        context.assertEquals(1L, buy.copper(), "one coin");
        context.assertEquals(7, sell.lot(), "7 wheat to earn a copper");
        context.assertEquals(1L, sell.copper(), "one coin back");
        context.complete();
    }

    @GameTest
    public void samePlaceNeverProfits(TestContext context) {
        SettlementRecord record = record(Map.of("labourer", 3));
        SettlementDays.economyOf(record, RULES).taxRate = 0;
        for (double base = 0.05; base < 500; base *= 1.37) {
            ItemValues values = new ItemValues(Map.of(Items.IRON_INGOT, base), Map.of(), Set.of(), Map.of());
            Prices.Inputs inputs = new Prices.Inputs(values, RULES, job -> null, 0.9, 1.0);
            Prices.Quote buy = Prices.quote(inputs, record, Items.IRON_INGOT, Prices.Side.BUY).orElseThrow();
            Prices.Quote sell = Prices.quote(inputs, record, Items.IRON_INGOT, Prices.Side.SELL).orElseThrow();
            context.assertTrue(buy.copper() / (double) buy.lot() >= sell.copper() / (double) sell.lot(),
                    "buying costs at least what selling pays, base " + base);
        }
        context.complete();
    }

    @GameTest
    public void tradeNudgesCapAndFade(TestContext context) {
        SettlementRecord record = record(Map.of("labourer", 2));
        SettlementEconomy economy = SettlementDays.economyOf(record, RULES);
        Identifier iron = Registries.ITEM.getId(Items.IRON_INGOT);
        Prices.recordTrade(record, RULES, Items.IRON_INGOT, 10, Prices.Side.BUY);
        context.assertEquals(0.02, round(economy.nudges.get(iron)), "10 bought, 0.2% each");
        Prices.recordTrade(record, RULES, Items.IRON_INGOT, 1000, Prices.Side.BUY);
        context.assertEquals(0.05, round(economy.nudges.get(iron)), "capped at 5%");
        SettlementDays.runDay(record, null, RULES, job -> null, true);
        context.assertEquals(0.0375, round(economy.nudges.get(iron)), "a quarter fades each day");
        for (int day = 0; day < 30; day++)
            SettlementDays.runDay(record, null, RULES, job -> null, true);
        context.assertTrue(!economy.nudges.containsKey(iron), "tiny nudges are dropped");
        context.complete();
    }

    @GameTest
    public void priceDataLoadsAndRollsUp(TestContext context) {
        MinecraftServer server = context.getWorld().getServer();
        for (String error : WorldDataValidator.validate(server.getRegistryManager()))
            context.assertTrue(!error.contains("/item_value/") && !error.contains("/faction_trade/") && !error.contains("pricing"), "data error: " + error);
        ItemValues values = ItemValues.load(server.getRegistryManager());
        context.assertEquals(3.0, values.value(Items.RAW_IRON).orElse(-1), "raw iron anchor");
        context.assertEquals(1.0, values.value(Items.OAK_LOG).orElse(-1), "logs by tag");
        context.assertTrue(values.unsellable(ResourceItemsME.MITHRIL_INGOT), "mithril can't be traded");
        context.assertTrue(values.lists(GUNDABAD).dear().contains(Items.BREAD), "Gundabad pays dear for food");
        Map<Item, Double> computed = ValueRollup.compute(values.hand(), Set.of(ResourceItemsME.MITHRIL_INGOT), ValueRollup.steps(server),
                RULES.pricing().markups());
        context.assertEquals(3.45, computed.get(Items.IRON_INGOT), "iron ingot from the real smelting recipe");
        context.assertTrue(computed.getOrDefault(Items.BREAD, 0.0) > 0, "bread from the real crafting recipe");
        context.complete();
    }

    private static double supply(SettlementRecord record, Item item) {
        return round(Prices.supply(record, record.economy(), item, RULES.pricing(), job -> null));
    }

    private static double round(double value) {
        return Math.round(value * 10000) / 10000.0;
    }

    private static List<List<Item>> nine(Item item) {
        return Collections.nCopies(9, List.of(item));
    }

    private static SettlementRecord record(Map<String, Integer> residents) {
        return new SettlementRecord(UUID.randomUUID(), Identifier.of("middle-earth", "gundabad_camp"), Identifier.of("middle-earth", "gundabad_camp"),
                "Test", GUNDABAD, SettlementType.Kind.SETTLEMENT, 0, new BlockPos(0, 64, 0), residents, false);
    }
}
