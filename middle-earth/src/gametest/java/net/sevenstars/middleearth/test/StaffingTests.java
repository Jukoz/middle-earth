package net.sevenstars.middleearth.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.nbt.NbtOps;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.features.world.registry.WorldRegistries;
import net.sevenstars.middleearth.features.world.settlement.*;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.world.gen.structure.Structure;

import java.io.Reader;
import java.util.*;
import java.util.function.Function;

/** World Update stage 1 fixes: living residents, working stations, stage from size and staffing. */
public class StaffingTests {
    private static final Identifier HALL = Identifier.of("middle-earth", "longbeards_hall");
    private static final Identifier HOLD = Identifier.of("middle-earth", "longbeards_hold");
    private static final Identifier DEEP = Identifier.of("middle-earth", "longbeards_deep");
    private static final Identifier MUTTON = Identifier.ofVanilla("mutton");

    private static SettlementRecord record(Map<String, Integer> residents) {
        return new SettlementRecord(UUID.randomUUID(), HALL, HALL, "Test", Identifier.of("middle-earth", "longbeards.erebor"),
                SettlementType.Kind.SETTLEMENT, 0, new BlockPos(0, 64, 0), residents, true);
    }

    @GameTest
    public void deathsEmptyAPlaceUntilSomeoneArrives(TestContext context) {
        SettlementRecord record = record(Map.of("guard", 2, "miner", 1));
        context.assertTrue(record.vacate("guard"), "a guard dies");
        context.assertEquals(1, record.residents().get("guard"), "one guard left living");
        context.assertEquals(2, record.residentCount(), "two living residents");
        context.assertEquals(2, record.counted().get("guard"), "the bed still counts");
        context.assertTrue(record.vacate("guard"), "the second dies");
        context.assertTrue(!record.residents().containsKey("guard"), "no guards living");
        context.assertTrue(!record.vacate("guard"), "no third guard to lose");
        context.assertTrue(!record.vacate("smith"), "nor a smith it never had");
        context.assertTrue(record.staff().fill("guard"), "a new guard takes a bed");
        context.assertEquals(1, record.residents().get("guard"), "one guard again");
        context.assertTrue(!record.staff().fill("miner"), "nothing to fill for miners");
        context.complete();
    }

    @GameTest
    public void staffSurvivesSaving(TestContext context) {
        SettlementRecord record = record(Map.of("guard", 2));
        record.vacate("guard");
        var saved = SettlementRecord.CODEC.encodeStart(NbtOps.INSTANCE, record).getOrThrow();
        SettlementRecord loaded = SettlementRecord.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        context.assertEquals(record, loaded, "same record after a save");
        context.assertEquals(1, loaded.residents().get("guard"), "the empty place is kept");
        context.complete();
    }

    @GameTest
    public void onlyJobsWithAWorkplaceProduceOffScreen(TestContext context) {
        context.assertTrue(SettlementDays.worksWith(List.of(), List.of(), Set.of()), "hunters work in the open");
        context.assertTrue(!SettlementDays.worksWith(List.of("oven"), List.of(), Set.of("forge")), "no oven, no baking");
        context.assertTrue(SettlementDays.worksWith(List.of("forge", "grindstone"), List.of(), Set.of("grindstone")), "any of its stations will do");
        context.assertTrue(SettlementDays.worksWith(List.of(), List.of("spawn_animal"), Set.of("spawn_animal")), "or its marker");

        SettlementRecord record = record(Map.of("hunter", 2, "baker", 1));
        SettlementEconomy economy = SettlementDays.economyOf(record, SettlementRules.DEFAULT);
        Function<String, JobOutput> outputs = job -> switch (job) {
            case "hunter" -> new JobOutput(Map.of(MUTTON, 2), 5);
            case "baker" -> new JobOutput(Map.of(Identifier.ofVanilla("bread"), 4), 6);
            default -> null;
        };
        SettlementDays.Outcome outcome = SettlementDays.runDay(record, null, SettlementRules.DEFAULT, outputs, job -> !job.equals("baker"), false);
        context.assertEquals(10L, outcome.production(), "only the hunters count");
        context.assertEquals(0, economy.count(Identifier.ofVanilla("bread")), "the idle baker made no bread");
        context.complete();
    }

    @GameTest
    public void stageComesFromBedsOrTheStructure(TestContext context) {
        SettlementType type = longbeards(context);
        context.assertEquals(0, type.startingStage(HALL, 5), "5 beds: camp");
        context.assertEquals(1, type.startingStage(HALL, 8), "8 beds: delving");
        context.assertEquals(2, type.startingStage(HALL, 20), "20 beds: hall");
        context.assertEquals(4, type.startingStage(HALL, 60), "60 beds: deep");
        context.assertEquals(3, type.startingStage(HOLD, 5), "a hold starts as a hold");
        context.assertEquals(4, type.startingStage(DEEP, 5), "a deep starts as a deep");
        context.complete();
    }

    @GameTest
    public void openBedsGetMissingJobsFoodFirst(TestContext context) {
        List<BlockPos> open = List.of(new BlockPos(0, 0, 0), new BlockPos(1, 0, 0), new BlockPos(2, 0, 0), new BlockPos(3, 0, 0));
        Map<String, Integer> want = new LinkedHashMap<>();
        want.put("smith", 1);
        want.put("guard", 1);
        want.put("hunter", 2);
        want.put("cook", 1);
        Map<BlockPos, String> given = Settlements.fillBeds(open, Map.of("hunter", 1), want,
                job -> job.equals("hunter") || job.equals("cook"), (bed, job) -> !job.equals("guard"));
        List<String> jobs = new ArrayList<>(given.values());
        context.assertEquals(List.of("cook", "hunter", "smith"), jobs, "food first, the guard skipped, the hunter already housed once");
        context.assertEquals(3, given.size(), "one bed stays a villager");
        context.complete();
    }

    @GameTest
    public void longbeardStaffingFeedsEveryone(TestContext context) {
        SettlementType type = longbeards(context);
        Registry<JobOutput> outputs = context.getWorld().getRegistryManager().getOrThrow(WorldRegistries.JOB_OUTPUT);
        context.assertEquals(SettlementType.STAGES, type.staffing().size(), "a table for every stage");
        int previous = 0;
        for (int stage = 0; stage < SettlementType.STAGES; stage++) {
            int people = 0, food = 0;
            for (var entry : type.staffingAt(stage).entrySet()) {
                people += entry.getValue();
                JobOutput output = outputs.get(Identifier.of("middle-earth", entry.getKey()));
                if (output != null)
                    for (var item : output.items().entrySet())
                        if (Registries.ITEM.get(item.getKey()).getComponents().contains(DataComponentTypes.FOOD))
                            food += item.getValue() * entry.getValue();
            }
            context.assertTrue(food >= people, "stage %d makes %d food for %d people".formatted(stage, food, people));
            context.assertTrue(people > previous, "stage %d needs more people than the one before".formatted(stage));
            previous = people;
        }
        context.complete();
    }

    @GameTest
    public void holdAndDeepPoolsHaveEveryPiece(TestContext context) {
        var server = context.getWorld().getServer();
        var pools = server.getResourceManager().findResources("worldgen/template_pool/longbeards",
                id -> id.getPath().contains("/hold_") || id.getPath().contains("/deep_"));
        context.assertTrue(pools.size() > 20, "found the hold and deep pools");
        List<String> missing = new ArrayList<>();
        pools.forEach((file, resource) -> {
            try (Reader reader = resource.getReader()) {
                for (JsonElement entry : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("elements")) {
                    JsonElement found = entry.getAsJsonObject().getAsJsonObject("element").get("location");
                    if (found == null)
                        continue;
                    String location = found.getAsString();
                    if (server.getStructureTemplateManager().getTemplate(Identifier.of(location)).isEmpty())
                        missing.add(file.getPath() + " -> " + location);
                }
            } catch (Exception e) {
                missing.add(file.getPath() + ": " + e.getMessage());
            }
        });
        context.assertTrue(missing.isEmpty(), "missing pieces: " + missing);
        context.complete();
    }

    @GameTest
    public void everyLongbeardPlugFindsItsPool(TestContext context) {
        var server = context.getWorld().getServer();
        var pools = context.getWorld().getRegistryManager().getOrThrow(RegistryKeys.TEMPLATE_POOL);
        var templates = server.getStructureTemplateManager();
        List<String> missing = new ArrayList<>();
        templates.streamTemplates().filter(id -> id.getNamespace().equals("middle-earth") && id.getPath().startsWith("longbeards/")).forEach(id ->
                templates.getTemplate(id).ifPresent(template -> {
                    var infos = template.getInfosForBlock(BlockPos.ORIGIN, new net.minecraft.structure.StructurePlacementData(), net.minecraft.block.Blocks.JIGSAW);
                    for (var info : infos) {
                        if (info.nbt() == null)
                            continue;
                        String pool = info.nbt().getString("pool", "minecraft:empty");
                        if (!pool.equals("minecraft:empty") && !pools.containsId(Identifier.of(pool)))
                            missing.add(id + " -> " + pool);
                    }
                }));
        context.assertTrue(missing.isEmpty(), "plugs ask for pools that don't exist: " + missing);
        context.complete();
    }

    @GameTest
    public void noGeodesInEreborHalls(TestContext context) {
        TagKey<Structure> tag = TagKey.of(RegistryKeys.STRUCTURE, Identifier.of("middle-earth", "no_geodes"));
        Registry<Structure> structures = context.getWorld().getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE);
        for (Identifier id : List.of(HALL, HOLD, DEEP))
            context.assertTrue(structures.getEntry(id).map(entry -> entry.isIn(tag)).orElse(false), id + " keeps geodes out");
        context.complete();
    }

    private static SettlementType longbeards(TestContext context) {
        SettlementType type = context.getWorld().getRegistryManager().getOrThrow(WorldRegistries.SETTLEMENT_TYPE).get(HALL);
        context.assertTrue(type != null, "the longbeards_hall settlement type loads");
        return type;
    }
}
