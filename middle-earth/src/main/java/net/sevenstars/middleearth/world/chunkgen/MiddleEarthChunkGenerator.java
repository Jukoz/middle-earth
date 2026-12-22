package net.sevenstars.middleearth.world.chunkgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryOps;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.math.*;
import net.minecraft.util.math.random.CheckedRandom;
import net.minecraft.util.math.random.ChunkRandom;
import net.minecraft.util.math.random.RandomSeed;
import net.minecraft.world.*;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeAccess;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.StructureWeightSampler;
import net.minecraft.world.gen.chunk.Blender;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.chunk.VerticalBlockSample;
import net.minecraft.world.gen.densityfunction.DensityFunction;
import net.minecraft.world.gen.noise.NoiseConfig;
import net.sevenstars.middleearth.block.registration.BlockRegistryME;
import net.sevenstars.middleearth.features.building.StoneBlockSetRegistryME;
import net.sevenstars.middleearth.features.regions.Region;
import net.sevenstars.middleearth.config.ServerConfigME;
import net.sevenstars.middleearth.utils.noises.BlendedNoise;
import net.sevenstars.middleearth.utils.noises.SimplexNoise;
import net.sevenstars.middleearth.world.biomes.BlocksLayeringData;
import net.sevenstars.middleearth.world.biomes.BiomeKeyRegistryME;
import net.sevenstars.middleearth.world.biomes.surface.*;
import net.sevenstars.middleearth.world.chunkgen.map.MiddleEarthHeightMap;
import net.sevenstars.middleearth.world.gen.structure.StructureGround;
import net.sevenstars.middleearth.world.map.MiddleEarthMapConfigs;
import net.sevenstars.middleearth.world.map.MiddleEarthMapRuntime;
import net.sevenstars.middleearth.world.map.MiddleEarthMapUtils;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

public class MiddleEarthChunkGenerator extends ChunkGenerator {
    public static final int MEDGON_LEVEL = -32;
    public static final int NURGON_LEVEL = 0;
    public static final int DEEPSLATE_LEVEL = 32;
    public static final int STONE_HEIGHT = 36;
    public static final int WATER_HEIGHT = 64;
    public static final int LAVA_HEIGHT = -60;
    public static final int HEIGHT = 27 + STONE_HEIGHT;
    public static final int DIRT_HEIGHT = 3 + HEIGHT;
    public static final int CAVE_NOISE = 5;

    MiddleEarthMapUtils middleEarthMapUtils;
    MiddleEarthMapRuntime middleEarthMapRuntime;

    public static final int mapMultiplier = (int) Math.pow(2, MiddleEarthMapConfigs.MAP_ITERATION + MiddleEarthMapConfigs.PIXEL_WEIGHT - 2);
    public static final Vec2f mountDoom = new Vec2f(2131.5f, 1715.2f).multiply(mapMultiplier);
    private static final int CAVE_STRETCH_H = 60;
    private static final int SPAGHETTI_CAVE_STRETCH_H = 90;
    private static final int CAVE_STRETCH_V = 50;

    // The ocean comes first, it fills everything off the map
    private static final List<RegistryKey<Biome>> BIOMES_OUTSIDE_REGIONS = List.of(
            BiomeKeyRegistryME.OCEAN, BiomeKeyRegistryME.MIRKWOOD_RIVER, BiomeKeyRegistryME.GREAT_RIVER, BiomeKeyRegistryME.FROZEN_OCEAN,
            BiomeKeyRegistryME.FROZEN_POND, BiomeKeyRegistryME.GONDOR_FOREST, BiomeKeyRegistryME.GONDOR_HILL,
            BiomeKeyRegistryME.NORTHERN_RHOVANION_FOREST, BiomeKeyRegistryME.NORTHERN_RHOVANION_HILLS, BiomeKeyRegistryME.OASIS,
            BiomeKeyRegistryME.POND, BiomeKeyRegistryME.MANGROVE_POND, BiomeKeyRegistryME.MIRKWOOD_SWAMP, BiomeKeyRegistryME.MORDOR_ASHEN_FOREST,
            BiomeKeyRegistryME.MORDOR_HILL, BiomeKeyRegistryME.MORGUL_RIVER, BiomeKeyRegistryME.NURN_RIVER, BiomeKeyRegistryME.OCEAN_COAST,
            BiomeKeyRegistryME.RIVER, BiomeKeyRegistryME.WASTE_POND,
            BiomeKeyRegistryME.BASIC_CAVE, BiomeKeyRegistryME.LUSH_CAVE, BiomeKeyRegistryME.DRIPSTONE_CAVE, BiomeKeyRegistryME.DOLOMITE_CAVE,
            BiomeKeyRegistryME.GALONN_CAVE, BiomeKeyRegistryME.GILDED_CAVE, BiomeKeyRegistryME.IZHERABAN_CAVE, BiomeKeyRegistryME.LIMESTONE_CAVE,
            BiomeKeyRegistryME.MOUNTAIN_CAVE, BiomeKeyRegistryME.MUD_CAVE, BiomeKeyRegistryME.FUNGUS_CAVE, BiomeKeyRegistryME.MITHRIL_CAVE,
            BiomeKeyRegistryME.BASALT_CAVE, BiomeKeyRegistryME.MAGMA_CAVE, BiomeKeyRegistryME.DRY_CAVE, BiomeKeyRegistryME.ICE_CAVE
    );

    RegistryEntryLookup<Biome> biomeRegistry;
    public static final MapCodec<MiddleEarthChunkGenerator> CODEC = RecordCodecBuilder.mapCodec((instance) ->
            instance.group(RegistryOps.getEntryLookupCodec(RegistryKeys.BIOME))
                    .apply(instance, instance.stable(MiddleEarthChunkGenerator::new)));

    public MiddleEarthChunkGenerator(RegistryEntryLookup<Biome> biomeRegistry) {
        super(new BiomeSourceME(Stream.concat(BIOMES_OUTSIDE_REGIONS.stream(), Region.ALL.stream().flatMap(region -> region.biomes().stream()))
                .<RegistryEntry<Biome>>map(biomeRegistry::getOrThrow).toList()));
        this.biomeRegistry = biomeRegistry;

        this.middleEarthMapUtils = MiddleEarthMapUtils.getInstance();
        this.middleEarthMapRuntime = MiddleEarthMapRuntime.getInstance();

    }

    @Override
    protected MapCodec<? extends ChunkGenerator> getCodec() {
        return CODEC;
    }

    @Override
    public void carve(ChunkRegion chunkRegion, long seed, NoiseConfig noiseConfig, BiomeAccess biomeAccess, StructureAccessor structureAccessor, Chunk chunk) {

    }

    @Override
    public void buildSurface(ChunkRegion region, StructureAccessor structures, NoiseConfig noiseConfig, Chunk chunk) {
        int bottomY = chunk.getBottomY();
        long seed = region.getSeed();
        List<StructureStart> structureStarts = structures.getStructureStarts(chunk.getPos(), s -> true);
        CaveSampler caves = new CaveSampler(chunk.getPos().getStartX(), chunk.getPos().getStartZ(), bottomY, chunk.getTopYInclusive());

        for(int x = 0; x < 16; x++) {
            for(int z = 0; z < 16; z++) {
                int posX = (chunk.getPos().x * 16) + x;
                int posZ = (chunk.getPos().z * 16) + z;
                 MapBasedCustomBiome customHeightBiomeHeightData = null;
                if(middleEarthMapUtils.isWorldCoordinateInBorder(posX, posZ)) {
                    RegistryEntry<Biome> biome = region.getBiome(new BlockPos(posX, chunk.getTopYInclusive(), posZ));
                    customHeightBiomeHeightData = MapBasedBiomePool.getBiome(biome, posX, posZ);
                }
                if(customHeightBiomeHeightData == null) {
                    customHeightBiomeHeightData = MapBasedBiomePool.defaultBiome;
                }

                float height = MiddleEarthHeightMap.getHeight(posX, posZ);

                float caveBlendNoise = (float) ((2 * CAVE_NOISE * BlendedNoise.noise((double) (posX + seed) / 24f,  (double) (posZ + seed) / 24f)) - CAVE_NOISE);
                float slopeAngle = getTerrainSlope(height, posX, posZ);
                int waterHeight = customHeightBiomeHeightData.getWaterHeight();

                RegistryKey<Biome> biomeRegistryKey = customHeightBiomeHeightData.getBiomeKey();
                if(SubBiomes.isSubBiome(biomeRegistryKey)) {
                    SubBiome subBiome = SubBiomes.getSubBiomeFromChild(biomeRegistryKey);
                    if(subBiome != null) {
                        double perlin = BiomeSourceME.getSubBiomeNoise(posX, posZ, subBiome.getFrequency());
                        double additionalHeight = Math.max(subBiome.getAdditionalHeight((float) perlin) - 1, 0);
                        additionalHeight *= MiddleEarthMapRuntime.getInstance().getEdge(posX, posZ);
                        height += (float) additionalHeight;
                    }
                } else if(biomeRegistryKey == BiomeKeyRegistryME.MOUNT_DOOM || biomeRegistryKey == BiomeKeyRegistryME.MOUNT_DOOM_PIT) {
                    float percentage = (float) Math.sqrt(mountDoom.distanceSquared(new Vec2f(posX, posZ))) / 42;
                    percentage = Math.min(1, Math.max(0.0f, percentage));
                    percentage = (float) Math.pow(percentage, 2.47f);
                    height = height * percentage;
                    height -= (1 - percentage) * getNoisyHeight(posX, posZ) * 8;
                } else if(biomeRegistryKey == BiomeKeyRegistryME.DEAD_MARSHES || biomeRegistryKey == BiomeKeyRegistryME.DEAD_MARSHES_WATER) {
                    float oldHeight = height;
                    height = getMarshesHeight(posX, posZ, height);
                    float percentage = Math.min(MiddleEarthHeightMap.getImageNoiseModifier(posX, posZ), 0.3f) / 0.3f;
                    height = MiddleEarthHeightMap.lerp(height, oldHeight, percentage);
                }

                if(!structureStarts.isEmpty())
                    height = StructureGround.groundHeight(structureStarts, posX, posZ, DIRT_HEIGHT + height, waterHeight) - DIRT_HEIGHT;

                chunk.setBlockState(chunk.getPos().getBlockPos(x, bottomY, z), Blocks.BEDROCK.getDefaultState(), 0);
                for(int y = bottomY + 1; y <= LAVA_HEIGHT; y++) {
                    chunk.setBlockState(chunk.getPos().getBlockPos(x, y, z), Blocks.LAVA.getDefaultState(), 0);
                }

                for(int y = bottomY + 1; y < MEDGON_LEVEL + caveBlendNoise; y++) {
                    trySetBlock(caves, chunk, chunk.getPos().getBlockPos(x, y, z), StoneBlockSetRegistryME.MEDGON_SET.baseBlocks.base().getDefaultState());
                }
                if(Math.random() < 0.5f) chunk.setBlockState(chunk.getPos().getBlockPos(x, chunk.getBottomY() + 1, z),
                        Blocks.BEDROCK.getDefaultState(), 0);

                for(int y = MEDGON_LEVEL + (int) caveBlendNoise; y < NURGON_LEVEL + caveBlendNoise; y++) {
                    trySetBlock(caves, chunk, chunk.getPos().getBlockPos(x, y, z), StoneBlockSetRegistryME.NURGON_SET.baseBlocks.base().getDefaultState());
                }
                for(int y = NURGON_LEVEL + (int) caveBlendNoise; y < DEEPSLATE_LEVEL + caveBlendNoise; y++) {
                    trySetBlock(caves, chunk, chunk.getPos().getBlockPos(x, y, z), Blocks.DEEPSLATE.getDefaultState());
                }

                float dirtHeight = HEIGHT + height - 1;
                int currentHeight = DEEPSLATE_LEVEL + (int) caveBlendNoise;
                int totalLayersHeight = (int) (dirtHeight - currentHeight);
                for(BlocksLayeringData.LayerData layerData : customHeightBiomeHeightData.getBiome().getBlocksLayering().layers) {
                    int blocks = (int) (totalLayersHeight * layerData.percentage);
                    for(int y = 0; y <= blocks; y++) {
                        trySetBlock(caves, chunk, chunk.getPos().getBlockPos(x, currentHeight++, z), layerData.block.getDefaultState());
                    }
                }
                chunk.setBlockState(chunk.getPos().getBlockPos(x, (int) (HEIGHT + height - 2), z), customHeightBiomeHeightData.getBiome().getBlocksLayering().layers.getLast().block.getDefaultState());
                BlockState surfaceBlock = customHeightBiomeHeightData.getBiome().getSlopeMap().slopeDatas.getFirst().block.getDefaultState();
                BlockState underSurfaceBlock;

                if(DIRT_HEIGHT + height < waterHeight && surfaceBlock == Blocks.GRASS_BLOCK.getDefaultState()) {
                    surfaceBlock = Blocks.DIRT.getDefaultState();
                    underSurfaceBlock = surfaceBlock;
                } else if(DIRT_HEIGHT + height < waterHeight && surfaceBlock == BlockRegistryME.CHALKSOIL_GRASS_BLOCK.getDefaultState()) {
                    surfaceBlock = BlockRegistryME.CHALKSOIL.getDefaultState();
                    underSurfaceBlock = surfaceBlock;
                }else if(DIRT_HEIGHT + height < waterHeight && surfaceBlock == BlockRegistryME.LOAM_GRASS_BLOCK.getDefaultState()) {
                    surfaceBlock = BlockRegistryME.LOAM.getDefaultState();
                    underSurfaceBlock = surfaceBlock;
                } else if(DIRT_HEIGHT + height < waterHeight && surfaceBlock == BlockRegistryME.PEAT_GRASS_BLOCK.getDefaultState()) {
                    surfaceBlock = BlockRegistryME.PEAT.getDefaultState();
                    underSurfaceBlock = surfaceBlock;
                } else if(DIRT_HEIGHT + height < waterHeight && surfaceBlock == BlockRegistryME.SILT_GRASS_BLOCK.getDefaultState()) {
                    surfaceBlock = BlockRegistryME.SILT.getDefaultState();
                    underSurfaceBlock = surfaceBlock;
                } else {
                    surfaceBlock = customHeightBiomeHeightData.getBiome().getSlopeMap().getBlockAtAngle(slopeAngle).getDefaultState();
                    if(surfaceBlock == Blocks.GRASS_BLOCK.getDefaultState() || surfaceBlock == BlockRegistryME.SNOWY_GRASS_BLOCK.getDefaultState()) {
                        underSurfaceBlock = Blocks.DIRT.getDefaultState();
                    } else if(surfaceBlock == BlockRegistryME.CHALKSOIL_GRASS_BLOCK.getDefaultState()) {
                        underSurfaceBlock = BlockRegistryME.CHALKSOIL.getDefaultState();
                    }else if(surfaceBlock == BlockRegistryME.LOAM_GRASS_BLOCK.getDefaultState()) {
                        underSurfaceBlock = BlockRegistryME.LOAM.getDefaultState();
                    } else if(surfaceBlock == BlockRegistryME.PEAT_GRASS_BLOCK.getDefaultState()) {
                        underSurfaceBlock = BlockRegistryME.PEAT.getDefaultState();
                    } else if(surfaceBlock == BlockRegistryME.SILT_GRASS_BLOCK.getDefaultState()) {
                        underSurfaceBlock = BlockRegistryME.SILT.getDefaultState();
                    }
                    else underSurfaceBlock = surfaceBlock;
                }

                chunk.setBlockState(chunk.getPos().getBlockPos(x, (int) (HEIGHT + height - 1), z), underSurfaceBlock);
                for(int y = (int) (HEIGHT + height); y < DIRT_HEIGHT + height; y++) {
                    chunk.setBlockState(chunk.getPos().getBlockPos(x, y, z), underSurfaceBlock);
                }
                chunk.setBlockState(chunk.getPos().getBlockPos(x, (int) (DIRT_HEIGHT + height), z), surfaceBlock);

                if(biomeRegistryKey == BiomeKeyRegistryME.MOUNT_DOOM || biomeRegistryKey == BiomeKeyRegistryME.MOUNT_DOOM_PIT) {
                    for(int y = (int) (DIRT_HEIGHT + height + 1); y <= 100; y++) {
                        chunk.setBlockState(chunk.getPos().getBlockPos(x, y, z), Blocks.LAVA.getDefaultState());
                    }
                    if(DIRT_HEIGHT + height < 110) {
                        chunk.setBlockState(chunk.getPos().getBlockPos(x, (int) (DIRT_HEIGHT + height), z), Blocks.MAGMA_BLOCK.getDefaultState());
                    }
                } else {
                    for(int y = (int) (DIRT_HEIGHT + height + 1); y <= waterHeight; y++) {
                        chunk.setBlockState(chunk.getPos().getBlockPos(x, y, z), Blocks.WATER.getDefaultState());
                    }
                }

                if(ServerConfigME.ENABLE_PROCEDURAL_STRUCTURES) {
                    ProceduralStructures.generateStructures(customHeightBiomeHeightData, chunk, posX, (int) (DIRT_HEIGHT + height), posZ);
                }
            }
        }
    }

    private float getTerrainSlope(float height, int x, int z) {
        int offset = 3;
        float eastHeight = MiddleEarthHeightMap.getHeight(x + offset, z);
        float southHeight = MiddleEarthHeightMap.getHeight(x, z + offset);

        float eastSlope = Math.abs((eastHeight - height) / offset);
        float southSlope = Math.abs((southHeight - height) / offset);
        float highestSlope = (eastSlope + southSlope) / 2;

        return (float) Math.toDegrees(Math.atan(highestSlope));
    }

    public double getStructureWeightAt(StructureAccessor structures, Chunk chunk, int x, int y, int z) {
        StructureWeightSampler sampler = StructureWeightSampler.createStructureWeightSampler(structures, chunk.getPos());
        DensityFunction.UnblendedNoisePos unblendedNoisePos = new DensityFunction.UnblendedNoisePos(x, y, z);
        return sampler.sample(unblendedNoisePos);
    }

    private void trySetBlock(CaveSampler caves, Chunk chunk, BlockPos blockPos, BlockState blockState) {
        if(chunk.isOutOfHeightLimit(blockPos.getY())) return;
        if(caves.isSolid(blockPos.getX(), blockPos.getY(), blockPos.getZ())) {
            chunk.setBlockState(blockPos, blockState);
        }
    }

    // Cave noise sampled every 2 blocks and blended in between, like vanilla's noise cells.
    // Corners sit on fixed world positions, so neighbouring chunks share their edges.
    private static final class CaveSampler {
        private static final int CELL = 2;
        private static final int CORNERS = 16 / CELL + 1;
        private static final int VALUES = 6;

        private final int startX;
        private final int startZ;
        private final int minCellY;
        private final float[][] layers;

        CaveSampler(int startX, int startZ, int bottomY, int topY) {
            this.startX = startX;
            this.startZ = startZ;
            this.minCellY = Math.floorDiv(bottomY, CELL);
            this.layers = new float[Math.floorDiv(topY, CELL) - minCellY + 2][];
        }

        boolean isSolid(int x, int y, int z) {
            int localX = x - startX;
            int localZ = z - startZ;
            int cellX = localX / CELL;
            int cellZ = localZ / CELL;
            int cellY = Math.floorDiv(y, CELL) - minCellY;
            float fx = (float) (localX % CELL) / CELL;
            float fz = (float) (localZ % CELL) / CELL;
            float fy = (float) Math.floorMod(y, CELL) / CELL;

            float[] below = layer(cellY);
            float[] above = layer(cellY + 1);
            float noise = y < WATER_HEIGHT ? lerp3(below, above, cellX, cellZ, 0, fx, fy, fz) : 0;
            if (noise >= 0.4f
                    || lerp3(below, above, cellX, cellZ, 1, fx, fy, fz) >= 0.75f
                    || lerp3(below, above, cellX, cellZ, 2, fx, fy, fz) >= 0.8f) return false;
            // the spaghetti noises are blended signed and only then made absolute, which keeps the thin tunnels
            float spaghetti = Math.abs(lerp3(below, above, cellX, cellZ, 3, fx, fy, fz))
                    + Math.abs(lerp3(below, above, cellX, cellZ, 4, fx, fy, fz))
                    + Math.abs(lerp3(below, above, cellX, cellZ, 5, fx, fy, fz));
            return spaghetti / 3 > 0.09f;
        }

        private static float lerp3(float[] below, float[] above, int cellX, int cellZ, int v, float fx, float fy, float fz) {
            float b = bilerp(below, cellX, cellZ, v, fx, fz);
            float a = bilerp(above, cellX, cellZ, v, fx, fz);
            return b + (a - b) * fy;
        }

        private static float bilerp(float[] layer, int cellX, int cellZ, int v, float fx, float fz) {
            float c00 = layer[index(cellX, cellZ, v)];
            float c10 = layer[index(cellX + 1, cellZ, v)];
            float c01 = layer[index(cellX, cellZ + 1, v)];
            float c11 = layer[index(cellX + 1, cellZ + 1, v)];
            float top = c00 + (c10 - c00) * fx;
            float bottom = c01 + (c11 - c01) * fx;
            return top + (bottom - top) * fz;
        }

        private static int index(int cornerX, int cornerZ, int v) {
            return (cornerX * CORNERS + cornerZ) * VALUES + v;
        }

        private float[] layer(int cellY) {
            float[] layer = layers[cellY];
            if (layer == null) {
                layer = new float[CORNERS * CORNERS * VALUES];
                int y = (cellY + minCellY) * CELL;
                for (int cornerX = 0; cornerX < CORNERS; cornerX++) {
                    for (int cornerZ = 0; cornerZ < CORNERS; cornerZ++) {
                        sample(layer, index(cornerX, cornerZ, 0), startX + cornerX * CELL, y, startZ + cornerZ * CELL);
                    }
                }
                layers[cellY] = layer;
            }
            return layer;
        }

        private static void sample(float[] out, int offset, int x, int y, int z) {
            float noise = (float) SimplexNoise.noise(
                    (float) x / CAVE_STRETCH_H, Math.tan((float) y / CAVE_STRETCH_V), (float) z / CAVE_STRETCH_H);
            noise += 0.5f * (float) SimplexNoise.noise(
                    (float) x / (CAVE_STRETCH_H * 0.5f), (float) y / (CAVE_STRETCH_V * 0.5f), (float) z / (CAVE_STRETCH_H * 0.5f));
            noise = noise / (1 + 0.5f);

            float noise3 = (float) SimplexNoise.noise((float) x / 90, (float) y / 60, (float) z / 90);
            float miniNoise = (float) SimplexNoise.noise((float) x / 40, (float) y / 30, (float) z / 40);

            out[offset] = noise;
            out[offset + 1] = noise3;
            out[offset + 2] = miniNoise;
            out[offset + 3] = (float) SimplexNoise.noise(
                    (float) x / (SPAGHETTI_CAVE_STRETCH_H * 1.5f), (float) Math.tan((float) y / CAVE_STRETCH_V), (float) z / (SPAGHETTI_CAVE_STRETCH_H * 1.5f), 57142);
            out[offset + 4] = (float) SimplexNoise.noise(
                    (float) (98153 + z) / SPAGHETTI_CAVE_STRETCH_H, (float) y / CAVE_STRETCH_V, (float) x / SPAGHETTI_CAVE_STRETCH_H, 0);
            out[offset + 5] = (float) SimplexNoise.noise(
                    (float) (1243624 + z) / (SPAGHETTI_CAVE_STRETCH_H * 0.5f), (float) y / CAVE_STRETCH_V, (float) x / (SPAGHETTI_CAVE_STRETCH_H * 0.5f), 0);
        }
    }

    public static float getMarshesHeight(int x, int z, float height) {
        height = -2 + (2.0f * (float) BlendedNoise.noise((double) x / 19,  (double) z / 19));
        height += (float) BlendedNoise.noise((double) x / 11,  (double) z / 11);
        return height;
    }

    public static float getNoisyHeight(int x, int z) {
        float height = -2 + (4.0f * (float) BlendedNoise.noise((double) x / 8,  (double) z / 8));
        height += 2 * (float) BlendedNoise.noise((double) x / 4,  (double) z / 4);
        return height;
    }
    
    @Override
    public void generateFeatures(StructureWorldAccess world, Chunk chunk, StructureAccessor structureAccessor) {
        super.generateFeatures(world, chunk, structureAccessor);
    }

    @Override
    public void populateEntities(ChunkRegion region) {
        ChunkPos chunkPos = region.getCenterPos();
        RegistryEntry<Biome> registryEntry = region.getBiome(chunkPos.getStartPos().withY(region.getTopY(Heightmap.Type.WORLD_SURFACE_WG, chunkPos.getStartX(), chunkPos.getStartZ()) - 1));
        ChunkRandom chunkRandom = new ChunkRandom(new CheckedRandom(RandomSeed.getSeed()));
        chunkRandom.setPopulationSeed(region.getSeed(), chunkPos.getStartX(), chunkPos.getStartZ());
        SpawnHelper.populateEntities(region, registryEntry, chunkPos, chunkRandom);
    }

    @Override
    public int getWorldHeight() {
        return 384;
    }

    @Override
    public CompletableFuture<Chunk> populateNoise(Blender blender, NoiseConfig noiseConfig, StructureAccessor structureAccessor, Chunk chunk) {
        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public int getSeaLevel() {
        return WATER_HEIGHT;
    }

    @Override
    public int getMinimumY() {
        return -4;
    }

    // First free block above the ground, water or not
    public static int getFloorHeight(int x, int z) {
        return (int) (1 + DIRT_HEIGHT + MiddleEarthHeightMap.getHeight(x, z));
    }

    // First free block above the ground or water, like vanilla's
    @Override
    public int getHeight(int x, int z, Heightmap.Type heightmap, HeightLimitView world, NoiseConfig noiseConfig) {
        return Math.max(WATER_HEIGHT + 1, getFloorHeight(x, z));
    }

    @Override
    public VerticalBlockSample getColumnSample(int x, int z, HeightLimitView world, NoiseConfig noiseConfig) {
        return new VerticalBlockSample(0, new BlockState[0]);
    }

    @Override
    public void appendDebugHudText(List<String> text, NoiseConfig noiseConfig, BlockPos pos) {

    }
}
