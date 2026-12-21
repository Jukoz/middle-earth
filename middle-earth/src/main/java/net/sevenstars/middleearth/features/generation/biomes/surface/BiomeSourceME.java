package net.sevenstars.middleearth.features.generation.biomes.surface;

import net.sevenstars.middleearth.features.generation.caves.Aglarond;
import net.sevenstars.middleearth.features.generation.caves.LavaTubes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.sevenstars.middleearth.features.generation.noise.BlendedNoise;
import net.sevenstars.middleearth.features.generation.noise.SimplexNoise;
import net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME;
import net.sevenstars.middleearth.features.generation.biomes.caves.CaveBiomesME;
import net.sevenstars.middleearth.features.generation.biomes.caves.DeepThemes;
import net.sevenstars.middleearth.features.generation.biomes.caves.DepthBands;
import net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator;
import net.sevenstars.middleearth.features.generation.chunkgen.ProceduralStructures;
import net.sevenstars.middleearth.features.generation.chunkgen.map.HaradDesert;
import net.sevenstars.middleearth.features.generation.chunkgen.map.MiddleEarthHeightMap;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapRuntime;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.Vec2f;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeCoords;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.biome.source.util.MultiNoiseUtil;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public class BiomeSourceME extends BiomeSource {

    public static final MapCodec<BiomeSourceME> CODEC = RecordCodecBuilder.mapCodec((instance) -> instance.group(
            Codec.list(Biome.REGISTRY_CODEC).fieldOf("biomes").forGetter((biomeSource) -> biomeSource.biomes)).apply(instance, BiomeSourceME::new));

    private final List<RegistryEntry<Biome>> biomes;
    private static final int CAVE_NOISE = 360;
    private static final int CAVE_OFFSET = 7220;
    public static final int SUB_BIOME_NOISE = 256;
    public static final int SUB_BIOME_OFFSET = 8240;
    private MiddleEarthMapRuntime middleEarthMapRuntime;
    private final Map<RegistryKey<Biome>, RegistryEntry<Biome>> entriesByKey = new HashMap<>();
    public BiomeSourceME(List<RegistryEntry<Biome>> biomes) {
        this.biomes = biomes;
        for (RegistryEntry<Biome> entry : biomes) {
            entry.getKey().ifPresent(key -> entriesByKey.putIfAbsent(key, entry));
        }
        middleEarthMapRuntime = MiddleEarthMapRuntime.getInstance();
    }

    @Override
    protected MapCodec<? extends BiomeSource> getCodec() {
        return CODEC;
    }

    @Override
    protected Stream<RegistryEntry<Biome>> biomeStream() {
        return biomes.stream();
    }

    private RegistryKey<Biome> getCaveBiome(int x, int z, BiomeData surfaceBiome, DepthBands.Band band) {
        x += MiddleEarthHeightMap.getSeed();
        z += MiddleEarthHeightMap.getSeed();
        float temperature = (float) SimplexNoise.noise((double) x / CAVE_NOISE,  (double) z / CAVE_NOISE);
        float humidity = (float) SimplexNoise.noise((double) (x + CAVE_OFFSET) / CAVE_NOISE, (double)(z + CAVE_OFFSET) / CAVE_NOISE);
        return CaveBiomesME.getBiome(new Vec2f(temperature, humidity), surfaceBiome, band);
    }

    public static double getSubBiomeNoise(int x, int z, float frequency) {
        x += MiddleEarthHeightMap.getSeed();
        z += MiddleEarthHeightMap.getSeed();
        float noiseFrequency = (SUB_BIOME_NOISE * frequency);
        double perlin = 1 * BlendedNoise.noise((double) x / noiseFrequency, (double) z / noiseFrequency);
        perlin += 0.5f * BlendedNoise.noise((double) x * 2 / noiseFrequency, (double) z * 2 / noiseFrequency);
        perlin = perlin / (1 + 0.5f); // 2 octaves
        return perlin;
    }

    private RegistryKey<Biome> getSubBiome(int x, int z, BiomeData surfaceBiome) {
        if (surfaceBiome.getBiomeRegistryKey() == BiomeKeyRegistryME.HARAD_DESERT && HaradDesert.inOasis(x, z)) return BiomeKeyRegistryME.HARAD_OASIS;
        SubBiome subBiome = SubBiomes.getSubBiome(surfaceBiome.getBiomeRegistryKey());
        if(subBiome != null) {
            double perlin = getSubBiomeNoise(x, z, subBiome.getFrequency());
            SubBiome.SubBiomeData biomeData = SubBiomes.subBiomesMap.get(surfaceBiome.getBiomeRegistryKey()).getBiomeAtNoise((float) perlin);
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
        if (column.mapBiome == null) {
            return biomes.get(0);
        }

        RegistryKey<Biome> processedBiome;
        if (j < column.caveBelow && Aglarond.of(column.seed).holds(i, j, k)) {
            processedBiome = BiomeKeyRegistryME.GLITTERING_CAVES;
        } else if (LavaTubes.mayTouch(i, k) && j < column.caveBelow + LAVA_TUBE_BIOME_TOP && LavaTubes.of(column.seed).holds(i, j, k)) {
            // the tubes lie above the cave line, so they get their own check, kept under the surface
            processedBiome = BiomeKeyRegistryME.LAVA_TUBES;
        } else if (j < column.caveBelow || j < column.marshCaveBelow) {
            DepthBands.Band band = DepthBands.bandAt(j, column.edges);
            if (band == null) band = DepthBands.Band.UPPER;
            RegistryKey<Biome> caveBiome = column.caveBiomes[band.ordinal()];
            // the deeps belong to every column with a floor below the usual one, whatever its cave type; which of them is up to the region
            if (band == DepthBands.Band.DEEPS && column.edges.floor() < DepthBands.SHALLOW_FLOOR) caveBiome = column.caveBiomes[band.ordinal()] = DeepThemes.at(i, k, MiddleEarthHeightMap.getSeed()).biome;
            if (caveBiome == null) caveBiome = column.caveBiomes[band.ordinal()] = getCaveBiome(i, k, column.mapBiome.getBiome(), band);
            processedBiome = caveBiome;
        } else {
            processedBiome = column.surfaceBiome;
        }
        return toEntry(processedBiome);
    }

    // Everything here only depends on x and z, and the game asks for every 4 blocks of height in a column
    private static final class Column {
        long seed;
        int x;
        int z;
        MapBasedCustomBiome mapBiome;
        DepthBands.Edges edges;
        float caveBelow;
        float marshCaveBelow = Float.NEGATIVE_INFINITY;
        RegistryKey<Biome> surfaceBiome;
        final RegistryKey<Biome>[] caveBiomes = newBandArray();
    }

    @SuppressWarnings("unchecked")
    private static RegistryKey<Biome>[] newBandArray() {
        return new RegistryKey[DepthBands.BANDS.length];
    }

    private static final int LAVA_TUBE_BIOME_TOP = 10; // caveBelow is 16 under ground; a block reads the biome cell a little below it
    private static final int COLUMN_CACHE_SIZE = 256;
    private static final ThreadLocal<Column[]> columnCache = ThreadLocal.withInitial(() -> new Column[COLUMN_CACHE_SIZE]);

    private Column getColumn(int i, int k) {
        long seed = MiddleEarthHeightMap.getSeed();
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
        if (biomeHeightData == null) return;

        BiomeData biome = biomeHeightData.getBiome();

        float height = MiddleEarthChunkGenerator.DIRT_HEIGHT + MiddleEarthHeightMap.getCachedHeight(i, k);
        int waterY = Math.max(MiddleEarthHeightMap.waterHeight(biomeHeightData, i, k), MiddleEarthHeightMap.riverWaterY(i, k));
        // from the lowest ground the cell (and the game's fuzzy biome lookup, a cell either side) can reach: on a steep
        // slope the ground a few blocks off lies more than 16 below this corner, and cave biomes grew spikes on the surface
        float lowest = height;
        for (int dx = -4; dx <= 8; dx += 6) {
            for (int dz = -4; dz <= 8; dz += 6) {
                lowest = Math.min(lowest, MiddleEarthChunkGenerator.DIRT_HEIGHT + MiddleEarthHeightMap.getCachedHeight(i + dx, k + dz));
            }
        }
        column.caveBelow = lowest - 16;
        long seed = MiddleEarthHeightMap.getSeed();
        column.edges = DepthBands.Edges.of((int) height, DepthBands.deepFloor(middleEarthMapRuntime, i, k, seed), MiddleEarthChunkGenerator.caveBlendNoise(i, k, seed));

        if(!MapBasedBiomePool.waterBiomes.contains(biome.getBiomeRegistryKey())) {
            RegistryKey<Biome> biomeRegistryKey = biome.getBiomeRegistryKey();
            if(biomeRegistryKey == MapBasedBiomePool.deadMarshes.getBiomeKey() || biomeRegistryKey == MapBasedBiomePool.deadMarshesWater.getBiomeKey()) {
                column.marshCaveBelow = height - 20;
                if(height < MiddleEarthChunkGenerator.WATER_HEIGHT) column.surfaceBiome = MapBasedBiomePool.deadMarshesWater.getBiomeKey();
                else column.surfaceBiome = MapBasedBiomePool.deadMarshes.getBiomeKey();
            } else if(height <= waterY + Coasts.WATER_RISE) { // TODO : This is really rough, need to be more dynamic
                RegistryKey<Biome> sea = Coasts.seaAt(middleEarthMapRuntime, i, k);
                if(sea != null) {
                    column.surfaceBiome = sea;
                } else if(MapBasedBiomePool.coastalBiomes.contains(biomeRegistryKey)){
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
            } else if(height <= waterY + Coasts.BEACH_RISE && Coasts.seaAt(middleEarthMapRuntime, i, k) != null) {
                column.surfaceBiome = Coasts.shoreOf(biomeRegistryKey).biome;
            } else if(biome.getBiomeRegistryKey().isOf(BiomeKeyRegistryME.NAN_CURUNIR.getRegistryRef()) && ProceduralStructures.isInsideIsengard(i, k)) {
                column.surfaceBiome = BiomeKeyRegistryME.ISENGARD;
            } else if(biomeRegistryKey == BiomeKeyRegistryME.GREAT_RIVER) { // dry ground beside the Great River's cut channel
                column.surfaceBiome = RiverStyles.landAt(middleEarthMapRuntime, i, k, biomeRegistryKey);
            } else {
                column.surfaceBiome = getSubBiome(i, k, biome);
            }
        } else if(RiverStyles.styled(biome.getBiomeRegistryKey()) && height > waterY + Coasts.WATER_RISE) {
            column.surfaceBiome = RiverStyles.landAt(middleEarthMapRuntime, i, k, biome.getBiomeRegistryKey());
        } else column.surfaceBiome = RiverStyles.styleAt(middleEarthMapRuntime, i, k, biome.getBiomeRegistryKey());
    }

    private RegistryEntry<Biome> toEntry(RegistryKey<Biome> key) {
        RegistryEntry<Biome> entry = entriesByKey.get(key);
        if (entry != null) return entry;
        return biomes.stream().filter(
                        b -> b.getKey().get().toString().equalsIgnoreCase(key.toString()))
                .findFirst().get();
    }
}
