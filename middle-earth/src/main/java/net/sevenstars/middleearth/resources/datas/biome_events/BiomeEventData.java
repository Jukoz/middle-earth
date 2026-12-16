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
import java.util.function.Predicate;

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

    // A row for an NPC whose conditions hold. No scan for its own kind: the spawner counts its own
    public Optional<WildSpawnEventData> pickWildFolk(ServerWorld world, BlockPos pos, Random random) {
        return pick(data -> data.getNpcClass() != null, world, pos, random);
    }

    public boolean canSpawn(EntityType<?> type, ServerWorld world, BlockPos pos, Random random) {
        Identifier id = Registries.ENTITY_TYPE.getId(type);
        if(getWildSpawnEventDatas().stream().noneMatch(data -> id.equals(data.getEntityType())))
            return true;
        Optional<WildSpawnEventData> row = pick(data -> id.equals(data.getEntityType()) && SpawnEventDataUtil.meetEntityThresholdRequirements(data, world, pos), world, pos, random);
        row.ifPresent(data -> data.broadcastMessage(world, pos));
        return row.isPresent();
    }

    // By weight, of the rows whose conditions hold
    private Optional<WildSpawnEventData> pick(Predicate<WildSpawnEventData> wanted, ServerWorld world, BlockPos pos, Random random) {
        List<WildSpawnEventData> rows = getWildSpawnEventDatas().stream().filter(data -> SpawnEventDataUtil.meetsConditions(data, world, pos)).filter(wanted).toList();
        return Weighting.getRandom(random, rows, row -> row.getWeight(1)).filter(row -> !row.isDiscarded(random));
    }
}
