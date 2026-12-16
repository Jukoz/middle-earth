package net.sevenstars.middleearth.resources.datas.biome_events;

import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.structure.StructureStart;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.Registry;
import net.minecraft.world.biome.SpawnSettings;
import net.minecraft.util.collection.WeightedPool;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData;
import net.sevenstars.middleearth.features.npcs.NpcEntityTypes;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.config.ServerConfigME;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.registries.content.biomevents.BiomeEventRegistry;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;

import java.util.*;


public class BiomeEventDataLookup {
    public static HashMap<EntityType<?>, Set<UUID>> entities = new HashMap<>();

    // Structures first, then the biome
    private static List<BiomeEventData> eventsAt(ServerWorld world, BlockPos pos) {
        Registry<Structure> structures = world.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE);
        List<BiomeEventData> events = new ArrayList<>();
        for(StructureStart start : world.getStructureAccessor().getStructureStarts(new ChunkPos(pos), structure -> true))
            addEvents(events, world.getRegistryManager().getOrThrow(DynamicRegistriesME.STRUCTURE_EVENT), structures.getId(start.getStructure()));
        addEvents(events, world.getRegistryManager().getOrThrow(DynamicRegistriesME.BIOME_EVENT), Identifier.of(world.getBiome(pos).getIdAsString()));
        return events;
    }

    private static void addEvents(List<BiomeEventData> events, Registry<BiomeEventData> registry, Identifier id) {
        BiomeEventData data = registry.get(id);
        if(data != null)
            events.add(data);
        BiomeEventData fallback = registry.get(BiomeEventRegistry.DEFAULT.getValue());
        if(fallback != null && (data == null || data.getSpawnDefaultWhenUnmet()))
            events.add(fallback);
    }

    public static BiomeEventData.ContextualizedBiomeData findNpcData(ServerWorld world, NpcEntity entity) {
        return eventsAt(world, entity.getBlockPos()).stream().map(data -> data.findNpcData(world, entity)).filter(Objects::nonNull).findFirst().orElse(null);
    }

    public static WeightedPool<SpawnSettings.SpawnEntry> withNpcs(WeightedPool<SpawnSettings.SpawnEntry> monsters, ServerWorld world, BlockPos pos) {
        for(BiomeEventData data : eventsAt(world, pos)){
            List<WildSpawnEventData> rows = data.npcRowsAt(world, pos);
            if(!rows.isEmpty())
                return data.withNpcs(monsters, rows, world);
        }
        return monsters;
    }

    public static boolean canEntitySpawn(ServerWorld world, RegistryEntry<Biome> biome, BlockPos pos, EntityType<?> type, Random random) {
        RegistryEntry.Reference<BiomeEventData> dataRef = world.getRegistryManager().getOrThrow(DynamicRegistriesME.BIOME_EVENT).getEntry(MiddleEarth.ofId(biome.getIdAsString())).orElse(null);
        if(dataRef == null)
            return true;
        BiomeEventData data = dataRef.value();
        boolean canSpawn = data.canSpawn(type, world, pos, random);

        if(!canSpawn)
            return false;
        if(type.getSpawnGroup() != SpawnGroup.MONSTER)
            return true;

        if(!entities.containsKey(type)){
            entities.put(type, new HashSet<>());
        }
        return canSpawn(type);
    }

    public static boolean canSpawn(EntityType<?> type) {
        // NPCs of every race share one cap
        List<? extends EntityType<?>> counted = NpcEntityTypes.ALL.contains(type) ? NpcEntityTypes.ALL : List.of(type);
        return counted.stream().mapToInt(each -> entities.getOrDefault(each, Collections.emptySet()).size()).sum() < ServerConfigME.GLOBAL_MOB_CAP;
    }

    public static void addEntity(LivingEntity entity){
        if (!entity.getEntityWorld().getRegistryKey().equals(DimensionRegistryME.ME_WORLD_KEY)) {
            return;
        }

        EntityType<?> type = entity.getType();
        UUID uuid = entity.getUuid();
        if(type.getSpawnGroup() != SpawnGroup.MONSTER)
            return;
        if(entity instanceof MobEntity mobEntity && mobEntity.isPersistent()){
            return;
        }
        entities.computeIfAbsent(type, t -> new HashSet<>()).add(uuid);
    }

    public static void removeEntity(EntityType<?> type, UUID uuid){
        if(type.getSpawnGroup() != SpawnGroup.MONSTER) return;
        Set<UUID> set = entities.get(type);
        if (set == null) return;
        set.remove(uuid);
        if (set.isEmpty()) entities.remove(type);
    }
}
