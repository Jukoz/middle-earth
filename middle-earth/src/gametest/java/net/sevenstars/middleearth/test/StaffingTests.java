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
import net.sevenstars.middleearth.features.generation.gen.structure.RulePoolElement;
import net.sevenstars.middleearth.features.world.structure.KnockThrough;
import net.sevenstars.middleearth.features.world.structure.RegionalStone;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.world.gen.structure.Structure;

import java.io.Reader;
import java.util.*;
import java.util.function.Function;

/** Settlement staffing: living residents, working stations, stage from size and staffing. */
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

    @GameTest
    public void holdRollsItsThirdFloorOnce(TestContext context) {
        String roll = "longbeards_hold_third_floor";
        int third = 0, total = 4000;
        for (int i = 0; i < total; i++) {
            BlockPos start = new BlockPos(i * 977 - 50000, 40 + i % 60, i * 613 - 30000);
            boolean once = RulePoolElement.Roll.rolls(start, roll, 0.4f);
            context.assertTrue(once == RulePoolElement.Roll.rolls(start, roll, 0.4f), "the same Hold always rolls the same");
            context.assertTrue(new RulePoolElement.Roll(roll, 0.4f, true).holds(List.of()) != new RulePoolElement.Roll(roll, 0.4f, false).holds(List.of()),
                    "a third floor and a well-floor mine never both come true");
            context.assertTrue(!RulePoolElement.Roll.rolls(start, roll, 0f) && RulePoolElement.Roll.rolls(start, roll, 1f), "0 never, 1 always");
            if (once)
                third++;
        }
        context.assertTrue(Math.abs(third / (float) total - 0.4f) < 0.03f, "about 40% of Holds get a third floor, got " + third);
        context.complete();
    }

    @GameTest
    public void ironHillsHallsUseLocalStone(TestContext context) {
        TagKey<net.minecraft.world.biome.Biome> ironHills = TagKey.of(RegistryKeys.BIOME, Identifier.of("middle-earth", "regional_stone/iron_hills"));
        var region = new RegionalStone.Region(ironHills, List.of(new RegionalStone.Swap("gilded_green_tuff", "hematite"),
                new RegionalStone.Swap("green_tuff", "hematite"), new RegionalStone.Swap("dolomite", "ironstone")));
        Map<String, String> expected = Map.of("dolomite", "ironstone", "chiseled_dolomite_tiles", "chiseled_ironstone_tiles",
                "smooth_green_tuff_stairs", "smooth_hematite_stairs", "chiseled_gilded_green_tuff", "chiseled_hematite",
                "chiseled_dolomite_bookshelf", "chiseled_dolomite_bookshelf", "izheraban", "izheraban");
        expected.forEach((from, to) -> {
            var block = Registries.BLOCK.get(Identifier.of("middle-earth", from));
            context.assertEquals(Identifier.of("middle-earth", to), Registries.BLOCK.getId(region.swap(block)), from + " in the Iron Hills");
        });
        var biomes = context.getWorld().getRegistryManager().getOrThrow(RegistryKeys.BIOME);
        context.assertTrue(biomes.getEntry(Identifier.of("middle-earth", "iron_hills_frontier")).map(e -> e.isIn(ironHills)).orElse(false), "the frontier is Iron Hills");
        context.assertTrue(!biomes.getEntry(Identifier.of("middle-earth", "lonely_mountain_taiga")).map(e -> e.isIn(ironHills)).orElse(true), "Erebor keeps its stone");
        context.assertTrue(context.getWorld().getRegistryManager().getOrThrow(RegistryKeys.PROCESSOR_LIST).containsId(Identifier.of("middle-earth", "longbeards_regional")), "the processor list loads");
        context.complete();
    }

    @GameTest
    public void walledOffCorridorsKnockThroughToNeighbours(TestContext context) {
        var templates = context.getWorld().getServer().getStructureTemplateManager();
        BlockPos capAt = new BlockPos(100, 64, 100);
        var cap = piece(templates, "rooms/fallback", capAt);
        // a store room whose open floor starts three blocks behind the cap: its outer wall and a wall-side block lie between
        var near = piece(templates, "rooms/storage_room", new BlockPos(91, 64, 100));
        var far = piece(templates, "rooms/storage_room", new BlockPos(80, 64, 100));
        List<BlockPos> carve = KnockThrough.carve(cap, List.of(cap, near), templates);
        context.assertEquals(18, carve.size(), "the cap's doorway and two blocks of wall behind it");
        context.assertTrue(carve.contains(new BlockPos(100, 66, 102)) && carve.contains(new BlockPos(98, 68, 103)), "from the cap to the room's inner wall");
        context.assertTrue(!carve.contains(new BlockPos(97, 66, 102)), "the room's open floor is left alone");
        context.assertTrue(KnockThrough.carve(cap, List.of(cap, far), templates).isEmpty(), "too far away: the wall stays");
        context.complete();
    }

    @GameTest
    public void structureEditorLoadsArmourStands(TestContext context) {
        var world = context.getWorld();
        var template = world.getServer().getStructureTemplateManager().getTemplate(Identifier.of("middle-earth", "longbeards/rooms/smith_room")).orElseThrow();
        BlockPos origin = context.getAbsolutePos(BlockPos.ORIGIN).up(40);
        template.place(world, origin, origin, net.sevenstars.middleearth.commands.custom.CommandStructureEdit.loadPlacement(), world.getRandom(), net.minecraft.block.Block.NOTIFY_LISTENERS);
        var box = new net.minecraft.util.math.Box(origin.toCenterPos(), origin.add(template.getSize()).toCenterPos());
        var stands = world.getEntitiesByClass(net.minecraft.entity.decoration.ArmorStandEntity.class, box, stand -> true);
        context.assertTrue(!stands.isEmpty(), "the smithy's armour stand comes with the room");
        var stand = stands.getFirst();
        context.assertTrue(!stand.getEquippedStack(net.minecraft.entity.EquipmentSlot.CHEST).isEmpty(), "still wearing its gambeson");
        context.assertTrue(Math.abs(stand.getYaw() + 90f) < 1f, "faces the way it was saved, got yaw " + stand.getYaw() + " body " + stand.getBodyYaw());
        stands.forEach(net.minecraft.entity.Entity::discard);
        context.complete();
    }

    private static net.minecraft.structure.PoolStructurePiece piece(net.minecraft.structure.StructureTemplateManager templates, String room, BlockPos pos) {
        var element = net.minecraft.structure.pool.StructurePoolElement.ofSingle("middle-earth:longbeards/" + room)
                .apply(net.minecraft.structure.pool.StructurePool.Projection.RIGID);
        var rotation = net.minecraft.util.BlockRotation.NONE;
        return new net.minecraft.structure.PoolStructurePiece(templates, element, pos, 0, rotation, element.getBoundingBox(templates, pos, rotation),
                net.minecraft.structure.StructureLiquidSettings.IGNORE_WATERLOGGING);
    }

    private static SettlementType longbeards(TestContext context) {
        SettlementType type = context.getWorld().getRegistryManager().getOrThrow(WorldRegistries.SETTLEMENT_TYPE).get(HALL);
        context.assertTrue(type != null, "the longbeards_hall settlement type loads");
        return type;
    }
}
