package net.sevenstars.middleearth.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.features.world.registry.WorldDataValidator;
import net.sevenstars.middleearth.features.world.settlement.SettlementRecord;
import net.sevenstars.middleearth.features.world.settlement.SettlementTicks;
import net.sevenstars.middleearth.features.world.settlement.SettlementType;
import net.sevenstars.middleearth.features.world.settlement.Settlements;
import net.sevenstars.middleearth.features.world.registry.WorldRegistries;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** World Update stage 1a tests: settlement records. */
public class SettlementTests {
    private static final Identifier CAMP = Identifier.of("middle-earth", "gundabad_camp");
    private static final Identifier TOWER = Identifier.of("middle-earth", "gundabad_watch_tower");
    private static final Identifier GUNDABAD = Identifier.of("middle-earth", "hobgoblin_tribes.gundabad");

    @GameTest(maxTicks = 400)
    public void placedStructuresGetRecords(TestContext context) {
        ServerWorld world = context.getWorld();
        int x = 30000, z = 30000;
        loadChunks(world, x, z, 10);
        place(world, CAMP, x, z);
        place(world, TOWER, x + 96, z);
        context.waitAndRun(5, () -> {
            place(world, CAMP, x, z);
            context.waitAndRun(5, () -> {
                List<SettlementRecord> records = Settlements.nearby(world, x, z);
                List<SettlementRecord> camps = records.stream().filter(r -> r.type().equals(CAMP)).toList();
                List<SettlementRecord> towers = records.stream().filter(r -> r.type().equals(TOWER)).toList();
                context.assertEquals(1, camps.size(), "camp records after placing twice");
                context.assertEquals(1, towers.size(), "tower records");
                SettlementRecord camp = camps.getFirst();
                SettlementType type = Settlements.typeOf(world.getServer(), camp);
                context.assertTrue(type != null && type.names().contains(camp.name()), "camp name from the pool: " + camp.name());
                context.assertEquals(SettlementType.Kind.SETTLEMENT, camp.kind(), "camp kind");
                context.assertEquals(GUNDABAD, camp.faction(), "camp faction");
                context.assertEquals(0, camp.stage(), "camp stage");
                context.assertTrue(SettlementTicks.scheduler(world).entry(camp.id()) != null, "camp on the daily tick schedule");
                SettlementRecord tower = towers.getFirst();
                context.assertEquals(SettlementType.Kind.OUTPOST, tower.kind(), "tower kind");
                context.assertEquals("", tower.name(), "tower name");
                context.assertEquals(0.0, Settlements.claimRadius(world, tower), "tower claim");
                context.complete();
            });
        });
    }

    @GameTest
    public void overlappingClaimsSplitHalfway(TestContext context) {
        ServerWorld world = context.getWorld();
        int x = 100000 + world.getRandom().nextInt(4000) * 2048, z = 100000;
        SettlementRecord west = record(x, z);
        SettlementRecord east = record(x + 80, z);
        Settlements.put(world, west);
        Settlements.put(world, east);
        context.assertEquals(40.0, Settlements.claimRadius(world, west), "west claim radius");
        context.assertEquals(40.0, Settlements.claimRadius(world, east), "east claim radius");
        context.assertEquals(west.id(), idAt(world, x + 30, z), "claim at +30");
        context.assertEquals(east.id(), idAt(world, x + 50, z), "claim at +50");
        context.assertEquals(west.id(), idAt(world, x - 60, z), "claim at -60");
        context.assertTrue(Settlements.claimAt(world, x - 70, z) == null, "no claim at -70");
        context.complete();
    }

    @GameTest
    public void recordSurvivesSaveAndLoad(TestContext context) {
        SettlementRecord record = record(5, 7);
        var encoded = SettlementRecord.CODEC.encodeStart(NbtOps.INSTANCE, record).getOrThrow();
        SettlementRecord decoded = SettlementRecord.CODEC.parse(NbtOps.INSTANCE, encoded).getOrThrow();
        context.assertEquals(record, decoded, "record after save and load");
        context.complete();
    }

    @GameTest
    public void namesRunHandMadeThenJoinedThenNumbered(TestContext context) {
        SettlementType type = new SettlementType(GUNDABAD, SettlementType.Kind.SETTLEMENT, List.of(CAMP), List.of(), Optional.empty(),
                List.of("Kazrak"), new SettlementType.NameParts(List.of("Ka", "Zu"), List.of("zrak", "rok")), Map.of(),
                List.of(), Map.of(), List.of());
        UUID id = UUID.randomUUID();
        context.assertEquals("Kazrak", Settlements.chooseName(type, CAMP, Set.of(), id), "hand-made first");
        String joined = Settlements.chooseName(type, CAMP, Set.of("Kazrak"), id);
        context.assertTrue(Set.of("Karok", "Zuzrak", "Zurok").contains(joined), "joined name, not the hand-made one: " + joined);
        context.assertEquals("Kazrak II", Settlements.chooseName(type, CAMP, Set.of("Kazrak", "Karok", "Zuzrak", "Zurok"), id), "numeral last");
        context.assertEquals("Kazrak III", Settlements.chooseName(type, CAMP, Set.of("Kazrak", "Karok", "Zuzrak", "Zurok", "Kazrak II"), id), "next numeral");
        String afterPlayer = Settlements.chooseName(type, CAMP, Set.of("kazrak", "KAROK", "Zuzrak"), id);
        context.assertEquals("Zurok", afterPlayer, "names taken by players or other types are skipped, ignoring case");
        context.complete();
    }

    @GameTest
    public void playerNamesAreReservedWorldWide(TestContext context) {
        MinecraftServer server = context.getWorld().getServer();
        String name = "Testmere " + Long.toString(System.nanoTime(), 36);
        Identifier player = Identifier.of("middle-earth-test", "player");
        context.assertTrue(!Settlements.nameTaken(server, name), "fresh name free");
        context.assertTrue(Settlements.reserveName(server, player, name), "first reserve");
        context.assertTrue(Settlements.nameTaken(server, name.toUpperCase()), "taken, ignoring case");
        context.assertTrue(!Settlements.reserveName(server, player, name.toLowerCase()), "second reserve refused");
        context.complete();
    }

    @GameTest
    public void settlementTypesAreValid(TestContext context) {
        MinecraftServer server = context.getWorld().getServer();
        for (String error : WorldDataValidator.validate(server.getRegistryManager()))
            context.assertTrue(!error.contains("data/middle-earth/middle-earth/settlement_type/"), "settlement type error: " + error);
        context.assertTrue(server.getRegistryManager().getOrThrow(WorldRegistries.SETTLEMENT_TYPE).size() >= 4, "settlement types loaded");
        context.complete();
    }

    private static SettlementRecord record(int x, int z) {
        return new SettlementRecord(UUID.randomUUID(), CAMP, CAMP, "Test", GUNDABAD, SettlementType.Kind.SETTLEMENT,
                0, new BlockPos(x, 64, z), Map.of("guard", 2), false);
    }

    private static UUID idAt(ServerWorld world, int x, int z) {
        SettlementRecord record = Settlements.claimAt(world, x, z);
        return record == null ? null : record.id();
    }

    private static void loadChunks(ServerWorld world, int x, int z, int radius) {
        for (int cx = (x >> 4) - radius; cx <= (x >> 4) + radius; cx++)
            for (int cz = (z >> 4) - radius; cz <= (z >> 4) + radius; cz++)
                world.getChunk(cx, cz);
    }

    private static void place(ServerWorld world, Identifier structure, int x, int z) {
        MinecraftServer server = world.getServer();
        server.getCommandManager().parseAndExecute(server.getCommandSource().withWorld(world).withSilent(),
                "place structure " + structure + " " + x + " -60 " + z);
    }
}
