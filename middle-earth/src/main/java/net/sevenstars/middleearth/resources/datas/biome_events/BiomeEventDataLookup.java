package net.sevenstars.middleearth.resources.datas.biome_events;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.config.ServerConfigME;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;


public class BiomeEventDataLookup {
    private static final Map<EntityType<?>, Set<MobEntity>> monsters = new HashMap<>();

    private static Optional<BiomeEventData> data(ServerWorld world, RegistryEntry<Biome> biome) {
        return world.getRegistryManager().getOrThrow(DynamicRegistriesME.BIOME_EVENT).getEntry(MiddleEarth.ofId(biome.getIdAsString())).map(RegistryEntry::value);
    }

    public static boolean canEntitySpawn(ServerWorld world, RegistryEntry<Biome> biome, BlockPos pos, EntityType<?> type, Random random) {
        // canSpawn last, as it announces the spawn
        return data(world, biome).map(data -> (type.getSpawnGroup() != SpawnGroup.MONSTER || isBelowMobCap(world, pos, type)) && data.canSpawn(type, world, pos, random)).orElse(true);
    }

    public static Optional<WildSpawnEventData> pickWildFolk(ServerWorld world, RegistryEntry<Biome> biome, BlockPos pos, Random random) {
        return data(world, biome).flatMap(data -> data.pickWildFolk(world, pos, random));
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
