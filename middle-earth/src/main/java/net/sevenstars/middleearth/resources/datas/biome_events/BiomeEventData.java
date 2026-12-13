package net.sevenstars.middleearth.resources.datas.biome_events;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.entity.EntityType;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.Random;
import net.sevenstars.api.utils.IdentifierUtil;
import net.sevenstars.middleearth.resources.datas.biome_events.data.SpawnEventDataUtil;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class BiomeEventData {
    public static class Fields {
        public static final String SPAWN_DEFAULT_WHEN_UNMET = "SpawnDefaultWhenUnmet";
        public static final String WILD_SPAWNS = "WildSpawns";
    }

    public static final Codec<BiomeEventData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.fieldOf(Fields.SPAWN_DEFAULT_WHEN_UNMET).forGetter(BiomeEventData::getSpawnDefaultWhenUnmet),
            Codec.list(WildSpawnEventData.CODEC).fieldOf(Fields.WILD_SPAWNS).forGetter(BiomeEventData::getWildSpawnEventDatas)
    ).apply(instance, BiomeEventData::new));

    private Boolean shouldSpawnDefaultWhenUnmet;
    private List<WildSpawnEventData> wildSpawnEventDatas;

    private static HashMap<ChunkPos, Long> disabledChunkSpawningCache = new HashMap<>();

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

    public Boolean getSpawnDefaultWhenUnmet(){
        return shouldSpawnDefaultWhenUnmet;
    }

    // TODO hand: pick an NPC class for a spawning NPC entity from the weighted wild spawns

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
            Identifier entityId = Registries.ENTITY_TYPE.getId(type);
            if(!containEntityType && IdentifierUtil.compareId(data.getEntityType(), entityId))
                containEntityType = true;
            if(SpawnEventDataUtil.isConsideredForSpawning(data, entityId, world, pos))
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
}
