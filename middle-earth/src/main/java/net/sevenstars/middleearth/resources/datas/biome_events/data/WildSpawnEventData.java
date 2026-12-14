package net.sevenstars.middleearth.resources.datas.biome_events.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.entity.EntityType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.NpcEntityTypes;

import java.util.List;
import java.util.Optional;

public class WildSpawnEventData {
    public static class Fields {
        public static final String ENTITY_TYPE = "entity_type";
        public static final String NPC_CLASS = "npc_class";
        public static final String PARTY = "party";
        public static final String WEIGHT = "weight";

        public static final String SAME_ENTITY_LIMITATION = "same_entity_limitation";

        public static final String LIGHT_LEVEL_MAXIMUM = "light_level_maximum";
        public static final String LIGHT_LEVEL_MINIMUM = "light_level_minimum";
        public static final String WORLD_HEIGHT_MAXIMUM = "should_spawn_below";
        public static final String WORLD_HEIGHT_MINIMUM = "should_spawn_above";

        public static final String REQUIRE_SKY = "require_sky";
        public static final String REQUIRE_UNDERGROUND = "require_underground";
        public static final String REQUIRE_NIGHT = "require_night";

        public static final String DISCARD_CHANCE = "discard_chance";
        public static final String BROADCAST = "broadcast";
    }

    // Members of a band led by the row's class, each class rolled between min and max
    public record PartyMember(RegistryKey<NpcClass> npcClass, int min, int max) {
        public static final Codec<PartyMember> CODEC = RecordCodecBuilder.<PartyMember>create(instance -> instance.group(
                NpcClass.KEY_CODEC.fieldOf(Fields.NPC_CLASS).forGetter(member -> member.npcClass()),
                Codec.INT.fieldOf("min").forGetter(member -> member.min()),
                Codec.INT.fieldOf("max").forGetter(member -> member.max())
        ).apply(instance, (npcClass, min, max) -> new PartyMember(npcClass, min, max))).validate(member ->
                member.min() >= 0 && member.min() <= member.max() ? DataResult.success(member) : DataResult.error(() -> "party member needs 0 <= min <= max"));
    }

    public static final Codec<WildSpawnEventData> CODEC = RecordCodecBuilder.<WildSpawnEventData>create(instance -> instance.group(
            Identifier.CODEC.fieldOf(Fields.ENTITY_TYPE).forGetter(WildSpawnEventData::getEntityType),
            NpcClass.KEY_CODEC.optionalFieldOf(Fields.NPC_CLASS).forGetter(data -> Optional.ofNullable(data.npcClass)),
            PartyMember.CODEC.listOf().optionalFieldOf(Fields.PARTY, List.of()).forGetter(data -> data.party),
            Codec.INT.optionalFieldOf(Fields.WEIGHT).forGetter(WildSpawnEventData::getOptionalWeight),

            EntityLimitationData.CODEC.optionalFieldOf(Fields.SAME_ENTITY_LIMITATION).forGetter(WildSpawnEventData::getSameEntityLimitation),

            Codec.INT.optionalFieldOf(Fields.WORLD_HEIGHT_MAXIMUM).forGetter(WildSpawnEventData::getShouldSpawnBelow),
            Codec.INT.optionalFieldOf(Fields.WORLD_HEIGHT_MINIMUM).forGetter(WildSpawnEventData::getShouldSpawnAbove),

            Codec.INT.optionalFieldOf(Fields.LIGHT_LEVEL_MAXIMUM).forGetter(WildSpawnEventData::getLightLevelMaximum),
            Codec.INT.optionalFieldOf(Fields.LIGHT_LEVEL_MINIMUM).forGetter(WildSpawnEventData::getLightLevelMinimum),

            Codec.BOOL.optionalFieldOf(Fields.REQUIRE_SKY).forGetter(WildSpawnEventData::getSkyRequirement),
            Codec.BOOL.optionalFieldOf(Fields.REQUIRE_UNDERGROUND).forGetter(WildSpawnEventData::getUndergroundRequirement),
            Codec.BOOL.optionalFieldOf(Fields.REQUIRE_NIGHT).forGetter(WildSpawnEventData::getNightRequirement),

            Codec.DOUBLE.optionalFieldOf(Fields.DISCARD_CHANCE).forGetter(WildSpawnEventData::getDiscardChances),

            BroadcastData.CODEC.optionalFieldOf(Fields.BROADCAST).forGetter(WildSpawnEventData::getBroadcast)
    ).apply(instance, WildSpawnEventData::new)).validate(WildSpawnEventData::validate);

    private final Identifier entityType;
    private RegistryKey<NpcClass> npcClass = null;
    private List<PartyMember> party = List.of();
    private Integer weight = null;
    private EntityLimitationData sameEntityLimitation = null;
    private Integer shouldSpawnBelow = null;
    private Integer shouldSpawnAbove = null;
    private Integer lightLevelMaximum = null;
    private Integer lightLevelMinimum = null;
    private Boolean requireSky = null;
    private Boolean requireUnderground = null;
    private Boolean requireNight = null;
    private Double discardChance = null;
    private BroadcastData broadcastData = null;


    private WildSpawnEventData(
            Identifier entityType,
            Optional<RegistryKey<NpcClass>> npcClass,
            List<PartyMember> party,
            Optional<Integer> weight,
            Optional<EntityLimitationData> sameEntityLimitation,
            Optional<Integer> shouldSpawnBelow,
            Optional<Integer> shouldSpawnAbove,
            Optional<Integer> lightLevelMaximum,
            Optional<Integer> lightLevelMinimum,
            Optional<Boolean> requireSky,
            Optional<Boolean> requireUnderground,
            Optional<Boolean> requireNight,
            Optional<Double> discardChance,
            Optional<BroadcastData> broadcastData) {
        this.entityType = entityType;
        this.npcClass = npcClass.orElse(null);
        this.party = List.copyOf(party);
        this.weight = weight.orElse(null);
        this.sameEntityLimitation = sameEntityLimitation.orElse(null);
        this.shouldSpawnBelow = shouldSpawnBelow.orElse(null);
        this.shouldSpawnAbove = shouldSpawnAbove.orElse(null);
        this.lightLevelMaximum = lightLevelMaximum.orElse(null);
        this.lightLevelMinimum = lightLevelMinimum.orElse(null);
        this.requireSky = requireSky.orElse(null);
        this.requireUnderground = requireUnderground.orElse(null);
        this.requireNight = requireNight.orElse(null);
        this.discardChance = discardChance.orElse(null);
        this.broadcastData = broadcastData.orElse(null);
    }

    public WildSpawnEventData(EntityType<?> entityType){
        this.entityType = Registries.ENTITY_TYPE.getId(entityType);
    }

    public WildSpawnEventData(RegistryKey<NpcClass> npcClass, List<PartyMember> party) {
        this.entityType = Registries.ENTITY_TYPE.getId(NpcEntityTypes.NPC);
        this.npcClass = npcClass;
        this.party = List.copyOf(party);
    }

    // An NPC row names the class that leads, a beast row names none. Wild folk are only placed on the surface
    private DataResult<WildSpawnEventData> validate() {
        boolean npc = entityType.equals(Registries.ENTITY_TYPE.getId(NpcEntityTypes.NPC));
        if(npc != (npcClass != null))
            return DataResult.error(() -> "only a row for an NPC names a class, and it must: " + entityType);
        if(!npc && !party.isEmpty())
            return DataResult.error(() -> "only a row for an NPC has a party: " + entityType);
        if(npc && Boolean.TRUE.equals(requireUnderground))
            return DataResult.error(() -> "wild folk are only placed on the surface, so an NPC row cannot require underground");
        return DataResult.success(this);
    }

    public RegistryKey<NpcClass> getNpcClass() {
        return npcClass;
    }

    public List<PartyMember> getParty() {
        return party;
    }

    public Identifier getEntityType() {
        return entityType;
    }

    public Integer getWeight(int defaultValue) {
        return weight == null ? defaultValue : weight;
    }

    private Optional<Integer> getOptionalWeight() {
        return weight == null || weight == 1 ? Optional.empty() : Optional.of(weight);
    }

    public WildSpawnEventData withWeight(int newWeight) {
        this.weight = newWeight;
        return this;
    }

    public Optional<EntityLimitationData> getSameEntityLimitation() {
        return Optional.ofNullable(this.sameEntityLimitation);
    }

    // #Region [Same Entity]
    public Optional<Integer> getSameEntityLimitDistance() {
        EntityLimitationData data = getSameEntityLimitation().orElse(null);
        if(data == null) return Optional.empty();
        return data.getEntityLimitDistance();
    }
    public WildSpawnEventData withSameEntityLimitDistance(int newDistance) {
        EntityLimitationData data = getSameEntityLimitation().orElse(null);
        if(data == null) data = new EntityLimitationData();
        data.withEntityLimitDistance(newDistance);
        this.sameEntityLimitation = data;
        return this;
    }
    public Optional<Integer> getSameEntityLimitAmount() {
        EntityLimitationData data = getSameEntityLimitation().orElse(null);
        if(data == null) return Optional.empty();
        return data.getEntityLimitAmount();
    }
    public WildSpawnEventData withSameEntityLimitAmount(int newLimitAmount) {
        EntityLimitationData data = getSameEntityLimitation().orElse(null);
        if(data == null) data = new EntityLimitationData();
        data.withEntityLimitAmount(newLimitAmount);
        this.sameEntityLimitation = data;
        return this;
    }
    public WildSpawnEventData withSameEntity(int maxAmount, int distance) {
        EntityLimitationData data = getSameEntityLimitation().orElse(null);
        if(data == null) data = new EntityLimitationData();
        data.withEntityLimitAmount(maxAmount);
        data.withEntityLimitDistance(distance);
        this.sameEntityLimitation = data;
        return this;
    }
    public Optional<Boolean> getSameEntitySurfaceOnly() {
        EntityLimitationData data = getSameEntityLimitation().orElse(null);
        if(data == null) return Optional.empty();
        return data.getEntitySurfaceOnly();
    }

    public WildSpawnEventData withEntitySurfaceOnly() {
        EntityLimitationData data = getSameEntityLimitation().orElse(null);
        if(data == null) data = new EntityLimitationData();
        data.withEntitySurfaceOnly();
        this.sameEntityLimitation = data;
        return this;
    }
    public WildSpawnEventData withoutEntitySurfaceOnly() {
        EntityLimitationData data = getSameEntityLimitation().orElse(null);
        if(data == null) data = new EntityLimitationData();
        data.withoutEntitySurfaceOnly();
        this.sameEntityLimitation = data;
        return this;
    }
    // #endregion

    public Optional<Integer> getLightLevelMaximum() {
        return Optional.ofNullable(lightLevelMaximum);
    }
    public WildSpawnEventData lightShouldBeAtMost(int lightLevel){
        if(lightLevel <= 0){
            this.lightLevelMaximum = null;
            return this;
        }
        this.lightLevelMaximum = lightLevel;
        return this;
    }
    public Optional<Integer> getLightLevelMinimum() {
        return Optional.ofNullable(lightLevelMinimum);
    }
    public WildSpawnEventData lightShouldBeAtLeast(int lightLevel){
        if(lightLevel <= 0){
            this.lightLevelMinimum = null;
            return this;
        }
        this.lightLevelMinimum = lightLevel;
        return this;
    }
    public WildSpawnEventData lightShouldBeBetween(int minimumLevel, int maximumLevel){
        if(minimumLevel <= 0 || maximumLevel > 15)
            this.lightLevelMinimum = null;
        else
            this.lightLevelMinimum = minimumLevel;

        if(maximumLevel <= 0 || maximumLevel > 15)
            this.lightLevelMaximum = null;
        else
            this.lightLevelMaximum = maximumLevel;
        return this;
    }
    public Optional<Integer> getShouldSpawnBelow() {
        return Optional.ofNullable(shouldSpawnBelow);
    }
    public WildSpawnEventData shouldSpawnBelow(int worldY){
        this.shouldSpawnAbove = null;
        this.shouldSpawnBelow = worldY;
        return this;
    }
    public Optional<Integer> getShouldSpawnAbove() {
        return Optional.ofNullable(shouldSpawnAbove);
    }
    public WildSpawnEventData shouldSpawnAbove(int worldY){
        this.shouldSpawnBelow = null;
        this.shouldSpawnAbove = worldY;
        return this;
    }
    public WildSpawnEventData shouldSpawnBetween(int belowY, int aboveY){
        this.shouldSpawnBelow = belowY;
        this.shouldSpawnAbove = aboveY;
        return this;
    }
    public Optional<Boolean> getSkyRequirement() {
        return Optional.ofNullable(requireSky);
    }

    public WildSpawnEventData withoutSkyRequirement() {
        this.requireSky = null;
        return this;
    }
    public WildSpawnEventData requireSky(){
        this.requireSky = true;
        return this;
    }
    public Optional<Boolean> getUndergroundRequirement() {
        return Optional.ofNullable(requireUnderground);
    }
    public WildSpawnEventData withoutUndergroundRequirement() {
        this.requireUnderground = null;
        return this;
    }
    public WildSpawnEventData requireUnderground(){
        this.requireUnderground = true;
        return this;
    }
    public Optional<Boolean> getNightRequirement() {
        return Optional.ofNullable(requireNight);
    }
    public WildSpawnEventData withoutNightRequirement() {
        this.requireNight = null;
        return this;
    }
    public WildSpawnEventData requireNight(){
        this.requireNight = true;
        return this;
    }

    public WildSpawnEventData withDiscardChance(double chance){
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

    private Optional<BroadcastData> getBroadcast() {
        return Optional.ofNullable(broadcastData);
    }

    public WildSpawnEventData withBroadcast(BroadcastData broadcast) {
        this.broadcastData = broadcast;
        return this;
    }

    public void broadcastMessage(ServerWorld world, BlockPos pos){
        if(broadcastData == null)
            return;
        broadcastData.broadcastMessage(world, pos);
    }
}
