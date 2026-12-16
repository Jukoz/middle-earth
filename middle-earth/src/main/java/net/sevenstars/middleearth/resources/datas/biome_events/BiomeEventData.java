package net.sevenstars.middleearth.resources.datas.biome_events;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.biome.SpawnSettings;
import net.minecraft.util.collection.WeightedPool;
import net.minecraft.entity.EntityType;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.npcs.NpcEntityTypes;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.resources.datas.biome_events.data.SpawnEventDataUtil;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData;
import net.sevenstars.middleearth.features.npcs.types.NpcType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class BiomeEventData {
    public static class Fields {
        public static final String SPAWN_DEFAULT_WHEN_UNMET = "SpawnDefaultWhenUnmet";
        public static final String WILD_SPAWNS = "WildSpawns";
        public static final String NPC_WEIGHT = "NpcWeight";
    }

    private static final int DEFAULT_NPC_WEIGHT = 3;

    public static final Codec<BiomeEventData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.fieldOf(Fields.SPAWN_DEFAULT_WHEN_UNMET).forGetter(BiomeEventData::getSpawnDefaultWhenUnmet),
            Codec.list(WildSpawnEventData.CODEC).fieldOf(Fields.WILD_SPAWNS).forGetter(BiomeEventData::getWildSpawnEventDatas),
            Codec.INT.optionalFieldOf(Fields.NPC_WEIGHT, DEFAULT_NPC_WEIGHT).forGetter(data -> data.npcWeight)
    ).apply(instance, BiomeEventData::new));

    private Boolean shouldSpawnDefaultWhenUnmet;
    private List<WildSpawnEventData> wildSpawnEventDatas;
    // Of all NPCs together, against the weights of the biome's other monsters
    private int npcWeight = DEFAULT_NPC_WEIGHT;

    private static HashMap<ChunkPos, Long> disabledChunkSpawningCache = new HashMap<>();

    private BiomeEventData(boolean shouldSpawnDefaultWhenUnmet, List<WildSpawnEventData> wildNpcs, int npcWeight){
        this(shouldSpawnDefaultWhenUnmet, wildNpcs);
        this.npcWeight = npcWeight;
    }

    public BiomeEventData(boolean shouldSpawnDefaultWhenUnmet, List<WildSpawnEventData> wildNpcs){
        this(wildNpcs);
        this.shouldSpawnDefaultWhenUnmet = shouldSpawnDefaultWhenUnmet;
    }

    public BiomeEventData withMoreWildSpawns(List<WildSpawnEventData> wildNpcs){

        List<WildSpawnEventData> newWildSpawns = new ArrayList<>();
        if(wildSpawnEventDatas != null)
            newWildSpawns.addAll(wildSpawnEventDatas);
        newWildSpawns.addAll(wildNpcs);
        this.wildSpawnEventDatas = newWildSpawns;
        return this;
    }



    private List<WildSpawnEventData> getWildSpawnEventDatas() {
        return this.wildSpawnEventDatas;
    }

    public BiomeEventData(List<WildSpawnEventData> wildNpcs){
        this.wildSpawnEventDatas = wildNpcs;
        this.shouldSpawnDefaultWhenUnmet = false;
    }

    public BiomeEventData withNpcWeight(int npcWeight){
        this.npcWeight = npcWeight;
        return this;
    }

    public Boolean getSpawnDefaultWhenUnmet(){
        return shouldSpawnDefaultWhenUnmet;
    }

    public ContextualizedBiomeData findNpcData(World world, NpcEntity entity) {
        List<WildSpawnEventData> weightedData = new ArrayList<>();
        DynamicRegistryManager manager = world.getRegistryManager();

        for(WildSpawnEventData data : getWildSpawnEventDatas()){
            if(data.isFor(entity.getType(), world) && SpawnEventDataUtil.isConsideredForSpawning(data, world, entity.getBlockPos()))
            {
                int weightAmount = data.getWeight(1);
                for(int i = 0; i < weightAmount; i ++){
                    weightedData.add(data);
                }
            }
        }
        if(weightedData.isEmpty())
            return null;

        WildSpawnEventData spawningData = weightedData.get(Random.create().nextInt(weightedData.size()));
        Registry<NpcType> npcDataRegistry = manager.getOrThrow(DynamicRegistriesME.NPC_TYPE);
        Identifier npcId = spawningData.getNpcType(null);
        NpcType foundNpcType = (npcId != null) ? npcDataRegistry.get(npcId) : null;

        return new ContextualizedBiomeData(foundNpcType);
    }

    // Rows that could spawn an NPC here, whatever is already around. A limit of 0 never spawns
    List<WildSpawnEventData> npcRowsAt(ServerWorld world, BlockPos pos) {
        return getWildSpawnEventDatas().stream()
                .filter(data -> data.getNpcType(null) != null && data.getSameNpcTypeLimitAmount().orElse(1) > 0)
                .filter(data -> SpawnEventDataUtil.meetsPlaceConditions(data, world, pos)).toList();
    }

    // Vanilla picks the entity type first, so every race that could spawn here gets its share of the NPC weight
    WeightedPool<SpawnSettings.SpawnEntry> withNpcs(WeightedPool<SpawnSettings.SpawnEntry> monsters, List<WildSpawnEventData> rows, ServerWorld world) {
        int total = rows.stream().mapToInt(data -> data.getWeight(1)).sum();
        WeightedPool.Builder<SpawnSettings.SpawnEntry> pool = WeightedPool.builder();
        monsters.getEntries().forEach(entry -> pool.add(entry.value(), entry.weight() * total));
        for(EntityType<NpcEntity> race : NpcEntityTypes.ALL){
            int weight = rows.stream().filter(data -> data.isFor(race, world)).mapToInt(data -> data.getWeight(1)).sum();
            if(weight > 0)
                pool.add(new SpawnSettings.SpawnEntry(race, 1, 1), weight * npcWeight);
        }
        return pool.build();
    }

    public boolean canSpawn(EntityType<?> type, ServerWorld world, BlockPos pos, Random random) {
        ChunkPos chunkPos = world.getChunk(pos).getPos();

        Long expiredTick = disabledChunkSpawningCache.get(chunkPos);

        if (expiredTick != null) {
            if(world.getTime() >= expiredTick)
                disabledChunkSpawningCache.remove(chunkPos);
            else
                return false;
        }

        List<WildSpawnEventData> weightedData = new ArrayList<>();
        boolean containEntityType = false;
        for(WildSpawnEventData data : getWildSpawnEventDatas()){
            // NPCs of every race are let in or turned away together
            if(data.getNpcType(null) != null ? !NpcEntityTypes.ALL.contains(type) : !data.isFor(type, world))
                continue;
            containEntityType = true;
            if(SpawnEventDataUtil.isConsideredForSpawning(data, world, pos))
            {
                int weightAmount = data.getWeight(1);
                for(int i = 0; i < weightAmount; i ++){
                    weightedData.add(data);
                }
            }
        }
        if(!containEntityType)
            return true;
        if(weightedData.isEmpty()){
            disableChunk(world, chunkPos);
            return false;
        }
        WildSpawnEventData spawningData = weightedData.get(Random.create().nextInt(weightedData.size()));
        if(spawningData.isDiscarded(random)){
            disableChunk(world, chunkPos);
            return false;
        }
        spawningData.broadcastMessage(world, pos);
        return true;
    }

    private void disableChunk(ServerWorld world, ChunkPos chunkPos) {
        if(disabledChunkSpawningCache == null)
            disabledChunkSpawningCache = new HashMap<>();
        disabledChunkSpawningCache.remove(chunkPos);
        disabledChunkSpawningCache.put(chunkPos, world.getTime() + 20 * 5);
    }


    public record ContextualizedBiomeData(NpcType npcType){

    }
}
