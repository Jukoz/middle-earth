package net.sevenstars.middleearth.features.cooking.plantation;

import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.features.cooking.herb.Drying;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

/**
 * Tea and coffee. Fresh tea leaves dry on the rack into green tea, or black tea when most of the drying was in smoke;
 * coffee berries dry into green beans, which roast into roasted beans. Both are brewed as hot drinks in the crockpot.
 */
public class PlantationItems {
    private static final ItemRegistrar FOOD = ItemRegistrar.forGroup(ItemGroupsME.FOOD_CONTENTS);

    public static final Item FRESH_TEA_LEAVES = FOOD.register("fresh_tea_leaves", settings -> new BlockItem(PlantationBlocks.TEA_BUSH, settings), new Item.Settings());
    public static final Item GREEN_TEA_LEAVES = FOOD.register("green_tea_leaves", Item::new, new Item.Settings());
    public static final Item BLACK_TEA_LEAVES = FOOD.register("black_tea_leaves", Item::new, new Item.Settings());
    public static final Item COFFEE_BERRIES = FOOD.register("coffee_berries", settings -> new BlockItem(PlantationBlocks.COFFEE_BUSH, settings),
            new Item.Settings().food(new FoodComponent(1, 0.4F, false)));
    public static final Item GREEN_COFFEE_BEANS = FOOD.register("green_coffee_beans", Item::new, new Item.Settings());
    public static final Item ROASTED_COFFEE_BEANS = FOOD.register("roasted_coffee_beans", Item::new, new Item.Settings());

    static {
        Drying.add(FRESH_TEA_LEAVES, "tea", GREEN_TEA_LEAVES, BLACK_TEA_LEAVES);
        Drying.add(COFFEE_BERRIES, "coffee", GREEN_COFFEE_BEANS, GREEN_COFFEE_BEANS);
        for (Item item : new Item[]{FRESH_TEA_LEAVES, GREEN_TEA_LEAVES, BLACK_TEA_LEAVES, COFFEE_BERRIES}) CompostingChanceRegistry.INSTANCE.add(item, 0.3F);
    }
}
