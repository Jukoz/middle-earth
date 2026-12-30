package net.sevenstars.middleearth.world.biomes.surface;

import net.sevenstars.middleearth.world.biomes.BiomeGenerationData;
import net.minecraft.registry.RegistryKey;
import net.minecraft.world.biome.Biome;

public class MapBasedCustomBiome {
    private final RegistryKey<Biome> biomeRegistryKey;
    private final byte  height;
    private final BiomeGenerationData biomeGenerationData;

    public MapBasedCustomBiome(RegistryKey<Biome> key, int height, BiomeGenerationData data){
        this.biomeRegistryKey = key;
        this.height = (byte) height;
        this.biomeGenerationData = data;
    }

    public RegistryKey<Biome> getBiomeKey(){
        return biomeRegistryKey;
    }
    public BiomeData getBiome(){
        return MapBiomeData.getBiome(biomeRegistryKey);
    }

    public int getHeight(){
        return height;
    }

    public BiomeGenerationData getBiomeData() {
        return biomeGenerationData;
    }
}
