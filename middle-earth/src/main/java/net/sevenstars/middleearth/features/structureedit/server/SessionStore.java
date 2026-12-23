package net.sevenstars.middleearth.features.structureedit.server;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerTickManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Uuids;
import net.minecraft.util.math.BlockBox;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateType;
import net.sevenstars.middleearth.features.structureedit.StructureEditing;
import net.sevenstars.middleearth.features.structureedit.net.BuilderSync;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

// What each builder has open, saved with the world
public class SessionStore extends PersistentState {
    private static final int DEFAULT_GAP = 4;

    private static final Codec<Map<UUID, StructureEditSession>> SESSIONS_CODEC = Codec.mapPair(Uuids.STRING_CODEC.fieldOf("builder"), StructureEditSession.CODEC).codec().listOf()
            .xmap(sessions -> sessions.stream().collect(Pair.toMap()), sessions -> sessions.entrySet().stream().map(entry -> Pair.of(entry.getKey(), entry.getValue())).toList());
    public static final Codec<SessionStore> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            SESSIONS_CODEC.fieldOf("sessions").forGetter(store -> store.sessions),
            Codec.unboundedMap(Uuids.STRING_CODEC, Codec.INT).fieldOf("gaps").forGetter(store -> store.gaps),
            Uuids.STRING_CODEC.listOf().optionalFieldOf("singles", List.of()).forGetter(store -> List.copyOf(store.singles)),
            Codec.unboundedMap(Uuids.STRING_CODEC, TestStructures.Test.CODEC.listOf()).optionalFieldOf("tests", Map.of()).forGetter(SessionStore::testsByBuilder)
    ).apply(instance, SessionStore::new));
    private static final PersistentStateType<SessionStore> TYPE = new PersistentStateType<>("middle_earth_structure_editing", SessionStore::new, CODEC, (DataFixTypes) null);

    private final Map<UUID, StructureEditSession> sessions = new HashMap<>();
    private final Map<UUID, Integer> gaps = new HashMap<>();
    // Builders with a `new` build, which stands on structure blocks and has no session
    private final Set<UUID> singles = new HashSet<>();
    // To who made it
    private final Map<TestStructures.Test, UUID> tests = new LinkedHashMap<>();
    // Not saved, as the game does not save a freeze either
    private boolean froze;

    SessionStore() {}

    private SessionStore(Map<UUID, StructureEditSession> sessions, Map<UUID, Integer> gaps, List<UUID> singles, Map<UUID, List<TestStructures.Test>> tests) {
        this.sessions.putAll(sessions);
        this.gaps.putAll(gaps);
        this.singles.addAll(singles);
        tests.forEach((id, made) -> made.forEach(test -> this.tests.put(test, id)));
    }

    public static void register() {
        ServerPlayerEvents.JOIN.register(SessionStore::joined);
        // Every tick, as edits that came back with the world have no freeze yet, and /tick unfreeze or a sprint takes it away
        ServerTickEvents.START_SERVER_TICK.register(server -> of(server).pause(server));
    }

    public static SessionStore of(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE);
    }

    private Map<UUID, List<TestStructures.Test>> testsByBuilder() {
        return tests.entrySet().stream().collect(Collectors.groupingBy(Map.Entry::getValue, Collectors.mapping(Map.Entry::getKey, Collectors.toList())));
    }

    void changed(MinecraftServer server) {
        markDirty();
        pause(server);
        BuilderSync.refreshAll(server);
    }

    // Chunks and sessions are else saved minutes apart. After a crash in between, a session could save other blocks as its pieces
    void sessionChanged(MinecraftServer server) {
        changed(server);
        server.saveAll(true, false, false);
    }

    // The world is frozen while pieces are edited, so nothing grows, flows or burns. A freeze from before is left as it was
    private void pause(MinecraftServer server) {
        ServerTickManager ticks = server.getTickManager();
        if(isEditing()) {
            boolean sprinted = ticks.stopSprinting();
            if(!ticks.isFrozen()) {
                ticks.setFrozen(true);
                froze = true;
                StructureEditing.log("the world stands still while pieces are edited");
            } else if(!sprinted) {
                return;
            }
            // Read once a tick. Without this the rest of the current one still runs, and plates roll their food in it
            ticks.step();
        } else if(froze) {
            ticks.setFrozen(false);
            froze = false;
            StructureEditing.log("the world runs again");
        }
    }

    public boolean isEditing() {
        return !sessions.isEmpty() || !singles.isEmpty();
    }

    public @Nullable StructureEditSession get(UUID id) {
        return sessions.get(id);
    }

    void setSession(MinecraftServer server, UUID id, @Nullable StructureEditSession session) {
        if(session == null)
            sessions.remove(id);
        else
            sessions.put(id, session);
        sessionChanged(server);
    }

    // Another builder's piece would be saved with whatever is put in its place
    void refuseOthers(ServerWorld world, @Nullable StructureEditSession own, BlockBox box) throws CommandSyntaxException {
        for(Map.Entry<UUID, StructureEditSession> entry : sessions.entrySet()) {
            StructureEditSession other = entry.getValue();
            if(other != own && other.getDimension().equals(world.getRegistryKey()) && other.reaches(box))
                throw StructureEditing.refuse(StructureEditing.text(world.getServer().getPlayerManager().getPlayer(entry.getKey()) == null
                        ? "structure_bounds.absent_builder" : "structure_bounds.other_builder", other.getId()));
        }
    }

    public int gapOf(UUID id) {
        return gaps.getOrDefault(id, DEFAULT_GAP);
    }

    public void setGap(MinecraftServer server, UUID id, int gap) {
        gaps.put(id, Math.clamp(gap, 0, StructureEditSession.MAXIMUM_GAP));
        changed(server);
    }

    public void beginSingle(MinecraftServer server, UUID id) {
        singles.add(id);
        changed(server);
    }

    // False if there was none
    public boolean endSingle(MinecraftServer server, UUID id) {
        if(!singles.remove(id))
            return false;
        changed(server);
        return true;
    }

    List<UUID> absent(MinecraftServer server) {
        return Stream.<Collection<UUID>>of(sessions.keySet(), singles, tests.values()).flatMap(Collection::stream).distinct()
                .filter(id -> server.getPlayerManager().getPlayer(id) == null).toList();
    }

    // The host of a world takes over what absent players left open: offline and in the dev client their id is a new one each time
    private static void joined(ServerPlayerEntity player) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if(!server.isHost(player.getPlayerConfigEntry()))
            return;
        SessionStore store = of(server);
        UUID host = player.getUuid();
        for(UUID id : store.absent(server)) {
            if(store.singles.remove(id))
                store.singles.add(host);
            store.tests.replaceAll((test, maker) -> maker.equals(id) ? host : maker);
            if(store.sessions.containsKey(host) || !store.sessions.containsKey(id))
                continue;
            StructureEditSession left = store.sessions.remove(id);
            store.sessions.put(host, left);
            store.gaps.put(host, store.gapOf(id));
            store.gaps.remove(id);
            StructureEditing.log("%s goes on with %s".formatted(player.getName().getString(), left.getId()));
        }
        store.changed(server);
    }

    List<TestStructures.Test> testsOf(UUID id) {
        return testsByBuilder().getOrDefault(id, List.of());
    }

    boolean isTest(TestStructures.Test test) {
        return tests.containsKey(test);
    }

    // Takes the place of the same test, whoever made that
    void addTest(MinecraftServer server, UUID id, TestStructures.Test test) {
        tests.put(test, id);
        changed(server);
    }

    void setTests(MinecraftServer server, UUID id, List<TestStructures.Test> left) {
        tests.values().removeIf(id::equals);
        left.forEach(test -> tests.put(test, id));
        changed(server);
    }
}
