package net.sevenstars.middleearth.features.dishes;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.event.registry.DynamicRegistries;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.component.type.ConsumableComponents;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.GenerationStep;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;
import net.sevenstars.middleearth.block.special.plants.PickableWildCropBlock;
import net.sevenstars.middleearth.block.special.plants.WildHarvest;
import net.sevenstars.middleearth.common.feature.Feature;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.features.cooking.herb.Drying;
import net.sevenstars.middleearth.features.deepcreatures.DeepCreatures;
import net.sevenstars.middleearth.features.drinks.GrainCropBlock;
import net.sevenstars.middleearth.features.wildlife.EastFish;
import net.sevenstars.middleearth.item.FoodItemsME;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

import java.util.Arrays;
import java.util.Map;

/**
 * What the dishes are made from: oats (sown from the grain), clotted cream and pickles from the crockpot, meat and fish
 * dried (or, for the fish, smoked) on the drying rack, and the names a plain crockpot stew takes from what went into it.
 */
public class DishIngredients implements Feature {
    private static final ItemRegistrar FOOD = ItemRegistrar.forGroup(ItemGroupsME.FOOD_CONTENTS);
    private static final ItemRegistrar RESOURCES = ItemRegistrar.forGroup(ItemGroupsME.RESOURCES_CONTENTS);

    public static final RegistryKey<Registry<NamedStew>> NAMED_STEW = RegistryKey.ofRegistry(MiddleEarth.id("named_stew"));

    public static final Block OATS_CROP = NatureBlockRegistryME.registerBlock("oats_crop", s -> new GrainCropBlock(s, () -> DishIngredients.OATS),
        AbstractBlock.Settings.copy(Blocks.BEETROOTS), false);
    public static final Block WILD_OATS = NatureBlockRegistryME.registerBlock("wild_oats",
        s -> new PickableWildCropBlock(s, WildHarvest.snip(() -> DishIngredients.OATS, 2)),
        AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).sounds(BlockSoundGroup.CROP), true);

    public static final Item OATS = RESOURCES.register("oats", s -> new BlockItem(OATS_CROP, s), new Item.Settings());
    // eaten by the spoonful from its bottle
    public static final Item CLOTTED_CREAM = FOOD.register("clotted_cream", Item::new, new Item.Settings().maxCount(16)
        .recipeRemainder(Items.GLASS_BOTTLE).useRemainder(Items.GLASS_BOTTLE).food(new FoodComponent(2, 1.6F, false)));
    public static final Item PICKLES = FOOD.register("pickles", Item::new, new Item.Settings().maxCount(16)
        .recipeRemainder(Items.BOWL).useRemainder(Items.BOWL).food(new FoodComponent(4, 2.4F, false)));
    // road food: keeps, stacks and is eaten quickly
    public static final Item DRIED_MEAT = FOOD.register("dried_meat", Item::new, new Item.Settings()
        .food(new FoodComponent(5, 6.0F, false), ConsumableComponents.food().consumeSeconds(0.8F).build()));
    // each fish dries pale in the air, or smokes over a fire
    public static final Item DRIED_COD = roadFood("dried_cod", 5, 5.0F);
    public static final Item SMOKED_COD = roadFood("smoked_cod", 6, 7.2F);
    public static final Item DRIED_SALMON = roadFood("dried_salmon", 6, 7.2F);
    public static final Item SMOKED_SALMON = roadFood("smoked_salmon", 7, 10.0F);
    public static final Item DRIED_BLIND_CAVE_FISH = roadFood("dried_blind_cave_fish", 4, 4.8F);
    public static final Item SMOKED_BLIND_CAVE_FISH = roadFood("smoked_blind_cave_fish", 6, 7.2F);
    public static final Item DRIED_PIKE = roadFood("dried_pike", 4, 4.8F);
    public static final Item SMOKED_PIKE = roadFood("smoked_pike", 6, 7.2F);
    public static final Item DRIED_PERCH = roadFood("dried_perch", 4, 4.8F);
    public static final Item SMOKED_PERCH = roadFood("smoked_perch", 6, 7.2F);
    public static final Item DRIED_CARP = roadFood("dried_carp", 4, 4.8F);
    public static final Item SMOKED_CARP = roadFood("smoked_carp", 6, 7.2F);
    public static final Item DRIED_STURGEON = roadFood("dried_sturgeon", 6, 7.2F);
    public static final Item SMOKED_STURGEON = roadFood("smoked_sturgeon", 8, 11.2F);

    private static final String[] OATS_LANDS = {"shire", "shire_hills", "shire_edge", "barrow_downs", "the_white_downs", "north_downs",
        "old_arthedain_meadow", "old_cardolan", "old_rhudaur_hill", "dale", "dale_meadow", "iron_hills_frontier", "iron_foothills"};

    private static final Map<String, String> NAMES = Map.ofEntries(
        Map.entry("block.middle-earth.oats_crop", "Oats"),
        Map.entry("stew.middle-earth.riders_stew", "Riders' Stew"),
        Map.entry("stew.middle-earth.cave_fish_and_mushroom_stew", "Cave-fish and Mushroom Stew"),
        Map.entry("rei.middle-earth.category.named_stews", "Named Stews"),
        Map.entry("rei.middle-earth.named_stew", "A crockpot stew holding all of these takes this name"));

    @Override
    public void register() {
        NAMES.forEach(net.sevenstars.middleearth.datageneration.content.TranslationEntries.manualEntries::put);
        DynamicRegistries.register(NAMED_STEW, NamedStew.CODEC);
        CompostingChanceRegistry.INSTANCE.add(OATS, 0.3F);
        CompostingChanceRegistry.INSTANCE.add(WILD_OATS, 0.5F);
        for (Item meat : new Item[]{Items.BEEF, Items.PORKCHOP, Items.MUTTON, FoodItemsME.RAW_HORSE}) Drying.add(meat, "meat", DRIED_MEAT, DRIED_MEAT);
        Drying.add(Items.COD, "cod", DRIED_COD, SMOKED_COD);
        Drying.add(Items.SALMON, "salmon", DRIED_SALMON, SMOKED_SALMON);
        Drying.add(DeepCreatures.BLIND_CAVE_FISH_ITEM, "cave_fish", DRIED_BLIND_CAVE_FISH, SMOKED_BLIND_CAVE_FISH);
        Drying.add(EastFish.PIKE, "pike", DRIED_PIKE, SMOKED_PIKE);
        Drying.add(EastFish.PERCH, "perch", DRIED_PERCH, SMOKED_PERCH);
        Drying.add(EastFish.CARP, "carp", DRIED_CARP, SMOKED_CARP);
        Drying.add(EastFish.STURGEON, "sturgeon", DRIED_STURGEON, SMOKED_STURGEON);
        @SuppressWarnings("unchecked")
        RegistryKey<Biome>[] keys = Arrays.stream(OATS_LANDS).map(b -> RegistryKey.of(RegistryKeys.BIOME, MiddleEarth.id(b))).toArray(RegistryKey[]::new);
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(keys), GenerationStep.Feature.VEGETAL_DECORATION,
            RegistryKey.of(RegistryKeys.PLACED_FEATURE, MiddleEarth.id("patch_wild_oats")));
    }

    // keeps, stacks and is eaten quickly
    private static Item roadFood(String name, int nutrition, float saturation) {
        return FOOD.register(name, Item::new, new Item.Settings()
            .food(new FoodComponent(nutrition, saturation, false), ConsumableComponents.food().consumeSeconds(0.8F).build()));
    }
}
