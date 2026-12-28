package net.sevenstars.middleearth.resources.datas.biome_events;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.config.ServerConfigME;
import net.sevenstars.middleearth.entity.npcs.NpcEntity;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.registries.content.biomevents.BiomeEventRegistry;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;

import java.util.*;


public class BiomeEventDataLookup {
    private static final Map<EntityType<?>, Set<MobEntity>> monsters = new HashMap<>();

    public static BiomeEventData.ContextualizedBiomeData findNpcDataForBiome(World world, RegistryEntry<Biome> biome, NpcEntity entity) {
        Identifier biomeEventId = Identifier.of(biome.getIdAsString());
        BiomeEventData eventData = world.getRegistryManager().getOrThrow(DynamicRegistriesME.BIOME_EVENT).get(biomeEventId);
        if(eventData != null){
            var foundNpcData = eventData.findNpcData(world, entity);
            if(foundNpcData == null && eventData.getSpawnDefaultWhenUnmet()){
                eventData = world.getRegistryManager().getOrThrow(DynamicRegistriesME.BIOME_EVENT).get(BiomeEventRegistry.DEFAULT);
                foundNpcData = eventData.findNpcData(world, entity);
            }
            return foundNpcData;
        }
        else {
            eventData = world.getRegistryManager().getOrThrow(DynamicRegistriesME.BIOME_EVENT).get(BiomeEventRegistry.DEFAULT);
            if(eventData != null)
                return eventData.findNpcData(world, entity);
        }
        return null;
    }

    public static BiomeEventData.ContextualizedBiomeData findNpcDataForStructure(World world, Identifier structure, NpcEntity entity) {
        BiomeEventData eventData = world.getRegistryManager().getOrThrow(DynamicRegistriesME.STRUCTURE_EVENT).get(structure);
        if(eventData != null){
            var foundNpcData = eventData.findNpcData(world, entity);
            if(foundNpcData == null && eventData.getSpawnDefaultWhenUnmet()){
                eventData = world.getRegistryManager().getOrThrow(DynamicRegistriesME.STRUCTURE_EVENT).get(BiomeEventRegistry.DEFAULT);
                foundNpcData = eventData.findNpcData(world, entity);
            }
            return foundNpcData;
        }
        else {
            eventData = world.getRegistryManager().getOrThrow(DynamicRegistriesME.STRUCTURE_EVENT).get(BiomeEventRegistry.DEFAULT);
            if(eventData != null)
                return eventData.findNpcData(world, entity);
        }
        return null;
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

        return isBelowMobCap(world, pos, type);
    }

    // load/unload, so the cap counts loaded monsters
    public static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if(entity instanceof MobEntity mob && mob.getType().getSpawnGroup() == SpawnGroup.MONSTER && world.getRegistryKey().equals(DimensionRegistryME.ME_WORLD_KEY))
                monsters.computeIfAbsent(mob.getType(), type -> new HashSet<>()).add(mob);
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            Set<MobEntity> loaded = monsters.get(entity.getType());
            if(loaded != null)
                loaded.remove(entity);
        });
        // a world closing doesn't unload its entities
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> monsters.clear());
    }

    // Persistence checked when counting, like vanilla's mob cap
    private static boolean isBelowMobCap(ServerWorld world, BlockPos pos, EntityType<?> type) {
        // The player vanilla spawns this mob for
        PlayerEntity player = world.getClosestPlayer(pos.getX(), pos.getY(), pos.getZ(), -1, false);
        double range = type.getSpawnGroup().getImmediateDespawnRange();
        return player != null && monsters.getOrDefault(type, Set.of()).stream()
                .filter(mob -> mob.isInRange(player, range) && !mob.isPersistent() && !mob.cannotDespawn())
                .count() < ServerConfigME.GLOBAL_MOB_CAP;
    }
}
