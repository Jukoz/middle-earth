package net.sevenstars.middleearth.features.cooking.caraway;

import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

/** Caraway (wild in the Shire and the northern meadows) and what hobbits bake with it: Bilbo's seed-cake and caraway bread. */
public class CarawayItems {
    private static final ItemRegistrar FOOD = ItemRegistrar.forGroup(ItemGroupsME.FOOD_CONTENTS);

    public static final Item CARAWAY_SEEDS = FOOD.register("caraway_seeds",
            settings -> new BlockItem(CarawayBlocks.CARAWAY_CROP, settings), new Item.Settings());
    public static final Item SEED_CAKE = FOOD.register("seed_cake", Item::new, new Item.Settings().food(new FoodComponent(6, 7.2F, false)));
    public static final Item CARAWAY_BREAD = FOOD.register("caraway_bread", Item::new, new Item.Settings().food(new FoodComponent(6, 7.2F, false)));

    static {
        CompostingChanceRegistry.INSTANCE.add(CARAWAY_SEEDS, 0.3F);
        CompostingChanceRegistry.INSTANCE.add(CarawayBlocks.WILD_CARAWAY, 0.5F);
        CompostingChanceRegistry.INSTANCE.add(SEED_CAKE, 0.85F);
        CompostingChanceRegistry.INSTANCE.add(CARAWAY_BREAD, 0.85F);
    }
}
