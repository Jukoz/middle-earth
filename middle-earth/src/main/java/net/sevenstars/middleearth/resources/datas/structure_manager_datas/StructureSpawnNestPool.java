package net.sevenstars.middleearth.resources.datas.structure_manager_datas;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.entity.EntityType;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.resources.datas.factions.Faction;
import net.sevenstars.middleearth.features.npcs.types.NpcType;

import java.util.Optional;
import java.util.Random;

/// StructureSpawnNestPool is a list of npcs with spawn parameters such as weight, category, etc.
public class StructureSpawnNestPool {
    public static final Codec<StructureSpawnNestPool> CODEC = RecordCodecBuilder.<StructureSpawnNestPool>create(instance -> instance.group(
            EntityType.CODEC.optionalFieldOf("entity_type").forGetter(pool -> Optional.ofNullable(pool.entityType)),
            Codec.INT.fieldOf("weight").forGetter(StructureSpawnNestPool::getWeight),
            Codec.INT.fieldOf("amount").forGetter(StructureSpawnNestPool::getAmount),
            RegistryKey.createCodec(DynamicRegistriesME.FACTION).optionalFieldOf("faction_key").forGetter(StructureSpawnNestPool::getFaction),
            Identifier.CODEC.optionalFieldOf("npc_identifier").forGetter(StructureSpawnNestPool::getNpcIdentifier),
            Codec.INT.optionalFieldOf("max_amount").forGetter(StructureSpawnNestPool::getMaxAmount)
        ).apply(instance, StructureSpawnNestPool::new)).validate(StructureSpawnNestPool::validate);

    // Null on a pool of NPCs
    private final EntityType<?> entityType;
    private int weight;
    private int amount;
    private Optional<RegistryKey<Faction>> factionKey;
    private Optional<Identifier> npcIdentifier;
    private Optional<Integer> maxAmount;

    private static DataResult<StructureSpawnNestPool> validate(StructureSpawnNestPool data) {
        return (data.entityType == null) != (data.npcIdentifier.orElse(null) == null) ? DataResult.success(data) : DataResult.error(() -> "name either an entity type or an NPC type");
    }

    private StructureSpawnNestPool(Optional<EntityType<?>> entityType, int weight, int amount, Optional<RegistryKey<Faction>> factionKey, Optional<Identifier> npcIdentifier, Optional<Integer> maxAmount) {
        this.entityType = entityType.orElse(null);
        this.weight = weight;
        this.amount = amount;
        this.factionKey = factionKey;
        this.npcIdentifier = npcIdentifier;

        this.maxAmount = maxAmount;
    }

    private int getAmount(){
        return this.amount;
    }

    private Optional<Integer> getMaxAmount(){
        return this.maxAmount;
    }

    public StructureSpawnNestPool(RegistryKey<Faction> faction, RegistryKey<NpcType> npc, int weight){
        this((EntityType<?>) null, weight);
        this.factionKey = Optional.of(faction);
        this.npcIdentifier = Optional.of(npc.getValue());
    }

    public StructureSpawnNestPool(EntityType<?> entityType, int weight){
        this.entityType = entityType;
        this.weight = weight;
        this.amount = 1;
        this.factionKey = Optional.empty();
        this.npcIdentifier = Optional.empty();
        this.maxAmount = Optional.empty();
    }

    public StructureSpawnNestPool SetFixAmount(int amount){
        this.maxAmount = Optional.empty();
        this.amount = amount;
        return this;
    }
    public StructureSpawnNestPool SetRangeAmount(int minAmount, int maxAmount){
        this.amount = minAmount;
        this.maxAmount = Optional.of(maxAmount);
        return this;
    }
    public StructureSpawnNestPool SetWeight(int weight) {
        if(weight <= 0)
            weight = 1;
        this.weight = weight;
        return this;
    }
    public EntityType<?> getEntityType() {
        return entityType;
    }
    public int getEntityAmount(){
        if(maxAmount.isPresent()){
            Random random = new Random();
            return random.nextInt(amount, (maxAmount.get() + 1));
        }
        return this.amount;
    }
    public Optional<Identifier> getNpcIdentifier() {
        return this.npcIdentifier;
    }
    public Optional<RegistryKey<Faction>> getFaction() {
        return factionKey;
    }
    public int getWeight() {
        return this.weight;
    }
}
