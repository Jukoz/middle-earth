package net.sevenstars.middleearth.resources.datas.factions.data;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.Identifier;
import org.joml.Vector2i;

import java.util.List;
import java.util.Optional;
import java.util.LinkedHashMap;
import java.util.SequencedMap;

public class SpawnDataHandler {
    Vector2i mapViewCenter;

    // Insertion order matters, the first spawn is the default
    private final SequencedMap<Identifier, SpawnData> spawns = new LinkedHashMap<>();

    public SpawnDataHandler(List<SpawnData> spawnDatas){
        for(SpawnData spawn : spawnDatas){
            spawns.put(spawn.getIdentifier(), spawn);
        }
    }

    public SpawnDataHandler(Optional<NbtCompound> spawnsNbt) {
        spawnsNbt.ifPresent(this::deserializeNbt);
    }

    private void deserializeNbt(NbtCompound nbtCompound) {
        NbtList compoundList = nbtCompound.getList("data").get();
        for(int i = 0; i < compoundList.size(); i++){
            SpawnData spawnData = SpawnData.deserialize(compoundList.getCompound(i).get());
            spawns.put(spawnData.getIdentifier(), spawnData);
        }
    }

    public Optional<NbtCompound> serializeNbt() {
        if(spawns.isEmpty())
            return Optional.empty();

        NbtCompound nbt = new NbtCompound();
        NbtList spawnDataList = new NbtList();
        for(SpawnData spawnData : spawns.values()){
            spawnDataList.add(SpawnData.serialize(spawnData));
        }
        nbt.put("data", spawnDataList);
        return Optional.of(nbt);
    }

    public SpawnData findSpawn(Identifier spawnId) {
        return spawns.get(spawnId);
    }

    public static String getTranslatableKey(Identifier id){
        if(id == null)
            return null;
        return "spawn.".concat(id.toTranslationKey());
    }

    public List<SpawnData> getSpawnList(){
        return List.copyOf(spawns.values());
    }

    public List<Identifier> getAllSpawnIdentifiers(){
        return List.copyOf(spawns.keySet());
    }
}
