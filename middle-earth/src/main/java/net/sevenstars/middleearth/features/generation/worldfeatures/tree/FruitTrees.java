package net.sevenstars.middleearth.features.generation.worldfeatures.tree;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registerable;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.PlacedFeature;
import net.minecraft.world.gen.feature.PlacedFeatures;
import net.minecraft.world.gen.feature.RandomFeatureConfig;
import net.minecraft.world.gen.feature.RandomFeatureEntry;
import net.minecraft.world.gen.feature.RandomPatchFeatureConfig;
import net.minecraft.world.gen.feature.VegetationPlacedFeatures;
import net.minecraft.world.gen.placementmodifier.BiomePlacementModifier;
import net.minecraft.world.gen.placementmodifier.PlacementModifier;
import net.minecraft.world.gen.placementmodifier.RarityFilterPlacementModifier;
import net.minecraft.world.gen.placementmodifier.SquarePlacementModifier;
import net.minecraft.world.gen.trunk.TrunkPlacer;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;
import net.sevenstars.middleearth.features.building.WoodBlockSetRegistryME;
import net.minecraft.block.Blocks;
import net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.trunks.BroadleafTrunkPlacer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static net.sevenstars.middleearth.features.generation.worldfeatures.tree.TreeConfiguredFeatureRegistryME.*;

/**
 * Fruit and orchard trees (olive, apple, pear, plum, sweet cherry, almond, fig, lemon, pomegranate, apricot, walnut,
 * mulberry, bay laurel, cocoa) and the poplars. Each shape follows its real species (heights in metres, see Growth); fruit trees carry a
 * share of blossom and ripe leaves (FruitLeavesBlock). Orchard kinds grow in loose groves, the rest as single trees;
 * where each grows is the table in {@link #add}.
 */
public final class FruitTrees {
    private FruitTrees() {}

    // trunk placer arguments: base, rand, growth(twig, max radius, young m, old m), trunk ratio, lean, kink, crown radius,
    // crown height, attractors, droop, low branch chance, split chance, column
    private record Kind(String name, Supplier<Block> log, Supplier<Block> plain, Supplier<Block> sapling, Supplier<Block> blossom, Supplier<Block> fruit,
                        Supplier<TrunkPlacer> trunk, boolean slender) {}

    private static final List<Kind> KINDS = List.of(
        // short, thick, twisted and often split trunk under a wide, low, flat-topped silvery crown
        new Kind("olive", () -> WoodBlockSetRegistryME.OLIVE_SET.logBlocks.log(), () -> WoodBlockSetRegistryME.OLIVE_SET.leaves, () -> NatureBlockRegistryME.OLIVE_SAPLING, () -> NatureBlockRegistryME.OLIVE_BLOSSOM_LEAVES, () -> NatureBlockRegistryME.OLIVE_FRUIT_LEAVES,
            () -> new BroadleafTrunkPlacer(4, 1, 0, growth(0.25f, 1.2f, 2.5f, 7f), 0.3f, 0.35f, 0.6f, 4.5f, 3.5f, 80, 0.15f, 0.5f, 0.55f, 0f), false),
        // ancient olive: a massive, hollowed, split bole with a broad crown, as Ithilien's old groves
        new Kind("ancient_olive", () -> WoodBlockSetRegistryME.OLIVE_SET.logBlocks.log(), () -> WoodBlockSetRegistryME.OLIVE_SET.leaves, () -> NatureBlockRegistryME.OLIVE_SAPLING, () -> NatureBlockRegistryME.OLIVE_BLOSSOM_LEAVES, () -> NatureBlockRegistryME.OLIVE_FRUIT_LEAVES,
            () -> new BroadleafTrunkPlacer(5, 2, 0, growth(0.3f, 1.9f, 6f, 10f), 0.3f, 0.4f, 0.75f, 6.5f, 4.5f, 120, 0.15f, 0.5f, 0.85f, 0f), false),
        // orchard apple: a short trunk and a low, round crown wider than it is tall
        new Kind("apple", () -> WoodBlockSetRegistryME.APPLE_SET.logBlocks.log(), () -> WoodBlockSetRegistryME.APPLE_SET.leaves, () -> NatureBlockRegistryME.APPLE_SAPLING, () -> NatureBlockRegistryME.APPLE_BLOSSOM_LEAVES, () -> NatureBlockRegistryME.APPLE_FRUIT_LEAVES,
            () -> new BroadleafTrunkPlacer(4, 1, 0, growth(0.22f, 0.9f, 2.5f, 6f), 0.25f, 0.15f, 0.35f, 4.5f, 4f, 80, 0.3f, 0.6f, 0.35f, 0f), false),
        // wild apple of Rhûn's foothills (Malus sieversii): taller, more trunk, a rounded crown
        new Kind("wild_apple", () -> WoodBlockSetRegistryME.APPLE_SET.logBlocks.log(), () -> WoodBlockSetRegistryME.APPLE_SET.leaves, () -> NatureBlockRegistryME.APPLE_SAPLING, () -> NatureBlockRegistryME.APPLE_BLOSSOM_LEAVES, () -> NatureBlockRegistryME.APPLE_FRUIT_LEAVES,
            () -> new BroadleafTrunkPlacer(5, 2, 0, growth(0.22f, 1.0f, 3.5f, 10f), 0.35f, 0.12f, 0.3f, 4.5f, 5f, 90, 0.2f, 0.45f, 0.25f, 0f), false),
        // pear: taller and upright, a narrow pointed crown on a straight leader
        new Kind("pear", () -> WoodBlockSetRegistryME.PEAR_SET.logBlocks.log(), () -> WoodBlockSetRegistryME.PEAR_SET.leaves, () -> NatureBlockRegistryME.PEAR_SAPLING, () -> NatureBlockRegistryME.PEAR_BLOSSOM_LEAVES, () -> NatureBlockRegistryME.PEAR_FRUIT_LEAVES,
            () -> new BroadleafTrunkPlacer(7, 2, 0, growth(0.2f, 1.0f, 4f, 12f), 0.3f, 0.08f, 0.15f, 3.2f, 7f, 80, 0.1f, 0.4f, 0.15f, 0.3f), false),
        // plum: small, twiggy and spreading
        new Kind("plum", () -> WoodBlockSetRegistryME.PLUM_SET.logBlocks.log(), () -> WoodBlockSetRegistryME.PLUM_SET.leaves, () -> NatureBlockRegistryME.PLUM_SAPLING, () -> NatureBlockRegistryME.PLUM_BLOSSOM_LEAVES, () -> NatureBlockRegistryME.PLUM_FRUIT_LEAVES,
            () -> new BroadleafTrunkPlacer(4, 1, 0, growth(0.2f, 0.7f, 2.5f, 6f), 0.3f, 0.15f, 0.4f, 3.5f, 4f, 70, 0.25f, 0.5f, 0.4f, 0f), false),
        // orchard cherry, on the game's own cherry wood and blossom: a strong central leader with layered tiers, an oval crown
        new Kind("orchard_cherry", () -> Blocks.CHERRY_LOG, () -> NatureBlockRegistryME.CHERRY_LEAVES, () -> Blocks.CHERRY_SAPLING, () -> NatureBlockRegistryME.CHERRY_BLOSSOM_LEAVES, () -> NatureBlockRegistryME.CHERRY_FRUIT_LEAVES,
            () -> new BroadleafTrunkPlacer(8, 2, 0, growth(0.22f, 1.1f, 4f, 14f), 0.4f, 0.08f, 0.15f, 4f, 7f, 90, 0.2f, 0.35f, 0.1f, 0.25f), false),
        // almond: small, sparse and upright, twisted limbs
        new Kind("almond", () -> WoodBlockSetRegistryME.ALMOND_SET.logBlocks.log(), () -> WoodBlockSetRegistryME.ALMOND_SET.leaves, () -> NatureBlockRegistryME.ALMOND_SAPLING, () -> NatureBlockRegistryME.ALMOND_BLOSSOM_LEAVES, () -> NatureBlockRegistryME.ALMOND_FRUIT_LEAVES,
            () -> new BroadleafTrunkPlacer(4, 2, 0, growth(0.2f, 0.8f, 3f, 7f), 0.3f, 0.2f, 0.45f, 3.5f, 4.5f, 55, 0.1f, 0.4f, 0.4f, 0f), false),
        // fig: low, many-stemmed, sprawling wider than tall
        new Kind("fig", () -> WoodBlockSetRegistryME.FIG_SET.logBlocks.log(), () -> WoodBlockSetRegistryME.FIG_SET.leaves, () -> NatureBlockRegistryME.FIG_SAPLING, () -> NatureBlockRegistryME.FIG_BLOSSOM_LEAVES, () -> NatureBlockRegistryME.FIG_FRUIT_LEAVES,
            () -> new BroadleafTrunkPlacer(3, 1, 0, growth(0.25f, 0.9f, 2.5f, 6f), 0.2f, 0.35f, 0.4f, 5f, 3.5f, 90, 0.25f, 0.7f, 0.8f, 0f), false),
        // lemon: a small, dense, rounded evergreen
        new Kind("lemon", () -> WoodBlockSetRegistryME.LEMON_SET.logBlocks.log(), () -> WoodBlockSetRegistryME.LEMON_SET.leaves, () -> NatureBlockRegistryME.LEMON_SAPLING, () -> NatureBlockRegistryME.LEMON_BLOSSOM_LEAVES, () -> NatureBlockRegistryME.LEMON_FRUIT_LEAVES,
            () -> new BroadleafTrunkPlacer(3, 1, 0, growth(0.2f, 0.7f, 2f, 5f), 0.25f, 0.1f, 0.3f, 3f, 3.5f, 90, 0.1f, 0.6f, 0.4f, 0f), false),
        // pomegranate: a dense, shrubby, many-stemmed small tree
        new Kind("pomegranate", () -> WoodBlockSetRegistryME.POMEGRANATE_SET.logBlocks.log(), () -> WoodBlockSetRegistryME.POMEGRANATE_SET.leaves, () -> NatureBlockRegistryME.POMEGRANATE_SAPLING, () -> NatureBlockRegistryME.POMEGRANATE_BLOSSOM_LEAVES, () -> NatureBlockRegistryME.POMEGRANATE_FRUIT_LEAVES,
            () -> new BroadleafTrunkPlacer(2, 1, 0, growth(0.2f, 0.6f, 1.8f, 4.5f), 0.15f, 0.3f, 0.5f, 2.8f, 3.5f, 70, 0.2f, 0.8f, 0.9f, 0f), false),
        // apricot: a spreading, rounded crown on a short trunk
        new Kind("apricot", () -> WoodBlockSetRegistryME.APRICOT_SET.logBlocks.log(), () -> WoodBlockSetRegistryME.APRICOT_SET.leaves, () -> NatureBlockRegistryME.APRICOT_SAPLING, () -> NatureBlockRegistryME.APRICOT_BLOSSOM_LEAVES, () -> NatureBlockRegistryME.APRICOT_FRUIT_LEAVES,
            () -> new BroadleafTrunkPlacer(5, 2, 0, growth(0.22f, 1.0f, 3f, 9f), 0.3f, 0.15f, 0.35f, 4.5f, 5f, 90, 0.25f, 0.5f, 0.35f, 0f), false),
        // walnut: a big, broad tree on a massive trunk, a few heavy spreading limbs
        new Kind("walnut", () -> WoodBlockSetRegistryME.WALNUT_SET.logBlocks.log(), () -> WoodBlockSetRegistryME.WALNUT_SET.leaves, () -> NatureBlockRegistryME.WALNUT_SAPLING, () -> NatureBlockRegistryME.WALNUT_BLOSSOM_LEAVES, () -> NatureBlockRegistryME.WALNUT_FRUIT_LEAVES,
            () -> new BroadleafTrunkPlacer(10, 3, 0, growth(0.24f, 1.6f, 5f, 25f), 0.35f, 0.12f, 0.3f, 7f, 7f, 130, 0.25f, 0.45f, 0.35f, 0f), false),
        // mulberry: a broad rounded crown on a short, often leaning trunk
        new Kind("mulberry", () -> WoodBlockSetRegistryME.MULBERRY_SET.logBlocks.log(), () -> WoodBlockSetRegistryME.MULBERRY_SET.leaves, () -> NatureBlockRegistryME.MULBERRY_SAPLING, () -> NatureBlockRegistryME.MULBERRY_BLOSSOM_LEAVES, () -> NatureBlockRegistryME.MULBERRY_FRUIT_LEAVES,
            () -> new BroadleafTrunkPlacer(5, 2, 0, growth(0.22f, 1.1f, 3.5f, 12f), 0.3f, 0.2f, 0.4f, 5f, 5f, 100, 0.35f, 0.55f, 0.4f, 0f), false),
        // bay laurel: a dense, dark evergreen, often several stems, an upright oval crown; on holly wood, with its own leaves
        new Kind("bay_laurel", () -> WoodBlockSetRegistryME.HOLLY_SET.logBlocks.log(), () -> NatureBlockRegistryME.BAY_LAUREL_LEAVES, () -> NatureBlockRegistryME.BAY_LAUREL_SAPLING, () -> NatureBlockRegistryME.BAY_LAUREL_LEAVES, () -> NatureBlockRegistryME.BAY_LAUREL_FRESH_LEAVES,
            () -> new BroadleafTrunkPlacer(4, 2, 0, growth(0.2f, 0.8f, 2.5f, 7f), 0.25f, 0.08f, 0.25f, 2.8f, 5f, 100, 0.1f, 0.6f, 0.5f, 0.2f), false),
        // cocoa: a small understory tree with a clear trunk the pods hang from, on the game's own jungle wood and leaves
        new Kind("cocoa", () -> Blocks.JUNGLE_LOG, () -> Blocks.JUNGLE_LEAVES, () -> Blocks.JUNGLE_SAPLING, null, null,
            () -> new BroadleafTrunkPlacer(5, 1, 0, growth(0.2f, 0.8f, 3f, 7f), 0.35f, 0.1f, 0.25f, 3.5f, 4f, 80, 0.15f, 0.45f, 0.2f, 0f), false),
        // Lombardy poplar: a tall, narrow column, every branch swept upward
        new Kind("poplar", () -> WoodBlockSetRegistryME.POPLAR_SET.logBlocks.log(), () -> WoodBlockSetRegistryME.POPLAR_SET.leaves, () -> NatureBlockRegistryME.POPLAR_SAPLING, null, null,
            () -> new BroadleafTrunkPlacer(16, 4, 0, growth(0.2f, 1.2f, 6f, 28f), 0.15f, 0.04f, 0.08f, 2.2f, 14f, 110, 0f, 0.9f, 0.05f, 1f), true),
        // black poplar: broad, leaning and heavy-limbed
        new Kind("black_poplar", () -> WoodBlockSetRegistryME.POPLAR_SET.logBlocks.log(), () -> WoodBlockSetRegistryME.POPLAR_SET.leaves, () -> NatureBlockRegistryME.POPLAR_SAPLING, null, null,
            () -> new BroadleafTrunkPlacer(12, 3, 0, growth(0.24f, 1.7f, 6f, 27f), 0.4f, 0.35f, 0.5f, 7f, 8f, 140, 0.35f, 0.4f, 0.4f, 0f), false)
    );

    private static final Map<String, RegistryKey<ConfiguredFeature<?, ?>>> TREES = new LinkedHashMap<>();
    private static final Map<String, RegistryKey<ConfiguredFeature<?, ?>>> GROVES = new LinkedHashMap<>();
    private static final Map<String, RegistryKey<PlacedFeature>> SINGLE = new LinkedHashMap<>();
    private static final Map<String, RegistryKey<PlacedFeature>> GROVE = new LinkedHashMap<>();
    // olives in the wild: about one in fifteen an ancient one
    public static final RegistryKey<ConfiguredFeature<?, ?>> WILD_OLIVE = RegistryKey.of(RegistryKeys.CONFIGURED_FEATURE, MiddleEarth.id("wild_olive_tree"));

    static {
        for (Kind k : KINDS) {
            TREES.put(k.name, RegistryKey.of(RegistryKeys.CONFIGURED_FEATURE, MiddleEarth.id(k.name + "_tree")));
            GROVES.put(k.name, RegistryKey.of(RegistryKeys.CONFIGURED_FEATURE, MiddleEarth.id(k.name + "_grove")));
            SINGLE.put(k.name, RegistryKey.of(RegistryKeys.PLACED_FEATURE, MiddleEarth.id(k.name + "_tree")));
            GROVE.put(k.name, RegistryKey.of(RegistryKeys.PLACED_FEATURE, MiddleEarth.id(k.name + "_grove")));
        }
    }

    public static RegistryKey<ConfiguredFeature<?, ?>> tree(String name) {
        return TREES.get(name);
    }

    // the coldest mean air (°C, Climate.mean at the spot and height) each tree still grows in, after its real hardiness on
    // our scale (the Shire is about 10 at sea level, Minas Tirith 15, and 1 is lost per 20 blocks up)
    private static final Map<String, Float> HARDINESS = Map.ofEntries(
        Map.entry("cocoa", 17f), Map.entry("lemon", 14f), Map.entry("olive", 12f), Map.entry("fig", 12f), Map.entry("pomegranate", 12f), Map.entry("almond", 11f), Map.entry("bay_laurel", 11f),
        Map.entry("apricot", 7f), Map.entry("mulberry", 7f), Map.entry("walnut", 6f), Map.entry("apple", 5f), Map.entry("pear", 5f),
        Map.entry("plum", 5f), Map.entry("orchard_cherry", 5f), Map.entry("poplar", 5f), Map.entry("wild_apple", 3f), Map.entry("black_poplar", 3f));

    private static HardinessPlacementModifier hardy(String kind) {
        return new HardinessPlacementModifier(HARDINESS.getOrDefault(kind, 5f));
    }

    public static void bootstrapConfigured(Registerable<ConfiguredFeature<?, ?>> context) {
        var lookup = context.getRegistryLookup(RegistryKeys.CONFIGURED_FEATURE);
        for (Kind k : KINDS) {
            Block plain = k.plain.get();
            List<BlockState> crown = k.fruit == null ? leaves(plain)
                : leaves(plain, plain, plain, plain, plain, k.blossom.get(), k.fruit.get());
            var config = procedural(k.log.get(), k.trunk.get(), plain, k.slender ? slenderPads(crown) : broadleafPads(crown));
            if (k.name.equals("cocoa")) config.decorators(List.of(new net.minecraft.world.gen.treedecorator.CocoaTreeDecorator(0.6f)));
            context.register(TREES.get(k.name), new ConfiguredFeature<>(Feature.TREE, config.build()));
        }
        context.register(WILD_OLIVE, new ConfiguredFeature<>(Feature.RANDOM_SELECTOR, new RandomFeatureConfig(
            List.of(new RandomFeatureEntry(PlacedFeatures.createEntry(lookup.getOrThrow(TREES.get("ancient_olive"))), 0.067f)),
            PlacedFeatures.createEntry(lookup.getOrThrow(TREES.get("olive"))))));
        for (Kind k : KINDS) {
            RegistryEntry<ConfiguredFeature<?, ?>> tree = k.name.equals("olive") ? lookup.getOrThrow(WILD_OLIVE) : lookup.getOrThrow(TREES.get(k.name));
            // a loose orchard-like group: a handful of tries over 13x13, each on the ground and only where a sapling could grow
            context.register(GROVES.get(k.name), new ConfiguredFeature<>(Feature.RANDOM_PATCH, new RandomPatchFeatureConfig(7, 6, 0,
                PlacedFeatures.createEntry(tree, PlacedFeatures.OCEAN_FLOOR_HEIGHTMAP, PlacedFeatures.wouldSurvive(k.sapling.get()), hardy(k.name)))));
        }
    }

    public static void bootstrapPlaced(Registerable<PlacedFeature> context) {
        var lookup = context.getRegistryLookup(RegistryKeys.CONFIGURED_FEATURE);
        for (Kind k : KINDS) {
            RegistryEntry<ConfiguredFeature<?, ?>> tree = k.name.equals("olive") ? lookup.getOrThrow(WILD_OLIVE) : lookup.getOrThrow(TREES.get(k.name));
            List<PlacementModifier> single = new ArrayList<>(VegetationPlacedFeatures.treeModifiersWithWouldSurvive(
                PlacedFeatures.createCountExtraModifier(0, 0.04f, 1), k.sapling.get()));
            single.add(hardy(k.name));
            context.register(SINGLE.get(k.name), new PlacedFeature(tree, List.copyOf(single)));
            context.register(GROVE.get(k.name), new PlacedFeature(lookup.getOrThrow(GROVES.get(k.name)), List.of(
                RarityFilterPlacementModifier.of(32), SquarePlacementModifier.of(), PlacedFeatures.OCEAN_FLOOR_HEIGHTMAP, BiomePlacementModifier.of(), hardy(k.name))));
        }
    }

    private record Spot(String kind, boolean grove) {}

    private static Spot g(String kind) { return new Spot(kind, true); }
    private static Spot s(String kind) { return new Spot(kind, false); }

    // where each tree grows: groves for orchard country, singles elsewhere
    private static final Map<RegistryKey<Biome>, List<Spot>> WHERE = new LinkedHashMap<>();

    private static void put(List<RegistryKey<Biome>> biomes, Spot... spots) {
        for (RegistryKey<Biome> b : biomes) WHERE.computeIfAbsent(b, x -> new ArrayList<>()).addAll(List.of(spots));
    }

    // checked against the books where they name a tree (olive in Ithilien, apples in the Shire and Bree) and otherwise
    // the real region each land is modelled on; orchards (groves) only in open farm country, never in its woods
    static {
        put(List.of(BiomeKeyRegistryME.SHIRE, BiomeKeyRegistryME.SHIRE_EDGE, BiomeKeyRegistryME.SHIRE_HILLS),
            g("apple"), s("pear"), s("plum"), s("orchard_cherry"), s("black_poplar"));
        put(List.of(BiomeKeyRegistryME.SHIRE_WOODS, BiomeKeyRegistryME.SHIRE_FOREST),
            s("apple"), s("pear"), s("plum"), s("orchard_cherry"), s("black_poplar"));
        put(List.of(BiomeKeyRegistryME.OLD_ARTHEDAIN, BiomeKeyRegistryME.OLD_ARTHEDAIN_MEADOW, BiomeKeyRegistryME.OLD_ARTHEDAIN_FOOTHILL),
            g("apple"), s("plum"), s("black_poplar"));
        put(List.of(BiomeKeyRegistryME.OLD_ARTHEDAIN_FOREST), s("apple"), s("plum"), s("black_poplar"));
        put(List.of(BiomeKeyRegistryME.DALE, BiomeKeyRegistryME.DALE_MEADOW, BiomeKeyRegistryME.DALE_RIVERSIDE),
            g("apple"), s("pear"), s("plum"), s("black_poplar"));
        put(List.of(BiomeKeyRegistryME.DALE_FOREST), s("apple"), s("pear"), s("plum"), s("black_poplar"));
        put(List.of(BiomeKeyRegistryME.LOSSARNACH, BiomeKeyRegistryME.LOSSARNACH_VALLEY, BiomeKeyRegistryME.LOSSARNACH_VALLEY_GREEN, BiomeKeyRegistryME.LOSSARNACH_VALLEY_YELLOW,
                BiomeKeyRegistryME.LOSSARNACH_VALLEY_ORANGE, BiomeKeyRegistryME.LOSSARNACH_VALLEY_RED, BiomeKeyRegistryME.LOSSARNACH_CHERRY_BLOSSOM),
            g("apple"), s("plum"), s("olive"));
        put(List.of(BiomeKeyRegistryME.LINDON, BiomeKeyRegistryME.LINDON_FOREST, BiomeKeyRegistryME.LINDON_MEADOW, BiomeKeyRegistryME.LINDON_HIDDEN_BLOSSOM),
            s("orchard_cherry"));
        put(List.of(BiomeKeyRegistryME.ITHILIEN, BiomeKeyRegistryME.ITHILIEN_GLADE, BiomeKeyRegistryME.GONDOR_HILL), g("olive"));
        put(List.of(BiomeKeyRegistryME.LEBENNIN, BiomeKeyRegistryME.LEBENNIN_HILLS), g("olive"), s("almond"), s("fig"), s("lemon"), s("bay_laurel"));
        put(List.of(BiomeKeyRegistryME.BELFALAS, BiomeKeyRegistryME.BELFALAS_HILLS), g("olive"), s("fig"), g("lemon"), s("bay_laurel"));
        put(List.of(BiomeKeyRegistryME.BELFALAS_FOREST), s("olive"), s("fig"), s("lemon"), s("bay_laurel"));
        put(List.of(BiomeKeyRegistryME.HARONDOR), s("almond"), s("fig"), s("pomegranate"), s("bay_laurel"));
        put(List.of(BiomeKeyRegistryME.UMBAR, BiomeKeyRegistryME.UMBAR_WOODS), s("olive"), s("fig"), s("lemon"), s("pomegranate"), s("bay_laurel"));
        put(List.of(BiomeKeyRegistryME.HARAD, BiomeKeyRegistryME.HARAD_WOODS), s("fig"), s("pomegranate"));
        put(List.of(BiomeKeyRegistryME.DORWINION, BiomeKeyRegistryME.DORWINION_HILLS, BiomeKeyRegistryME.DORWINION_LAVENDER_FIELD),
            g("apricot"), s("walnut"), s("poplar"));
        put(List.of(BiomeKeyRegistryME.RHUN, BiomeKeyRegistryME.RHUN_FIELD, BiomeKeyRegistryME.RHUN_FOREST),
            s("wild_apple"), s("apricot"), s("mulberry"), s("walnut"), s("poplar"));
        put(List.of(BiomeKeyRegistryME.UMBAR_WOODS, BiomeKeyRegistryME.HARAD_WOODS), s("cocoa"));
        put(List.of(BiomeKeyRegistryME.EASTERN_RHOVANION, BiomeKeyRegistryME.EASTERN_RHOVANION_FOREST, BiomeKeyRegistryME.EAST_BIGHT), s("black_poplar"));
        put(List.of(BiomeKeyRegistryME.SOUTHEAST_RHOVANION, BiomeKeyRegistryME.SOUTHEAST_RHOVANION_FIELD), s("walnut"), s("mulberry"), s("black_poplar"));
        put(List.of(BiomeKeyRegistryME.ANDUIN_VALES, BiomeKeyRegistryME.ANDUIN_VALES_FOREST), s("black_poplar"));
        put(List.of(BiomeKeyRegistryME.ANORIEN, BiomeKeyRegistryME.ANORIEN_FOOTHILLS), s("black_poplar"));
    }

    // called once per biome as it is registered (BiomesME.registerBiome), before its vegetation is sorted in
    public static void add(RegistryKey<Biome> biome, List<RegistryKey<PlacedFeature>> vegetation) {
        List<Spot> spots = WHERE.get(biome);
        if (spots == null) return;
        for (Spot spot : spots) {
            RegistryKey<PlacedFeature> key = (spot.grove ? GROVE : SINGLE).get(spot.kind);
            if (!vegetation.contains(key)) vegetation.add(key);
        }
    }
}
