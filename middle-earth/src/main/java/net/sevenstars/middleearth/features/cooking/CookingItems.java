package net.sevenstars.middleearth.features.cooking;

import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

public class CookingItems {
    private static final ItemRegistrar FOOD = ItemRegistrar.forGroup(ItemGroupsME.FOOD_CONTENTS);

    public static final Item HEARTH_GRILLE = ItemRegistrar.register("hearth_grille", Item::new,
            new Item.Settings().maxCount(16), ItemGroupsME.DECORATIVES_BLOCKS_CONTENT);

    // a plain cooking-pot stew; its food and ingredients are set per stack
    public static final Item STEW = FOOD.register("stew", net.sevenstars.middleearth.features.cooking.pot.StewItem::new,
            new Item.Settings().maxCount(1).food(new net.minecraft.component.type.FoodComponent(4, 4.8F, false)).useRemainder(net.minecraft.item.Items.BOWL));

    // poultry cut from any bird (chicken, pheasant, swan), crab from fishing and the shore, salt foraged on the shore
    public static final Item RAW_POULTRY_LEG = FOOD.register("raw_poultry_leg", Item::new, food(2, 0.3F));
    public static final Item COOKED_POULTRY_LEG = FOOD.register("cooked_poultry_leg", Item::new, food(5, 0.6F));
    public static final Item RAW_POULTRY_NIBBLES = FOOD.register("raw_poultry_nibbles", Item::new, food(1, 0.3F));
    public static final Item COOKED_POULTRY_NIBBLES = FOOD.register("cooked_poultry_nibbles", Item::new, food(3, 0.6F));
    // a whole crab from fishing, cut into claws with a dagger
    public static final Item RAW_CRAB = FOOD.register("raw_crab", Item::new, new Item.Settings().maxCount(16));
    public static final Item RAW_CRAB_CLAW = FOOD.register("raw_crab_claw", Item::new, food(2, 0.2F));
    public static final Item COOKED_CRAB_CLAW = FOOD.register("cooked_crab_claw", Item::new, food(5, 0.6F));
    public static final Item SALT = FOOD.register("salt", Item::new, new Item.Settings());

    // spit roasts too big to cook anywhere else; the bigger animals drop them beside their usual meat
    public static final Item WHOLE_PIG = FOOD.register("whole_pig", Item::new, new Item.Settings().maxCount(16));
    public static final Item BEEF_HAUNCH = FOOD.register("beef_haunch", Item::new, new Item.Settings().maxCount(16));
    public static final Item MUTTON_LEG = FOOD.register("mutton_leg", Item::new, new Item.Settings().maxCount(16));
    // named "Leg of Mutton" by hand in TranslationEntries, so kept out of the generated names
    static {
        net.sevenstars.middleearth.datageneration.content.TranslationEntries.itemEntries.remove(MUTTON_LEG);
    }
    public static final Item HORSE_HAUNCH = FOOD.register("horse_haunch", Item::new, new Item.Settings().maxCount(16));
    public static final Item VENISON_HAUNCH = FOOD.register("venison_haunch", Item::new, new Item.Settings().maxCount(16));

    // spices from the far south: grown on its trees (cinnamon, cloves, nutmeg) or as a root crop (ginger), and traded north
    public static final Item CINNAMON = FOOD.register("cinnamon", Item::new, new Item.Settings());
    public static final Item CLOVES = FOOD.register("cloves", Item::new, new Item.Settings());
    public static final Item NUTMEG = FOOD.register("nutmeg", Item::new, new Item.Settings());
    public static final Item GINGER = FOOD.register("ginger", settings -> new BlockItem(CookingBlocks.GINGER_CROP, settings),
            food(1, 0.2F).useItemPrefixedTranslationKey());

    // never held: the spit draws its roast with this, the model picked by roast and carving stage
    public static final Item SPIT_ROAST_DISPLAY = ItemRegistrar.register("spit_roast_display", Item::new, new Item.Settings(), null);

    private static Item.Settings food(int nutrition, float modifier) {
        return new Item.Settings().food(new net.minecraft.component.type.FoodComponent.Builder().nutrition(nutrition).saturationModifier(modifier).build());
    }

    public static final Item LAYERED_CAKE = FOOD.register("layered_cake",
            (settings) -> new BlockItem(CookingBlocks.LAYERED_CAKE, settings),new Item.Settings().maxCount(1));
}
