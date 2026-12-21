package net.sevenstars.middleearth.features.world.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * A saved settlement or outpost: identity, residents, store chest positions, steward, its numbers and staff.
 * residents() is the living count: those counted at the survey less places left empty by deaths. Later stages add laws.
 */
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
            Codec.BOOL.fieldOf("residents_counted").forGetter(r -> r.residentsCounted),
            Codec.INT.optionalFieldOf("beds", 0).forGetter(r -> r.beds),
            BlockPos.CODEC.listOf().optionalFieldOf("store_chests", List.of()).forGetter(r -> r.storeChests),
            Uuids.INT_STREAM_CODEC.optionalFieldOf("steward").forGetter(r -> Optional.ofNullable(r.steward)),
            SettlementEconomy.CODEC.optionalFieldOf("economy").forGetter(r -> Optional.ofNullable(r.economy)),
            SettlementStaff.CODEC.optionalFieldOf("staff", new SettlementStaff()).forGetter(r -> r.staff)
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
    private int beds;
    private List<BlockPos> storeChests;
    private UUID steward;
    private SettlementEconomy economy;
    private final SettlementStaff staff;

    public SettlementRecord(UUID id, Identifier type, Identifier structure, String name, Identifier faction, SettlementType.Kind kind,
                            int stage, BlockPos center, Map<String, Integer> residents, boolean residentsCounted) {
        this(id, type, structure, name, faction, kind, stage, center, residents, residentsCounted, 0, List.of(), Optional.empty(), Optional.empty(), new SettlementStaff());
    }

    private SettlementRecord(UUID id, Identifier type, Identifier structure, String name, Identifier faction, SettlementType.Kind kind,
                             int stage, BlockPos center, Map<String, Integer> residents, boolean residentsCounted, int beds,
                             List<BlockPos> storeChests, Optional<UUID> steward, Optional<SettlementEconomy> economy, SettlementStaff staff) {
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
        this.beds = beds;
        this.storeChests = List.copyOf(storeChests);
        this.steward = steward.orElse(null);
        this.economy = economy.orElse(null);
        this.staff = staff;
    }

    public UUID id() { return id; }
    public Identifier type() { return type; }
    public Identifier structure() { return structure; }
    public String name() { return name; }
    public Identifier faction() { return faction; }
    public SettlementType.Kind kind() { return kind; }
    public int stage() { return stage; }
    public BlockPos center() { return center; }
    public Map<String, Integer> residents() {
        Map<String, Integer> living = new HashMap<>(residents);
        staff.vacant().forEach((job, open) -> living.computeIfPresent(job, (j, n) -> n - open > 0 ? n - open : null));
        return Map.copyOf(living);
    }

    /** Everyone the settlement houses, counting the places a death left empty. */
    public Map<String, Integer> counted() { return Map.copyOf(residents); }
    public SettlementStaff staff() { return staff; }
    public boolean residentsCounted() { return residentsCounted; }
    public int beds() { return beds; }
    public List<BlockPos> storeChests() { return storeChests; }
    public Optional<UUID> steward() { return Optional.ofNullable(steward); }
    public boolean hasPlayerSteward() { return steward != null; }

    public @Nullable SettlementEconomy economy() { return economy; }

    public void setStage(int stage) { this.stage = stage; }
    public void setSteward(UUID steward) { this.steward = steward; }
    public void setEconomy(SettlementEconomy economy) { this.economy = economy; }

    public void setLayout(int beds, List<BlockPos> storeChests) {
        this.beds = beds;
        this.storeChests = List.copyOf(storeChests);
    }

    void changeResident(String job, int by) {
        residents.merge(job, by, Integer::sum);
        if (residents.get(job) <= 0)
            residents.remove(job);
        staff.dropVacancy(job, residents.getOrDefault(job, 0));
    }

    public int residentCount() {
        return residents().values().stream().mapToInt(Integer::intValue).sum();
    }

    /** A resident with this job died; true if the settlement had one to lose. */
    public boolean vacate(String job) {
        if (residents.getOrDefault(job, 0) <= staff.vacant().getOrDefault(job, 0))
            return false;
        staff.vacate(job);
        return true;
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
                && center.equals(r.center) && residents.equals(r.residents) && residentsCounted == r.residentsCounted
                && beds == r.beds && storeChests.equals(r.storeChests) && Objects.equals(steward, r.steward)
                && Objects.equals(economy, r.economy) && staff.equals(r.staff);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
