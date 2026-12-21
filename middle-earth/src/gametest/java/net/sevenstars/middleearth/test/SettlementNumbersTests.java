package net.sevenstars.middleearth.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.features.world.economy.Coins;
import net.sevenstars.middleearth.features.world.registry.WorldDataValidator;
import net.sevenstars.middleearth.features.world.registry.WorldRegistries;
import net.sevenstars.middleearth.features.world.settlement.JobOutput;
import net.sevenstars.middleearth.features.world.settlement.SettlementDays;
import net.sevenstars.middleearth.features.world.settlement.SettlementEconomy;
import net.sevenstars.middleearth.features.world.settlement.SettlementRecord;
import net.sevenstars.middleearth.features.world.settlement.SettlementRules;
import net.sevenstars.middleearth.features.world.settlement.SettlementType;
import net.sevenstars.middleearth.features.world.settlement.StoreSync;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/** World Update stage 1c tests: settlement numbers. */
public class SettlementNumbersTests {
    private static final Identifier BREAD = Identifier.ofVanilla("bread");
    private static final Identifier MUTTON = Identifier.ofVanilla("mutton");
    private static final Identifier COD = Identifier.ofVanilla("cod");
    private static final SettlementRules RULES = SettlementRules.DEFAULT;
    private static final Function<String, JobOutput> OUTPUTS = job -> switch (job) {
        case "hunter" -> new JobOutput(Map.of(MUTTON, 2), 5);
        case "labourer" -> new JobOutput(Map.of(), 3);
        case "smith" -> new JobOutput(Map.of(), 10);
        default -> null;
    };

    @GameTest
    public void coinsSplitIntoFewest(TestContext context) {
        context.assertEquals("4 gold, 3 silver, 4 copper", Coins.format(1000), "1000 copper");
        context.assertEquals("1 silver", Coins.format(12), "12 copper");
        context.assertEquals("0 copper", Coins.format(0), "nothing");
        context.assertEquals(new Coins(1, 2, 3), Coins.split(Coins.of(1, 2, 3)), "split back");
        context.complete();
    }

    @GameTest
    public void unloadedDayMakesAndEatsFood(TestContext context) {
        SettlementRecord record = record(Map.of("hunter", 2, "labourer", 2), 0);
        SettlementEconomy economy = SettlementDays.economyOf(record, RULES);
        economy.change(BREAD, 10);
        economy.pending.clear();
        SettlementDays.Outcome outcome = SettlementDays.runDay(record, null, RULES, OUTPUTS, false);
        context.assertEquals(16L, outcome.production(), "production value");
        context.assertEquals(4, outcome.eaten(), "one food each");
        context.assertEquals(6, economy.count(BREAD), "the biggest pile is eaten first");
        context.assertEquals(4, economy.count(MUTTON), "hunters' mutton kept");
        context.assertEquals(Map.of(BREAD, -4, MUTTON, 4), Map.copyOf(economy.pending), "changes waiting for the chests");
        context.complete();
    }

    @GameTest
    public void loadedDayLeavesGoodsToTheNpcs(TestContext context) {
        SettlementRecord record = record(Map.of("hunter", 2, "labourer", 2), 0);
        SettlementEconomy economy = SettlementDays.economyOf(record, RULES);
        economy.change(BREAD, 10);
        SettlementDays.Outcome outcome = SettlementDays.runDay(record, null, RULES, OUTPUTS, true);
        context.assertEquals(16L, outcome.production(), "production still taxed");
        context.assertEquals(0, economy.count(MUTTON), "no summary goods while loaded");
        context.assertEquals(6, economy.count(BREAD), "residents still eat");
        context.complete();
    }

    @GameTest
    public void taxLessTitheFillsTheTreasury(TestContext context) {
        SettlementRecord record = record(Map.of("smith", 10), 0);
        record.setEconomy(SettlementEconomy.start(RULES, 0));
        SettlementEconomy economy = record.economy();
        economy.taxRate = 20;
        economy.prosperity = 100;
        SettlementDays.Outcome outcome = SettlementDays.runDay(record, null, RULES, OUTPUTS, true);
        context.assertEquals(30L, outcome.income(), "100 copper made x 20% x 1.5");
        context.assertEquals(1L, outcome.tithe(), "5% tithe, rounded down");
        context.assertTrue(outcome.factionPaid(), "no steward, so the faction pays upkeep");
        context.assertEquals(29L, economy.treasury, "treasury gets income less tithe, no upkeep taken");
        context.complete();
    }

    @GameTest
    public void strengthTitles(TestContext context) {
        context.assertEquals(SettlementDays.Title.DEFENCELESS, SettlementDays.title(record(Map.of("labourer", 2), 0), RULES), "nobody");
        context.assertEquals(SettlementDays.Title.WEAK, SettlementDays.title(record(Map.of("guard", 1), 0), RULES), "one guard at a camp");
        context.assertEquals(11, SettlementDays.strength(record(Map.of("guard", 3, "lord", 1), 0), RULES), "3 guards and the lord");
        context.assertEquals(SettlementDays.Title.STRONG, SettlementDays.title(record(Map.of("guard", 3, "lord", 1), 0), RULES), "camp with 3 guards");
        context.assertEquals(SettlementDays.Title.WEAK, SettlementDays.title(record(Map.of("guard", 3, "lord", 1), 2), RULES), "the same at stage 3");
        context.assertEquals(SettlementDays.Title.FORTIFIED, SettlementDays.title(record(Map.of("guard", 6, "lord", 1), 0), RULES), "camp with 6 guards");
        context.complete();
    }

    @GameTest
    public void prosperityMovesTwoADay(TestContext context) {
        SettlementRecord record = record(Map.of("guard", 3, "lord", 1), 0);
        SettlementEconomy economy = SettlementDays.economyOf(record, RULES);
        SettlementDays.runDay(record, null, RULES, OUTPUTS, true);
        context.assertEquals(45, economy.target, "jobs 20 + safety 15 + low tax 10");
        context.assertEquals(32, economy.prosperity, "two points the first day");
        context.assertEquals("Increasing rapidly", SettlementDays.trend(economy), "the target jumped");
        for (int day = 2; day <= 8; day++)
            SettlementDays.runDay(record, null, RULES, OUTPUTS, true);
        context.assertEquals(45, economy.prosperity, "reaches the target and stops");
        context.assertEquals("Stable", SettlementDays.trend(economy), "trend at the target");
        context.complete();
    }

    @GameTest
    public void unpaidUpkeepBitesInStages(TestContext context) {
        SettlementRecord record = record(Map.of("guard", 3, "labourer", 2), 0);
        record.setEconomy(SettlementEconomy.start(RULES, 0));
        record.setSteward(UUID.randomUUID());
        SettlementEconomy economy = record.economy();
        long[] production = new long[9];
        for (int day = 1; day <= 8; day++)
            production[day] = SettlementDays.runDay(record, null, RULES, OUTPUTS, true).production();
        context.assertEquals(8, economy.unpaidDays, "unpaid days");
        context.assertEquals(-15, SettlementDays.target(record, null, RULES).unpaid(), "unpaid upkeep lowers the target");
        context.assertEquals(0, record.residents().getOrDefault("guard", 0), "a guard left on days 3, 5 and 7");
        context.assertEquals(6L, production[7], "still working on day 7");
        context.assertEquals(0L, production[8], "jobs idle after 7 unpaid days");
        context.complete();
    }

    @GameTest
    public void storeChangesReachTheChests(TestContext context) {
        BlockPos relative = new BlockPos(1, 1, 1);
        context.setBlockState(relative, Blocks.CHEST);
        BlockPos chestPos = context.getAbsolutePos(relative);
        ChestBlockEntity chest = (ChestBlockEntity) context.getWorld().getBlockEntity(chestPos);
        chest.setStack(0, new ItemStack(Items.BREAD, 5));
        SettlementRecord record = record(Map.of("hunter", 1), 0);
        record.setLayout(1, List.of(chestPos));
        SettlementEconomy economy = SettlementDays.economyOf(record, RULES);
        economy.pending.put(BREAD, -3);
        economy.pending.put(COD, 2);
        context.assertTrue(StoreSync.sync(context.getWorld(), record), "synced while loaded");
        context.assertEquals(2, count(chest, Items.BREAD), "bread taken from the chest");
        context.assertEquals(2, count(chest, Items.COD), "cod put in the chest");
        context.assertTrue(economy.pending.isEmpty(), "nothing left waiting");
        context.assertEquals(Map.of(BREAD, 2, COD, 2), Map.copyOf(economy.stores), "copy recounted from the chest");
        context.complete();
    }

    @GameTest
    public void recordWithNumbersSurvivesSaveAndLoad(TestContext context) {
        SettlementRecord record = record(Map.of("hunter", 2), 1);
        record.setSteward(UUID.randomUUID());
        record.setLayout(4, List.of(new BlockPos(1, 2, 3)));
        SettlementEconomy economy = SettlementDays.economyOf(record, RULES);
        economy.change(BREAD, 7);
        economy.effects.add(new SettlementEconomy.Effect("lost_raid", -10, 5));
        var encoded = SettlementRecord.CODEC.encodeStart(NbtOps.INSTANCE, record).getOrThrow();
        context.assertEquals(record, SettlementRecord.CODEC.parse(NbtOps.INSTANCE, encoded).getOrThrow(), "record after save and load");
        context.complete();
    }

    @GameTest
    public void rulesAndJobOutputsLoad(TestContext context) {
        MinecraftServer server = context.getWorld().getServer();
        for (String error : WorldDataValidator.validate(server.getRegistryManager()))
            context.assertTrue(!error.contains("/settlement_rules/") && !error.contains("/job_output/"), "data error: " + error);
        context.assertTrue(server.getRegistryManager().getOrThrow(WorldRegistries.SETTLEMENT_RULES).get(SettlementRules.DEFAULT_ID) != null, "rules loaded");
        context.assertTrue(server.getRegistryManager().getOrThrow(WorldRegistries.JOB_OUTPUT).size() >= 10, "job outputs loaded");
        context.complete();
    }

    private static SettlementRecord record(Map<String, Integer> residents, int stage) {
        return new SettlementRecord(UUID.randomUUID(), Identifier.of("middle-earth", "gundabad_camp"), Identifier.of("middle-earth", "gundabad_camp"),
                "Test", Identifier.of("middle-earth", "hobgoblin_tribes.gundabad"), SettlementType.Kind.SETTLEMENT, stage, new BlockPos(0, 64, 0), residents, false);
    }

    private static int count(ChestBlockEntity chest, net.minecraft.item.Item item) {
        int total = 0;
        for (int slot = 0; slot < chest.size(); slot++)
            if (chest.getStack(slot).isOf(item))
                total += chest.getStack(slot).getCount();
        return total;
    }
}
