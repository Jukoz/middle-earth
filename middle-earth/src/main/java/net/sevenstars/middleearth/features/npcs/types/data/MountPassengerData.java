package net.sevenstars.middleearth.features.npcs.types.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.features.npcs.types.NpcTypeLookup;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.types.NpcType;

import java.util.List;
import java.util.Optional;
import java.util.Random;

public class MountPassengerData {
    public static class Fields {
        public static final String ENTITY_TYPE = "entity_type";
        public static final String NPC_TYPE = "npc_type";
        public static final String WEIGHT = "weight";
        public static final String DISCARD_CHANCE = "discard_chance";
    }

    public static final Codec<MountPassengerData> CODEC = RecordCodecBuilder.<MountPassengerData>create(instance -> instance.group(
            Identifier.CODEC.optionalFieldOf(MountPassengerData.Fields.ENTITY_TYPE).forGetter(data -> Optional.ofNullable(data.entityType)),
            Identifier.CODEC.optionalFieldOf(MountPassengerData.Fields.NPC_TYPE).forGetter(MountPassengerData::getOptionalNpcType),
            Codec.INT.optionalFieldOf(MountPassengerData.Fields.WEIGHT).forGetter(MountPassengerData::getOptionalWeight),
            Codec.DOUBLE.optionalFieldOf(MountPassengerData.Fields.DISCARD_CHANCE).forGetter(MountPassengerData::getDiscardChances)
    ).apply(instance, MountPassengerData::new)).validate(MountPassengerData::validate);

    // Null when the passenger is an NPC
    private Identifier entityType = null;
    private Identifier npcType = null;
    private Integer weight = null;
    private Double discardChance = null;

    private List<MountPassengerSlotData> passengerSlots;

    private static DataResult<MountPassengerData> validate(MountPassengerData data) {
        return (data.entityType == null) != (data.npcType == null) ? DataResult.success(data) : DataResult.error(() -> "name either an entity type or an NPC type");
    }

    private MountPassengerData(
            Optional<Identifier> entityType,
            Optional<Identifier> npcType,
            Optional<Integer> weight,
            Optional<Double> discardChance) {
        this.entityType = entityType.orElse(null);
        this.npcType = npcType.orElse(null);
        this.weight = weight.orElse(null);
        this.discardChance = discardChance.orElse(null);
    }

    public MountPassengerData(EntityType<?> entityType){
        this.entityType = Registries.ENTITY_TYPE.getId(entityType);
    }

    public MountPassengerData(RegistryKey<NpcType> npcType){
        this.npcType = npcType.getValue();
    }

    public Identifier getNpcType(Identifier defaultNpcType) {
        return npcType == null ? defaultNpcType : npcType;
    }

    private Optional<Identifier> getOptionalNpcType() {
        return npcType == null ? Optional.empty() : Optional.of(npcType);

    }

    public Integer getWeight(int defaultValue) {
        return weight == null ? defaultValue : weight;
    }

    private Optional<Integer> getOptionalWeight() {
        return weight == null || weight == 1 ? Optional.empty() : Optional.of(weight);
    }

    public MountPassengerData withWeight(int newWeight) {
        this.weight = newWeight;
        return this;
    }

    public MountPassengerData withDiscardChance(double chance){
        this.discardChance = chance;
        return this;
    }

    private Optional<Double> getDiscardChances() {
        return Optional.ofNullable(discardChance);
    }

    public boolean isDiscarded(Random random) {
        if(discardChance == null)
            return false;
        double obtained = random.nextDouble();
        return obtained <= discardChance;
    }

    public LivingEntity createEntity(ServerWorld serverWorld, LivingEntity owner) {
        EntityType<?> type = this.npcType != null ? NpcTypeLookup.getNpcType(serverWorld, this.npcType).getEntityType() : Registries.ENTITY_TYPE.get(this.entityType);
        var notLiving = type.create(serverWorld, SpawnReason.NATURAL);
        if(notLiving == null)
            return null;
        if(notLiving instanceof LivingEntity entity){
            serverWorld.spawnEntity(entity);
            entity.setPosition(owner.getEntityPos());
            if(entity instanceof NpcEntity npc){
                npc.prepareNpcIdentifier(npcType);
                npc.prepare();
            }
            if (entity instanceof MobEntity mob) {
                mob.initialize(
                        serverWorld,
                        serverWorld.getLocalDifficulty(owner.getBlockPos()),
                        SpawnReason.EVENT,
                        null
                );
            }

            return entity;
        }
        return null;
    }
}
