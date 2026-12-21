package net.sevenstars.middleearth.features.cooking.bakery;

import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.Item;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

/** Beorn's honey cakes. */
public class BakeryItems {
    private static final ItemRegistrar FOOD = ItemRegistrar.forGroup(ItemGroupsME.FOOD_CONTENTS);

    public static final Item HONEY_CAKE = FOOD.register("honey_cake", Item::new, new Item.Settings().food(new FoodComponent(6, 7.2F, false)));

    static {
        CompostingChanceRegistry.INSTANCE.add(HONEY_CAKE, 0.85F);
    }
}
