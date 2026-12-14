package net.sevenstars.middleearth.resources.datas.biome_events;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.entity.EntityType;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.collection.Weighting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.sevenstars.middleearth.resources.datas.biome_events.data.SpawnEventDataUtil;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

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

    // A row of the given type whose conditions hold, picked by weight. A scan also bounds it by the count of its own type
    public Optional<WildSpawnEventData> pick(EntityType<?> type, boolean scan, ServerWorld world, BlockPos pos, Random random) {
        Identifier id = Registries.ENTITY_TYPE.getId(type);
        List<WildSpawnEventData> rows = new ArrayList<>();
        for(WildSpawnEventData data : getWildSpawnEventDatas())
            if(data.getEntityType().equals(id) && SpawnEventDataUtil.meetsConditions(data, world, pos) && (!scan || SpawnEventDataUtil.meetEntityThresholdRequirements(data, world, pos)))
                rows.add(data);
        return Weighting.getRandom(random, rows, row -> row.getWeight(1)).filter(row -> !row.isDiscarded(random));
    }

    public boolean canSpawn(EntityType<?> type, ServerWorld world, BlockPos pos, Random random) {
        Identifier id = Registries.ENTITY_TYPE.getId(type);
        if(getWildSpawnEventDatas().stream().noneMatch(data -> data.getEntityType().equals(id)))
            return true;
        Optional<WildSpawnEventData> row = pick(type, true, world, pos, random);
        row.ifPresent(data -> data.broadcastMessage(world, pos));
        return row.isPresent();
    }
}
