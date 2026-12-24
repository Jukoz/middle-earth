package net.sevenstars.middleearth.features.drinks;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.GenerationStep;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.registration.DecorativeBlockRegistryME;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;
import net.sevenstars.middleearth.block.special.plants.PickableWildCropBlock;
import net.sevenstars.middleearth.block.special.plants.WildHarvest;
import net.sevenstars.middleearth.common.feature.Feature;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

import java.util.Arrays;

/**
 * What the drinks are made from: millet and cardamom (each sown from the grain or pods it gives), the elder bush with its
 * flowers and berries, and the butter churn with the cream, butter and buttermilk it makes from milk.
 */
public class DrinkIngredients implements Feature {
    private static final ItemRegistrar FOOD = ItemRegistrar.forGroup(ItemGroupsME.FOOD_CONTENTS);
    private static final ItemRegistrar RESOURCES = ItemRegistrar.forGroup(ItemGroupsME.RESOURCES_CONTENTS);

    public static final Block MILLET_CROP = NatureBlockRegistryME.registerBlock("millet_crop", s -> new GrainCropBlock(s, () -> DrinkIngredients.MILLET),
        AbstractBlock.Settings.copy(Blocks.BEETROOTS), false);
    public static final Block CARDAMOM_CROP = NatureBlockRegistryME.registerBlock("cardamom_crop", s -> new GrainCropBlock(s, () -> DrinkIngredients.CARDAMOM_PODS),
        AbstractBlock.Settings.copy(Blocks.BEETROOTS), false);
    public static final Block WILD_MILLET = NatureBlockRegistryME.registerBlock("wild_millet",
        s -> new PickableWildCropBlock(s, WildHarvest.snip(() -> DrinkIngredients.MILLET, 2)),
        AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).sounds(BlockSoundGroup.CROP), true);
    public static final Block WILD_CARDAMOM = NatureBlockRegistryME.registerBlock("wild_cardamom",
        s -> new PickableWildCropBlock(s, WildHarvest.fruit(() -> DrinkIngredients.CARDAMOM_PODS, 2)),
        AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).sounds(BlockSoundGroup.CROP), true);
    // planted from its berries, like the other bushes
    public static final Block ELDER_BUSH = NatureBlockRegistryME.registerBlock("elder_bush",
        s -> new ElderBushBlock(s, () -> DrinkIngredients.ELDERFLOWERS, () -> DrinkIngredients.ELDERBERRIES),
        AbstractBlock.Settings.copy(Blocks.SWEET_BERRY_BUSH).ticksRandomly().noCollision().breakInstantly().sounds(BlockSoundGroup.SWEET_BERRY_BUSH), false);
    public static final Block BUTTER_CHURN = DecorativeBlockRegistryME.registerBlockWithItem("butter_churn", ButterChurnBlock::new,
        AbstractBlock.Settings.copy(Blocks.BARREL).nonOpaque().strength(1.5F));

    public static final Item MILLET = RESOURCES.register("millet", s -> new BlockItem(MILLET_CROP, s), new Item.Settings());
    public static final Item CARDAMOM_PODS = FOOD.register("cardamom_pods", s -> new BlockItem(CARDAMOM_CROP, s), new Item.Settings());
    public static final Item ELDERFLOWERS = FOOD.register("elderflowers", Item::new, new Item.Settings());
    // raw elderberries upset the stomach, so they are only an ingredient
    public static final Item ELDERBERRIES = FOOD.register("elderberries", s -> new BlockItem(ELDER_BUSH, s), new Item.Settings());
    public static final Item CREAM = FOOD.register("cream", Item::new, new Item.Settings().maxCount(16).recipeRemainder(Items.GLASS_BOTTLE));
    public static final Item BUTTER = FOOD.register("butter", Item::new, new Item.Settings());

    private static final String[] MILLET_LANDS = {"rhun", "rhun_field", "dorwinion", "khand", "khand_scrub", "khand_uplands", "harad", "harad_woods",
        "harad_oasis", "brown_lands", "dunland", "dunland_hills", "enedwaith", "enedwaith_field", "minhiriath", "the_wold", "rohan_field"};
    private static final String[] CARDAMOM_LANDS = {"harad_woods", "harad_oasis", "umbar_woods"};
    private static final String[] ELDER_LANDS = {"shire_woods", "shire_forest", "old_arthedain_forest", "old_cardolan_forest", "trollshaws",
        "anduin_vales", "anduin_vales_forest", "dale_forest"};

    private static final java.util.Map<String, String> NAMES = java.util.Map.of(
        "block.middle-earth.elder_bush", "Elder Bush",
        "block.middle-earth.millet_crop", "Millet",
        "block.middle-earth.cardamom_crop", "Cardamom",
        "brew.middle-earth.buttermilk", "Buttermilk",
        "rei.middle-earth.category.butter_churn", "Butter Churn",
        "rei.middle-earth.butter_churn.cream", "Pour in milk and churn a few strokes with an empty hand; bottle off the risen cream",
        "rei.middle-earth.butter_churn.butter", "Churn on past the cream: the butter comes to hand, leaving three servings of buttermilk");

    @Override
    public void register() {
        NAMES.forEach(net.sevenstars.middleearth.datageneration.content.TranslationEntries.manualEntries::put);
        CompostingChanceRegistry.INSTANCE.add(MILLET, 0.3F);
        CompostingChanceRegistry.INSTANCE.add(CARDAMOM_PODS, 0.3F);
        CompostingChanceRegistry.INSTANCE.add(ELDERFLOWERS, 0.5F);
        CompostingChanceRegistry.INSTANCE.add(ELDERBERRIES, 0.3F);
        CompostingChanceRegistry.INSTANCE.add(WILD_MILLET, 0.5F);
        CompostingChanceRegistry.INSTANCE.add(WILD_CARDAMOM, 0.5F);
        add(MILLET_LANDS, "patch_wild_millet");
        add(CARDAMOM_LANDS, "patch_wild_cardamom");
        add(ELDER_LANDS, "patch_elder_bush");
    }

    private static void add(String[] biomes, String feature) {
        @SuppressWarnings("unchecked")
        RegistryKey<Biome>[] keys = Arrays.stream(biomes).map(b -> RegistryKey.of(RegistryKeys.BIOME, MiddleEarth.id(b))).toArray(RegistryKey[]::new);
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(keys), GenerationStep.Feature.VEGETAL_DECORATION,
            RegistryKey.of(RegistryKeys.PLACED_FEATURE, MiddleEarth.id(feature)));
    }
}
