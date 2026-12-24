package net.sevenstars.middleearth.features.wildlife;

import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.datageneration.content.TranslationEntries;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

import java.util.Map;

/**
 * Drinks and dishes from the East's plants. The brews themselves are data (middle-earth/brew + crockpot recipes) in the
 * cooking system's formats; only the two new foods and the brew names live here.
 */
public class EastBrews {
    private static final ItemRegistrar FOOD = ItemRegistrar.forGroup(ItemGroupsME.FOOD_CONTENTS);

    public static final Item SEA_BUCKTHORN_JAM = FOOD.register("sea_buckthorn_jam", Item::new, new Item.Settings().maxCount(16)
            .recipeRemainder(Items.GLASS_BOTTLE).useRemainder(Items.GLASS_BOTTLE).food(new FoodComponent(4, 2.4F, false)));
    public static final Item PICKLED_SAMPHIRE = FOOD.register("pickled_samphire", Item::new, new Item.Settings().maxCount(16)
            .food(new FoodComponent(4, 2.4F, false)).useRemainder(Items.BOWL));

    // name, then the base's name in the pot ("must" for keg brews)
    private static final Map<String, String[]> BREWS = Map.of(
            "rose_hip_tea", new String[]{"Rose-hip Tea", "Rose-hip Tea"},
            "rose_hip_wine", new String[]{"Rose-hip Wine", "Rose-hip Must"},
            "sea_buckthorn_juice", new String[]{"Sea Buckthorn Juice", "Sea Buckthorn Juice"},
            "beorns_mead", new String[]{"Beorning Mead", "Beorning Mead Must"},
            "dorwinion_spiced_wine", new String[]{"Dorwinion Spiced Wine", "Dorwinion Spiced Wine"});

    static void register() {
        BREWS.forEach((id, names) -> {
            TranslationEntries.manualEntries.put("brew.middle-earth." + id, names[0]);
            TranslationEntries.manualEntries.put("brew.middle-earth." + id + ".base", names[1]);
        });
    }
}
