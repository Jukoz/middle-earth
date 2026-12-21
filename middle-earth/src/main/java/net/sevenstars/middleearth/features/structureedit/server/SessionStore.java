package net.sevenstars.middleearth.features.structureedit.server;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Uuids;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateType;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// Sessions by builder, saved with the world so the blocks and the sessions are never out of step
public class SessionStore extends PersistentState {
    static final int DEFAULT_GAP = 4;

    public static final Codec<SessionStore> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            StructureEditSession.CODEC.listOf().fieldOf("sessions").forGetter(store -> List.copyOf(store.sessions.values())),
            Codec.unboundedMap(Uuids.STRING_CODEC, Codec.INT).fieldOf("gaps").forGetter(store -> store.gaps)
    ).apply(instance, SessionStore::new));
    private static final PersistentStateType<SessionStore> TYPE = new PersistentStateType<>("middle_earth_structure_editing", SessionStore::new, CODEC, (DataFixTypes) null);

    private final Map<UUID, StructureEditSession> sessions = new HashMap<>();
    private final Map<UUID, Integer> gaps = new HashMap<>();

    SessionStore() {}

    private SessionStore(List<StructureEditSession> stored, Map<UUID, Integer> gaps) {
        for(StructureEditSession session : stored)
            sessions.put(session.getBuilder(), session);
        this.gaps.putAll(gaps);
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
        return !sessions.isEmpty();
    }

    int gapOf(UUID builder) {
        return gaps.getOrDefault(builder, DEFAULT_GAP);
    }

    void setGap(UUID builder, int gap) {
        gaps.put(builder, Math.clamp(gap, 0, StructureEditSession.MAXIMUM_GAP));
        markDirty();
    }
}
