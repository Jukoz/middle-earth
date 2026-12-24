package net.sevenstars.middleearth.features.generation.biomes.surface;

import net.sevenstars.middleearth.features.generation.biomes.BiomeColorsDTO;
import net.sevenstars.middleearth.features.generation.biomes.BiomeAmbianceME;
import net.sevenstars.middleearth.features.generation.biomes.BiomeAmbianceME.Particles;
import net.sevenstars.middleearth.features.generation.biomes.BiomeAmbianceME.Sounds;
import net.sevenstars.middleearth.features.generation.biomes.BiomeDataConfigsME;
import net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME;
import net.sevenstars.middleearth.features.generation.biomes.caves.CaveType;
import net.minecraft.registry.RegistryKey;
import net.minecraft.world.biome.Biome;

import java.util.HashMap;

public class MapBiomeData {
    private static HashMap<RegistryKey<Biome>, BiomeData> biomes;

    public static final int defaultWater = 0x3E7CC8;
    public static final int defaultWaterFog = 0x0B2238;
    public static final int defaultShoreWater = 4157124;
    public static final int defaultCoastWater = 4155044;
    public static final int defaultOceanWater = 3956102;
    public static final int defaultOceanWaterFog = 2309971;

    private static void addBiome(BiomeData biome){
        biomes.put(biome.getBiomeRegistryKey(), biome);
    }

    public static BiomeAmbianceME findAmbiance(RegistryKey<Biome> biomeRegistryKey){
        BiomeData biome = biomes == null ? null : biomes.get(biomeRegistryKey);
        return biome == null ? null : biome.getBiomeColors().ambiance;
    }

    public static BiomeData getBiome(RegistryKey<Biome> biomeRegistryKey){
        if(!biomes.containsKey(biomeRegistryKey))
            throw new RuntimeException("Cannot find %s in the custom biome data pool".formatted(biomeRegistryKey.getValue()));
        return biomes.get(biomeRegistryKey);
    }

    public static void loadBiomes() {
        biomes = new HashMap<>();
        SubBiomes.loadSubBiomes();
        loadGenericPonds();
        loadGenericRivers();
        loadGenericOceans();

        // ANDUIN_VALES
        addBiome(new BiomeData(BiomeKeyRegistryME.ANDUIN_VALES, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, 0x4A86A6, 0x0F2C36, 8703593, 6924625)));
        addBiome(new BiomeData(BiomeKeyRegistryME.ANDUIN_VALES_FOREST, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, 0x4A86A6, 0x0F2C36, 7714397, 6463563)));
        addBiome(new BiomeData(BiomeKeyRegistryME.DARK_ANDUIN_VALES, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.MIRKWOOD_MARSH.withoutParticles(), 0x5E7050, 0x1A2414, 8032632, 7901046)));
        // ANORIEN
        addBiome(new BiomeData(BiomeKeyRegistryME.ANORIEN, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 8242025, 6662221)));
        addBiome(new BiomeData(BiomeKeyRegistryME.ANORIEN_RIVERSIDE, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 8636272, 6662221)));
        addBiome(new BiomeData(BiomeKeyRegistryME.ANORIEN_FOOTHILLS, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 8636272, 6662221)));
        // BARROW_DOWNS
        addBiome(new BiomeData(BiomeKeyRegistryME.BARROW_DOWNS, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR.withFog(0.0f, 0.3f).withParticles(Particles.MIST).withSounds(Sounds.HAUNTED), defaultWater, defaultWaterFog, 8628873, 7772283)));
        // BELERIAND
        addBiome(new BiomeData(BiomeKeyRegistryME.BELERIAND_ISLAND, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultOceanWater, defaultOceanWaterFog, 6466659, 5740626)));
        addBiome(new BiomeData(BiomeKeyRegistryME.TOL_MORWEN, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR.withFog(0.0f, 0.25f).withParticles(Particles.MIST), defaultOceanWater, defaultOceanWaterFog, 7311990, 6070386)));
        // TOL FUIN AND HIMLING
        addBiome(new BiomeData(BiomeKeyRegistryME.TOL_FUIN_HIGHLANDS, BiomeDataConfigsME.stoneHills, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultOceanWater, defaultOceanWaterFog, 6008673, 4625238)));
        addBiome(new BiomeData(BiomeKeyRegistryME.TAUR_NU_FUIN, BiomeDataConfigsME.loamPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.TAUR_NU_FUIN, 4544130, 338483, 4151612, 3823415)));
        addBiome(new BiomeData(BiomeKeyRegistryME.HIMLING_SLOPES, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultOceanWater, defaultOceanWaterFog, 7907182, 6266956)));
        addBiome(new BiomeData(BiomeKeyRegistryME.HIMLING_CROWN, BiomeDataConfigsME.stoneHills, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultOceanWater, defaultOceanWaterFog, 0x7E9468, 6266956)));
        // BELFALAS
        addBiome(new BiomeData(BiomeKeyRegistryME.BELFALAS, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 0x62BE74, 5485154)));
        addBiome(new BiomeData(BiomeKeyRegistryME.BELFALAS_FOREST, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 0x58B06A, 5221213)));
        addBiome(new BiomeData(BiomeKeyRegistryME.BELFALAS_BEACH, BiomeDataConfigsME.whiteSandShores, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, 0x3D8ACE, 0x0A2A40, 0x78B884, 6665073)));
        addBiome(new BiomeData(BiomeKeyRegistryME.BELFALAS_HILLS, BiomeDataConfigsME.whiteMountains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 0x62AE70, 5614178)));
        // BLACKROOT
        addBiome(new BiomeData(BiomeKeyRegistryME.BLACKROOT_VALE, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SOFT, 5076939, defaultWaterFog, 6400098, 6069598)));
        addBiome(new BiomeData(BiomeKeyRegistryME.BLACKROOT_FOREST, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SOFT, 5076939, defaultWaterFog, 5610326, 5543511)));
        // BLUE MOUNTAINS
        addBiome(new BiomeData(BiomeKeyRegistryME.BLUE_MOUNTAINS, BiomeDataConfigsME.blueMountains, BiomeDataConfigsME.gonluinLayers,
                new BiomeColorsDTO(BiomeAmbianceME.LUMINOUS, 0x3D8CC2, 0x0A2838, 0x78A27C, 6652524), CaveType.MOUNTAINS));
        addBiome(new BiomeData(BiomeKeyRegistryME.BLUE_MOUNTAINS_FOOTHILLS, BiomeDataConfigsME.blueMountainsBase, BiomeDataConfigsME.gonluinLayers,
                new BiomeColorsDTO(BiomeAmbianceME.LUMINOUS, 0x3D8CC2, 0x0A2838, 0x78A27C, 6652524), CaveType.MOUNTAINS));
        addBiome(new BiomeData(BiomeKeyRegistryME.BLUE_MOUNTAINS_BASE, BiomeDataConfigsME.blueMountainsBase, BiomeDataConfigsME.gonluinLayers,
                new BiomeColorsDTO(BiomeAmbianceME.LUMINOUS, 0x3D8CC2, 0x0A2838, 0x78A27C, 6652524), CaveType.MOUNTAINS));
        addBiome(new BiomeData(BiomeKeyRegistryME.BLUE_MOUNTAINS_HIGH_LANDS, BiomeDataConfigsME.blueMountainHighLands, BiomeDataConfigsME.gonluinLayers,
                new BiomeColorsDTO(BiomeAmbianceME.LUMINOUS, 0x3D8CC2, 0x0A2838, 0x78A27C, 6652524), CaveType.MOUNTAINS));
        addBiome(new BiomeData(BiomeKeyRegistryME.BLUE_MOUNTAINS_PEAKS, BiomeDataConfigsME.blueMountainsPeaks, BiomeDataConfigsME.gonluinLayers,
                new BiomeColorsDTO(BiomeAmbianceME.LUMINOUS.withParticles(Particles.SNOW), 0x3D8CC2, 0x0A2838, 0x78A27C, 6652524), CaveType.MOUNTAINS));
        addBiome(new BiomeData(BiomeKeyRegistryME.BLUE_MOUNTAINS_WOODS, BiomeDataConfigsME.blueMountainsBase, BiomeDataConfigsME.gonluinLayers,
                new BiomeColorsDTO(BiomeAmbianceME.LUMINOUS, 0x3D8CC2, 0x0A2838, 0x78A27C, 6652524), CaveType.MOUNTAINS));
        // BROWN LANDS
        addBiome(new BiomeData(BiomeKeyRegistryME.BROWN_LANDS, BiomeDataConfigsME.ashenDirt, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.WASTELAND.withParticles(Particles.DUST), 5860962, 731161, 6252369, 4735297)));
        // CARADHRAS
        addBiome(new BiomeData(BiomeKeyRegistryME.CARADHRAS_BASE, BiomeDataConfigsME.caradhras, BiomeDataConfigsME.mistyMountainsLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND, 0x3D8CC2, 0x0A2838, 0x7FA27A, 0x6E9A6E), CaveType.MISTIES));
        addBiome(new BiomeData(BiomeKeyRegistryME.CARADHRAS, BiomeDataConfigsME.caradhras, BiomeDataConfigsME.mistyMountainsLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SNOWSTORM, 0x3D8CC2, 0x0A2838, 0x7FA27A, 0x6E9A6E), CaveType.MISTIES));
        addBiome(new BiomeData(BiomeKeyRegistryME.CARADHRAS_PEAKS, BiomeDataConfigsME.caradhrasPeaks, BiomeDataConfigsME.mistyMountainsLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SNOWSTORM, 0x3D8CC2, 0x0A2838, 0x7FA27A, 0x6E9A6E), CaveType.MISTIES));
        // CELEBDIL
        addBiome(new BiomeData(BiomeKeyRegistryME.CELEBDIL_BASE, BiomeDataConfigsME.celebdil, BiomeDataConfigsME.mistyMountainsLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND, 0x3D8CC2, 0x0A2838, 0x7FA27A, 0x6E9A6E), CaveType.MISTIES));
        addBiome(new BiomeData(BiomeKeyRegistryME.CELEBDIL, BiomeDataConfigsME.celebdil, BiomeDataConfigsME.mistyMountainsLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND, 0x3D8CC2, 0x0A2838, 0x7FA27A, 0x6E9A6E), CaveType.MISTIES));
        addBiome(new BiomeData(BiomeKeyRegistryME.CELEBDIL_PEAKS, BiomeDataConfigsME.celebdilPeaks, BiomeDataConfigsME.mistyMountainsLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND.withParticles(Particles.SNOW), 0x3D8CC2, 0x0A2838, 0x7FA27A, 0x6E9A6E), CaveType.MISTIES));
        // CORSAIR COASTS
        addBiome(new BiomeData(BiomeKeyRegistryME.CORSAIR_COASTS, BiomeDataConfigsME.corsairCoasts, BiomeDataConfigsME.sandstoneTravertineLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SOUTHERN, 0x3C9EC6, 0x0A2E3C, 12107900, 10860366), CaveType.HARAD));
        // DAGORLAD
        addBiome(new BiomeData(BiomeKeyRegistryME.DAGORLAD, BiomeDataConfigsME.mordorGrass, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.DAGORLAD, 4874882, 992318, 6971996, 8092011)));
        // DALE
        addBiome(new BiomeData(BiomeKeyRegistryME.DALE, BiomeDataConfigsME.valeGrass, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.DALE, defaultWater, defaultWaterFog, 6400105, 8703593)));
        addBiome(new BiomeData(BiomeKeyRegistryME.DALE_FOREST, BiomeDataConfigsME.valeGrass, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.DALE, defaultWater, defaultWaterFog, 6393176, 4820272)));
        addBiome(new BiomeData(BiomeKeyRegistryME.DALE_MEADOW, BiomeDataConfigsME.valeGrass, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.DALE, defaultWater, defaultWaterFog, 6400105, 8703593)));
        addBiome(new BiomeData(BiomeKeyRegistryME.DALE_CITY, BiomeDataConfigsME.valeGrass, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.DALE, defaultWater, defaultWaterFog, 6400105, 8703593)));
        addBiome(new BiomeData(BiomeKeyRegistryME.DALE_RIVERSIDE, BiomeDataConfigsME.valeGrass, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND, 0x3D8CC2, 0x0A2838, 7253882, 7580788)));
        // DEAD MARSHES
        addBiome(new BiomeData(BiomeKeyRegistryME.DEAD_MARSHES, BiomeDataConfigsME.peatPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.DEAD_MARSHES, 3289373, 198924, 6115374, 5794902)));
        addBiome(new BiomeData(BiomeKeyRegistryME.DEAD_MARSHES_WATER, BiomeDataConfigsME.ashenDirt, BiomeDataConfigsME.ashenStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.DEAD_MARSHES, 3289373, 198924, 6115374, 5794902)));
        // DESOLATED LANDS
        addBiome(new BiomeData(BiomeKeyRegistryME.DESOLATED_LANDS, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.ashenStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.BLIGHTED, 5206453, 460588, 7572570, 7111523)));
        // DOL GOLDUR
        addBiome(new BiomeData(BiomeKeyRegistryME.DOL_GULDUR, BiomeDataConfigsME.dolGuldur, BiomeDataConfigsME.stoneGabbroLayers,
                new BiomeColorsDTO(BiomeAmbianceME.DOL_GULDUR.withFog(0.0f, 0.4f), 2503248, 462892, 3554356, 3424049)));
        addBiome(new BiomeData(BiomeKeyRegistryME.DOL_GULDUR_HILL, BiomeDataConfigsME.dolGuldur, BiomeDataConfigsME.stoneGabbroLayers,
                new BiomeColorsDTO(BiomeAmbianceME.DOL_GULDUR, 2503248, 462892, 3554356, 3424049)));
        // DORWINION
        addBiome(new BiomeData(BiomeKeyRegistryME.DORWINION, BiomeDataConfigsME.chalkPlains, BiomeDataConfigsME.chalkLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 0x9CC149, 8298071), CaveType.ELVEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.DORWINION_LAVENDER_FIELD, BiomeDataConfigsME.chalkPlains, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 9357367, 8298071), CaveType.ELVEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.DORWINION_HILLS, BiomeDataConfigsME.chalkPlains, BiomeDataConfigsME.chalkLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND, defaultWater, defaultWaterFog, 0x9CC149, 8298071), CaveType.ELVEN));
        // DUNLAND
        addBiome(new BiomeData(BiomeKeyRegistryME.DUNLAND_FOOTHILLS, BiomeDataConfigsME.dunland, BiomeDataConfigsME.stoneGabbroLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SUBDUED.withFog(0.0f, 0.6f), defaultWater, defaultWaterFog, 6722387, 6198343)));
        addBiome(new BiomeData(BiomeKeyRegistryME.DUNLAND_HILLS, BiomeDataConfigsME.dunland, BiomeDataConfigsME.stoneGabbroLayers,
                new BiomeColorsDTO(BiomeAmbianceME.DUNLAND, defaultWater, defaultWaterFog, 7116123, 6657105)));
        addBiome(new BiomeData(BiomeKeyRegistryME.DUNLAND, BiomeDataConfigsME.dunland, BiomeDataConfigsME.stoneGabbroLayers,
                new BiomeColorsDTO(BiomeAmbianceME.DUNLAND.withFog(0.2f, 0.95f), defaultWater, defaultWaterFog, 6722387, 6198343)));
        addBiome(new BiomeData(BiomeKeyRegistryME.NORTHERN_DUNLAND_GLADE, BiomeDataConfigsME.dunland, BiomeDataConfigsME.stoneGabbroLayers,
                new BiomeColorsDTO(BiomeAmbianceME.DUNLAND, defaultWater, defaultWaterFog, 7250265, 6659405)));

        addBiome(new BiomeData(BiomeKeyRegistryME.DRUWAITH_IAUR, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SUBDUED, defaultWater, defaultWaterFog, 8302697, 7252827)));
        // EAST BIGHT
        addBiome(new BiomeData(BiomeKeyRegistryME.EAST_BIGHT, BiomeDataConfigsME.loamPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SOFT, 0x4976D0, 591663, 0x98B45C, 0x83A852)));
        // EMYN MUIL
        addBiome(new BiomeData(BiomeKeyRegistryME.EMYN_MUIL_POND, BiomeDataConfigsME.emynMuil, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.DUSKY, 3100271, 597791, 4412998, 3359013)));
        addBiome(new BiomeData(BiomeKeyRegistryME.EMYN_MUIL, BiomeDataConfigsME.emynMuil, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.DUSKY, 4618461, defaultWaterFog, 9666387, 9731143)));
        addBiome(new BiomeData(BiomeKeyRegistryME.EMYN_MUIL_CLIFFS, BiomeDataConfigsME.emynMuil, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.DUSKY, 4618461, defaultWaterFog, 9666387, 9731143)));
        addBiome(new BiomeData(BiomeKeyRegistryME.EMYN_MUIL_PEAKS, BiomeDataConfigsME.emynMuil, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.DUSKY, 4618461, defaultWaterFog, 9666387, 9731143)));
        // ENEDWAITH
        addBiome(new BiomeData(BiomeKeyRegistryME.ENEDWAITH, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SUBDUED, 4618461, defaultWaterFog, 8761449, 7842644)));
        addBiome(new BiomeData(BiomeKeyRegistryME.ENEDWAITH_FIELD, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SUBDUED, 4618461, defaultWaterFog, 9025898, 8106838)));
        addBiome(new BiomeData(BiomeKeyRegistryME.ENEDWAITH_WHEAT_FIELD, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SUBDUED, 4618461, defaultWaterFog, 0x92a865, 0xaac476)));

        // EREGION
        addBiome(new BiomeData(BiomeKeyRegistryME.EREGION, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.LUMINOUS, 5077445, 331050, 6858575, 6198343), CaveType.ELVEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.EREGION_FOREST, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.LUMINOUS, 5077445, 331050, 6331720, 6066757), CaveType.ELVEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.EREGION_GLADE, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.LUMINOUS, 5077445, 331050, 7648091, 6659660), CaveType.ELVEN));
        // ETHIR ANDUIN
        addBiome(new BiomeData(BiomeKeyRegistryME.ETHIR_ANDUIN, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, 0x4A86A6, 0x0F2C36, 6400102, 6137428)));
        addBiome(new BiomeData(BiomeKeyRegistryME.ETHIR_ANDUIN_RIVER_DELTA, BiomeDataConfigsME.river, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, 0x4A86A6, 0x0F2C36, 6400102, 6137428)));

        // FANGORN
        addBiome(new BiomeData(BiomeKeyRegistryME.FANGORN, BiomeDataConfigsME.loamPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR.withFog(0.1f, 0.6f).withParticles(Particles.STUFFY_AIR), 4293787, 338483, 0x3E5A22, 0x2A5223)));
        addBiome(new BiomeData(BiomeKeyRegistryME.FANGORN_FOOTHILLS, BiomeDataConfigsME.loamPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, 4293787, 338483, 0x5E7A3A, 0x457636)));
        // FANUIDHOL
        addBiome(new BiomeData(BiomeKeyRegistryME.FANUIDHOL_BASE, BiomeDataConfigsME.fanuidhol, BiomeDataConfigsME.mistyMountainsLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND, 0x3D8CC2, 0x0A2838, 0x7FA27A, 0x6E9A6E), CaveType.MISTIES));
        addBiome(new BiomeData(BiomeKeyRegistryME.FANUIDHOL, BiomeDataConfigsME.fanuidhol, BiomeDataConfigsME.mistyMountainsLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND, 0x3D8CC2, 0x0A2838, 0x7FA27A, 0x6E9A6E), CaveType.MISTIES));
        addBiome(new BiomeData(BiomeKeyRegistryME.FANUIDHOL_PEAKS, BiomeDataConfigsME.fanuidholPeaks, BiomeDataConfigsME.mistyMountainsLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND.withParticles(Particles.SNOW), 0x3D8CC2, 0x0A2838, 0x7FA27A, 0x6E9A6E), CaveType.MISTIES));
        // FORODWAITH
        addBiome(new BiomeData(BiomeKeyRegistryME.FORODWAITH, BiomeDataConfigsME.forodwaith, BiomeDataConfigsME.frozenLayers,
                new BiomeColorsDTO(BiomeAmbianceME.FROZEN.withFog(0.0f, 0.5f).withParticles(Particles.SNOW_HEAVY), 0x4A6A98, 0x0A182C, 0x6E8070, 0x5E6E5C), CaveType.FOROD));
        // GONDOR
        addBiome(new BiomeData(BiomeKeyRegistryME.GONDOR, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 7582562, 6592327)));
        addBiome(new BiomeData(BiomeKeyRegistryME.GONDOR_FOREST, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SOFT, defaultWater, defaultWaterFog, 7186525, 6658376)));
        addBiome(new BiomeData(BiomeKeyRegistryME.GONDOR_HILL, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND, defaultWater, defaultWaterFog, 8502640, 7381842)));
        // GORGOROTH
        addBiome(new BiomeData(BiomeKeyRegistryME.GORGOROTH, BiomeDataConfigsME.mordor, BiomeDataConfigsME.ashenStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.ASH.withFog(0.1f, 0.6f).withParticles(Particles.ASHFALL).withSounds(Sounds.MOUNT_DOOM), 0x58604C, 0x12140C, 3156775, 2169880), CaveType.ASHEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.GORGOROTH_ASHEN_WOODS, BiomeDataConfigsME.mordor, BiomeDataConfigsME.ashenStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.ASH.withFog(0.1f, 0.6f).withParticles(Particles.ASHFALL), 0x58604C, 0x12140C, 3156775, 2169880), CaveType.ASHEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.GORGOROTH_DELTA, BiomeDataConfigsME.mordor, BiomeDataConfigsME.ashenStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.ASH.withFog(0.1f, 0.6f).withParticles(Particles.ASHFALL).withSounds(Sounds.MOUNT_DOOM), 0x58604C, 0x12140C, 3156775, 2169880), CaveType.ASHEN));
        // GREY MOUNTAINS
        addBiome(new BiomeData(BiomeKeyRegistryME.GREY_PLAINS, BiomeDataConfigsME.gravelPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.GREY, 0x5A7FA6, 0x101E2E, 7832178, 8883574)));
        addBiome(new BiomeData(BiomeKeyRegistryME.GREY_ASHEN_WOODS, BiomeDataConfigsME.gravelPlains, BiomeDataConfigsME.greyMountainsLayers,
                new BiomeColorsDTO(BiomeAmbianceME.GREY.withParticles(Particles.DUST), 0x5A7FA6, 0x101E2E, 7438443, 7642221)));
        addBiome(new BiomeData(BiomeKeyRegistryME.GREY_FOREST, BiomeDataConfigsME.siltPlains, BiomeDataConfigsME.greyMountainsLayers,
                new BiomeColorsDTO(BiomeAmbianceME.GREY, 0x5A7FA6, 0x101E2E, 7438443, 7642221)));
        addBiome(new BiomeData(BiomeKeyRegistryME.GREY_MOUNTAINS_BASE, BiomeDataConfigsME.greyMountains, BiomeDataConfigsME.greyMountainsLayers,
                new BiomeColorsDTO(BiomeAmbianceME.GREY, 0x5A7FA6, 0x101E2E, 7832178, 8883574), CaveType.MOUNTAINS));
        addBiome(new BiomeData(BiomeKeyRegistryME.GREY_MOUNTAINS, BiomeDataConfigsME.greyMountains, BiomeDataConfigsME.greyMountainsLayers,
                new BiomeColorsDTO(BiomeAmbianceME.GREY, 0x5A7FA6, 0x101E2E, 7832178, 8883574), CaveType.MOUNTAINS));
        addBiome(new BiomeData(BiomeKeyRegistryME.GREY_MOUNTAINS_PEAKS, BiomeDataConfigsME.greyMountainPeaks, BiomeDataConfigsME.greyMountainsLayers,
                new BiomeColorsDTO(BiomeAmbianceME.GREY.withParticles(Particles.SNOW), 0x5A7FA6, 0x101E2E, 7832178, 8883574), CaveType.MOUNTAINS));
        // GUNDABAD
        addBiome(new BiomeData(BiomeKeyRegistryME.GUNDABAD_PLAINS, BiomeDataConfigsME.coarseLoam, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.GUNDABAD, 0x5A7FA6, 0x101E2E, 8036220, 7511410)));
        addBiome(new BiomeData(BiomeKeyRegistryME.GUNDABAD_WOODS, BiomeDataConfigsME.coarseLoam, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.GUNDABAD, 0x5A7FA6, 0x101E2E, 8036220, 7511410)));
        // HARAD
        addBiome(new BiomeData(BiomeKeyRegistryME.HARAD, BiomeDataConfigsME.nearHarad, BiomeDataConfigsME.sandstoneTravertineLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SOUTHERN, 0x3C9EC6, 0x0A2E3C, 12301405, 13356379), CaveType.HARAD));
        addBiome(new BiomeData(BiomeKeyRegistryME.HARAD_DESERT, BiomeDataConfigsME.harad, BiomeDataConfigsME.sandstoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SOUTHERN, 0x3C9EC6, 0x0A2E3C, 13419633, 9615182), CaveType.HARAD));
        addBiome(new BiomeData(BiomeKeyRegistryME.HARAD_GREAT_DUNES, BiomeDataConfigsME.harad, BiomeDataConfigsME.sandstoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SOUTHERN, 0x3C9EC6, 0x0A2E3C, 13419633, 9615182), CaveType.HARAD));
        addBiome(new BiomeData(BiomeKeyRegistryME.HARAD_STONE_BADLANDS, BiomeDataConfigsME.harad, BiomeDataConfigsME.sandstoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SOUTHERN, 0x3C9EC6, 0x0A2E3C, 13419633, 9615182), CaveType.HARAD));
        addBiome(new BiomeData(BiomeKeyRegistryME.HARAD_OASIS, BiomeDataConfigsME.nearHarad, BiomeDataConfigsME.sandstoneTravertineLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SOUTHERN, 0x3C9EC6, 0x0A2E3C, 12301405, 13356379), CaveType.HARAD));
        addBiome(new BiomeData(BiomeKeyRegistryME.HARAD_WOODS, BiomeDataConfigsME.nearHarad, BiomeDataConfigsME.sandstoneTravertineLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SOUTHERN, 0x3C9EC6, 0x0A2E3C, 11515226, 12240727), CaveType.HARAD));
        addBiome(new BiomeData(BiomeKeyRegistryME.HARONDOR, BiomeDataConfigsME.nearHarad, BiomeDataConfigsME.sandstoneTravertineLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SOUTHERN, 0x3C9EC6, 0x0A2E3C, 12305028, 10860366), CaveType.HARAD));
        // HIGH MOOR
        addBiome(new BiomeData(BiomeKeyRegistryME.HIGH_MOOR, BiomeDataConfigsME.chalkPlains, BiomeDataConfigsME.chalkLayers,
                new BiomeColorsDTO(BiomeAmbianceME.GENTLE, defaultWater, defaultWaterFog, 8630141, 8169079), CaveType.ELVEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.HIGH_MOOR_VALE, BiomeDataConfigsME.chalkPlains, BiomeDataConfigsME.chalkLayers,
                new BiomeColorsDTO(BiomeAmbianceME.GENTLE, defaultWater, defaultWaterFog, 8630141, 8169079), CaveType.ELVEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.HIGH_MOOR_HILLS, BiomeDataConfigsME.chalkPlains, BiomeDataConfigsME.chalkLayers,
                new BiomeColorsDTO(BiomeAmbianceME.GENTLE, defaultWater, defaultWaterFog, 8630141, 8169079), CaveType.ELVEN));
        // HILLS OF EVENDIM
        addBiome(new BiomeData(BiomeKeyRegistryME.HILLS_OF_EVENDIM, BiomeDataConfigsME.stoneHills, BiomeDataConfigsME.evendimLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND, 0x3D8CC2, 0x0A2838, 9087338, 9218155)));
        // IRON HILLS
        addBiome(new BiomeData(BiomeKeyRegistryME.IRON_HILLS, BiomeDataConfigsME.ironHills, BiomeDataConfigsME.ironhills,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND, 0x3D8CC2, 0x0A2838, 6922099, 7119988), CaveType.MOUNTAINS));
        addBiome(new BiomeData(BiomeKeyRegistryME.IRON_HILLS_BASE, BiomeDataConfigsME.ironHills, BiomeDataConfigsME.ironhills,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND, 0x3D8CC2, 0x0A2838, 7187321, 6793328), CaveType.MOUNTAINS));
        addBiome(new BiomeData(BiomeKeyRegistryME.IRON_HILLS_PEAKS, BiomeDataConfigsME.ironHills, BiomeDataConfigsME.ironhills,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND.withParticles(Particles.SNOW), 0x3D8CC2, 0x0A2838, 7187321, 6793328), CaveType.MOUNTAINS));
        addBiome(new BiomeData(BiomeKeyRegistryME.IRON_HILLS_PLAINS, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.ironhills,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND, defaultWater, defaultWaterFog, 7713657, 7580788)));
        addBiome(new BiomeData(BiomeKeyRegistryME.NORTHERN_RHOVANION_FOREST, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.ironhills,
                new BiomeColorsDTO(BiomeAmbianceME.COLD_HAZE, defaultWater, defaultWaterFog, 7120752, 6988907)));
        addBiome(new BiomeData(BiomeKeyRegistryME.NORTHERN_RHOVANION_HILLS, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.ironhills,
                new BiomeColorsDTO(BiomeAmbianceME.COLD_HAZE, defaultWater, defaultWaterFog, 6462822, 6987883)));
        addBiome(new BiomeData(BiomeKeyRegistryME.IRON_FOOTHILLS, BiomeDataConfigsME.ironHills, BiomeDataConfigsME.ironhills,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND, 0x3D8CC2, 0x0A2838, 7253882, 7580788)));
        // ISENGARD
        addBiome(new BiomeData(BiomeKeyRegistryME.ISENGARD, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR.withParticles(Particles.DUST), 5076423, defaultWaterFog, 5932619, 5867338)));
        addBiome(new BiomeData(BiomeKeyRegistryME.ISENGARD_HILL, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, 5076423, defaultWaterFog, 5932619, 5867338)));
        // KHAND
        addBiome(new BiomeData(BiomeKeyRegistryME.KHAND, BiomeDataConfigsME.khandSteppe, BiomeDataConfigsME.sandstoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SOUTHERN, 0x3C9EC6, 0x0A2E3C, 0xB4A45A, 0xAFA058), CaveType.HARAD));
        addBiome(new BiomeData(BiomeKeyRegistryME.KHAND_SCRUB, BiomeDataConfigsME.khandSteppe, BiomeDataConfigsME.sandstoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SOUTHERN, 0x3C9EC6, 0x0A2E3C, 0xB09A58, 0xA89656), CaveType.HARAD));
        addBiome(new BiomeData(BiomeKeyRegistryME.KHAND_UPLANDS, BiomeDataConfigsME.khandSteppe, BiomeDataConfigsME.sandstoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SOUTHERN, 0x3C9EC6, 0x0A2E3C, 0xA89A62, 0xA0965E), CaveType.HARAD));
        addBiome(new BiomeData(BiomeKeyRegistryME.KHAND_SALT_FLATS, BiomeDataConfigsME.khandSaltPan, BiomeDataConfigsME.sandstoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SOUTHERN, 0x5FB0C8, 0x0A2E3C, 0xBDB27A, 0xB2A872), CaveType.HARAD));
        addBiome(new BiomeData(BiomeKeyRegistryME.KHAND_GROVES, BiomeDataConfigsME.khandSteppe, BiomeDataConfigsME.sandstoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SOUTHERN, 0x3C9EC6, 0x0A2E3C, 0x9AA55A, 0x8E9E52), CaveType.HARAD));
        // ITHILIEN
        addBiome(new BiomeData(BiomeKeyRegistryME.ITHILIEN, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 5152072, 4889668)));
        addBiome(new BiomeData(BiomeKeyRegistryME.ITHILIEN_GLADE, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SOFT, defaultWater, defaultWaterFog, 6401627, 5086791)));
        addBiome(new BiomeData(BiomeKeyRegistryME.ITHILIEN_WASTES, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.BLIGHTED.withParticles(Particles.DUST), 4944318, 723757, 5733716, 5537108)));
        addBiome(new BiomeData(BiomeKeyRegistryME.ITHILIEN_WASTES_GLADE, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.BLIGHTED.withParticles(Particles.DUST), 4944318, 723757, 6326621, 5537108)));
        // LAMEDON
        addBiome(new BiomeData(BiomeKeyRegistryME.LAMEDON, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 0x7FB57C, 0x74AA72)));
        addBiome(new BiomeData(BiomeKeyRegistryME.LAMEDON_HILLS, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 0x7FB57C, 0x74AA72)));
        // LEBENNIN
        addBiome(new BiomeData(BiomeKeyRegistryME.LEBENNIN, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 0x5FBE58, 3248206)));
        addBiome(new BiomeData(BiomeKeyRegistryME.LEBENNIN_HILLS, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND, defaultWater, defaultWaterFog, 7194470, 4693601)));
        addBiome(new BiomeData(BiomeKeyRegistryME.LEBENNIN_SHORES, BiomeDataConfigsME.sandShores, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, 0x3D8ACE, 0x0A2A40, 5883985, 4239457)));
        // LINDON
        addBiome(new BiomeData(BiomeKeyRegistryME.LINDON, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.LUMINOUS, defaultWater, defaultWaterFog, 7385448, 6593880), CaveType.ELVEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.LINDON_FOREST, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.LUMINOUS, defaultWater, defaultWaterFog, 6331736, 6067536), CaveType.ELVEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.LINDON_HIDDEN_BLOSSOM, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.LUMINOUS, defaultWater, defaultWaterFog, 7584106, 6593880), CaveType.ELVEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.LINDON_MEADOW, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.LUMINOUS, defaultWater, defaultWaterFog, 7584106, 6725722), CaveType.ELVEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.LINDON_SHORES, BiomeDataConfigsME.gulfOfLhunShoresLayers, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.LUMINOUS, defaultShoreWater, defaultWaterFog, 9090684, 8168815), CaveType.ELVEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.LINDON_SHORES_CLIFFS, BiomeDataConfigsME.gulfOfLhunShoreCliffsLayers, BiomeDataConfigsME.chalkLayers,
                new BiomeColorsDTO(BiomeAmbianceME.LUMINOUS, defaultShoreWater, defaultWaterFog, 9090684, 8168815), CaveType.ELVEN));
        // LONELY MOUNTAINS
        addBiome(new BiomeData(BiomeKeyRegistryME.LONELY_MOUNTAIN_FOOTHILLS, BiomeDataConfigsME.lonelyMountainBase, BiomeDataConfigsME.lonelyMountainLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND, 0x3D8CC2, 0x0A2838, 7321722, 6858353), CaveType.LONELY_MOUNTAIN));
        addBiome(new BiomeData(BiomeKeyRegistryME.LONELY_MOUNTAIN, BiomeDataConfigsME.lonelyMountainBase, BiomeDataConfigsME.lonelyMountainLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND, 0x3D8CC2, 0x0A2838, 7188600, 6529388), CaveType.LONELY_MOUNTAIN));
        addBiome(new BiomeData(BiomeKeyRegistryME.LONELY_MOUNTAIN_BASE, BiomeDataConfigsME.lonelyMountain, BiomeDataConfigsME.lonelyMountainLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND, 0x3D8CC2, 0x0A2838, 6927733, 6005862), CaveType.LONELY_MOUNTAIN));
        addBiome(new BiomeData(BiomeKeyRegistryME.LONELY_MOUNTAIN_PEAKS, BiomeDataConfigsME.lonelyMountainPeak, BiomeDataConfigsME.lonelyMountainLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND.withParticles(Particles.SNOW), 0x3D8CC2, 0x0A2838, 8106628, 6987890), CaveType.LONELY_MOUNTAIN));
        addBiome(new BiomeData(BiomeKeyRegistryME.LONELY_MOUNTAIN_TAIGA, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND, defaultWater, defaultWaterFog, 7253882, 7580788)));
        // LONG MARSHES
        addBiome(new BiomeData(BiomeKeyRegistryME.LONG_MARSHES, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.OVERCAST.withFog(0.1f, 0.7f), 0x5E7050, 0x1A2414, 5676922, 5282655)));
        // LOSSARNACH
        addBiome(new BiomeData(BiomeKeyRegistryME.LOSSARNACH, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 8240485, 7909996)));
        addBiome(new BiomeData(BiomeKeyRegistryME.LOSSARNACH_CHERRY_BLOSSOM, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.WATER, defaultWater, defaultWaterFog, 11983713, 11983713)));
        addBiome(new BiomeData(BiomeKeyRegistryME.LOSSARNACH_VALLEY, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.WATER, defaultWater, defaultWaterFog, 9551961, 9355638)));
        addBiome(new BiomeData(BiomeKeyRegistryME.LOSSARNACH_VALLEY_RED, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 12082206, 13977913)));
        addBiome(new BiomeData(BiomeKeyRegistryME.LOSSARNACH_VALLEY_ORANGE, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 14647328, 15761188)));
        addBiome(new BiomeData(BiomeKeyRegistryME.LOSSARNACH_VALLEY_YELLOW, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 15649303, 16768256)));
        addBiome(new BiomeData(BiomeKeyRegistryME.LOSSARNACH_VALLEY_GREEN, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 11126589, 9289041)));
        // LOTHLORIEN
        addBiome(new BiomeData(BiomeKeyRegistryME.LORIEN_EDGE, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.LORIEN_EDGE, defaultWater, defaultWaterFog, 0x98B848, 6202980), CaveType.ELVEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.LOTHLORIEN, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.LORIEN_GOLD, defaultWater, defaultWaterFog, 0xB8BE3C, 6989412), CaveType.ELVEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.LOTHLORIEN_GLADE, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.LORIEN_GOLD, defaultWater, defaultWaterFog, 0xC6CB45, 6989412), CaveType.ELVEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.LOTHLORIEN_BLOSSOM, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.LORIEN_GOLD, defaultWater, defaultWaterFog, 0xA7BF45, 7387753), CaveType.ELVEN));
        // MINHIRIATH
        addBiome(new BiomeData(BiomeKeyRegistryME.MINHIRIATH, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, 4615389, 658236, 8626526, 8231005)));
        addBiome(new BiomeData(BiomeKeyRegistryME.MINHIRIATH_WHEAT_FIELD, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, 4615389, 658236, 0x96a15e, 0x9da862)));
        // MIRKWOOD
        addBiome(new BiomeData(BiomeKeyRegistryME.MIRKWOOD, BiomeDataConfigsME.loamPlains, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.MIRKWOOD.withFog(0.1f, 0.7f).withParticles(Particles.MOTES).withSounds(Sounds.MIRKWOOD), 0x5B6444, 0x14160C, 4151612, 3823415), CaveType.ELVEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.WEBBED_DARK_WOODS, BiomeDataConfigsME.loamPlains, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.MIRKWOOD.withFog(0.05f, 0.45f).withParticles(Particles.MOTES_THICK).withSounds(Sounds.SPIDER_NESTS), 0x5B6444, 0x14160C, 4216382, 3823671), CaveType.ELVEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.MIRKWOOD_EDGE, BiomeDataConfigsME.loamPlains, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.MIRKWOOD_EDGE, 0x5B6444, 0x14160C, 4546876, 4284215), CaveType.ELVEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.MIRKWOOD_FOOTHILLS, BiomeDataConfigsME.loamPlains, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.MIRKWOOD.withFog(0.2f, 0.8f).withParticles(Particles.MOTES).withSounds(Sounds.MIRKWOOD), 0x5B6444, 0x14160C, 4151612, 3823415), CaveType.MOUNTAINS));
        addBiome(new BiomeData(BiomeKeyRegistryME.MIRKWOOD_MOUNTAINS_BASE, BiomeDataConfigsME.mirkwoodMountains, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.MIRKWOOD, 0x5B6444, 0x14160C, 4151612, 3823415), CaveType.MOUNTAINS));
        addBiome(new BiomeData(BiomeKeyRegistryME.MIRKWOOD_MOUNTAINS, BiomeDataConfigsME.mirkwoodMountains, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.MIRKWOOD, 0x5B6444, 0x14160C, 4151612, 3823415), CaveType.MOUNTAINS));
        addBiome(new BiomeData(BiomeKeyRegistryME.MIRKWOOD_MOUNTAINS_PEAKS, BiomeDataConfigsME.mirkwoodMountainPeaks, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.WOODLAND_AUTUMN, 0x5B6444, 0x14160C, 4678724, 4482114), CaveType.MOUNTAINS));
        addBiome(new BiomeData(BiomeKeyRegistryME.DARK_MIRKWOOD, BiomeDataConfigsME.loamPlains, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.DARK_MIRKWOOD.withFog(0.1f, 0.45f).withParticles(Particles.MOTES_THICK).withSounds(Sounds.MIRKWOOD), 4544130, 338483, 4151612, 3823415), CaveType.ELVEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.DARK_MIRKWOOD_EDGE, BiomeDataConfigsME.loamPlains, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.MIRKWOOD.withFog(0.1f, 0.5f).withParticles(Particles.MOTES_THICK).withSounds(Sounds.MIRKWOOD), 4551554, 467756, 4083260, 3690038), CaveType.ELVEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.MIRKWOOD_SWAMP, BiomeDataConfigsME.mud, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.MIRKWOOD_MARSH.withFog(0.15f, 0.7f).withSounds(Sounds.MIRKWOOD), 0x5E7050, 0x1A2414, 4546876, 4284215), CaveType.ELVEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.NORTHERN_MIRKWOOD_SWAMP, BiomeDataConfigsME.peatPlains, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.MIRKWOOD_MARSH.withFog(0.1f, 0.7f), 0x5E7050, 0x1A2414, 4546876, 4284215), CaveType.ELVEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.MIRKWOOD_MARSHES, BiomeDataConfigsME.mud, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.MIRKWOOD_MARSH.withFog(0.1f, 0.6f).withSounds(Sounds.MIRKWOOD), 0x5E7050, 0x1A2414, 4546876, 4284215), CaveType.ELVEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.NORTHERN_MIRKWOOD_MARSHES, BiomeDataConfigsME.mud, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.MIRKWOOD_MARSH.withFog(0.1f, 0.7f), 0x5E7050, 0x1A2414, 4546876, 4284215), CaveType.ELVEN));
        // MISTY MOUNTAINS
        addBiome(new BiomeData(BiomeKeyRegistryME.MISTY_MOUNTAINS_BASE, BiomeDataConfigsME.mistyMountainsBase, BiomeDataConfigsME.mistyMountainsLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND, 0x3D8CC2, 0x0A2838, 0x7FA27A, 0x6E9A6E), CaveType.MISTIES));
        addBiome(new BiomeData(BiomeKeyRegistryME.MISTY_MOUNTAINS, BiomeDataConfigsME.mistyMountains, BiomeDataConfigsME.mistyMountainsLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND.withWeatherFog(-0.1f, 0.2f, 0.45f, 1.0f), 0x3D8CC2, 0x0A2838, 0x7FA27A, 0x6E9A6E), CaveType.MISTIES));
        addBiome(new BiomeData(BiomeKeyRegistryME.MISTY_MOUNTAINS_PEAKS, BiomeDataConfigsME.mistiesPeaks, BiomeDataConfigsME.mistyMountainsLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND.withWeatherFog(-0.1f, 0.2f, 0.45f, 1.0f).withParticles(Particles.SNOW), 0x3D8CC2, 0x0A2838, 0x7FA27A, 0x6E9A6E), CaveType.MISTIES));
        // MORDOR
        addBiome(new BiomeData(BiomeKeyRegistryME.MORDOR, BiomeDataConfigsME.mordor, BiomeDataConfigsME.ashenStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.ASH, 0x58604C, 0x12140C, 3550502, 2695966), CaveType.ASHEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.MORDOR_ASHEN_FOREST, BiomeDataConfigsME.mordor, BiomeDataConfigsME.ashenStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.ASH, 0x58604C, 0x12140C, 3550502, 2695966), CaveType.ASHEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.MORDOR_HILL, BiomeDataConfigsME.mordor, BiomeDataConfigsME.ashenStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.ASH, 0x58604C, 0x12140C, 3550502, 2695966), CaveType.ASHEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.ERED_LITHUI_BASE, BiomeDataConfigsME.mordorMountains, BiomeDataConfigsME.ashenStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.ASH_MOUNTAINS, 0x58604C, 0x12140C, 5129527, 3486247), CaveType.ASHEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.ERED_LITHUI, BiomeDataConfigsME.mordorMountainsPeaks, BiomeDataConfigsME.ashenStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.ASH_MOUNTAINS, 0x58604C, 0x12140C, 3550502, 2169880), CaveType.ASHEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.ERED_LITHUI_PEAKS, BiomeDataConfigsME.mordorMountainsPeaks, BiomeDataConfigsME.ashenStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.ASH_MOUNTAINS, 0x58604C, 0x12140C, 3550502, 2169880), CaveType.ASHEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.MORDOR_WASTES, BiomeDataConfigsME.ashenDirt, BiomeDataConfigsME.ashenStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.WASTELAND.withFog(0.15f, 0.7f).withParticles(Particles.ASHFALL_LIGHT).withSounds(Sounds.MORDOR), 5860962, 731161, 6252369, 4735297), CaveType.ASHEN));
        // MORGUL VALE
        addBiome(new BiomeData(BiomeKeyRegistryME.MORGUL_VALE, BiomeDataConfigsME.mordorGrass, BiomeDataConfigsME.ashenStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.MORGUL, 0x7CB096, 0x163428, 4545602, 4876362), CaveType.ASHEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.MORGUL_FOREST, BiomeDataConfigsME.mordorGrass, BiomeDataConfigsME.ashenStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.MORGUL.withFog(0.05f, 0.55f).withParticles(Particles.MIST), 0x7CB096, 0x163428, 4545602, 4876362), CaveType.ASHEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.MORGUL_RIVER, BiomeDataConfigsME.ashenDirt, BiomeDataConfigsME.ashenStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.MORGUL, 0x7CB096, 0x163428, 4545602, 4348994)));
        // MOUNT DOOM
        addBiome(new BiomeData(BiomeKeyRegistryME.MOUNT_DOOM, BiomeDataConfigsME.mordorMountainsPeaks, BiomeDataConfigsME.ashenStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.ASH_MOUNTAINS.withFog(0.05f, 0.5f).withParticles(Particles.ASHFALL_HEAVY).withSounds(Sounds.MOUNT_DOOM), 0x58604C, 0x12140C, 3550502, 2169880), CaveType.ASHEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.MOUNT_DOOM_PIT, BiomeDataConfigsME.mordorMountainsPeaks, BiomeDataConfigsME.ashenStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.ASH_MOUNTAINS.withFog(0.05f, 0.5f).withParticles(Particles.ASHFALL_HEAVY).withSounds(Sounds.MOUNT_DOOM), 0x58604C, 0x12140C, 3550502, 2169880), CaveType.ASHEN));
        // MOUNT GUNDABAD
        addBiome(new BiomeData(BiomeKeyRegistryME.MOUNT_GUNDABAD_BASE, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.greyMountainsLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SOFT, 0x3D8CC2, 0x0A2838, 8823414, 9022583), CaveType.MISTIES));
        addBiome(new BiomeData(BiomeKeyRegistryME.MOUNT_GUNDABAD, BiomeDataConfigsME.mountGundabad, BiomeDataConfigsME.greyMountainsLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SOFT, 0x3D8CC2, 0x0A2838, 8823414, 9022583), CaveType.MISTIES));
        addBiome(new BiomeData(BiomeKeyRegistryME.MOUNT_GUNDABAD_PEAKS, BiomeDataConfigsME.mountGundabadPeaks, BiomeDataConfigsME.greyMountainsLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SOFT.withParticles(Particles.SNOW), 0x3D8CC2, 0x0A2838, 8823414, 9022583), CaveType.MISTIES));
        // NAN CURUNIR
        addBiome(new BiomeData(BiomeKeyRegistryME.NAN_CURUNIR, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, 5076423, defaultWaterFog, 5406786, 4554563)));
        // NEN HITHOEL
        addBiome(new BiomeData(BiomeKeyRegistryME.NEN_HITHOEL, BiomeDataConfigsME.ocean, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.WATER, 0x5E88B4, 0x14283A, 0x8E9F60, 0x7E8A55)));
        addBiome(new BiomeData(BiomeKeyRegistryME.NEN_HITHOEL_RAPIDS, BiomeDataConfigsME.ocean, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.WATER, 0x5E88B4, 0x14283A, 0x8E9F60, 0x7E8A55)));
        addBiome(new BiomeData(BiomeKeyRegistryME.NEN_HITHOEL_FOREST, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.DUSKY, 4618461, defaultWaterFog, 9666387, 9731143)));
        addBiome(new BiomeData(BiomeKeyRegistryME.NEN_HITHOEL_SHORES, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.DUSKY, 4618461, defaultWaterFog, 9666387, 9731143)));
        // NINDALF
        addBiome(new BiomeData(BiomeKeyRegistryME.NINDALF, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.OVERCAST.withFog(0.05f, 0.6f), 0x5E7050, 0x1A2414, 6263143, 5869915)));
        // NORTH DOWNS
        addBiome(new BiomeData(BiomeKeyRegistryME.NORTH_DOWNS, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND, defaultWater, defaultWaterFog, 9414008, 9018483)));
        // NORTHERN WASTELANDS
        addBiome(new BiomeData(BiomeKeyRegistryME.NORTHERN_WASTELANDS, BiomeDataConfigsME.snowyPlains, BiomeDataConfigsME.frozenLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND.withParticles(Particles.SNOW_HEAVY), 0x4A6A98, 0x0A182C, 5932658, 7973008), CaveType.FOROD));
        // NURN
        addBiome(new BiomeData(BiomeKeyRegistryME.NURN, BiomeDataConfigsME.loamPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.COLD_HAZE, 5860970, 1321760, 7443043, 6982236)));
        addBiome(new BiomeData(BiomeKeyRegistryME.NURN_FOREST, BiomeDataConfigsME.loamPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.BLIGHTED, 5860970, 1321760, 6916445, 6784858)));
        addBiome(new BiomeData(BiomeKeyRegistryME.NURN_HILL, BiomeDataConfigsME.loamPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.COLD_HAZE, 5860970, 1321760, 7968366, 7310690)));
        addBiome(new BiomeData(BiomeKeyRegistryME.NURN_EDGE, BiomeDataConfigsME.loamPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.BLIGHTED, 5202783, 1321247, 6511435, 7960147)));
        addBiome(new BiomeData(BiomeKeyRegistryME.NURN_EDGE_WOODS, BiomeDataConfigsME.loamPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.BLIGHTED, 5202783, 1321247, 6513227, 7829843)));
        addBiome(new BiomeData(BiomeKeyRegistryME.NURN_SEA, BiomeDataConfigsME.ocean, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.COLD_HAZE, 5860963, 863008, 5465422, 5663573)));
        addBiome(new BiomeData(BiomeKeyRegistryME.NURN_RIVER, BiomeDataConfigsME.river, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.COLD_HAZE, 5860963, 863008, 5465422, 5663573)));
        addBiome(new BiomeData(BiomeKeyRegistryME.EASTERN_NURN, BiomeDataConfigsME.loamPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SOFT, 6720143, 1583408, 7435862, 7436627)));
        // OLD ANGMAR
        addBiome(new BiomeData(BiomeKeyRegistryME.OLD_ANGMAR, BiomeDataConfigsME.peatPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.COLD_HAZE, 0x4A6A98, 0x0A182C, 7443043, 6982236)));
        addBiome(new BiomeData(BiomeKeyRegistryME.OLD_ANGMAR_FOREST, BiomeDataConfigsME.peatPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.COLD_HAZE, 0x4A6A98, 0x0A182C, 7443043, 6982236)));
        addBiome(new BiomeData(BiomeKeyRegistryME.OLD_ANGMAR_COLD_HILL, BiomeDataConfigsME.peatPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.COLD_HAZE, 0x4A6A98, 0x0A182C, 7443043, 6982236)));
        addBiome(new BiomeData(BiomeKeyRegistryME.OLD_ANGMAR_FROZEN_HILL, BiomeDataConfigsME.peatPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.COLD_HAZE.withParticles(Particles.SNOW), 0x4A6A98, 0x0A182C, 7443043, 6982236)));
        // OLD ARTHEDAIN
        addBiome(new BiomeData(BiomeKeyRegistryME.OLD_ARTHEDAIN, BiomeDataConfigsME.siltPlains, BiomeDataConfigsME.stoneGabbroLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 0xA9C470, 0x9DB86A)));
        addBiome(new BiomeData(BiomeKeyRegistryME.OLD_ARTHEDAIN_FOREST, BiomeDataConfigsME.siltPlains, BiomeDataConfigsME.stoneGabbroLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 0x98B05E, 0x93AD62)));
        addBiome(new BiomeData(BiomeKeyRegistryME.OLD_ARTHEDAIN_MEADOW, BiomeDataConfigsME.siltPlains, BiomeDataConfigsME.stoneGabbroLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 0xA9C470, 0x9DB86A)));
        addBiome(new BiomeData(BiomeKeyRegistryME.OLD_ARTHEDAIN_FOOTHILL, BiomeDataConfigsME.siltPlains, BiomeDataConfigsME.stoneGabbroLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 0x9DB46A, 0x93AD62)));
        // OLD CARDOLAN
        addBiome(new BiomeData(BiomeKeyRegistryME.OLD_CARDOLAN, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, 4615389, 658236, 9154400, 9154400)));
        addBiome(new BiomeData(BiomeKeyRegistryME.OLD_CARDOLAN_FOREST, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, 4615389, 658236, 8298580, 8627801)));
        addBiome(new BiomeData(BiomeKeyRegistryME.OLD_CARDOLAN_HILL, BiomeDataConfigsME.stoneHills, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, 4615389, 658236, 9482090, 9154400)));
        // OLD RHUDAUR
        addBiome(new BiomeData(BiomeKeyRegistryME.OLD_RHUDAUR, BiomeDataConfigsME.loamPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SUBDUED, 4618461, defaultWaterFog, 6722387, 6198343)));
        addBiome(new BiomeData(BiomeKeyRegistryME.OLD_RHUDAUR_FOREST, BiomeDataConfigsME.loamPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SUBDUED, 4618461, defaultWaterFog, 5932359, 6131783)));
        addBiome(new BiomeData(BiomeKeyRegistryME.OLD_RHUDAUR_HILL, BiomeDataConfigsME.stoneHills, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SUBDUED, 4618461, defaultWaterFog, 7049306, 6525264)));
        // OSGILIATH
        addBiome(new BiomeData(BiomeKeyRegistryME.OSGILIATH, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 8104558, 7445848)));
        // PELENNOR FIELDS
        addBiome(new BiomeData(BiomeKeyRegistryME.PELENNOR_FIELDS, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 0x7ea150, 8169054)));
        addBiome(new BiomeData(BiomeKeyRegistryME.PELENNOR_WHEAT_FIELD, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 0x94a150, 8169054)));
        // RHUN
        addBiome(new BiomeData(BiomeKeyRegistryME.RHUN, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.LUMINOUS, 4618980, defaultWaterFog, 0xA3A85E, 8165203)));
        addBiome(new BiomeData(BiomeKeyRegistryME.RHUN_FIELD, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.LUMINOUS, 4618980, defaultWaterFog, 0xB0AD62, 8427347)));
        addBiome(new BiomeData(BiomeKeyRegistryME.RHUN_FOREST, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.LUMINOUS, 4618980, defaultWaterFog, 0x8E9C50, 7901520)));
        addBiome(new BiomeData(BiomeKeyRegistryME.RHUN_HIDDEN_BLOSSOM, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.LUMINOUS, 4618980, defaultWaterFog, 0xA5AE5E, 8427347)));
        // RHOVANION
        addBiome(new BiomeData(BiomeKeyRegistryME.EASTERN_RHOVANION, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SOFT, 0x4976D0, 591663, 0x919E52, 7052347)));
        addBiome(new BiomeData(BiomeKeyRegistryME.EASTERN_RHOVANION_FOREST, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.DUSKY, 0x4976D0, 591663, 8627523, 6721596)));
        addBiome(new BiomeData(BiomeKeyRegistryME.SOUTHEAST_RHOVANION, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.COLD_HAZE, 4814544, 460593, 0x7E9150, 6982236)));
        addBiome(new BiomeData(BiomeKeyRegistryME.SOUTHEAST_RHOVANION_FIELD, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.COLD_HAZE, 4814544, 460593, 7708747, 7839335)));
        // ROHAN
        addBiome(new BiomeData(BiomeKeyRegistryME.ROHAN, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 12569978, 9677397)));
        addBiome(new BiomeData(BiomeKeyRegistryME.ROHAN_FOREST, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 11321968, 8887375)));
        addBiome(new BiomeData(BiomeKeyRegistryME.ROHAN_FIELD, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND, defaultWater, defaultWaterFog, 11913598, 9873760)));
        // SARN GEBIR SHORES
        addBiome(new BiomeData(BiomeKeyRegistryME.SARN_GEBIR_SHORES, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.gondorLayers,
                new BiomeColorsDTO(BiomeAmbianceME.DUSKY, defaultWater, defaultWaterFog, 9666387, 9731143)));
        addBiome(new BiomeData(BiomeKeyRegistryME.SARN_GEBIR_WILDLANDS, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.DUSKY, defaultWater, defaultWaterFog, 9666387, 9731143)));
        // SHIRE
        addBiome(new BiomeData(BiomeKeyRegistryME.SHIRE, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.GENTLE, defaultWater, defaultWaterFog, 0x80C955, 0x6FA83A)));
        addBiome(new BiomeData(BiomeKeyRegistryME.SHIRE_EDGE, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.GENTLE, defaultWater, defaultWaterFog, 7978571, 0x66983A)));
        addBiome(new BiomeData(BiomeKeyRegistryME.SHIRE_HILLS, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.GENTLE, defaultWater, defaultWaterFog, 8175184, 0x699E3C)));
        addBiome(new BiomeData(BiomeKeyRegistryME.SHIRE_WOODS, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.GENTLE, defaultWater, defaultWaterFog, 6991676, 0x5F963A)));
        addBiome(new BiomeData(BiomeKeyRegistryME.SHIRE_FOREST, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.GENTLE, defaultWater, defaultWaterFog, 6662455, 0x578C34)));
        // SOUTHERN EPHEL DUATH
        addBiome(new BiomeData(BiomeKeyRegistryME.EPHEL_DUATH_BASE, BiomeDataConfigsME.mordorMountains, BiomeDataConfigsME.ashenStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.ASH_MOUNTAINS, 0x58604C, 0x12140C, 0x66603F, 0x4A4630), CaveType.ASHEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.EPHEL_DUATH, BiomeDataConfigsME.mordorMountainsPeaks, BiomeDataConfigsME.ashenStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.ASH_MOUNTAINS, 0x58604C, 0x12140C, 3550502, 2169880), CaveType.ASHEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.EPHEL_DUATH_PEAKS, BiomeDataConfigsME.mordorMountainsPeaks, BiomeDataConfigsME.ashenStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.ASH_MOUNTAINS, 0x58604C, 0x12140C, 3550502, 2169880), CaveType.ASHEN));
        // SOUTHERN FOROCHEL
        addBiome(new BiomeData(BiomeKeyRegistryME.SOUTHERN_FOROCHEL, BiomeDataConfigsME.snowyPlains, BiomeDataConfigsME.frozenLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND.withParticles(Particles.SNOW), 0x4A6A98, 0x0A182C, 7177842, 7971216), CaveType.FOROD));
        // TUNDRA
        addBiome(new BiomeData(BiomeKeyRegistryME.TUNDRA, BiomeDataConfigsME.coarseLoam, BiomeDataConfigsME.stoneGabbroLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND, 0x4A6A98, 0x0A182C, 0x8E9C6A, 0x7E8C62)));
        // THE ANGLE
        addBiome(new BiomeData(BiomeKeyRegistryME.THE_ANGLE, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, 4615389, 658236, 9878641, 8431193)));
        // THE OLD FOREST
        addBiome(new BiomeData(BiomeKeyRegistryME.THE_OLD_FOREST, BiomeDataConfigsME.loamPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.DUSKY.withFog(0.1f, 0.6f).withParticles(Particles.STUFFY_AIR), 4421513, 402733, 0x2F5226, 0x2A5024)));
        // THE WHITE DOWNS
        addBiome(new BiomeData(BiomeKeyRegistryME.THE_WHITE_DOWNS, BiomeDataConfigsME.chalkPlains, BiomeDataConfigsME.chalkLayers,
                new BiomeColorsDTO(BiomeAmbianceME.GENTLE, defaultWater, defaultWaterFog, 11983713, 7905395)));
        // THE WOLD
        addBiome(new BiomeData(BiomeKeyRegistryME.THE_WOLD, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 0xB4C98A, 12242068)));
        addBiome(new BiomeData(BiomeKeyRegistryME.THE_WOLD_WHEAT_FIELD, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, defaultWater, defaultWaterFog, 0xaab777, 0xc5d48a)));
        // TOLFALAS
        addBiome(new BiomeData(BiomeKeyRegistryME.TOLFALAS, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.CLEAR, 0x3C9EC6, 0x0A2E3C, 10927716, 9615182)));
        // TOROGWAITH
        addBiome(new BiomeData(BiomeKeyRegistryME.TOROGWAITH, BiomeDataConfigsME.mordor, BiomeDataConfigsME.ashenStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.ASH, 0x58604C, 0x12140C, 4142897, 3156775), CaveType.ASHEN));
        // TROLLSHAWS
        addBiome(new BiomeData(BiomeKeyRegistryME.TROLLSHAWS, BiomeDataConfigsME.peatPlains, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.OVERCAST.withFog(0.15f, 0.75f), 0x5E7050, 0x1A2414, 0x7D9943, 0x5B5717)));
        // UDUN
        addBiome(new BiomeData(BiomeKeyRegistryME.UDUN, BiomeDataConfigsME.mordor, BiomeDataConfigsME.ashenStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.ASH_MOUNTAINS.withFog(0.1f, 0.6f).withParticles(Particles.ASHFALL_LIGHT).withSounds(Sounds.MOUNT_DOOM), 0x58604C, 0x12140C, 3549478, 2695966), CaveType.ASHEN));
        // UMBAR
        addBiome(new BiomeData(BiomeKeyRegistryME.UMBAR, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.sandstoneTravertineLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SOUTHERN, 0x3C9EC6, 0x0A2E3C, 11059059, 9284946), CaveType.HARAD));
        addBiome(new BiomeData(BiomeKeyRegistryME.UMBAR_WOODS, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.sandstoneTravertineLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SOUTHERN, 0x3C9EC6, 0x0A2E3C, 9876841, 8955470), CaveType.HARAD));
        // WEBBED WOODS
        addBiome(new BiomeData(BiomeKeyRegistryME.WEBBED_WOODS, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.DARK_MIRKWOOD.withFog(0.1f, 0.6f).withParticles(Particles.MOTES).withSounds(Sounds.SPIDER_NESTS), 4544130, 338483, 4478786, 4017979)));
        // WITHERED HEATH
        addBiome(new BiomeData(BiomeKeyRegistryME.WITHERED_HEATH, BiomeDataConfigsME.grassPlains, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.COLD_HAZE.withParticles(Particles.DUST), 0x5A7FA6, 0x101E2E, 8881498, 10328434)));
        // WHITE MOUNTAINS
        addBiome(new BiomeData(BiomeKeyRegistryME.WHITE_MOUNTAINS_BASE, BiomeDataConfigsME.whiteMountains, BiomeDataConfigsME.whiteMountainsLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND, 0x3D8CC2, 0x0A2838, 7185769, 6857066), CaveType.WHITE_MOUNTAINS));
        addBiome(new BiomeData(BiomeKeyRegistryME.WHITE_MOUNTAINS, BiomeDataConfigsME.whiteMountains, BiomeDataConfigsME.whiteMountainsLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND, 0x3D8CC2, 0x0A2838, 7183466, 7513204), CaveType.WHITE_MOUNTAINS));
        addBiome(new BiomeData(BiomeKeyRegistryME.WHITE_MOUNTAINS_PEAKS, BiomeDataConfigsME.whitePeaks, BiomeDataConfigsME.whiteMountainsLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND.withParticles(Particles.SNOW), 0x3D8CC2, 0x0A2838, 7185769, 6857066), CaveType.WHITE_MOUNTAINS));
        // WOODLANDS
        addBiome(new BiomeData(BiomeKeyRegistryME.WOODLAND_REALM, BiomeDataConfigsME.loamPlains, BiomeDataConfigsME.limeStoneTravertineLayers,
                new BiomeColorsDTO(BiomeAmbianceME.WOODLAND_REALM, 4492967, 471355, 3960119, 3370029), CaveType.ELVEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.WOODLAND_FOOTHILLS, BiomeDataConfigsME.limeStoneHills, BiomeDataConfigsME.limeStoneTravertineLayers,
                new BiomeColorsDTO(BiomeAmbianceME.WOODLAND_REALM, 4492967, 471355, 4420926, 3567152), CaveType.ELVEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.WOODLAND_GLADE, BiomeDataConfigsME.loamPlains, BiomeDataConfigsME.limeStoneTravertineLayers,
                new BiomeColorsDTO(BiomeAmbianceME.WOODLAND_REALM, 4492967, 471355, 5408076, 4950339), CaveType.ELVEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.AUTUMN_WOODLAND, BiomeDataConfigsME.loamPlains, BiomeDataConfigsME.limeStoneTravertineLayers,
                new BiomeColorsDTO(BiomeAmbianceME.WOODLAND_AUTUMN, 4492967, 471355, 6981960, 6261059), CaveType.ELVEN));
        addBiome(new BiomeData(BiomeKeyRegistryME.WOODLAND_HILLS, BiomeDataConfigsME.limeStoneHills, BiomeDataConfigsME.limeStoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.WOODLAND_REALM, 4492967, 471355, 4748611, 4093495), CaveType.ELVEN));
    }

   private static void loadGenericPonds(){
       addBiome(new BiomeData(BiomeKeyRegistryME.POND, BiomeDataConfigsME.pond, BiomeDataConfigsME.stoneLayers,
               new BiomeColorsDTO(BiomeAmbianceME.WATER, 6388580, 2302743, 5011004, 6975545)));
       addBiome(new BiomeData(BiomeKeyRegistryME.FROZEN_POND, BiomeDataConfigsME.ocean, BiomeDataConfigsME.stoneLayers,
               new BiomeColorsDTO(BiomeAmbianceME.FROZEN, 0x4A6A98, 0x0A182C, 0x6E8070, 0x5E6E5C), CaveType.FOROD));
       addBiome(new BiomeData(BiomeKeyRegistryME.OASIS, BiomeDataConfigsME.beach, BiomeDataConfigsME.sandstoneLayers,
               new BiomeColorsDTO(BiomeAmbianceME.SOUTHERN, 0x3C9EC6, 0x0A2E3C, 7253092, 6592350), CaveType.HARAD));
       addBiome(new BiomeData(BiomeKeyRegistryME.WASTE_POND, BiomeDataConfigsME.ashenDirt, BiomeDataConfigsME.ashenStoneLayers,
               new BiomeColorsDTO(BiomeAmbianceME.OVERCAST.withoutParticles(), 5860963, 863008, 4020033, 2695710)));
       addBiome(new BiomeData(BiomeKeyRegistryME.MANGROVE_POND, BiomeDataConfigsME.pond, BiomeDataConfigsME.stoneLayers,
               new BiomeColorsDTO(BiomeAmbianceME.WATER, 5141154, 331315, 7583083, 6592339)));
   }

    private static void loadGenericRivers(){
        addBiome(new BiomeData(BiomeKeyRegistryME.MOUNTAIN_STREAM, BiomeDataConfigsME.mountainStream, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.HIGHLAND, 0x3D8CC2, 0x0A2838, 0x7FA27A, 0x6E9A6E)));
        addBiome(new BiomeData(BiomeKeyRegistryME.WOODLAND_RIVER, BiomeDataConfigsME.woodlandRiver, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.WOODLAND_REALM, 0x448EA7, 0x07313B, 0x3C6D37, 0x336C2D)));
        addBiome(new BiomeData(BiomeKeyRegistryME.MARSH_RIVER, BiomeDataConfigsME.marshRiver, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.OVERCAST.withoutParticles(), 0x5E7050, 0x1A2414, 0x5F9167, 0x59915B)));
        addBiome(new BiomeData(BiomeKeyRegistryME.SOUTHERN_RIVER, BiomeDataConfigsME.southernRiver, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.SOUTHERN, 0x3C9EC6, 0x0A2E3C, 0xAFB55A, 0xA5B74E)));
        addBiome(new BiomeData(BiomeKeyRegistryME.COLD_RIVER, BiomeDataConfigsME.coldRiver, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.COLD_HAZE, 0x4A6A98, 0x08142A, 0x6E8070, 0x5E6E5C)));
        addBiome(new BiomeData(BiomeKeyRegistryME.BLIGHTED_RIVER, BiomeDataConfigsME.blightedRiver, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.ASH, 0x58604C, 0x12140C, 0x4E4537, 0x353227)));
        addBiome(new BiomeData(BiomeKeyRegistryME.MIRKWOOD_RIVER, BiomeDataConfigsME.river, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.MIRKWOOD_MARSH.withoutParticles(), 0x5B6444, 0x14160C, 4546876, 4284215)));
        addBiome(new BiomeData(BiomeKeyRegistryME.GREAT_RIVER, BiomeDataConfigsME.river, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.WATER, 0x4A86A6, 0x0F2C36, 0x80C468, 0x69A951)));
        addBiome(new BiomeData(BiomeKeyRegistryME.RIVER, BiomeDataConfigsME.river, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.WATER, 0x3E7CC8, 0x0B2238, 7583083, 6592339)));
        addBiome(new BiomeData(BiomeKeyRegistryME.RIVER_RUNNING, BiomeDataConfigsME.river, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.WATER, 0x3E7CC8, 0x0B2238, 7583083, 6592339)));
    }

    private static void loadGenericOceans(){
       // beaches the sea's edge takes on where no shore is painted (see Coasts)
       addBiome(new BiomeData(BiomeKeyRegistryME.WESTERN_SHORES, BiomeDataConfigsME.westernShores, BiomeDataConfigsME.stoneLayers,
               new BiomeColorsDTO(BiomeAmbianceME.WATER, 0x3768AE, 0x112A52, 0x8FA77E, 0x7A9A6A)));
       addBiome(new BiomeData(BiomeKeyRegistryME.NORTHERN_SHINGLE, BiomeDataConfigsME.northernShingle, BiomeDataConfigsME.stoneLayers,
               new BiomeColorsDTO(BiomeAmbianceME.COLD_HAZE, 0x3A5888, 0x08142A, 0x7A8A78, 0x667866)));
       addBiome(new BiomeData(BiomeKeyRegistryME.OCEAN, BiomeDataConfigsME.ocean, BiomeDataConfigsME.stoneLayers,
               new BiomeColorsDTO(BiomeAmbianceME.WATER, 0x2C4E8C, 0x0C1A38, 7576434, 6588506)));
       addBiome(new BiomeData(BiomeKeyRegistryME.OCEAN_COAST, BiomeDataConfigsME.ocean, BiomeDataConfigsME.stoneLayers,
               new BiomeColorsDTO(BiomeAmbianceME.WATER, 0x3768AE, 0x112A52, 7971954, 6590810)));
       addBiome(new BiomeData(BiomeKeyRegistryME.FROZEN_OCEAN, BiomeDataConfigsME.ocean, BiomeDataConfigsME.stoneLayers,
               new BiomeColorsDTO(BiomeAmbianceME.FROZEN.withParticles(Particles.SNOW), 0x3A5888, 0x08142A, 0x6E8070, 0x5E6E5C), CaveType.FOROD));
        addBiome(new BiomeData(BiomeKeyRegistryME.LONG_LAKE_SHORES, BiomeDataConfigsME.ocean, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.WATER, 0x4A72A8, 0x0C1E33, 7576434, 6588506)));
        addBiome(new BiomeData(BiomeKeyRegistryME.LONG_LAKE, BiomeDataConfigsME.ocean, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.WATER, 0x4A72A8, 0x0C1E33, 7576434, 6588506)));
        addBiome(new BiomeData(BiomeKeyRegistryME.LAKE_EVENDIM, BiomeDataConfigsME.ocean, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.WATER, 0x3A7AB0, 0x0A2236, 9087338, 9218155)));
        addBiome(new BiomeData(BiomeKeyRegistryME.SEA_OF_RHUN, BiomeDataConfigsME.ocean, BiomeDataConfigsME.stoneLayers,
                new BiomeColorsDTO(BiomeAmbianceME.WATER, 0x5689D2, 0x0E2440, 0xA3A85E, 0x7C9753)));
   }
}
