package net.sevenstars.middleearth.features.generation.worldfeatures.tree;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBiomeTags;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registerable;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.PlacedFeature;
import net.minecraft.world.gen.feature.PlacedFeatures;
import net.minecraft.world.gen.placementmodifier.BiomePlacementModifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.registration.BlockRegistryME;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;
import net.sevenstars.middleearth.features.generation.biomes.BiomeTagsME;
import net.sevenstars.middleearth.features.generation.gen.TreeGenerationME;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.ForestFloorFeature.Config;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.ForestFloorFeature.Entry;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Forest floors by family and the understory, wired into the forest biomes at load time
 * (appended after each biome's own vegetation, so both see the big trees). Families follow ground and lore:
 * Lórien's golden podzol, the elf-woods' moss and old podzol, Mirkwood's coarse loam, roots and mud, the Ent-woods'
 * deep old podzol with peat in the hollows, the lowland broadleaf woods' podzol and loam, the south's chalk soils,
 * the uplands' peat and stony slopes, Nurn's ash.
 */
public final class ForestFloors {
    public static final RegistryKey<ConfiguredFeature<?, ?>> UNDERSTORY_CONFIGURED = RegistryKey.of(RegistryKeys.CONFIGURED_FEATURE, MiddleEarth.id("understory"));
    public static final RegistryKey<PlacedFeature> UNDERSTORY = RegistryKey.of(RegistryKeys.PLACED_FEATURE, MiddleEarth.id("understory"));

    public enum Family {
        LORIEN(new String[]{"lothlorien", "lothlorien_blossom", "lothlorien_glade", "lorien_edge"}),
        ELVEN(new String[]{"woodland_realm", "lindon_forest", "lindon_hidden_blossom", "eregion_forest"}),
        SHADOWED(new String[]{"mirkwood", "dark_mirkwood", "mirkwood_edge", "dark_mirkwood_edge", "webbed_woods", "webbed_dark_woods", "taur_nu_fuin"}),
        DOL_GULDUR(new String[]{"dol_guldur"}),
        OLD_WILD(new String[]{"fangorn", "the_old_forest", "druwaith_iaur", "trollshaws"}),
        LOWLAND(new String[]{"shire_forest", "shire_woods", "old_arthedain_forest", "old_cardolan_forest", "anduin_vales_forest", "dale_forest",
                "eastern_rhovanion_forest", "rohan_forest", "rhun_forest", "rhun_hidden_blossom", "autumn_woodland", "nen_hithoel_forest", "sarn_gebir_wildlands"}),
        SOUTHERN(new String[]{"ithilien", "ithilien_wastes", "gondor_forest", "belfalas_forest", "lossarnach_cherry_blossom", "lossarnach_valley_green",
                "lossarnach_valley_orange", "lossarnach_valley_red", "lossarnach_valley_yellow", "blackroot_forest"}),
        HIGHLAND(new String[]{"dunland", "high_moor_vale", "woodland_hills", "woodland_foothills", "mirkwood_foothills", "mirkwood_mountains_base", "tol_fuin_highlands"}),
        MORDOR(new String[]{"nurn_forest", "nurn_edge_woods"});

        final String[] biomes;
        final RegistryKey<ConfiguredFeature<?, ?>> configured;
        final RegistryKey<PlacedFeature> placed;

        Family(String[] biomes) {
            this.biomes = biomes;
            String id = "forest_floor/" + name().toLowerCase(java.util.Locale.ROOT);
            this.configured = RegistryKey.of(RegistryKeys.CONFIGURED_FEATURE, MiddleEarth.id(id));
            this.placed = RegistryKey.of(RegistryKeys.PLACED_FEATURE, MiddleEarth.id(id));
        }
    }

    private ForestFloors() {
    }

    private static Config recipe(Family family) {
        return switch (family) {
            case LORIEN -> floor(List.of(Entry.of(NatureBlockRegistryME.LORIEN_PODZOL, 5), Entry.of(NatureBlockRegistryME.FOREST_MOSS_BLOCK, 1)), 0.55f,
                    List.of(), 0f, NatureBlockRegistryME.FALLEN_MALLORN_LEAVES, 0.12f, 0.02f);
            case ELVEN -> floor(List.of(Entry.of(NatureBlockRegistryME.OLD_PODZOL, 3), Entry.of(NatureBlockRegistryME.FOREST_MOSS_BLOCK, 2), Entry.of(Blocks.PODZOL, 1)), 0.45f,
                    List.of(Entry.of(BlockRegistryME.COARSE_LOAM, 1)), 0.06f, NatureBlockRegistryME.FALLEN_LEAVES, 0.1f, 0.02f);
            case SHADOWED -> floor(List.of(Entry.of(BlockRegistryME.COARSE_LOAM, 3), Entry.of(NatureBlockRegistryME.OLD_PODZOL, 3), Entry.of(BlockRegistryME.DIRTY_ROOTS, 1),
                            Entry.of(Blocks.ROOTED_DIRT, 1), Entry.hollow(Blocks.MUD, 3)), 0.6f,
                    List.of(Entry.of(BlockRegistryME.COARSE_LOAM, 2), Entry.of(NatureBlockRegistryME.OLD_PODZOL, 1)), 0.2f, NatureBlockRegistryME.FALLEN_MIRKWOOD_LEAVES, 0.18f, 0.04f);
            case DOL_GULDUR -> floor(List.of(Entry.of(BlockRegistryME.FOUL_DIRT, 3), Entry.of(BlockRegistryME.COARSE_LOAM, 2), Entry.of(NatureBlockRegistryME.OLD_PODZOL, 1),
                            Entry.hollow(Blocks.MUD, 2)), 0.6f,
                    List.of(Entry.of(BlockRegistryME.FOUL_DIRT, 2), Entry.of(BlockRegistryME.COARSE_LOAM, 1)), 0.3f, NatureBlockRegistryME.FALLEN_MIRKWOOD_LEAVES, 0.1f, 0.02f);
            case OLD_WILD -> floor(List.of(Entry.of(NatureBlockRegistryME.OLD_PODZOL, 4), Entry.of(NatureBlockRegistryME.FOREST_MOSS_BLOCK, 2), Entry.of(BlockRegistryME.DIRTY_ROOTS, 1),
                            Entry.of(Blocks.ROOTED_DIRT, 1), Entry.steep(BlockRegistryME.COBBLY_DIRT, 2), Entry.hollow(BlockRegistryME.PEAT, 2)), 0.55f,
                    List.of(Entry.of(BlockRegistryME.COARSE_LOAM, 1), Entry.steep(BlockRegistryME.COBBLY_DIRT, 1)), 0.1f, NatureBlockRegistryME.FALLEN_LEAVES, 0.14f, 0.03f);
            case LOWLAND -> floor(List.of(Entry.of(Blocks.PODZOL, 2), Entry.of(BlockRegistryME.COARSE_LOAM, 2), Entry.of(Blocks.ROOTED_DIRT, 1),
                            Entry.of(NatureBlockRegistryME.FOREST_MOSS_BLOCK, 1)), 0.4f,
                    List.of(Entry.of(BlockRegistryME.COARSE_LOAM, 1)), 0.05f, NatureBlockRegistryME.FALLEN_LEAVES, 0.1f, 0.02f);
            case SOUTHERN -> floor(List.of(Entry.of(BlockRegistryME.COARSE_CHALKSOIL, 2), Entry.of(Blocks.PODZOL, 1), Entry.of(BlockRegistryME.COARSE_LOAM, 1),
                            Entry.steep(BlockRegistryME.DRY_DIRT, 2), Entry.hollow(BlockRegistryME.SILT, 1)), 0.35f,
                    List.of(Entry.of(BlockRegistryME.COARSE_CHALKSOIL, 1), Entry.steep(BlockRegistryME.DRY_DIRT, 2)), 0.1f, NatureBlockRegistryME.FALLEN_LEAVES, 0.08f, 0.01f);
            case HIGHLAND -> floor(List.of(Entry.of(NatureBlockRegistryME.OLD_PODZOL, 2), Entry.of(Blocks.PODZOL, 2), Entry.of(BlockRegistryME.COARSE_PEAT, 1),
                            Entry.steep(BlockRegistryME.COBBLY_DIRT, 2), Entry.hollow(BlockRegistryME.PEAT, 2)), 0.45f,
                    List.of(Entry.of(BlockRegistryME.COARSE_PEAT, 1), Entry.steep(BlockRegistryME.COBBLY_DIRT, 2)), 0.12f, NatureBlockRegistryME.FALLEN_LEAVES, 0.08f, 0.01f);
            case MORDOR -> {
                List<Entry> ash = List.of(Entry.of(BlockRegistryME.ASHEN_DIRT, 2), Entry.of(BlockRegistryME.DRY_DIRT, 2), Entry.steep(BlockRegistryME.COBBLY_ASHEN_DIRT, 2));
                yield new Config(ash, 0.5f, ash, 0.3f, Optional.empty(), 0f, 0f);
            }
        };
    }

    private static Config floor(List<Entry> shade, float shadeCover, List<Entry> open, float openCover, Block litter, float shadeLitter, float openLitter) {
        return new Config(shade, shadeCover, open, openCover, Optional.of(litter.getDefaultState()), shadeLitter, openLitter);
    }

    public static void bootstrapConfigured(Registerable<ConfiguredFeature<?, ?>> context) {
        context.register(UNDERSTORY_CONFIGURED, new ConfiguredFeature<>(TreeGenerationME.UNDERSTORY, DefaultFeatureConfig.INSTANCE));
        for (Family family : Family.values()) {
            context.register(family.configured, new ConfiguredFeature<>(TreeGenerationME.FOREST_FLOOR, recipe(family)));
        }
    }

    // once per chunk, at the chunk corner's surface; the features walk the chunk themselves
    public static void bootstrapPlaced(Registerable<PlacedFeature> context) {
        var configured = context.getRegistryLookup(RegistryKeys.CONFIGURED_FEATURE);
        context.register(UNDERSTORY, new PlacedFeature(configured.getOrThrow(UNDERSTORY_CONFIGURED),
                List.of(PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of())));
        for (Family family : Family.values()) {
            context.register(family.placed, new PlacedFeature(configured.getOrThrow(family.configured),
                    List.of(PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP, BiomePlacementModifier.of())));
        }
    }

    // understory first, then the floor, at the end of every forest's vegetation (the same order everywhere)
    @SuppressWarnings("unchecked")
    public static void addToBiomes() {
        BiomeModifications.addFeature(BiomeSelectors.tag(BiomeTagsME.ANCIENT_FORESTS).or(BiomeSelectors.tag(BiomeTagsME.YOUNG_TREES))
                        .or(BiomeSelectors.tag(ConventionalBiomeTags.IS_FOREST)).or(BiomeSelectors.tag(ConventionalBiomeTags.IS_TAIGA)),
                GenerationStep.Feature.VEGETAL_DECORATION, UNDERSTORY);
        for (Family family : Family.values()) {
            RegistryKey<Biome>[] keys = Arrays.stream(family.biomes).map(b -> RegistryKey.of(RegistryKeys.BIOME, MiddleEarth.id(b))).toArray(RegistryKey[]::new);
            BiomeModifications.addFeature(BiomeSelectors.includeByKey(keys), GenerationStep.Feature.VEGETAL_DECORATION, family.placed);
        }
    }
}
