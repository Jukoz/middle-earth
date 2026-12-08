package net.sevenstars.middleearth.features.world.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** A saved settlement or outpost. Later stages add stewards, prosperity, strength, treasury and laws. */
public class SettlementRecord {
    public static final Codec<SettlementRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Uuids.INT_STREAM_CODEC.fieldOf("id").forGetter(r -> r.id),
            Identifier.CODEC.fieldOf("type").forGetter(r -> r.type),
            Identifier.CODEC.fieldOf("structure").forGetter(r -> r.structure),
            Codec.STRING.fieldOf("name").forGetter(r -> r.name),
            Identifier.CODEC.fieldOf("faction").forGetter(r -> r.faction),
            SettlementType.Kind.CODEC.fieldOf("kind").forGetter(r -> r.kind),
            Codec.INT.fieldOf("stage").forGetter(r -> r.stage),
            BlockPos.CODEC.fieldOf("center").forGetter(r -> r.center),
            Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("residents").forGetter(r -> r.residents),
            Codec.BOOL.fieldOf("residents_counted").forGetter(r -> r.residentsCounted)
    ).apply(instance, SettlementRecord::new));

    private final UUID id;
    private final Identifier type;
    private final Identifier structure;
    private final String name;
    private Identifier faction;
    private final SettlementType.Kind kind;
    private int stage;
    private final BlockPos center;
    private final Map<String, Integer> residents;
    private boolean residentsCounted;

    public SettlementRecord(UUID id, Identifier type, Identifier structure, String name, Identifier faction, SettlementType.Kind kind,
                            int stage, BlockPos center, Map<String, Integer> residents, boolean residentsCounted) {
        this.id = id;
        this.type = type;
        this.structure = structure;
        this.name = name;
        this.faction = faction;
        this.kind = kind;
        this.stage = stage;
        this.center = center;
        this.residents = new HashMap<>(residents);
        this.residentsCounted = residentsCounted;
    }

    public UUID id() { return id; }
    public Identifier type() { return type; }
    public Identifier structure() { return structure; }
    public String name() { return name; }
    public Identifier faction() { return faction; }
    public SettlementType.Kind kind() { return kind; }
    public int stage() { return stage; }
    public BlockPos center() { return center; }
    public Map<String, Integer> residents() { return Map.copyOf(residents); }
    public boolean residentsCounted() { return residentsCounted; }

    public int residentCount() {
        return residents.values().stream().mapToInt(Integer::intValue).sum();
    }

    void setResidents(Map<String, Integer> counted) {
        residents.clear();
        residents.putAll(counted);
        residentsCounted = true;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof SettlementRecord r && id.equals(r.id) && type.equals(r.type) && structure.equals(r.structure)
                && name.equals(r.name) && faction.equals(r.faction) && kind == r.kind && stage == r.stage
                && center.equals(r.center) && residents.equals(r.residents) && residentsCounted == r.residentsCounted;
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
