package net.sevenstars.middleearth.features.structureedit.server;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerTickManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Uuids;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateType;
import net.sevenstars.middleearth.features.structureedit.StructureEditing;
import net.sevenstars.middleearth.features.structureedit.net.BuilderSync;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

// What each builder has open, saved with the world
public class SessionStore extends PersistentState {
    static final int DEFAULT_GAP = 4;

    // Single is a `new` build, which stands on structure blocks and has no session
    record Builder(@Nullable StructureEditSession session, int gap, boolean single, List<TestStructures.Test> tests) {
        static final Builder NONE = new Builder(null, DEFAULT_GAP, false, List.of());

        Builder withSession(@Nullable StructureEditSession changed) {
            return new Builder(changed, gap, single, tests);
        }

        Builder withGap(int changed) {
            return new Builder(session, changed, single, tests);
        }

        Builder withSingle(boolean changed) {
            return new Builder(session, gap, changed, tests);
        }

        Builder withTests(List<TestStructures.Test> changed) {
            return new Builder(session, gap, single, changed);
        }

        boolean isEditing() {
            return session != null || single;
        }
    }

    public static final Codec<SessionStore> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            StructureEditSession.CODEC.listOf().fieldOf("sessions").forGetter(store -> List.copyOf(store.each(Builder::session, Objects::nonNull).values())),
            Codec.unboundedMap(Uuids.STRING_CODEC, Codec.INT).fieldOf("gaps").forGetter(store -> store.each(Builder::gap, gap -> gap != DEFAULT_GAP)),
            Uuids.STRING_CODEC.listOf().optionalFieldOf("singles", List.of()).forGetter(store -> List.copyOf(store.each(Builder::single, single -> single).keySet())),
            Codec.unboundedMap(Uuids.STRING_CODEC, TestStructures.Test.CODEC.listOf()).optionalFieldOf("tests", Map.of()).forGetter(store -> store.each(Builder::tests, tests -> !tests.isEmpty()))
    ).apply(instance, SessionStore::new));
    private static final PersistentStateType<SessionStore> TYPE = new PersistentStateType<>("middle_earth_structure_editing", SessionStore::new, CODEC, (DataFixTypes) null);

    private final Map<UUID, Builder> builders = new HashMap<>();
    // Not saved, as the game does not save a freeze either
    private boolean froze;

    SessionStore() {}

    private SessionStore(List<StructureEditSession> sessions, Map<UUID, Integer> gaps, List<UUID> singles, Map<UUID, List<TestStructures.Test>> tests) {
        sessions.forEach(session -> edit(session.getBuilder(), builder -> builder.withSession(session)));
        gaps.forEach((id, gap) -> edit(id, builder -> builder.withGap(gap)));
        singles.forEach(id -> edit(id, builder -> builder.withSingle(true)));
        tests.forEach((id, made) -> edit(id, builder -> builder.withTests(made)));
    }

    public static SessionStore of(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE);
    }

    private <T> Map<UUID, T> each(Function<Builder, T> part, Predicate<T> worthSaving) {
        Map<UUID, T> parts = new HashMap<>();
        builders.forEach((id, builder) -> {
            T value = part.apply(builder);
            if(worthSaving.test(value))
                parts.put(id, value);
        });
        return parts;
    }

    private Builder builder(UUID id) {
        return builders.getOrDefault(id, Builder.NONE);
    }

    private void edit(UUID id, UnaryOperator<Builder> change) {
        builders.put(id, change.apply(builder(id)));
    }

    void change(MinecraftServer server, UUID id, UnaryOperator<Builder> change) {
        StructureEditSession before = get(id);
        edit(id, change);
        changed(server);
        // Chunks and sessions are else saved minutes apart. After a crash in between, a session could save other blocks as its pieces
        if(get(id) != before)
            server.saveAll(true, false, false);
    }

    void changed(MinecraftServer server) {
        markDirty();
        pause(server);
        BuilderSync.refreshAll(server);
    }

    // The world is frozen while pieces are edited, so nothing grows, flows or burns. A freeze from before is left as it was
    void pause(MinecraftServer server) {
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
        return builders.values().stream().anyMatch(Builder::isEditing);
    }

    public @Nullable StructureEditSession get(UUID id) {
        return builder(id).session();
    }

    public int gapOf(UUID id) {
        return builder(id).gap();
    }

    public void setGap(MinecraftServer server, UUID id, int gap) {
        change(server, id, builder -> builder.withGap(Math.clamp(gap, 0, StructureEditSession.MAXIMUM_GAP)));
    }

    public void beginSingle(MinecraftServer server, UUID id) {
        change(server, id, builder -> builder.withSingle(true));
    }

    // False if there was none
    public boolean endSingle(MinecraftServer server, UUID id) {
        if(!builder(id).single())
            return false;
        change(server, id, builder -> builder.withSingle(false));
        return true;
    }

    List<UUID> absent(MinecraftServer server) {
        return builders.keySet().stream().filter(id -> server.getPlayerManager().getPlayer(id) == null).toList();
    }

    // The host of a world takes over what absent players left open: offline and in the dev client their id is a new one each time
    public static void joined(ServerPlayerEntity player) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if(!server.isHost(player.getPlayerConfigEntry()))
            return;
        SessionStore store = of(server);
        UUID host = player.getUuid();
        for(UUID id : store.absent(server)) {
            if(id.equals(host))
                continue;
            Builder left = store.builder(id);
            Builder own = store.builder(host);
            boolean takes = own.session() == null && left.session() != null;
            store.builders.put(host, new Builder(takes ? left.session().ownedBy(host) : own.session(), takes ? left.gap() : own.gap(), own.single() || left.single(),
                    Stream.concat(own.tests().stream(), left.tests().stream()).toList()));
            store.builders.put(id, takes ? Builder.NONE : new Builder(left.session(), left.gap(), false, List.of()));
            if(takes)
                StructureEditing.log("%s goes on with %s".formatted(player.getName().getString(), left.session().getId()));
        }
        store.changed(server);
    }

    List<TestStructures.Test> testsOf(UUID id) {
        return builder(id).tests();
    }

    boolean isTest(TestStructures.Test test) {
        return builders.values().stream().anyMatch(builder -> builder.tests().contains(test));
    }

    // Takes the place of the same test, whoever made that
    void addTest(MinecraftServer server, UUID id, TestStructures.Test test) {
        builders.replaceAll((other, builder) -> builder.withTests(builder.tests().stream().filter(made -> !made.equals(test)).toList()));
        change(server, id, builder -> builder.withTests(Stream.concat(builder.tests().stream(), Stream.of(test)).toList()));
    }

    void setTests(MinecraftServer server, UUID id, List<TestStructures.Test> left) {
        change(server, id, builder -> builder.withTests(left));
    }
}
