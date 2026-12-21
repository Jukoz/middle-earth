package net.sevenstars.middleearth.test;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.storage.NbtReadView;
import net.minecraft.storage.NbtWriteView;
import net.minecraft.test.TestContext;
import net.minecraft.util.ErrorReporter;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.features.world.event.WorldEvent;
import net.sevenstars.middleearth.features.world.event.WorldEventBus;
import net.sevenstars.middleearth.features.world.event.WorldEventType;
import net.sevenstars.middleearth.features.world.performance.AutoPreset;
import net.sevenstars.middleearth.features.world.performance.PerformancePreset;
import net.sevenstars.middleearth.features.world.player.PendingChanges;
import net.sevenstars.middleearth.features.world.player.WorldPlayerData;
import net.sevenstars.middleearth.features.world.registry.Regions;
import net.sevenstars.middleearth.features.world.registry.WorldDataValidator;
import net.sevenstars.middleearth.features.world.save.RegionRecordStore;
import net.sevenstars.middleearth.features.world.save.WorldSaves;
import net.sevenstars.middleearth.features.world.save.WorldState;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Tests for the data checker, region and player saves, pending changes, kill events and the auto preset. */
public class WorldFoundationTests {
    private static final String DATA = "data/middle-earth-test/middle-earth/";
    private static final WorldPlayerData.Section<Integer> COUNTER =
            WorldPlayerData.registerSection("gametest_counter", Codec.INT, () -> 0);
    private static final Identifier GIFT = Identifier.of("middle-earth-test", "gift");

    record TestRecord(UUID id, int x, int z, String name) {
        static final Codec<TestRecord> CODEC = RecordCodecBuilder.create(i -> i.group(
                Uuids.INT_STREAM_CODEC.fieldOf("id").forGetter(TestRecord::id),
                Codec.INT.fieldOf("x").forGetter(TestRecord::x),
                Codec.INT.fieldOf("z").forGetter(TestRecord::z),
                Codec.STRING.fieldOf("name").forGetter(TestRecord::name)
        ).apply(i, TestRecord::new));
    }

    @GameTest
    public void dataCheckerReportsBrokenFiles(TestContext context) {
        List<String> errors = WorldDataValidator.validate(context.getWorld().getRegistryManager());
        assertHas(context, errors, DATA + "region/broken_region.json: unknown faction middle-earth:no_such_faction");
        assertHas(context, errors, DATA + "region_neighbours/broken_region.json: borders middle-earth-test:sample_heartland, but");
        assertHas(context, errors, DATA + "quest/broken_quest.json step 1: unknown NPC type middle-earth:no_such_npc");
        for (String error : errors)
            context.assertTrue(!error.contains("/sample_"), "a valid sample file was reported: " + error);

        Regions.rebuild(context.getWorld().getServer());
        context.assertEquals(Identifier.of("middle-earth-test", "sample_heartland"), Regions.at(50, 50), "region at 50,50");
        context.assertEquals(Identifier.of("middle-earth-test", "sample_frontier"), Regions.at(150, 50), "region at 150,50");
        context.assertTrue(Regions.at(500, 500) == null, "no region at 500,500");
        context.complete();
    }

    @GameTest
    public void regionStoreWritesOnlyChangedAreas(TestContext context) {
        MinecraftServer server = context.getWorld().getServer();
        var dir = WorldSaves.dir(server, "gametest_store_" + System.nanoTime());
        RegionRecordStore<TestRecord> store = open(dir);
        TestRecord a = new TestRecord(UUID.randomUUID(), 0, 0, "a");
        TestRecord b = new TestRecord(UUID.randomUUID(), 10, 10, "b");
        TestRecord c = new TestRecord(UUID.randomUUID(), 600, 0, "c");
        store.put(a);
        store.put(b);
        store.put(c);
        context.assertEquals(2, store.save(true), "areas written on first save");
        context.assertEquals(0, store.save(true), "areas written with nothing changed");

        RegionRecordStore<TestRecord> reloaded = open(dir);
        context.assertEquals(a, reloaded.get(a.id()), "record a after reload");
        context.assertEquals(b, reloaded.get(b.id()), "record b after reload");
        context.assertEquals(c, reloaded.get(c.id()), "record c after reload");

        reloaded.put(new TestRecord(b.id(), 10, 10, "b2"));
        context.assertEquals(1, reloaded.save(true), "areas written after one change");
        reloaded.put(new TestRecord(c.id(), 20, 20, "c moved"));
        context.assertEquals(2, reloaded.save(true), "areas written after a move between areas");

        RegionRecordStore<TestRecord> again = open(dir);
        context.assertEquals("c moved", again.get(c.id()).name(), "moved record after reload");
        context.assertEquals(3, again.inArea(0, 0).size(), "records in the first area");
        context.assertEquals(0, again.inArea(600, 0).size(), "records left in the second area");
        context.complete();
    }

    @GameTest
    public void playerDataSurvivesDeathAndLogout(TestContext context) {
        ServerPlayerEntity player = context.createMockCreativeServerPlayerInWorld();
        WorldPlayerData.of(player).set(COUNTER, 7);

        NbtWriteView saved = NbtWriteView.create(ErrorReporter.EMPTY, context.getWorld().getRegistryManager());
        player.writeData(saved);
        ServerPlayerEntity loggedIn = context.createMockCreativeServerPlayerInWorld();
        loggedIn.readData(NbtReadView.create(ErrorReporter.EMPTY, context.getWorld().getRegistryManager(), saved.getNbt()));
        context.assertEquals(7, WorldPlayerData.of(loggedIn).get(COUNTER), "counter after logout and login");

        ServerPlayerEntity respawned = context.getWorld().getServer().getPlayerManager()
                .respawnPlayer(player, false, net.minecraft.entity.Entity.RemovalReason.KILLED);
        context.assertEquals(7, WorldPlayerData.of(respawned).get(COUNTER), "counter after death");
        context.complete();
    }

    @GameTest
    public void pendingChangesWaitForJoin(TestContext context) {
        MinecraftServer server = context.getWorld().getServer();
        int[] received = {0};
        PendingChanges.handler(GIFT, (player, data) -> received[0] += data.getInt("amount", 0));

        UUID offline = UUID.randomUUID();
        PendingChanges.send(server, offline, GIFT, amount(3));
        context.assertEquals(1, WorldState.get(server).pendingFor(offline), "queued for an offline player");
        context.assertEquals(0, received[0], "applied while offline");

        ServerPlayerEntity online = context.createMockCreativeServerPlayerInWorld();
        PendingChanges.send(server, online.getUuid(), GIFT, amount(2));
        context.assertEquals(2, received[0], "applied at once to an online player");

        WorldState.get(server).queue(online.getUuid(), new WorldState.PendingChange(GIFT, amount(5)));
        PendingChanges.drain(online);
        context.assertEquals(7, received[0], "applied on join");
        context.assertEquals(0, WorldState.get(server).pendingFor(online.getUuid()), "queue after join");
        context.complete();
    }

    @GameTest
    public void killFiresEventForThatPlayerOnly(TestContext context) {
        ServerPlayerEntity killer = context.createMockCreativeServerPlayerInWorld();
        ServerPlayerEntity other = context.createMockCreativeServerPlayerInWorld();
        List<WorldEvent> killerSaw = new ArrayList<>();
        List<WorldEvent> otherSaw = new ArrayList<>();
        var a = WorldEventBus.subscribe(killer.getUuid(), WorldEventType.KILL, killerSaw::add);
        var b = WorldEventBus.subscribe(other.getUuid(), WorldEventType.KILL, otherSaw::add);

        ZombieEntity zombie = context.spawnEntity(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        zombie.damage(context.getWorld(), context.getWorld().getDamageSources().playerAttack(killer), 1000);
        a.cancel();
        b.cancel();

        context.assertEquals(1, killerSaw.size(), "kill events for the killer");
        context.assertTrue(killerSaw.get(0).target() == zombie, "the event names the zombie");
        context.assertEquals(0, otherSaw.size(), "kill events for another player");
        context.assertTrue(!WorldEventBus.wants(WorldEventType.KILL, killer.getUuid()), "still listening after cancel");
        context.complete();
    }

    @GameTest
    public void autoPresetStepsDownAndBack(TestContext context) {
        AutoPreset auto = new AutoPreset();
        PerformancePreset chosen = PerformancePreset.STANDARD;
        PerformancePreset current = chosen;
        long t = 0;
        for (; t < 60_000; t += 1000)
            current = auto.observe(60, t, current, chosen);
        context.assertEquals(PerformancePreset.STANDARD, current, "before a full minute over budget");
        current = auto.observe(60, t, current, chosen);
        context.assertEquals(PerformancePreset.LOW, current, "after a minute over budget");

        for (t += 1000; t < 200_000; t += 1000)
            current = auto.observe(45, t, current, chosen);
        context.assertEquals(PerformancePreset.LOW, current, "between budget and recovery");

        long start = t;
        for (; t <= start + 60_000; t += 1000)
            current = auto.observe(30, t, current, chosen);
        context.assertEquals(PerformancePreset.STANDARD, current, "after a minute recovered");
        for (; t <= start + 300_000; t += 1000)
            current = auto.observe(10, t, current, chosen);
        context.assertEquals(PerformancePreset.STANDARD, current, "never above the chosen preset");
        context.complete();
    }

    private static RegionRecordStore<TestRecord> open(java.nio.file.Path dir) {
        return new RegionRecordStore<>(dir, TestRecord.CODEC, NbtOps.INSTANCE, TestRecord::id, r -> new int[]{r.x(), r.z()});
    }

    private static NbtCompound amount(int n) {
        NbtCompound nbt = new NbtCompound();
        nbt.putInt("amount", n);
        return nbt;
    }

    private static void assertHas(TestContext context, List<String> errors, String start) {
        context.assertTrue(errors.stream().anyMatch(e -> e.startsWith(start)), "missing error: " + start + " in " + errors);
    }
}
