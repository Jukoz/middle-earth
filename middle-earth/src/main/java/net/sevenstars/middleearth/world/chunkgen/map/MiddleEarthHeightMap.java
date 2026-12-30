package net.sevenstars.middleearth.world.chunkgen.map;

import net.sevenstars.middleearth.utils.noises.BlendedNoise;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec2f;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.world.biomes.BiomeKeyRegistryME;
import net.sevenstars.middleearth.world.biomes.surface.MapBasedBiomePool;
import net.sevenstars.middleearth.world.biomes.surface.MapBasedCustomBiome;
import net.sevenstars.middleearth.world.biomes.surface.SubBiome;
import net.sevenstars.middleearth.world.biomes.surface.SubBiomes;
import net.sevenstars.middleearth.world.map.MiddleEarthMapConfigs;
import net.sevenstars.middleearth.world.map.MiddleEarthMapRuntime;
import net.sevenstars.middleearth.world.map.MiddleEarthMapUtils;

import java.awt.*;

public class MiddleEarthHeightMap {
    public static final int SMOOTH_BRUSH_SIZE = 4;
    public static final int PERLIN_STRETCH_X = 210;
    public static final int PERLIN_STRETCH_Y = 180;
    public static final int PERLIN_STRETCH_X2 = 37;
    public static final int PERLIN_STRETCH_Y2 = 37;
    public static final int PERLIN_HEIGHT_RANGE = 53;
    public static final float MOUNTAIN_HEIGHT_RANGE = 3.5f;
    public static final float MOUNTAIN_EXPONENTIAL_HEIGHT = 1.02f;
    public static final int MOUNTAIN_START_HEIGHT = 32; // Height depending on the Biome Data.
    public static final int PERLIN_HEIGHT_OFFSET = 8;
    // Where height 0 of the map lies in the world
    public static final int DIRT_HEIGHT = 66;
    public static final int WATER_HEIGHT = 64;
    private static final int MOUNT_DOOM_LAVA_HEIGHT = 100;
    // Below the noise at the edge of the marshes in the height images, so they blend in before it
    private static final int MARSHES_BLEND_NOISE = 15;
    public static final int WATER_MAX = 24;
    public static final float WATER_MULTIPLIER = 0.65f;
    public static final float WATER_PERLIN_DIVIDER = 3.6f;
    private static final Vec2f MOUNT_DOOM = new Vec2f(2131.5f, 1715.2f).multiply(MiddleEarthMapConfigs.MAP_SCALE);
    private static final int PIXEL_WEIGHT = MiddleEarthMapConfigs.PIXEL_WEIGHT;
    private static final MiddleEarthMapRuntime MAP_RUNTIME = MiddleEarthMapRuntime.getInstance();
    private static Float defaultWeightHeight = null;

    // Stays 0 on a client connected to a server
    private static int noiseSeed;

    // A full 64-bit seed swallows the fraction in the noise
    public static void setSeed(long seed){
        noiseSeed = (int) seed;
    }

    public static int getNoiseSeed(){
        return noiseSeed;
    }

    private static float getImageHeight(int xWorld, int zWorld) {
        Color color = MAP_RUNTIME.getHeight(xWorld, zWorld);

        if(color != null) {
            float blue = color.getBlue();
            float height = color.getRed();

            if(blue > 0) { // Water carver
                float percentage = (WATER_MAX - blue) / WATER_MAX;
                percentage = Math.max(0, Math.min(1, percentage));
                height *= percentage;
                height -= blue * WATER_MULTIPLIER;
            }
            return height;
        }
        return MapBasedBiomePool.defaultBiome.getHeight() * 2.0f;
    }

    public static double getPerlinHeight(int x, int z) {
        x += getNoiseSeed();
        z += getNoiseSeed();
        double perlin = 1 * BlendedNoise.noise((double) x / PERLIN_STRETCH_X,(double) z / PERLIN_STRETCH_Y);
        perlin += 0.5f * BlendedNoise.noise((double) x * 2 / PERLIN_STRETCH_X,(double) z * 2 / PERLIN_STRETCH_Y);
        perlin += 0.25f * BlendedNoise.noise((double) x * 4 / PERLIN_STRETCH_X,(double) z * 4 / PERLIN_STRETCH_Y);
        perlin += 0.125f * BlendedNoise.noise((double) x * 8 / PERLIN_STRETCH_X,(double) z * 8 / PERLIN_STRETCH_Y);

        perlin = perlin / (1 + 0.5f + 0.25f + 0.125f);
        perlin *= PERLIN_HEIGHT_RANGE;
        perlin += PERLIN_HEIGHT_OFFSET;

        return perlin;
    }

    public static float getHeight(int x, int z) {
        double additionalHeight;

        double perlin = getPerlinHeight(x, z);

        float biomeHeight = 0;

        if(MiddleEarthMapUtils.getInstance().isWorldCoordinateInBorder(x,z)) {
            biomeHeight = getBiomeWeightHeight(x, z);
            int green = MAP_RUNTIME.getHeight(x, z).getGreen();
            perlin *= ((float)green) / 128f;
        } else {
            biomeHeight = ((getSmoothHeight(x, z) + getDefaultWeightHeight()) / 2f);
        }

        if(biomeHeight < 0) {
            perlin /= (Math.max(1, Math.min(5, Math.abs(biomeHeight / WATER_PERLIN_DIVIDER))));
        }

        if(biomeHeight >= MOUNTAIN_START_HEIGHT) {
            float multiplier = (biomeHeight / MOUNTAIN_START_HEIGHT) - 1;
            biomeHeight += biomeHeight * multiplier * MOUNTAIN_EXPONENTIAL_HEIGHT;
            perlin += multiplier * MOUNTAIN_EXPONENTIAL_HEIGHT * MOUNTAIN_HEIGHT_RANGE * BlendedNoise.noise((double) x / PERLIN_STRETCH_X2,  (double) z / PERLIN_STRETCH_Y2);
            perlin += multiplier * (MOUNTAIN_HEIGHT_RANGE / 2) * BlendedNoise.noise((double) (2 * x) / PERLIN_STRETCH_X2,  (double) (2 * z) / PERLIN_STRETCH_Y2);
        }

        additionalHeight = biomeHeight + perlin;

        return (float) additionalHeight;
    }

    private static float getBiomeWeightHeight(int x, int z) {
        float topLeft = getImageHeight(x, z);
        float topRight = getImageHeight(x + PIXEL_WEIGHT, z);
        float bottomLeft = getImageHeight(x, z + PIXEL_WEIGHT);
        float bottomRight = getImageHeight(x + PIXEL_WEIGHT, z + PIXEL_WEIGHT);
        return getHeightBetween(new float[]{topLeft, topRight, bottomLeft, bottomRight},
                (float) (x % PIXEL_WEIGHT) / PIXEL_WEIGHT, (float) (z % PIXEL_WEIGHT) / PIXEL_WEIGHT);
    }

    private static float getDefaultWeightHeight() {
        if(defaultWeightHeight == null) {
            defaultWeightHeight = getImageHeight(0, 0);
        }
        return defaultWeightHeight;
    }

    private static float getHeightBetween(float[] heights, float xPercent, float zPercent) {
        float h1 = getMiddleHeight(heights[0], heights[1], xPercent);
        float h2 = getMiddleHeight(heights[2], heights[3], xPercent);
        return getMiddleHeight(h1, h2, zPercent);
    }

    private static float getMiddleHeight(float a, float b, float percentage) {
        float percentage2 = 1 - percentage;
        return (a * percentage2) + (b * percentage);
    }

    private static float getSmoothHeight(int x, int z) {
        float total = 0;
        for(int i = -SMOOTH_BRUSH_SIZE; i <= SMOOTH_BRUSH_SIZE; i++) {
            for(int j = -SMOOTH_BRUSH_SIZE; j <= SMOOTH_BRUSH_SIZE; j++) {
                if(!MiddleEarthMapUtils.getInstance().isWorldCoordinateInBorder(x + i, z + j))
                    total += MapBasedBiomePool.defaultBiome.getHeight();
                else
                    total += getImageHeight(x, z);
            }
        }

        return total / ((SMOOTH_BRUSH_SIZE * 2 + 1) * (SMOOTH_BRUSH_SIZE * 2 + 1));
    }

    // Top block of the ground, water or not
    public static int getGroundHeight(int x, int z) {
        return (int) (DIRT_HEIGHT + getNaturalHeight(x, z, getHeight(x, z)));
    }

    // Top block of the ground or the fluid on it
    public static int getSurfaceHeight(int x, int z, int ground) {
        return Math.max(ground, getFluidHeight(x, z));
    }

    public static int getFluidHeight(int x, int z) {
        return isMountDoom(getBiomeFromMap(x, z).getBiomeKey()) ? MOUNT_DOOM_LAVA_HEIGHT : WATER_HEIGHT;
    }

    // The height map with what a biome changes about it, before structures shape it. Relative to DIRT_HEIGHT
    public static float getNaturalHeight(int x, int z, float mapHeight) {
        RegistryKey<Biome> biome = getBiomeFromMap(x, z).getBiomeKey();
        if(isMountDoom(biome)) {
            float percentage = (float) Math.sqrt(MOUNT_DOOM.distanceSquared(new Vec2f(x, z))) / 42;
            percentage = MathHelper.clamp(percentage, 0, 1);
            percentage = (float) Math.pow(percentage, 2.47f);
            return mapHeight * percentage - (1 - percentage) * getNoisyHeight(x, z) * 8;
        }
        if(biome == BiomeKeyRegistryME.DEAD_MARSHES || biome == BiomeKeyRegistryME.DEAD_MARSHES_WATER) {
            float percentage = Math.min(MAP_RUNTIME.getHeight(x, z).getGreen(), MARSHES_BLEND_NOISE) / (float) MARSHES_BLEND_NOISE;
            return MathHelper.lerp(percentage, getMarshesHeight(x, z), mapHeight);
        }
        return mapHeight + getHillHeight(x, z, biome, 1);
    }

    public static boolean isMountDoom(RegistryKey<Biome> mapBiome) {
        return mapBiome == BiomeKeyRegistryME.MOUNT_DOOM || mapBiome == BiomeKeyRegistryME.MOUNT_DOOM_PIT;
    }

    public static float getMarshesHeight(int x, int z) {
        float height = -2 + (2.0f * (float) BlendedNoise.noise((double) x / 19,  (double) z / 19));
        height += (float) BlendedNoise.noise((double) x / 11,  (double) z / 11);
        return height;
    }

    private static float getNoisyHeight(int x, int z) {
        float height = -2 + (4.0f * (float) BlendedNoise.noise((double) x / 8,  (double) z / 8));
        height += 2 * (float) BlendedNoise.noise((double) x / 4,  (double) z / 4);
        return height;
    }

    public static float getHillHeight(int x, int z, RegistryKey<Biome> mapBiomeKey, int sink) {
        SubBiome subBiome = SubBiomes.getSubBiome(mapBiomeKey);
        if(subBiome == null) return 0;
        double perlin = subBiome.getNoise(x, z);
        return Math.max(subBiome.getAdditionalHeight((float) perlin) - sink, 0) * MAP_RUNTIME.getEdge(x, z);
    }

    public static MapBasedCustomBiome getBiomeFromMap(int posX, int posZ) {
        return MAP_RUNTIME.getBiome(posX, posZ);
    }
}
