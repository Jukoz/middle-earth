package net.sevenstars.middleearth.registries.content.biomevents;

import net.minecraft.registry.*;
import net.minecraft.util.Identifier;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.structure.Structure;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.registries.content.biomevents.pools.GenericHostilesBiomeEventPool;
import net.sevenstars.middleearth.resources.datas.biome_events.BiomeEventData;
import net.sevenstars.middleearth.world.biomes.BiomeKeyRegistryME;

import java.util.HashSet;
import java.util.Set;

public class BiomeEventRegistryUtil {
    private static final RegistryKey<Registry<BiomeEventData>> BIOME_EVENT_KEY = DynamicRegistriesME.BIOME_EVENT;

    private static final Set<RegistryKey<BiomeEventData>> registered = new HashSet<>();

    // For the biomes without an event of their own, so call it last
    public static void registerDefaults(Registerable<BiomeEventData> context, RegistryEntryLookup<BiomeEventData> registryEntryLookup) {
        for(RegistryKey<Biome> key : BiomeKeyRegistryME.all()){
            if(!registered.contains(of(key)))
                DynamicRegistriesME.register(context, registryEntryLookup, of(key), GenericHostilesBiomeEventPool.EMPTY);
        }
    }

    public static RegistryKey<BiomeEventData> of(RegistryKey<Biome> key){
        return DynamicRegistriesME.of(BIOME_EVENT_KEY, key.getValue());
    }


    public static void register(Registerable<BiomeEventData> context, RegistryEntryLookup<BiomeEventData> registryEntryLookup, RegistryKey<BiomeEventData> registryKey, BiomeEventData element){
        DynamicRegistriesME.register(context, registryEntryLookup, registryKey, element);
        registered.add(registryKey);
        // [LANG datagen]
        // None
    }

    public static RegistryKey<Structure> register(String name) {
        return RegistryKey.of(RegistryKeys.STRUCTURE, Identifier.of(MiddleEarth.MOD_ID, name));
    }
}
