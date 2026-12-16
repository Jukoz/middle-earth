package net.sevenstars.middleearth.resources.datas.biome_events;

import net.minecraft.entity.EntityType;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData;

import java.util.Optional;


public class BiomeEventDataLookup {
    private static Optional<BiomeEventData> data(ServerWorld world, RegistryEntry<Biome> biome) {
        return world.getRegistryManager().getOrThrow(DynamicRegistriesME.BIOME_EVENT).getEntry(MiddleEarth.ofId(biome.getIdAsString())).map(RegistryEntry::value);
    }

    public static boolean canEntitySpawn(ServerWorld world, RegistryEntry<Biome> biome, BlockPos pos, EntityType<?> type, Random random) {
        return data(world, biome).map(data -> data.canSpawn(type, world, pos, random)).orElse(true);
    }

    public static Optional<WildSpawnEventData> pickWildFolk(ServerWorld world, RegistryEntry<Biome> biome, BlockPos pos, Random random) {
        return data(world, biome).flatMap(data -> data.pickWildFolk(world, pos, random));
    }
}
