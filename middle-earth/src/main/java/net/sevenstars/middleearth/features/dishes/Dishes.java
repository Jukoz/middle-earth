package net.sevenstars.middleearth.features.dishes;

import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.minecraft.component.type.ConsumableComponents;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.sevenstars.middleearth.common.feature.Feature;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.datageneration.content.TranslationEntries;
import net.sevenstars.middleearth.features.cooking.block.plate.PlateFoodModels;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

import java.util.List;
import java.util.Map;

/**
 * The dishes: baked by crafting from what the farms, orchards and the crockpot give, a few stewed in the crockpot and
 * served in a bowl. The pies and the fruit bread sit on a plate as small models; the rest lie on it as their sprite.
 */
public class Dishes implements Feature {
    private static final ItemRegistrar FOOD = ItemRegistrar.forGroup(ItemGroupsME.FOOD_CONTENTS);

    public static final Item SECOND_BREAKFAST = dish("second_breakfast", 12, 1.0F);
    public static final Item BOILED_TATERS = bowl("boiled_taters", 6, 0.6F);
    public static final Item MASHED_TATERS = bowl("mashed_taters", 8, 0.8F);
    public static final Item FISH_AND_CHIPS = bowl("fish_and_chips", 10, 0.8F);
    public static final Item BUTTERED_SCONES = dish("buttered_scones", 4, 0.6F);
    public static final Item MINCE_PIE = dish("mince_pie", 6, 0.6F);
    public static final Item PORK_PIE = dish("pork_pie", 9, 0.8F);
    public static final Item BREE_BLACKBERRY_TART = dish("bree_blackberry_tart", 5, 0.5F);
    public static final Item COLD_CHICKEN_AND_PICKLES = dish("cold_chicken_and_pickles", 9, 0.7F);
    public static final Item FARMER_MAGGOTS_MUSHROOM_PIE = dish("farmer_maggots_mushroom_pie", 8, 0.7F);
    // journey bread: stacks full and is eaten quickly
    public static final Item OATCAKES = FOOD.register("oatcakes", Item::new, new Item.Settings()
        .food(food(3, 0.6F), ConsumableComponents.food().consumeSeconds(0.8F).build()));
    public static final Item ELVEN_FRUIT_AND_NUT_BREAD = dish("elven_fruit_and_nut_bread", 8, 0.9F);
    public static final Item DATE_CAKES = dish("date_cakes", 5, 0.6F);
    public static final Item SPICED_LAMB = bowl("spiced_lamb", 10, 0.9F);
    public static final Item MILLET_PORRIDGE = bowl("millet_porridge", 6, 0.7F);

    private static final List<Item> PLATED_MODELS = List.of(MINCE_PIE, PORK_PIE, FARMER_MAGGOTS_MUSHROOM_PIE, ELVEN_FRUIT_AND_NUT_BREAD);

    private static final Map<String, String> NAMES = Map.of(
        "item.middle-earth.fish_and_chips", "Fish and Chips",
        "item.middle-earth.cold_chicken_and_pickles", "Cold Chicken and Pickles",
        "item.middle-earth.farmer_maggots_mushroom_pie", "Farmer Maggot's Mushroom Pie",
        "item.middle-earth.elven_fruit_and_nut_bread", "Elven Fruit-and-nut Bread");

    @Override
    public void register() {
        TranslationEntries.itemEntries.removeAll(List.of(FISH_AND_CHIPS, COLD_CHICKEN_AND_PICKLES, FARMER_MAGGOTS_MUSHROOM_PIE, ELVEN_FRUIT_AND_NUT_BREAD));
        NAMES.forEach(TranslationEntries.manualEntries::put);
        for (Item item : PLATED_MODELS) PlateFoodModels.addModel(Registries.ITEM.getId(item).getPath());
        for (Item item : new Item[]{BUTTERED_SCONES, MINCE_PIE, BREE_BLACKBERRY_TART, OATCAKES, DATE_CAKES, ELVEN_FRUIT_AND_NUT_BREAD})
            CompostingChanceRegistry.INSTANCE.add(item, 0.85F);
    }

    private static Item dish(String name, int nutrition, float modifier) {
        return FOOD.register(name, Item::new, new Item.Settings().food(food(nutrition, modifier)));
    }

    // stewed or served in a bowl, which comes back once eaten
    private static Item bowl(String name, int nutrition, float modifier) {
        return FOOD.register(name, Item::new, new Item.Settings().maxCount(1).food(food(nutrition, modifier)).useRemainder(Items.BOWL));
    }

    // the plan gives the saturation modifier; the component takes the saturation itself
    private static FoodComponent food(int nutrition, float modifier) {
        return new FoodComponent(nutrition, nutrition * modifier * 2.0F, false);
    }
}
