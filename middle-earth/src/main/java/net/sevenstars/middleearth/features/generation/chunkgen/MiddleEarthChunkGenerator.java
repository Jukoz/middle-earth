package net.sevenstars.middleearth.features.generation.chunkgen;

import net.sevenstars.middleearth.block.registration.StoneTransitionsME;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.SnowBlock;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryOps;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.util.math.*;
import net.minecraft.util.math.random.CheckedRandom;
import net.minecraft.util.math.random.ChunkRandom;
import net.minecraft.util.math.random.RandomSeed;
import net.minecraft.world.*;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeAccess;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.StructureTerrainAdaptation;
import net.minecraft.world.gen.chunk.Blender;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.chunk.VerticalBlockSample;
import net.minecraft.world.gen.noise.NoiseConfig;
import net.minecraft.world.gen.structure.Structure;
import net.sevenstars.middleearth.block.registration.BlockRegistryME;
import net.sevenstars.middleearth.features.generation.biomes.caves.DeepThemes;
import net.sevenstars.middleearth.features.generation.biomes.caves.DepthBands;
import net.sevenstars.middleearth.features.building.StoneBlockSetRegistryME;
import net.sevenstars.middleearth.config.ServerConfigME;
import net.sevenstars.middleearth.features.generation.noise.BlendedNoise;
import net.sevenstars.middleearth.features.generation.noise.SimplexNoise;
import net.sevenstars.middleearth.features.generation.gen.structure.StructureGround;
import net.sevenstars.middleearth.features.generation.biomes.BlocksLayeringData;
import net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME;
import net.sevenstars.middleearth.features.generation.biomes.SlopeMap;
import net.sevenstars.middleearth.features.generation.biomes.surface.*;
import net.sevenstars.middleearth.features.generation.caves.LongbeardMine;
import net.sevenstars.middleearth.features.generation.chunkgen.map.HelmsDeep;
import net.sevenstars.middleearth.features.generation.chunkgen.map.LoreStreams;
import net.sevenstars.middleearth.features.generation.chunkgen.map.MiddleEarthHeightMap;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapConfigs;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapRuntime;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class MiddleEarthChunkGenerator extends ChunkGenerator {
    public static final int MEDGON_LEVEL = -32;
    public static final int NURGON_LEVEL = 0;
    public static final int DEEPSLATE_LEVEL = 32;
    public static final int STONE_HEIGHT = 36;
    public static final int WATER_HEIGHT = 64;
    public static final int LAVA_HEIGHT = -60;
    private static final int BASEMENT_MIN = 8; // rock over the deep floor before any cave opens
    private static final int BASEMENT_MAX = 14;
    private static final int BASEMENT_TAPER = 16;
    private static final float LIP_WIDTH = 2; // blocks either side of the grotto's edge, before roughening
    public static final int HEIGHT = 27 + STONE_HEIGHT;
    public static final int DIRT_HEIGHT = 3 + HEIGHT;
    public static final int CAVE_NOISE = 5;
    private static final int CHUNK_SIZE = 16;
    private static final int SLOPE_SAMPLE_OFFSET = 4; // the height lattice
    private static final int WIDE_SLOPE_OFFSET = MiddleEarthHeightMap.ChunkHeights.MARGIN;
    private static final float WIDE_SLOPE_LEEWAY = 4f;
    private static final int CLIFF_REACH = 2; // columns each way whose ground a cliff face reaches down to
    private static final int MAX_CLIFF_FACE = 48;
    private static final int MAX_SNOW_FACE = 5;
    public static final int MOUNT_DOOM_LAVA_TOP = 100;
    private static final BlockState BEDROCK = Blocks.BEDROCK.getDefaultState();
    private static final BlockState WATER = Blocks.WATER.getDefaultState();
    private static final BlockState LAVA = Blocks.LAVA.getDefaultState();
    private static final BlockState DEEPSLATE = Blocks.DEEPSLATE.getDefaultState();

    private final MiddleEarthMapUtils middleEarthMapUtils;
    private final MiddleEarthMapRuntime middleEarthMapRuntime;

    public static final int mapMultiplier = (int) Math.pow(2, MiddleEarthMapConfigs.MAP_ITERATION + MiddleEarthMapConfigs.PIXEL_WEIGHT - 2);
    public static final Vec2f mountDoom = new Vec2f(2131.5f, 1715.2f).multiply(mapMultiplier);

    public static final MapCodec<MiddleEarthChunkGenerator> CODEC = RecordCodecBuilder.mapCodec((instance) ->
            instance.group(RegistryOps.getEntryLookupCodec(RegistryKeys.BIOME))
                    .apply(instance, instance.stable(MiddleEarthChunkGenerator::new)));

    public MiddleEarthChunkGenerator(RegistryEntryLookup<Biome> biomeRegistry) {
        super(new BiomeSourceME(allBiomes(biomeRegistry)));

        this.middleEarthMapUtils = MiddleEarthMapUtils.getInstance();
        this.middleEarthMapRuntime = MiddleEarthMapRuntime.getInstance();
    }

    private static ArrayList<RegistryEntry<Biome>> allBiomes(RegistryEntryLookup<Biome> biomeRegistry) {
        return new ArrayList<>(Arrays.asList(
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.OCEAN),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.ANDUIN_VALES),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.ANDUIN_VALES_FOREST),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.ANORIEN),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.ANORIEN_RIVERSIDE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.ANORIEN_FOOTHILLS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.BARROW_DOWNS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.BELERIAND_ISLAND),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.TOL_MORWEN),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.TOL_FUIN_HIGHLANDS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.TAUR_NU_FUIN),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.HIMLING_SLOPES),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.HIMLING_CROWN),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.BELFALAS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.BELFALAS_FOREST),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.BELFALAS_HILLS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.BELFALAS_BEACH),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.WESTERN_SHORES),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.NORTHERN_SHINGLE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.BLACKROOT_VALE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.BLACKROOT_FOREST),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.BLUE_MOUNTAINS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.BLUE_MOUNTAINS_FOOTHILLS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.BLUE_MOUNTAINS_BASE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.BLUE_MOUNTAINS_HIGH_LANDS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.BLUE_MOUNTAINS_PEAKS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.BLUE_MOUNTAINS_WOODS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.BROWN_LANDS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.CARADHRAS_BASE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.CARADHRAS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.CARADHRAS_PEAKS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.CELEBDIL_BASE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.CELEBDIL),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.CELEBDIL_PEAKS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.CORSAIR_COASTS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.DALE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.DALE_FOREST),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.DALE_MEADOW),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.DALE_CITY),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.DAGORLAD),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.DALE_RIVERSIDE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.DARK_MIRKWOOD),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.DARK_MIRKWOOD_EDGE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.DARK_ANDUIN_VALES),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.DEAD_MARSHES),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.DEAD_MARSHES_WATER),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.DESOLATED_LANDS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.DOL_GULDUR),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.DOL_GULDUR_HILL),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.DORWINION),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.DORWINION_LAVENDER_FIELD),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.DORWINION_HILLS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.DUNLAND_FOOTHILLS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.DUNLAND_HILLS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.EAST_BIGHT),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.EASTERN_NURN),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.EASTERN_RHOVANION),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.EASTERN_RHOVANION_FOREST),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.EMYN_MUIL),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.EMYN_MUIL_CLIFFS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.EMYN_MUIL_PEAKS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.EMYN_MUIL_POND),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.ENEDWAITH),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.ENEDWAITH_FIELD),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.ENEDWAITH_WHEAT_FIELD),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.EREGION),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.EREGION_FOREST),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.EREGION_GLADE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.ETHIR_ANDUIN),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.ETHIR_ANDUIN_RIVER_DELTA),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.FANGORN),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.FANGORN_FOOTHILLS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.FANUIDHOL_BASE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.FANUIDHOL),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.FANUIDHOL_PEAKS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MIRKWOOD_RIVER),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.GREAT_RIVER),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.GUNDABAD_PLAINS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.GUNDABAD_WOODS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.FORODWAITH),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.FROZEN_OCEAN),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.FROZEN_POND),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LINDON_SHORES_CLIFFS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LINDON_SHORES),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.GONDOR),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.GONDOR_FOREST),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.GONDOR_HILL),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.GORGOROTH),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.GORGOROTH_ASHEN_WOODS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.GORGOROTH_DELTA),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.GREY_MOUNTAINS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.GREY_MOUNTAINS_BASE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.GREY_MOUNTAINS_PEAKS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.GREY_ASHEN_WOODS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.GREY_PLAINS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.GREY_FOREST),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.HARAD),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.HARAD_DESERT),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.HARAD_GREAT_DUNES),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.HARAD_STONE_BADLANDS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.HARAD_OASIS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.HARAD_WOODS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.HARONDOR),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.HILLS_OF_EVENDIM),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.IRON_HILLS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.IRON_FOOTHILLS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.IRON_HILLS_BASE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.IRON_HILLS_PEAKS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.IRON_HILLS_PLAINS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.NORTHERN_RHOVANION_FOREST),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.NORTHERN_RHOVANION_HILLS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.ISENGARD),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.ISENGARD_HILL),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.ITHILIEN),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.ITHILIEN_GLADE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.ITHILIEN_WASTES),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.ITHILIEN_WASTES_GLADE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.KHAND),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.KHAND_SCRUB),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.KHAND_SALT_FLATS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.KHAND_GROVES),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.KHAND_UPLANDS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LAMEDON),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LAMEDON_HILLS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LEBENNIN),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LEBENNIN_HILLS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LEBENNIN_SHORES),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LINDON),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LINDON_FOREST),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LINDON_HIDDEN_BLOSSOM),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LINDON_MEADOW),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LONELY_MOUNTAIN),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LONELY_MOUNTAIN_FOOTHILLS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LONELY_MOUNTAIN_BASE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LONELY_MOUNTAIN_PEAKS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LONELY_MOUNTAIN_TAIGA),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LONG_LAKE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LAKE_EVENDIM),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LONG_LAKE_SHORES),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LONG_MARSHES),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LORIEN_EDGE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LOSSARNACH),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LOSSARNACH_CHERRY_BLOSSOM),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LOSSARNACH_VALLEY),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LOSSARNACH_VALLEY_RED),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LOSSARNACH_VALLEY_ORANGE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LOSSARNACH_VALLEY_YELLOW),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LOSSARNACH_VALLEY_GREEN),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LOTHLORIEN),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LOTHLORIEN_GLADE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LOTHLORIEN_BLOSSOM),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.OASIS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.POND),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MANGROVE_POND),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MINHIRIATH),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MINHIRIATH_WHEAT_FIELD),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MIRKWOOD),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MIRKWOOD_EDGE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MIRKWOOD_FOOTHILLS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MIRKWOOD_MOUNTAINS_BASE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MIRKWOOD_MOUNTAINS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MIRKWOOD_MOUNTAINS_PEAKS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MIRKWOOD_MARSHES),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MIRKWOOD_SWAMP),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MISTY_MOUNTAINS_BASE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MISTY_MOUNTAINS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MISTY_MOUNTAINS_PEAKS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MORDOR),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MORDOR_ASHEN_FOREST),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MORDOR_HILL),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.ERED_LITHUI),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.ERED_LITHUI_BASE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.ERED_LITHUI_PEAKS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MORDOR_WASTES),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MORGUL_VALE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MORGUL_FOREST),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MORGUL_RIVER),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MOUNT_GUNDABAD_BASE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MOUNT_GUNDABAD),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MOUNT_GUNDABAD_PEAKS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MOUNT_DOOM_PIT),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MOUNT_DOOM),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.NAN_CURUNIR),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.NEN_HITHOEL),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.NEN_HITHOEL_RAPIDS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.NEN_HITHOEL_FOREST),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.NEN_HITHOEL_SHORES),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.NINDALF),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.NORTH_DOWNS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.DUNLAND),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.NORTHERN_DUNLAND_GLADE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.NORTHERN_MIRKWOOD_MARSHES),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.NORTHERN_MIRKWOOD_SWAMP),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.NORTHERN_WASTELANDS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.NURN),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.NURN_EDGE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.NURN_EDGE_WOODS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.NURN_FOREST),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.NURN_HILL),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.NURN_RIVER),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.NURN_SEA),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.OCEAN_COAST),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.OLD_ANGMAR),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.OLD_ANGMAR_FOREST),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.OLD_ANGMAR_COLD_HILL),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.OLD_ANGMAR_FROZEN_HILL),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.OLD_ARTHEDAIN),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.OLD_ARTHEDAIN_FOREST),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.OLD_ARTHEDAIN_MEADOW),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.OLD_ARTHEDAIN_FOOTHILL),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.OLD_CARDOLAN),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.OLD_CARDOLAN_FOREST),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.OLD_CARDOLAN_HILL),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.OLD_RHUDAUR),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.OLD_RHUDAUR_FOREST),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.OLD_RHUDAUR_HILL),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.OSGILIATH),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.PELENNOR_FIELDS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.PELENNOR_WHEAT_FIELD),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.RIVER),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MOUNTAIN_STREAM),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.WOODLAND_RIVER),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MARSH_RIVER),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.SOUTHERN_RIVER),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.COLD_RIVER),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.BLIGHTED_RIVER),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.RHUN),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.RHUN_FIELD),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.RHUN_FOREST),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.RHUN_HIDDEN_BLOSSOM),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.HIGH_MOOR),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.HIGH_MOOR_VALE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.HIGH_MOOR_HILLS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.ROHAN),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.ROHAN_FOREST),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.ROHAN_FIELD),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.SEA_OF_RHUN),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.SARN_GEBIR_WILDLANDS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.SARN_GEBIR_SHORES),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.SHIRE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.SHIRE_EDGE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.SHIRE_FOREST),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.SHIRE_HILLS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.SHIRE_WOODS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.SOUTHEAST_RHOVANION),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.SOUTHEAST_RHOVANION_FIELD),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.DRUWAITH_IAUR),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.SOUTHERN_FOROCHEL),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.TUNDRA),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.EPHEL_DUATH),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.EPHEL_DUATH_BASE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.EPHEL_DUATH_PEAKS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.THE_ANGLE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.THE_OLD_FOREST),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.THE_WOLD),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.THE_WOLD_WHEAT_FIELD),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.THE_WHITE_DOWNS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.TOLFALAS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.TOROGWAITH),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.TROLLSHAWS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.UDUN),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.UMBAR),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.UMBAR_WOODS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.WASTE_POND),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.WEBBED_WOODS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.WEBBED_DARK_WOODS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.WITHERED_HEATH),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.WHITE_MOUNTAINS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.WHITE_MOUNTAINS_BASE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.WHITE_MOUNTAINS_PEAKS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.WOODLAND_REALM),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.WOODLAND_FOOTHILLS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.WOODLAND_GLADE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.AUTUMN_WOODLAND),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.WOODLAND_HILLS),

            biomeRegistry.getOrThrow(BiomeKeyRegistryME.BASIC_CAVE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LUSH_CAVE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.DRIPSTONE_CAVE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.DOLOMITE_CAVE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.GALONN_CAVE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.GILDED_CAVE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.IZHERABAN_CAVE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LIMESTONE_CAVE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MOUNTAIN_CAVE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MUD_CAVE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.FUNGUS_CAVE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MITHRIL_CAVE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.NAMELESS_DEEPS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.GNAWED_TUNNELS),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.GLOWWORM_GROTTO),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.GLITTERING_CAVES),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.LAVA_TUBES),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.BASALT_CAVE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.MAGMA_CAVE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.DRY_CAVE),
            biomeRegistry.getOrThrow(BiomeKeyRegistryME.ICE_CAVE)
        ));
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> getCodec() {
        return CODEC;
    }

    @Override
    public void carve(ChunkRegion chunkRegion, long seed, NoiseConfig noiseConfig, BiomeAccess biomeAccess, StructureAccessor structureAccessor, Chunk chunk) {

    }

    private static final int STRUCTURE_MARGIN_ADAPT = 10;

    // structure starts the chunk references, like StructureAccessor.getStructureStarts, but a start chunk the region does not
    // reach (a big mine's can be 8 chunks away) is skipped: asking for it throws
    private static List<StructureStart> reachableStarts(ChunkRegion region, Chunk chunk) {
        List<StructureStart> starts = new ArrayList<>();
        for (Map.Entry<Structure, LongSet> entry : chunk.getStructureReferences().entrySet()) {
            for (long packed : entry.getValue()) {
                int x = ChunkPos.getPackedX(packed);
                int z = ChunkPos.getPackedZ(packed);
                if (!region.isChunkLoaded(x, z)) continue;
                try {
                    Chunk startChunk = region.getChunk(x, z, ChunkStatus.STRUCTURE_STARTS, false);
                    StructureStart start = startChunk == null ? null : startChunk.getStructureStart(entry.getKey());
                    if (start != null && start.hasChildren()) starts.add(start);
                } catch (RuntimeException exception) {
                    // not available at this stage
                }
            }
        }
        return starts;
    }

    @Override
    public void buildSurface(ChunkRegion region, StructureAccessor structures, NoiseConfig noiseConfig, Chunk chunk) {
        int bottomY = chunk.getBottomY();
        long seed = region.getSeed();
        List<StructureStart> structureStarts = reachableStarts(region, chunk);
        CaveSampler caves = new CaveSampler(chunk.getPos().getStartX(), chunk.getPos().getStartZ(), bottomY, chunk.getTopYInclusive(), seed, false);
        ColumnWriter out = new ColumnWriter(chunk);
        try {
            fillColumns(region, chunk, bottomY, seed, structureStarts, caves, out);
        } finally {
            caves.release();
            out.release();
        }
    }

    // the rock of the next biome over when this column sits on a border between two layer stacks, for the band
    // where they meet; null inside a biome
    private static Geology.Column acrossBorder(int posX, int posZ, long seed, int bottom, int top) {
        BlocksLayeringData own = MiddleEarthHeightMap.getBiomeFromMap(posX, posZ).getBiome().getBlocksLayering();
        for(int i = 0; i < 4; i++) {
            int nx = posX + (i == 0 ? 1 : i == 1 ? -1 : 0), nz = posZ + (i == 2 ? 1 : i == 3 ? -1 : 0);
            BlocksLayeringData other = MiddleEarthHeightMap.getBiomeFromMap(nx, nz).getBiome().getBlocksLayering();
            if(other != own) return Geology.neighbour(nx, nz, seed, other, bottom, top);
        }
        return null;
    }

    private void fillColumns(ChunkRegion region, Chunk chunk, int bottomY, long seed, List<StructureStart> structureStarts, CaveSampler caves, ColumnWriter out) {
        int chunkX = chunk.getPos().x;
        int chunkZ = chunk.getPos().z;
        DepthBands.ChunkFloors floors = DepthBands.ChunkFloors.forChunk(middleEarthMapRuntime, chunk.getPos().getStartX(), chunk.getPos().getStartZ(), seed);
        if(floors == null) out.fillBedrock(DepthBands.SHALLOW_FLOOR);
        BlockPos.Mutable biomePos = new BlockPos.Mutable();
        MiddleEarthHeightMap.ChunkHeights heights = MiddleEarthHeightMap.getChunkHeights(chunkX, chunkZ);
        BakedBoulders boulders = new BakedBoulders(getBiomeSource(), chunkX, chunkZ, seed, structureStarts);
        List<Footing> footings = footings(structureStarts);
        List<ShapedGround> shapers = shapers(structureStarts);
        int[] shoreWater = shoreWater(chunkX, chunkZ, heights);

        for(int x = 0; x < CHUNK_SIZE; x++) {
            for(int z = 0; z < CHUNK_SIZE; z++) {
                int posX = (chunkX * CHUNK_SIZE) + x;
                int posZ = (chunkZ * CHUNK_SIZE) + z;
                MapBasedCustomBiome biomeData = null;
                if(middleEarthMapUtils.isWorldCoordinateInBorder(posX, posZ)) {
                    RegistryEntry<Biome> biome = region.getBiome(biomePos.set(posX, chunk.getTopYInclusive(), posZ));
                    biomeData = MapBasedBiomePool.getBiome(biome, posX, posZ);
                }
                if(biomeData == null) {
                    biomeData = MapBasedBiomePool.defaultBiome;
                }

                float caveBlendNoise = caveBlendNoise(posX, posZ, seed);
                float slopeAngle = getTerrainSlope(heights, x, z);
                int waterHeight = Math.max(MiddleEarthHeightMap.waterHeight(biomeData, posX, posZ), MiddleEarthHeightMap.riverWaterY(posX, posZ));
                waterHeight = Math.max(waterHeight, shoreWater[x * CHUNK_SIZE + z]);
                RegistryKey<Biome> biomeRegistryKey = biomeData.getBiomeKey();

                float height = heights.at(x, z);
                for (ShapedGround shaper : shapers) height = shaper.shapeGround(posX, posZ, height);
                height = adaptToStructures(footings, posX, posZ, height);
                int surfaceY = (int) (DIRT_HEIGHT + height);

                int floor = floors == null ? DepthBands.SHALLOW_FLOOR : floors.floor(x, z);
                DeepRock.Column deepRock = DeepRock.column(posX, posZ, seed, Geology.style(biomeData.getBiome().getBlocksLayering()));
                if(floor < DepthBands.SHALLOW_FLOOR) {
                    fillDeepBottom(caves, out, floors, deepRock, bottomY, x, z, posX, posZ, floor, surfaceY, caveBlendNoise, seed);
                } else {
                    fillShallowBottom(caves, out, deepRock, floors != null, bottomY, x, z, posX, posZ, caveBlendNoise, seed);
                }

                BlockState nurgonBlock = StoneBlockSetRegistryME.NURGON_SET.baseBlocks.base().getDefaultState();
                int band = Geology.bandWidth(posX, posZ, seed);
                int nurgonBottom = MEDGON_LEVEL + (int) caveBlendNoise, deepslateBottom = NURGON_LEVEL + (int) caveBlendNoise;
                for(int y = nurgonBottom; y < NURGON_LEVEL + caveBlendNoise; y++) {
                    BlockState joint = y < nurgonBottom + band ? StoneTransitionsME.between(StoneBlockSetRegistryME.MEDGON_SET.baseBlocks.base(), nurgonBlock.getBlock())
                            : y >= deepslateBottom - band ? StoneTransitionsME.between(Blocks.DEEPSLATE, nurgonBlock.getBlock()) : null;
                    trySetBlock(caves, out, x, y, z, posX, posZ, joint != null ? joint : deepRock.at(y, nurgonBlock));
                }
                for(int y = deepslateBottom; y < DEEPSLATE_LEVEL + caveBlendNoise; y++) {
                    trySetBlock(caves, out, x, y, z, posX, posZ, DEEPSLATE);
                }

                float dirtHeight = HEIGHT + height - 1;
                int currentHeight = DEEPSLATE_LEVEL + (int) caveBlendNoise;
                int totalLayersHeight = (int) (dirtHeight - currentHeight);
                var biomeType = biomeData.getBiome();
                var slopeMap = Coasts.slopesFor(biomeData, posX, posZ, DIRT_HEIGHT + height, biomeType.getSlopeMap());
                List<BlocksLayeringData.LayerData> layers = biomeType.getBlocksLayering().layers;
                int rockTop = currentHeight + totalLayersHeight + 1;
                Geology.Column rock = Geology.column(posX, posZ, seed, biomeType.getBlocksLayering(), currentHeight, rockTop);
                Geology.Column across = acrossBorder(posX, posZ, seed, currentHeight, rockTop);
                for(int y = currentHeight; y <= rockTop; y++) {
                    BlockState state = rock.at(y);
                    if(across != null) {
                        BlockState joint = rock.borderWith(across, y);
                        if(joint != null) state = joint;
                    }
                    trySetBlock(caves, out, x, y, z, posX, posZ, state);
                }
                caves.setSurface(posX, posZ, surfaceY);
                setSkin(caves, out, x, (int) (HEIGHT + height - 2), z, posX, posZ, layers.getLast().block.getDefaultState());

                Block surfaceBlock = slopeMap.slopeDatas.getFirst().block;
                Block soilBlock = soilBelow(surfaceBlock);
                boolean belowWater = DIRT_HEIGHT + height < waterHeight;
                Block underSurfaceBlock;
                boolean snowLedge = false;
                if(belowWater && soilBlock != null) {
                    surfaceBlock = soilBlock;
                    underSurfaceBlock = soilBlock;
                } else {
                    surfaceBlock = slopeMap.getBlockAtAngle(slopeAngle);
                    soilBlock = soilBelow(surfaceBlock);
                    if(soilBlock != null) underSurfaceBlock = soilBlock;
                    else if(surfaceBlock == BlockRegistryME.SNOWY_GRASS_BLOCK) underSurfaceBlock = Blocks.DIRT;
                    else underSurfaceBlock = surfaceBlock;
                    // the climate decides the snow, not the biome: its painted snow goes where the ground is too warm
                    int snow = Snowline.at(biomeRegistryKey, posX, posZ, surfaceY, (float) slopeAngle);
                    if(snow == Snowline.SNOW) surfaceBlock = Blocks.SNOW_BLOCK;
                    else if(snow == Snowline.SNOWY_GRASS && (surfaceBlock == Blocks.GRASS_BLOCK || surfaceBlock == Blocks.SNOW_BLOCK)) {
                        surfaceBlock = BlockRegistryME.SNOWY_GRASS_BLOCK;
                        underSurfaceBlock = Blocks.DIRT;
                    }
                    else if(snow == Snowline.WARM || snow == Snowline.BARE) {
                        if(surfaceBlock == BlockRegistryME.SNOWY_GRASS_BLOCK) surfaceBlock = Blocks.GRASS_BLOCK;
                        else if(surfaceBlock == Blocks.SNOW_BLOCK || surfaceBlock == Blocks.POWDER_SNOW) {
                            surfaceBlock = Snowline.thawed(slopeMap, layers.getLast().block);
                            underSurfaceBlock = surfaceBlock;
                        }
                    }
                    snowLedge = snow == Snowline.LEDGE;
                }
                if(surfaceBlock == Blocks.GRAVEL || underSurfaceBlock == Blocks.GRAVEL) {
                    Block gravel = LocalGravel.from(rock, rockTop, biomeType.getBlocksLayering());
                    if(surfaceBlock == Blocks.GRAVEL) surfaceBlock = gravel;
                    if(underSurfaceBlock == Blocks.GRAVEL) underSurfaceBlock = gravel;
                }

                // Orodruin's cone keeps its own ground: dark rock up top, pale ash over the skirt
                OrodruinCrater.Skin doomSkin = belowWater ? null : OrodruinCrater.skin(posX, posZ, surfaceY, slopeAngle);
                if(doomSkin != null) {
                    surfaceBlock = doomSkin.top();
                    underSurfaceBlock = doomSkin.under();
                    snowLedge = false;
                }

                BlockState underSurfaceState = underSurfaceBlock.getDefaultState();
                setSkin(caves, out, x, (int) (HEIGHT + height - 1), z, posX, posZ, underSurfaceState);
                for(int y = (int) (HEIGHT + height); y < DIRT_HEIGHT + height; y++) {
                    setSkin(caves, out, x, y, z, posX, posZ, underSurfaceState);
                }
                setSkin(caves, out, x, surfaceY, z, posX, posZ, surfaceBlock.getDefaultState());
                if((HelmsDeep.stream(posX, posZ) || LoreStreams.stream(posX, posZ)) && !belowWater && !caves.opensBelow(posX, surfaceY, posZ)) {
                    out.set(x, surfaceY, z, WATER);
                    chunk.markBlockForPostProcessing(new BlockPos(posX, surfaceY, posZ));
                    snowLedge = false;
                }
                // a cliff shows its face down to the ground beside it, so that face is all the cliff block rather
                // than a crust over the soil and the layers, which differ from column to column
                if(!belowWater && isCliff(slopeMap, slopeAngle)) {
                    BlockState cliffState = (doomSkin != null ? doomSkin.under() : surfaceBlock).getDefaultState();
                    int bottom = surfaceY - Math.min(MAX_CLIFF_FACE, (int) Math.ceil(height - lowestNeighbour(heights, x, z)) + 1);
                    for(int y = surfaceY - 1; y >= bottom; y--) trySetBlock(caves, out, x, y, z, posX, posZ, cliffState);
                }
                // snow lies over the whole step, so a snowy slope shows no rock band on the side of each step
                else if(surfaceBlock == Blocks.SNOW_BLOCK) {
                    int bottom = surfaceY - Math.min(MAX_SNOW_FACE, (int) Math.ceil(height - nextLowest(heights, x, z)));
                    BlockState snowState = Blocks.SNOW_BLOCK.getDefaultState();
                    for(int y = surfaceY - 1; y >= bottom; y--) setSkin(caves, out, x, y, z, posX, posZ, snowState);
                }

                if(!belowWater && DuneSurface.covers(biomeRegistryKey)) DuneSurface.write(caves, out, heights, biomeRegistryKey, x, z, posX, posZ, surfaceY, slopeAngle, seed);
                for(int y = (int) (DIRT_HEIGHT + height + 1); y <= waterHeight; y++) {
                    out.set(x, y, z, WATER);
                }
                if(doomSkin != null) OrodruinCrater.dress(out, posX, posZ, surfaceY, doomSkin);

                // above the snowline a steep face keeps its rock with snow lying on each step
                if(snowLedge && !out.outOfHeightLimit(surfaceY + 1)) {
                    out.set(x, surfaceY + 1, z, Blocks.SNOW.getDefaultState().with(SnowBlock.LAYERS, 1 + (int) ((posX * 31 + posZ * 17) & 1)));
                }
                if(!boulders.isEmpty() && !caves.nearEntrance(posX, posZ)) boulders.write(out, x, z, posX, posZ);

                if(ServerConfigME.ENABLE_PROCEDURAL_STRUCTURES) {
                    // those write into the chunk directly, so what is buffered goes in first
                    if(ProceduralStructures.writes(biomeData)) out.sync();
                    ProceduralStructures.generateStructures(biomeData, chunk, posX, surfaceY, posZ);
                }
            }
        }
        if(OrodruinCrater.touchesChunk(chunk.getPos().getStartX(), chunk.getPos().getStartZ())) OrodruinCrater.carve(out, chunk.getPos().getStartX(), chunk.getPos().getStartZ());
        // the decorations read and write the same buffers, so the sections are built once, after them
        caves.dressOpenings(chunk, out);
        caves.removeIslands(out);
        caves.decorate(chunk, out);
        HotZone.dress(chunk, out, floors, seed);
        DeepVeins.dress(chunk, out, floors, seed);
        caves.dressLabyrinths(chunk, out);
        DeepFlora.dress(chunk, out, floors, seed);
        out.finish();
    }

    // Each column's water level comes from its own rules (lake, graded river, bank cut-offs), but its ground is blended
    // between lattice corners that sit at each map pixel's west/north edge while the water mask covers the whole pixel,
    // so on one side a bank's ground dips under the water up to LATTICE-1 blocks before the mask says water: dry ledges
    // walled by water. Water spreads from a column whose ground really is under it into side neighbours whose ground is
    // too, up to SHORE_SPREAD columns; filling still stops at each column's ground, so banks above the water are untouched.
    private static final int SHORE_SPREAD = 3;

    private static int[] shoreWater(int chunkX, int chunkZ, MiddleEarthHeightMap.ChunkHeights heights) {
        int pad = SHORE_SPREAD, side = CHUNK_SIZE + 2 * pad;
        int[] level = new int[side * side];
        float[] ground = new float[side * side];
        for(int i = 0; i < side; i++) {
            for(int k = 0; k < side; k++) {
                int x = i - pad, z = k - pad;
                int posX = chunkX * CHUNK_SIZE + x, posZ = chunkZ * CHUNK_SIZE + z;
                int w = Math.max(MiddleEarthHeightMap.waterHeight(MiddleEarthHeightMap.getBiomeFromMap(posX, posZ), posX, posZ), MiddleEarthHeightMap.riverWaterY(posX, posZ));
                ground[i * side + k] = DIRT_HEIGHT + heights.at(x, z);
                level[i * side + k] = ground[i * side + k] < w ? w : Integer.MIN_VALUE;
            }
        }
        for(int pass = 1; pass <= SHORE_SPREAD; pass++) {
            int[] next = level.clone();
            for(int i = pass; i < side - pass; i++) {
                for(int k = pass; k < side - pass; k++) {
                    int c = i * side + k;
                    int n = Math.max(Math.max(level[c + side], level[c - side]), Math.max(level[c + 1], level[c - 1]));
                    if(n > level[c] && ground[c] < n) next[c] = n;
                }
            }
            level = next;
        }
        int[] out = new int[CHUNK_SIZE * CHUNK_SIZE];
        for(int x = 0; x < CHUNK_SIZE; x++)
            for(int z = 0; z < CHUNK_SIZE; z++) out[x * CHUNK_SIZE + z] = level[(x + pad) * side + z + pad];
        return out;
    }

    // the soil under a grass block, null for any other block
    private static Block soilBelow(Block block) {
        if(block == Blocks.GRASS_BLOCK) return Blocks.DIRT;
        if(block == BlockRegistryME.CHALKSOIL_GRASS_BLOCK) return BlockRegistryME.CHALKSOIL;
        if(block == BlockRegistryME.LOAM_GRASS_BLOCK) return BlockRegistryME.LOAM;
        if(block == BlockRegistryME.PEAT_GRASS_BLOCK) return BlockRegistryME.PEAT;
        if(block == BlockRegistryME.SILT_GRASS_BLOCK) return BlockRegistryME.SILT;
        return null;
    }

    // a structure piece that shapes the ground around it
    private record Footing(BlockBox bounds, float floor, boolean fitted, boolean cut) {}

    private static final int GROUNDED_GAP = 2;
    // how far, in blocks, the outer edge of a structure's bank wanders in and out
    private static final float BANK_RAGGEDNESS = 1.5f;

    // the pieces that shape this chunk's ground. A rigid jigsaw piece counts only where it rests on the ground somewhere
    // under it, so a platform up a tree or on stilts gets no earth piled under it
    private static List<Footing> footings(List<StructureStart> structureStarts) {
        List<Footing> footings = new ArrayList<>();
        for (StructureStart structureStart : structureStarts) {
            StructureTerrainAdaptation adaptation = structureStart.getStructure().getTerrainAdaptation();
            boolean box = adaptation == StructureTerrainAdaptation.BEARD_BOX;
            boolean thin = adaptation == StructureTerrainAdaptation.BEARD_THIN;
            for (StructurePiece piece : structureStart.getChildren()) {
                if (piece instanceof FittedPiece fittedPiece) {
                    BlockBox bounds = fittedPiece.terrainFit();
                    if (bounds != null) footings.add(new Footing(bounds, bounds.getMinY() - DIRT_HEIGHT, true, false));
                    continue;
                }
                if (!(box || thin) || !(piece instanceof PoolStructurePiece poolPiece)) continue;
                if (poolPiece.getPoolElement().getProjection() != StructurePool.Projection.RIGID) continue;
                if (LongbeardMine.isMineElement(poolPiece.getPoolElement())) continue;
                BlockBox bounds = poolPiece.getBoundingBox();
                int groundY = StructureGround.groundY(poolPiece);
                if (groundY > highestGround(bounds) + GROUNDED_GAP) continue;
                footings.add(new Footing(bounds, groundY - DIRT_HEIGHT, false, box));
            }
        }
        return footings;
    }

    private static List<ShapedGround> shapers(List<StructureStart> structureStarts) {
        List<ShapedGround> shapers = new ArrayList<>(0);
        for (StructureStart start : structureStarts)
            for (StructurePiece piece : start.getChildren())
                if (piece instanceof ShapedGround shaper) shapers.add(shaper);
        return shapers;
    }

    // the top of the natural ground at the corners, edge midpoints and centre
    private static float highestGround(BlockBox bounds) {
        int midX = (bounds.getMinX() + bounds.getMaxX()) / 2;
        int midZ = (bounds.getMinZ() + bounds.getMaxZ()) / 2;
        float highest = Float.NEGATIVE_INFINITY;
        for (int x : new int[]{bounds.getMinX(), midX, bounds.getMaxX()}) {
            for (int z : new int[]{bounds.getMinZ(), midZ, bounds.getMaxZ()}) {
                highest = Math.max(highest, DIRT_HEIGHT + MiddleEarthHeightMap.getHeight(x, z));
            }
        }
        return highest;
    }

    // pulls the terrain to nearby structures. Under a rigid jigsaw piece the ground meets the piece's ground row; out
    // from its edge the ground eases back to its own height along a smoothstep, over a run twice as long as the height
    // to make up (3 to STRUCTURE_MARGIN_ADAPT blocks), with a ragged edge, so it reads as a gentle bank, not terraces.
    // Ground below the floor is filled that way; beard_box also cuts ground above it, beard_thin leaves it.
    // Code-built FittedPieces blend linearly over the whole margin.
    private static float adaptToStructures(List<Footing> footings, int posX, int posZ, float height) {
        float fitted = height;
        float bestInfluence = 0f;
        float fill = Float.NEGATIVE_INFINITY;
        float cut = Float.POSITIVE_INFINITY;
        int probeY = (int) (DIRT_HEIGHT + height);
        int reach = STRUCTURE_MARGIN_ADAPT + 1;
        float ragged = -1f;
        for (Footing footing : footings) {
            BlockBox bounds = footing.bounds();
            // a piece well under the ground (a cellar, a dungeon room) leaves the surface alone
            if (!footing.fitted() && probeY > bounds.getMaxY() + reach) continue;
            int dx = Math.max(0, Math.max(bounds.getMinX() - posX, posX - bounds.getMaxX()));
            int dz = Math.max(0, Math.max(bounds.getMinZ() - posZ, posZ - bounds.getMaxZ()));
            float distanceToEdge = (float) Math.sqrt(dx * dx + dz * dz);
            if (distanceToEdge > reach) continue;
            if (footing.fitted()) {
                float influence = 1.0f - Math.min(1.0f, distanceToEdge / STRUCTURE_MARGIN_ADAPT);
                if (influence > bestInfluence) {
                    bestInfluence = influence;
                    fitted = MathHelper.lerp(influence, height, footing.floor());
                }
                continue;
            }
            float diff = height - footing.floor();
            if (diff == 0 || (diff > 0 && !footing.cut())) continue;
            if (distanceToEdge > 0 && ragged < 0) ragged = (float) (SimplexNoise.noise(posX / 5.0 + 311.0, posZ / 5.0 - 173.0) * BANK_RAGGEDNESS);
            float run = MathHelper.clamp(2f * Math.abs(diff), 3f, STRUCTURE_MARGIN_ADAPT);
            float out = distanceToEdge > 0 ? Math.max(0f, distanceToEdge + ragged) : 0f;
            float t = Math.min(1f, out / run);
            float weight = 1f - t * t * (3f - 2f * t);
            float banked = height - weight * diff;
            if (diff < 0) fill = Math.max(fill, banked);
            else cut = Math.min(cut, banked);
        }
        // filling wins over cutting where two pieces disagree, so no piece is left over air
        return Math.max(Math.min(fitted, cut), fill);
    }

    // the deeps: a few ragged layers of bedrock, then a stone basement no cave opens into, shallow water in the grotto
    // held in by a low ragged lip, hot rock low down, and rock where the old lava sea of a shallow column lies beside them
    private static void fillDeepBottom(CaveSampler caves, ColumnWriter out, DepthBands.ChunkFloors floors, DeepRock.Column deepRock, int bottomY, int x, int z, int posX, int posZ,
                                       int floor, int surfaceY, float caveBlendNoise, long seed) {
        DeepThemes.Theme theme = DeepThemes.at(posX, posZ, seed);
        int beside = floors.touchesShallow(x, z) ? LAVA_HEIGHT : Integer.MIN_VALUE;
        int base = floor + basement(posX, posZ, floor, seed);
        int water = theme == DeepThemes.Theme.GROTTO ? DepthBands.SHALLOW_WATER : 0;
        // rock above this column's water, up to where a higher neighbour's water reaches, so none is left open to the side
        int highest = highestBase(floors, x, z, posX, posZ, seed);
        int sealed = water > 0 ? highest + water : Integer.MIN_VALUE;
        boolean island = theme == DeepThemes.Theme.GROTTO && DeepThemes.island(posX, posZ, seed);
        boolean cool = theme == DeepThemes.Theme.GROTTO;
        double rough = SimplexNoise.noise((posX + seed % 3011) / 7.0, (posZ - seed % 2999) / 7.0);
        int lip = DeepThemes.grottoDistance(posX, posZ, seed) < LIP_WIDTH + rough
                ? highest + DepthBands.SHALLOW_WATER + 1 + (rough > 0.3 ? 1 : 0) : Integer.MIN_VALUE;
        BlockState medgon = StoneBlockSetRegistryME.MEDGON_SET.baseBlocks.base().getDefaultState();
        int bedrockTop = bottomY + raggedBedrock(posX, posZ, seed);
        for(int y = bottomY; y <= base; y++) {
            out.set(x, y, z, y <= bedrockTop ? BEDROCK : HotZone.rock(posX, y, posZ, HotZone.heat(y, floor, cool), deepRock.at(y, medgon), seed));
        }
        for(int y = base + 1; y <= base + water; y++) {
            out.set(x, y, z, WATER);
        }
        for(int y = base + 1; y < MEDGON_LEVEL + caveBlendNoise; y++) {
            float heat = HotZone.heat(y, floor, cool);
            boolean solid = y <= beside
                    || (y > base + water && y <= sealed)
                    || (island && y <= base + DepthBands.SHALLOW_WATER)
                    || y <= lip;
            if(solid) {
                out.set(x, y, z, HotZone.rock(posX, y, posZ, heat, deepRock.at(y, medgon), seed));
            } else {
                trySetHot(caves, out, x, y, z, posX, posZ, deepRock.at(y, medgon), heat, seed);
            }
        }
    }

    // a stone the sampler keeps is hot rock where the heat reaches
    private static void trySetHot(CaveSampler caves, ColumnWriter out, int x, int y, int z, int posX, int posZ, BlockState base, float heat, long seed) {
        if(out.outOfHeightLimit(y)) return;
        int result = caves.sample(posX, y, posZ);
        if(result == CaveSampler.STONE) {
            out.set(x, y, z, HotZone.rock(posX, y, posZ, heat, base, seed));
        } else if(result == CaveSampler.WATER) {
            out.set(x, y, z, WATER);
        }
    }

    // 8-14 blocks of rock over the floor, changing by at most a block between neighbours, thinning to none over the
    // last BASEMENT_TAPER blocks above the old floor so a basin meets the lava sea without a ledge
    private static int basement(int posX, int posZ, int floor, long seed) {
        double n = SimplexNoise.noise((posX + seed % 4001) / 23.0, (posZ - seed % 3989) / 23.0);
        float taper = Math.min(1f, (DepthBands.SHALLOW_FLOOR - floor) / (float) BASEMENT_TAPER);
        return Math.round(taper * (BASEMENT_MIN + (float) ((BASEMENT_MAX - BASEMENT_MIN) * (0.5 + 0.5 * n))));
    }

    private static int highestBase(DepthBands.ChunkFloors floors, int x, int z, int posX, int posZ, long seed) {
        int highest = baseAt(floors, x, z, posX, posZ, seed);
        highest = Math.max(highest, baseAt(floors, x - 1, z, posX - 1, posZ, seed));
        highest = Math.max(highest, baseAt(floors, x + 1, z, posX + 1, posZ, seed));
        highest = Math.max(highest, baseAt(floors, x, z - 1, posX, posZ - 1, seed));
        return Math.max(highest, baseAt(floors, x, z + 1, posX, posZ + 1, seed));
    }

    private static int baseAt(DepthBands.ChunkFloors floors, int x, int z, int posX, int posZ, long seed) {
        int floor = floors.floor(x, z);
        return floor + basement(posX, posZ, floor, seed);
    }

    // 0-2: one to three layers of bedrock at the bottom of the world
    private static int raggedBedrock(int posX, int posZ, long seed) {
        long h = (posX * 0x9E3779B97F4A7C15L) ^ (posZ * 0xC2B2AE3D27D4EB4FL) ^ seed;
        h ^= h >>> 29;
        return (int) Math.floorMod(h, 3L);
    }

    private static void fillShallowBottom(CaveSampler caves, ColumnWriter out, DeepRock.Column deepRock, boolean hasDeepFloors, int bottomY, int x, int z, int posX, int posZ, float caveBlendNoise, long seed) {
        if(hasDeepFloors) {
            BlockState medgon = StoneBlockSetRegistryME.MEDGON_SET.baseBlocks.base().getDefaultState();
            int bedrockTop = bottomY + raggedBedrock(posX, posZ, 0);
            for(int y = bottomY; y < DepthBands.SHALLOW_FLOOR; y++) {
                out.set(x, y, z, y <= bedrockTop ? BEDROCK : deepRock.at(y, medgon));
            }
        }
        out.set(x, DepthBands.SHALLOW_FLOOR, z, BEDROCK);
        for(int y = DepthBands.SHALLOW_FLOOR + 1; y <= LAVA_HEIGHT; y++) {
            out.set(x, y, z, LAVA);
        }

        BlockState medgon = StoneBlockSetRegistryME.MEDGON_SET.baseBlocks.base().getDefaultState();
        for(int y = DepthBands.SHALLOW_FLOOR + 1; y < MEDGON_LEVEL + caveBlendNoise; y++) {
            trySetHot(caves, out, x, y, z, posX, posZ, deepRock.at(y, medgon), HotZone.heat(y, DepthBands.SHALLOW_FLOOR, false), seed);
        }
        // from the position and seed, so the same world always gets the same bedrock
        if(((posX * 0x9E3779B97F4A7C15L ^ posZ * 0xC2B2AE3D27D4EB4FL ^ seed) * 0xBF58476D1CE4E5B9L >>> 63) == 0) out.set(x, DepthBands.SHALLOW_FLOOR + 1, z, BEDROCK);
    }

    public static float caveBlendNoise(int x, int z, long seed) {
        return (float) ((2 * CAVE_NOISE * BlendedNoise.noise((double) (x + seed) / 24f,  (double) (z + seed) / 24f)) - CAVE_NOISE) + Geology.deepWarp(x, z, seed);
    }

    // from both sides of the column, a whole height lattice cell each way: closer samples step from cell to cell, and
    // where a slope sits on a biome's threshold that laid strips of stone and grass along it
    // the steeper reading is capped near the slope over 32 blocks, so a small bump on gentle ground stays soil instead
    // of showing every band of the biome's slopes in rings; a real slope reads the same either way
    private static float getTerrainSlope(MiddleEarthHeightMap.ChunkHeights heights, int x, int z) {
        return Math.min(slopeOver(heights, x, z, SLOPE_SAMPLE_OFFSET), slopeOver(heights, x, z, WIDE_SLOPE_OFFSET) + WIDE_SLOPE_LEEWAY);
    }

    private static float slopeOver(MiddleEarthHeightMap.ChunkHeights heights, int x, int z, int offset) {
        float eastSlope = Math.abs((heights.at(x + offset, z) - heights.at(x - offset, z)) / (2 * offset));
        float southSlope = Math.abs((heights.at(x, z + offset) - heights.at(x, z - offset)) / (2 * offset));
        return (float) Math.toDegrees(Math.atan((eastSlope + southSlope) / 2));
    }

    // steep enough for the last block of the biome's slopes, its bare rock
    private static boolean isCliff(SlopeMap slopes, float angle) {
        List<SlopeMap.SlopeData> datas = slopes.slopeDatas;
        return datas.size() > 1 && angle > datas.get(datas.size() - 2).angle;
    }

    private static float nextLowest(MiddleEarthHeightMap.ChunkHeights heights, int x, int z) {
        return Math.min(Math.min(heights.at(x + 1, z), heights.at(x - 1, z)), Math.min(heights.at(x, z + 1), heights.at(x, z - 1)));
    }

    private static float lowestNeighbour(MiddleEarthHeightMap.ChunkHeights heights, int x, int z) {
        float lowest = Float.MAX_VALUE;
        for(int d = 1; d <= CLIFF_REACH; d++) {
            lowest = Math.min(lowest, Math.min(Math.min(heights.at(x + d, z), heights.at(x - d, z)), Math.min(heights.at(x, z + d), heights.at(x, z - d))));
        }
        return lowest;
    }

    // the top few blocks are rock whatever the caves below, except where an entrance or a chimney cuts in
    private static void setSkin(CaveSampler caves, ColumnWriter out, int x, int y, int z, int posX, int posZ, BlockState blockState) {
        if(!caves.openingAt(posX, y, posZ)) out.set(x, y, z, blockState);
        else if(LoreStreams.caveState(posX, y, posZ) == LoreStreams.WATER) out.set(x, y, z, WATER);
    }

    private static void trySetBlock(CaveSampler caves, ColumnWriter out, int x, int y, int z, int posX, int posZ, BlockState blockState) {
        if(out.outOfHeightLimit(y)) return;
        int result = caves.sample(posX, y, posZ);
        if(result == CaveSampler.STONE) {
            out.set(x, y, z, blockState);
        } else if(result == CaveSampler.WATER) {
            out.set(x, y, z, WATER);
        }
    }

    public static float getMarshesHeight(int x, int z) {
        float height = -2 + (2.0f * (float) BlendedNoise.noise((double) x / 19,  (double) z / 19));
        height += (float) BlendedNoise.noise((double) x / 11,  (double) z / 11);
        return height;
    }

    public static float getNoisyHeight(int x, int z) {
        float height = -2 + (4.0f * (float) BlendedNoise.noise((double) x / 8,  (double) z / 8));
        height += 2 * (float) BlendedNoise.noise((double) x / 4,  (double) z / 4);
        return height;
    }
    
    // the shield needs starts further off than a feature region reaches
    @Override
    public void setStructureStarts(net.minecraft.registry.DynamicRegistryManager registries, net.minecraft.world.gen.chunk.placement.StructurePlacementCalculator placement, StructureAccessor structures, Chunk chunk, net.minecraft.structure.StructureTemplateManager templates, RegistryKey<World> world) {
        super.setStructureStarts(registries, placement, structures, chunk, templates, world);
        StructureShield.index(world, chunk);
    }

    // features and structures go in with StructureShield up, so a neighbour decorated later can't write into a structure
    @Override
    public void generateFeatures(StructureWorldAccess world, Chunk chunk, StructureAccessor structureAccessor) {
        StructureShield.around(world, chunk.getPos(), () -> super.generateFeatures(world, chunk, structureAccessor));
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
        return 1056;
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

    @Override
    public int getHeight(int x, int z, Heightmap.Type heightmap, HeightLimitView world, NoiseConfig noiseConfig) {
        int ground = (int) (1 + DIRT_HEIGHT + MiddleEarthHeightMap.getHeight(x, z));
        // The floor heightmaps see through water, like vanilla's
        if(heightmap == Heightmap.Type.OCEAN_FLOOR_WG || heightmap == Heightmap.Type.OCEAN_FLOOR)
            return ground;
        // The first free block above the top of the water, like vanilla's heightmaps
        return Math.max(WATER_HEIGHT + 1, ground);
    }

    @Override
    public VerticalBlockSample getColumnSample(int x, int z, HeightLimitView world, NoiseConfig noiseConfig) {
        return new VerticalBlockSample(0, new BlockState[0]);
    }

    @Override
    public void appendDebugHudText(List<String> text, NoiseConfig noiseConfig, BlockPos pos) {

    }
}
