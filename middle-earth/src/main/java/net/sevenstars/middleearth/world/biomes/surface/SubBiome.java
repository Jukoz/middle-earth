package net.sevenstars.middleearth.world.biomes.surface;

import net.minecraft.registry.RegistryKey;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.utils.noises.BlendedNoise;
import net.sevenstars.middleearth.world.chunkgen.map.MiddleEarthHeightMap;

import java.util.ArrayList;

public class SubBiome {
    private static final float HILL_HEIGHT = 56;
    private static final int NOISE_STRETCH = 256;

    public ArrayList<SubBiomeData> subBiomesData;
    private float frequency;

    public SubBiome() {
        this(1);
    }

    public SubBiome(float frequency) {
        this.subBiomesData = new ArrayList<>();
        this.frequency = frequency;
    }

    public SubBiome addSubBiomeData(float noiseMin, float noiseMax, RegistryKey<Biome> biome) {
        return this.addSubBiomeData(noiseMin, noiseMax, biome, false);
    }

    public SubBiome addSubBiomeData(float noiseMin, float noiseMax, RegistryKey<Biome> biome, boolean additionalHeight) {
        SubBiomeData newSubBiomeData = new SubBiomeData(noiseMin, noiseMax, biome, additionalHeight);
        if(!subBiomesData.isEmpty()) {
            for(SubBiomeData subBiomeData : subBiomesData) {
                if(newSubBiomeData.noiseMax > subBiomeData.noiseMin && newSubBiomeData.noiseMin < subBiomeData.noiseMax) {
                    throw new ArithmeticException("Sub biome conflicts in noise range");
                }
            }
        }
        subBiomesData.add(newSubBiomeData);
        return this;
    }

    public SubBiomeData getBiomeAtNoise(float value) {
        for(SubBiomeData subBiomeData : subBiomesData) {
            if(value >= subBiomeData.noiseMin && value < subBiomeData.noiseMax) {
                return subBiomeData;
            }
        }
        return null;
    }

    public boolean containsSubBiome(RegistryKey<Biome> biomeRegistryKey) {
        for(SubBiomeData subBiomeData : subBiomesData) {
            if(biomeRegistryKey == subBiomeData.biome) return true;
        }
        return false;
    }

    public float getFrequency() {
        return frequency;
    }

    public double getNoise(int x, int z) {
        x += MiddleEarthHeightMap.getNoiseSeed();
        z += MiddleEarthHeightMap.getNoiseSeed();
        float stretch = NOISE_STRETCH * frequency;
        double perlin = 1 * BlendedNoise.noise((double) x / stretch, (double) z / stretch);
        perlin += 0.5f * BlendedNoise.noise((double) x * 2 / stretch, (double) z * 2 / stretch);
        perlin = perlin / (1 + 0.5f); // 2 octaves
        return perlin;
    }

    // Lowest noise value with a hill, MAX_VALUE without hills
    public float getHillStart() {
        float start = Float.MAX_VALUE;
        for(SubBiomeData subBiomeData : subBiomesData) {
            if(subBiomeData.additionalHeight) start = Math.min(start, subBiomeData.noiseMin);
        }
        return start;
    }

    public float getAdditionalHeight(float value) {
        SubBiomeData biomeData = getBiomeAtNoise(value);
        if(biomeData == null) {
            return 0;
        } else {
            if(!biomeData.additionalHeight) return 0;
            float distanceLeft = recursiveFindClosestVoid(value, -1);
            float distanceRight = recursiveFindClosestVoid(value, 1);
            return Math.min(value - distanceLeft, distanceRight - value) * HILL_HEIGHT;
        }
    }

    private float recursiveFindClosestVoid(float value, int direction) {
        SubBiomeData biomeData = getBiomeAtNoise(value);
        if(biomeData == null) {
            return value;
        } else {
            if(!biomeData.additionalHeight) return value;
            else if(direction == -1) {
                return recursiveFindClosestVoid(biomeData.noiseMin - 0.001f, direction);
            } else {
                return recursiveFindClosestVoid(biomeData.noiseMax, direction);
            }
        }
    }

    public class SubBiomeData {
        public float noiseMin;
        public float noiseMax;
        public RegistryKey<Biome> biome;
        public boolean additionalHeight;

        public SubBiomeData(float noiseMin, float noiseMax, RegistryKey<Biome> biome, boolean additionalHeight) {
            this.noiseMin = noiseMin;
            this.noiseMax = noiseMax;
            this.biome = biome;
            this.additionalHeight = additionalHeight;
        }
    }
}
