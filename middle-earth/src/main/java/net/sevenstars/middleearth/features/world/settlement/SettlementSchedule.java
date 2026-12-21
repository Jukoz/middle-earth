package net.sevenstars.middleearth.features.world.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Uuids;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** One dimension's daily tick schedule, kept apart from the records so paused settlements never load. */
public class SettlementSchedule extends PersistentState {
    public static final class Entry {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.fieldOf("offset").forGetter(e -> e.offset),
                Codec.LONG.fieldOf("last_day").forGetter(e -> e.lastDay),
                Codec.LONG.fieldOf("last_visit").forGetter(e -> e.lastVisit),
                Codec.BOOL.fieldOf("paused").forGetter(e -> e.paused)
        ).apply(instance, Entry::new));

        public final int offset;
        public long lastDay;
        public long lastVisit;
        public boolean paused;

        public Entry(int offset, long lastDay, long lastVisit, boolean paused) {
            this.offset = offset;
            this.lastDay = lastDay;
            this.lastVisit = lastVisit;
            this.paused = paused;
        }
    }

    public static final Codec<SettlementSchedule> CODEC = Codec.unboundedMap(Uuids.STRING_CODEC, Entry.CODEC)
            .xmap(SettlementSchedule::new, s -> s.entries);

    private static final PersistentStateType<SettlementSchedule> TYPE =
            new PersistentStateType<>("middle-earth_settlement_ticks", SettlementSchedule::new, CODEC, (DataFixTypes) null);

    private final Map<UUID, Entry> entries = new HashMap<>();

    public SettlementSchedule() {}

    private SettlementSchedule(Map<UUID, Entry> entries) {
        this.entries.putAll(entries);
    }

    public static SettlementSchedule get(ServerWorld world) {
        return world.getPersistentStateManager().getOrCreate(TYPE);
    }

    public Map<UUID, Entry> entries() {
        return entries;
    }
}
