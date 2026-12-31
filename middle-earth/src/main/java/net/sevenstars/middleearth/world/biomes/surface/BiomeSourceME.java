package net.sevenstars.middleearth.world.biomes.surface;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.sevenstars.middleearth.utils.noises.SimplexNoise;
import net.sevenstars.middleearth.world.biomes.BiomeKeyRegistryME;
import net.sevenstars.middleearth.world.biomes.caves.CaveType;
import net.sevenstars.middleearth.world.biomes.caves.CaveBiomesME;
import net.sevenstars.middleearth.world.chunkgen.ProceduralStructures;
import net.sevenstars.middleearth.world.chunkgen.map.MiddleEarthHeightMap;
import net.sevenstars.middleearth.world.features.underground.CavesPlacedFeatureRegistryME;
import net.sevenstars.middleearth.world.map.MiddleEarthMapRuntime;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryOps;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.Vec2f;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeCoords;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.biome.source.util.MultiNoiseUtil;

import java.util.stream.Stream;

public class BiomeSourceME extends BiomeSource {

    public static final MapCodec<BiomeSourceME> CODEC = RecordCodecBuilder.mapCodec((instance) ->
            instance.group(RegistryOps.getEntryLookupCodec(RegistryKeys.BIOME))
                    .apply(instance, instance.stable(BiomeSourceME::new)));

    private final RegistryEntryLookup<Biome> biomeRegistry;
    private static final int CAVE_NOISE = 360;
    private static final int CAVE_OFFSET = 7220;
    private MiddleEarthMapRuntime middleEarthMapRuntime;

    public BiomeSourceME(RegistryEntryLookup<Biome> biomeRegistry) {
        this.biomeRegistry = biomeRegistry;
        middleEarthMapRuntime = MiddleEarthMapRuntime.getInstance();
    }

    @Override
    protected MapCodec<? extends BiomeSource> getCodec() {
        return CODEC;
    }

    @Override
    protected Stream<RegistryEntry<Biome>> biomeStream() {
        return BiomeKeyRegistryME.all().stream().map(biomeRegistry::getOrThrow);
    }

    private RegistryKey<Biome> getCaveBiome(int x, int z, BiomeData surfaceBiome) {
        x += MiddleEarthHeightMap.getNoiseSeed();
        z += MiddleEarthHeightMap.getNoiseSeed();
        float temperature = (float) SimplexNoise.noise((double) x / CAVE_NOISE,  (double) z / CAVE_NOISE);
        float humidity = (float) SimplexNoise.noise((double) (x + CAVE_OFFSET) / CAVE_NOISE, (double)(z + CAVE_OFFSET) / CAVE_NOISE);
        return CaveBiomesME.getBiome(new Vec2f(temperature, humidity), surfaceBiome);
    }

    private RegistryKey<Biome> getSubBiome(int x, int z, BiomeData surfaceBiome) {
        SubBiome subBiome = SubBiomes.getSubBiome(surfaceBiome.getBiomeRegistryKey());
        if(subBiome != null) {
            double perlin = subBiome.getNoise(x, z);
            SubBiome.SubBiomeData biomeData = subBiome.getBiomeAtNoise((float) perlin);
            if (biomeData != null) return biomeData.biome;
        }
        return surfaceBiome.getBiomeRegistryKey();
    }

    @Override
    public RegistryEntry<Biome> getBiome(int x, int y, int z, MultiNoiseUtil.MultiNoiseSampler noise) {
        int i = BiomeCoords.toBlock(x);
        int j = BiomeCoords.toBlock(y);
        int k = BiomeCoords.toBlock(z);

        Column column = getColumn(i, k);
        RegistryKey<Biome> processedBiome;
        if (column.misties && j <= CavesPlacedFeatureRegistryME.MAX_MITHRIL_HEIGHT) {
            processedBiome = BiomeKeyRegistryME.MITHRIL_CAVE;
        } else if (j < column.caveBelow || j < column.marshCaveBelow) {
            if (column.caveBiome == null) column.caveBiome = getCaveBiome(i, k, column.mapBiome.getBiome());
            processedBiome = column.caveBiome;
        } else {
            processedBiome = column.surfaceBiome;
        }
        return biomeRegistry.getOrThrow(processedBiome);
    }

    // Everything here only depends on x and z, and the game asks for every 4 blocks of height in a column
    private static final class Column {
        int seed;
        int x;
        int z;
        MapBasedCustomBiome mapBiome;
        boolean misties;
        float caveBelow;
        float marshCaveBelow = Float.NEGATIVE_INFINITY;
        RegistryKey<Biome> surfaceBiome;
        RegistryKey<Biome> caveBiome;
    }

    private static final int COLUMN_CACHE_SIZE = 256;
    private static final ThreadLocal<Column[]> columnCache = ThreadLocal.withInitial(() -> new Column[COLUMN_CACHE_SIZE]);

    private Column getColumn(int i, int k) {
        int seed = MiddleEarthHeightMap.getNoiseSeed();
        int slot = (((i >> 2) & 15) << 4) | ((k >> 2) & 15);
        Column[] cache = columnCache.get();
        Column column = cache[slot];
        if (column != null && column.x == i && column.z == k && column.seed == seed) return column;

        column = new Column();
        column.seed = seed;
        column.x = i;
        column.z = k;
        fillColumn(column, i, k);
        cache[slot] = column;
        return column;
    }

    private void fillColumn(Column column, int i, int k) {
        MapBasedCustomBiome biomeHeightData = middleEarthMapRuntime.getBiome(i, k);
        column.mapBiome = biomeHeightData;

        BiomeData biome = biomeHeightData.getBiome();
        column.misties = biome.getCaveType() == CaveType.MISTIES;

        float height = MiddleEarthHeightMap.DIRT_HEIGHT + MiddleEarthHeightMap.getHeight(i, k);
        column.caveBelow = height - 16;

        if(!MapBasedBiomePool.waterBiomes.contains(biome.getBiomeRegistryKey())) {
            // The terrain sinks its hills by 1, so this can be up to a block higher
            height += MiddleEarthHeightMap.getHillHeight(i, k, biomeHeightData.getBiomeKey(), 0);
            RegistryKey<Biome> biomeRegistryKey = biome.getBiomeRegistryKey();
            if(biomeRegistryKey == BiomeKeyRegistryME.DEAD_MARSHES) {
                height = MiddleEarthHeightMap.DIRT_HEIGHT + MiddleEarthHeightMap.getMarshesHeight(i, k);
                column.marshCaveBelow = height - 20;
                if(height < MiddleEarthHeightMap.WATER_HEIGHT) column.surfaceBiome = MapBasedBiomePool.deadMarshesWater.getBiomeKey();
                else column.surfaceBiome = MapBasedBiomePool.deadMarshes.getBiomeKey();
            } else if(height <= MiddleEarthHeightMap.WATER_HEIGHT + 1.25f) { // TODO : This is really rough, need to be more dynamic
                if(MapBasedBiomePool.coastalBiomes.contains(biomeRegistryKey)){
                    column.surfaceBiome = MapBasedBiomePool.oceanCoast.getBiomeKey();
                } else if(MapBasedBiomePool.wastePondBiomes.contains(biomeRegistryKey)) {
                    column.surfaceBiome = MapBasedBiomePool.wastePond.getBiomeKey();
                } else if(MapBasedBiomePool.mirkwoodSwampBiomes.contains(biomeRegistryKey)) {
                    column.surfaceBiome = MapBasedBiomePool.mirkwoodSwamp.getBiomeKey();
                } else if(MapBasedBiomePool.oasisBiomes.contains(biomeRegistryKey)) {
                    column.surfaceBiome = MapBasedBiomePool.oasis.getBiomeKey();
                } else if(MapBasedBiomePool.frozenBiomes.contains(biomeRegistryKey)) {
                    column.surfaceBiome = MapBasedBiomePool.frozenPond.getBiomeKey();
                } else if(MapBasedBiomePool.anduinWaterBiomes.contains(biomeRegistryKey)){
                    column.surfaceBiome = MapBasedBiomePool.greatRiver.getBiomeKey();
                } else if(MapBasedBiomePool.mangrovePondBiomes.contains(biomeRegistryKey)){
                    column.surfaceBiome = MapBasedBiomePool.mangrovePond.getBiomeKey();
                } else {
                    column.surfaceBiome = MapBasedBiomePool.pond.getBiomeKey();
                }
            } else if(biome.getBiomeRegistryKey() == BiomeKeyRegistryME.NAN_CURUNIR && ProceduralStructures.isInsideIsengard(i, k)) {
                column.surfaceBiome = BiomeKeyRegistryME.ISENGARD;
            } else {
                column.surfaceBiome = getSubBiome(i, k, biome);
            }
        } else column.surfaceBiome = biome.getBiomeRegistryKey();
    }
}
