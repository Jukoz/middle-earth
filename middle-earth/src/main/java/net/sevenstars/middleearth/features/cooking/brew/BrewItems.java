package net.sevenstars.middleearth.features.cooking.brew;

import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.datageneration.content.TranslationEntries;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

public class BrewItems {
    private static final ItemRegistrar FOOD = ItemRegistrar.forGroup(ItemGroupsME.FOOD_CONTENTS);
    private static final ItemRegistrar DECOR = ItemRegistrar.forGroup(ItemGroupsME.DECORATIVES_BLOCKS_CONTENT);

    public static final Item RED_GRAPES = FOOD.register("red_grapes", Item::new,
        new Item.Settings().food(new FoodComponent.Builder().nutrition(2).saturationModifier(0.2F).build()));
    public static final Item WHITE_GRAPES = FOOD.register("white_grapes", Item::new,
        new Item.Settings().food(new FoodComponent.Builder().nutrition(2).saturationModifier(0.2F).build()));

    // a pot-boiled base on its way to a keg; only ever made with a brew on it, so kept out of the creative tabs
    public static final Item BASE_BOTTLE = ItemRegistrar.register("brew_base_bottle", settings -> new BrewBaseItem(settings, 1),
        new Item.Settings().maxCount(16).recipeRemainder(Items.GLASS_BOTTLE).useRemainder(Items.GLASS_BOTTLE), null);
    public static final Item BASE_BUCKET = ItemRegistrar.register("brew_base_bucket", settings -> new BrewBaseItem(settings, 4),
        new Item.Settings().maxCount(1).recipeRemainder(Items.BUCKET), null);

    public static final Item KEG = DECOR.register("keg", settings -> new KegItem(BrewBlocks.KEG, settings), new Item.Settings().useBlockPrefixedTranslationKey());

    public static final Item BIG_KEG = DECOR.register("big_keg", settings -> new BigKegItem(BrewBlocks.BIG_KEG, settings),
        new Item.Settings().maxCount(1).useBlockPrefixedTranslationKey());

    public static final Item WOODEN_TANKARD = vessel("wooden_tankard");
    public static final Item ROPE_TANKARD = vessel("rope_tankard");
    public static final Item IRON_TANKARD = vessel("iron_tankard");
    public static final Item COPPER_CUP = vessel("copper_cup");
    public static final Item SILVER_CUP = vessel("silver_cup");
    public static final Item GOLD_CUP = vessel("gold_cup");
    public static final Item WOODEN_CUP = vessel("wooden_cup");
    public static final Item CERAMIC_CUP = vessel("ceramic_cup");
    // the larger glass bottle: any juice, tea or brew
    public static final Item DECANTER = vessel("decanter");
    public static final Item WIDE_BOTTLE = vessel("wide_bottle");
    public static final Item WINE_BOTTLE = vessel("wine_bottle");
    public static final Item WINE_GLASS = vessel("wine_glass");

    // these three are named by hand in TranslationEntries, so they are left out of the generated names
    static {
        TranslationEntries.itemEntries.removeAll(java.util.List.of(BASE_BOTTLE, BASE_BUCKET, ROPE_TANKARD));
    }

    private static Item vessel(String name) {
        return FOOD.register(name, DrinkVesselItem::new, new Item.Settings().maxCount(16));
    }
}
