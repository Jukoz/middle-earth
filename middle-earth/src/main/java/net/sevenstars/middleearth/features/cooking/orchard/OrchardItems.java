package net.sevenstars.middleearth.features.cooking.orchard;

import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

/**
 * Foods from the olive and apple trees (the trees themselves are in FruitTrees): olives, too bitter to
 * eat raw, pressed in the crockpot into Olive Oil and cured with salt; apple tart and pie; Gondor's olive bread and fried
 * fish; Flour ground from wheat or barley; and the fruit of the other fruit trees and date palms.
 */
public class OrchardItems {
    private static final ItemRegistrar FOOD = ItemRegistrar.forGroup(ItemGroupsME.FOOD_CONTENTS);

    public static final Item OLIVES = FOOD.register("olives", Item::new, new Item.Settings());
    public static final Item OLIVE_OIL = FOOD.register("olive_oil", Item::new, new Item.Settings().maxCount(16)
            .recipeRemainder(Items.GLASS_BOTTLE).useRemainder(Items.GLASS_BOTTLE));     // the pot serves it into a glass bottle
    public static final Item CURED_OLIVES = FOOD.register("cured_olives", Item::new, new Item.Settings().maxCount(16)
            .food(new FoodComponent(4, 2.4F, false)).useRemainder(Items.BOWL));
    public static final Item FLOUR = FOOD.register("flour", Item::new, new Item.Settings());

    public static final Item APPLE_TART = FOOD.register("apple_tart", Item::new, food(5, 6.0F));
    public static final Item APPLE_PIE = FOOD.register("apple_pie", Item::new, food(8, 4.8F));
    public static final Item OLIVE_BREAD = FOOD.register("olive_bread", Item::new, food(6, 7.2F));
    public static final Item FRIED_FISH = FOOD.register("fried_fish", Item::new, food(8, 9.6F).useRemainder(Items.BOWL));

    // fruit picked from the fruiting leaves (apples stay vanilla)
    public static final Item PEAR = fruit("pear", 4, 2.4F);
    public static final Item PLUM = fruit("plum", 3, 1.8F);
    public static final Item CHERRIES = fruit("cherries", 2, 0.4F);
    public static final Item ALMONDS = fruit("almonds", 2, 1.2F);
    public static final Item FIG = fruit("fig", 3, 1.8F);
    public static final Item LEMON = fruit("lemon", 1, 0.6F);
    public static final Item POMEGRANATE = fruit("pomegranate", 4, 2.4F);
    public static final Item APRICOT = fruit("apricot", 3, 1.8F);
    public static final Item WALNUTS = fruit("walnuts", 2, 1.2F);
    public static final Item MULBERRIES = fruit("mulberries", 2, 0.4F);
    public static final Item DATES = fruit("dates", 3, 2.4F);

    static {
        for (Item fruit : new Item[]{PEAR, PLUM, CHERRIES, ALMONDS, FIG, LEMON, POMEGRANATE, APRICOT, WALNUTS, MULBERRIES, DATES})
            CompostingChanceRegistry.INSTANCE.add(fruit, 0.65F);
        CompostingChanceRegistry.INSTANCE.add(OLIVES, 0.3F);
        CompostingChanceRegistry.INSTANCE.add(FLOUR, 0.3F);
        CompostingChanceRegistry.INSTANCE.add(APPLE_TART, 0.85F);
        CompostingChanceRegistry.INSTANCE.add(APPLE_PIE, 1.0F);
        CompostingChanceRegistry.INSTANCE.add(OLIVE_BREAD, 0.85F);
    }

    private static Item fruit(String name, int nutrition, float saturation) {
        return FOOD.register(name, Item::new, food(nutrition, saturation));
    }

    private static Item.Settings food(int nutrition, float saturation) {
        return new Item.Settings().food(new FoodComponent(nutrition, saturation, false));
    }
}
