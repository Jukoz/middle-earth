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
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The World Update's small world-wide file: pending player changes now, war data from stage 6. */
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
            Codec.unboundedMap(Uuids.STRING_CODEC, PendingChange.CODEC.listOf()).optionalFieldOf("pending", Map.of()).forGetter(s -> s.pending)
    ).apply(instance, WorldState::new));

    private static final PersistentStateType<WorldState> TYPE =
            new PersistentStateType<>("middle-earth_world_update", WorldState::new, CODEC, (DataFixTypes) null);

    private final Map<UUID, List<PendingChange>> pending = new HashMap<>();

    public WorldState() {}

    private WorldState(int version, Map<UUID, List<PendingChange>> pending) {
        pending.forEach((id, list) -> this.pending.put(id, new ArrayList<>(list)));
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

    public int pendingFor(UUID player) {
        return pending.getOrDefault(player, List.of()).size();
    }
}
