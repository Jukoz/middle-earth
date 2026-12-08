package net.sevenstars.middleearth.features.world.save;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateType;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** The World Update's small world-wide file: pending player changes, settlement names in use, running time, faction tithes, war data from stage 6. */
public class WorldState extends PersistentState {
    public record PendingChange(Identifier type, NbtCompound data) {
        public static final Codec<PendingChange> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.fieldOf("type").forGetter(PendingChange::type),
                NbtCompound.CODEC.fieldOf("data").forGetter(PendingChange::data)
        ).apply(instance, PendingChange::new));
    }

    private static final int VERSION = 1;

    public static final Codec<WorldState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("version", VERSION).forGetter(s -> VERSION),
            Codec.unboundedMap(Uuids.STRING_CODEC, PendingChange.CODEC.listOf()).optionalFieldOf("pending", Map.of()).forGetter(s -> s.pending),
            Codec.unboundedMap(Identifier.CODEC, Codec.STRING.listOf()).optionalFieldOf("settlement_names", Map.of()).forGetter(s -> s.settlementNames),
            Codec.LONG.optionalFieldOf("running_ticks", 0L).forGetter(s -> s.running),
            Codec.unboundedMap(Identifier.CODEC, Codec.LONG).optionalFieldOf("faction_tithes", Map.of()).forGetter(s -> s.tithes)
    ).apply(instance, WorldState::new));

    private static final PersistentStateType<WorldState> TYPE =
            new PersistentStateType<>("middle-earth_world_update", WorldState::new, CODEC, (DataFixTypes) null);

    private final Map<UUID, List<PendingChange>> pending = new HashMap<>();
    private final Map<Identifier, List<String>> settlementNames = new HashMap<>();
    private long running;
    private final Map<Identifier, Long> tithes = new HashMap<>();

    public WorldState() {}

    private WorldState(int version, Map<UUID, List<PendingChange>> pending, Map<Identifier, List<String>> settlementNames, long running, Map<Identifier, Long> tithes) {
        this.running = running;
        this.tithes.putAll(tithes);
        pending.forEach((id, list) -> this.pending.put(id, new ArrayList<>(list)));
        settlementNames.forEach((type, names) -> this.settlementNames.put(type, new ArrayList<>(names)));
    }

    public static WorldState get(MinecraftServer server) {
        return server.getWorld(World.OVERWORLD).getPersistentStateManager().getOrCreate(TYPE);
    }

    public void queue(UUID player, PendingChange change) {
        pending.computeIfAbsent(player, id -> new ArrayList<>()).add(change);
        markDirty();
    }

    public List<PendingChange> take(UUID player) {
        List<PendingChange> changes = pending.remove(player);
        if (changes == null)
            return List.of();
        markDirty();
        return changes;
    }

    /** Every settlement name in use in the world, from any type or player, lower-cased. */
    public Set<String> usedSettlementNames() {
        Set<String> used = new HashSet<>();
        settlementNames.values().forEach(names -> names.forEach(n -> used.add(n.toLowerCase(Locale.ROOT))));
        return used;
    }

    /** Server ticks the world has run for; stops while the server is stopped or a singleplayer world is closed. */
    public long running() {
        return running;
    }

    /** Copper a faction has taken from its settlements' tax, kept for the war stage. */
    public long tithes(Identifier faction) {
        return tithes.getOrDefault(faction, 0L);
    }

    public void addTithe(Identifier faction, long copper) {
        if (copper == 0)
            return;
        tithes.merge(faction, copper, Long::sum);
        markDirty();
    }

    public void advanceRunning() {
        running++;
        markDirty();
    }

    public void useSettlementName(Identifier type, String name) {
        settlementNames.computeIfAbsent(type, t -> new ArrayList<>()).add(name);
        markDirty();
    }

    public int pendingFor(UUID player) {
        return pending.getOrDefault(player, List.of()).size();
    }
}
