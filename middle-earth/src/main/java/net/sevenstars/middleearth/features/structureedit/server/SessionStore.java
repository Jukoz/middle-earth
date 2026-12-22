package net.sevenstars.middleearth.features.structureedit.server;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Uuids;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateType;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;

// Sessions by builder, saved with the world so the blocks and the sessions are never out of step
public class SessionStore extends PersistentState {
    static final int DEFAULT_GAP = 4;

    public static final Codec<SessionStore> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            StructureEditSession.CODEC.listOf().fieldOf("sessions").forGetter(store -> List.copyOf(store.sessions.values())),
            Codec.unboundedMap(Uuids.STRING_CODEC, Codec.INT).fieldOf("gaps").forGetter(store -> store.gaps),
            Uuids.STRING_CODEC.listOf().optionalFieldOf("singles", List.of()).forGetter(store -> List.copyOf(store.singles)),
            Codec.unboundedMap(Uuids.STRING_CODEC, TestStructures.Test.CODEC.listOf()).optionalFieldOf("tests", Map.of()).forGetter(store -> store.tests)
    ).apply(instance, SessionStore::new));
    private static final PersistentStateType<SessionStore> TYPE = new PersistentStateType<>("middle_earth_structure_editing", SessionStore::new, CODEC, (DataFixTypes) null);

    private final Map<UUID, StructureEditSession> sessions = new HashMap<>();
    private final Map<UUID, Integer> gaps = new HashMap<>();
    // Who has a single template open by its structure block
    private final Set<UUID> singles = new HashSet<>();
    private final Map<UUID, List<TestStructures.Test>> tests = new HashMap<>();

    SessionStore() {}

    private SessionStore(List<StructureEditSession> stored, Map<UUID, Integer> gaps, List<UUID> singles, Map<UUID, List<TestStructures.Test>> tests) {
        for(StructureEditSession session : stored)
            sessions.put(session.getBuilder(), session);
        this.gaps.putAll(gaps);
        this.singles.addAll(singles);
        this.tests.putAll(tests);
    }

    public static SessionStore of(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE);
    }

    public @Nullable StructureEditSession get(UUID builder) {
        return sessions.get(builder);
    }

    void put(StructureEditSession session) {
        sessions.put(session.getBuilder(), session);
        markDirty();
    }

    void remove(UUID builder) {
        if(sessions.remove(builder) != null)
            markDirty();
    }

    List<UUID> builders() {
        return List.copyOf(sessions.keySet());
    }

    boolean any() {
        return !sessions.isEmpty() || !singles.isEmpty();
    }

    // The host of a world takes over what absent players left open: offline and in the dev client their id is a new one each time
    public static void joined(ServerPlayerEntity player) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if(!server.isHost(player.getPlayerConfigEntry()))
            return;
        SessionStore store = of(server);
        UUID host = player.getUuid();
        Predicate<UUID> absent = builder -> !builder.equals(host) && server.getPlayerManager().getPlayer(builder) == null;
        for(UUID builder : store.builders()) {
            if(!absent.test(builder) || store.sessions.containsKey(host))
                continue;
            StructureEditSession left = store.sessions.remove(builder);
            store.sessions.put(host, left.ownedBy(host));
            Integer gap = store.gaps.remove(builder);
            if(gap != null)
                store.gaps.put(host, gap);
            StructureEditing.log("%s goes on with %s".formatted(player.getName().getString(), left.getStructure()));
        }
        if(store.singles.removeIf(absent))
            store.singles.add(host);
        for(UUID builder : List.copyOf(store.tests.keySet())) {
            if(absent.test(builder))
                store.setTests(host, Stream.concat(store.testsOf(host).stream(), store.tests.remove(builder).stream()).toList());
        }
        store.markDirty();
    }

    void addSingle(UUID builder) {
        if(singles.add(builder))
            markDirty();
    }

    boolean removeSingle(UUID builder) {
        boolean removed = singles.remove(builder);
        if(removed)
            markDirty();
        return removed;
    }

    boolean removeAbsentSingles(MinecraftServer server) {
        boolean removed = singles.removeIf(builder -> server.getPlayerManager().getPlayer(builder) == null);
        if(removed)
            markDirty();
        return removed;
    }

    List<TestStructures.Test> testsOf(UUID builder) {
        return tests.getOrDefault(builder, List.of());
    }

    void setTests(UUID builder, List<TestStructures.Test> left) {
        if(left.isEmpty())
            tests.remove(builder);
        else
            tests.put(builder, left);
        markDirty();
    }

    int gapOf(UUID builder) {
        return gaps.getOrDefault(builder, DEFAULT_GAP);
    }

    void setGap(UUID builder, int gap) {
        gaps.put(builder, Math.clamp(gap, 0, StructureEditSession.MAXIMUM_GAP));
        markDirty();
    }
}
