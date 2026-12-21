package net.sevenstars.middleearth.features.cooking.herb;

import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

import java.util.EnumMap;
import java.util.Map;

public class HerbItems {
    private static final ItemRegistrar FOOD = ItemRegistrar.forGroup(ItemGroupsME.FOOD_CONTENTS);
    private static final ItemRegistrar RESOURCES = ItemRegistrar.forGroup(ItemGroupsME.RESOURCES_CONTENTS);
    // fresh and dried; any one seasons a dish
    public static final TagKey<Item> HERBS = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("herbs"));

    public static final Map<Herb, Item> FRESH = new EnumMap<>(Herb.class);
    public static final Map<Herb, Item> DRIED = new EnumMap<>(Herb.class);
    public static final Map<Herb, Item> SEEDS = new EnumMap<>(Herb.class);

    static {
        for (Herb herb : Herb.values()) {
            FRESH.put(herb, FOOD.register(herb.id, Item::new, new Item.Settings()));
            DRIED.put(herb, FOOD.register("dried_" + herb.id, Item::new, new Item.Settings()));
            if (herb.grows) {
                Item seeds = RESOURCES.register(herb.id + "_seeds", settings -> new BlockItem(HerbBlocks.CROPS.get(herb), settings), new Item.Settings());
                SEEDS.put(herb, seeds);
                CompostingChanceRegistry.INSTANCE.add(seeds, 0.3F);
                CompostingChanceRegistry.INSTANCE.add(HerbBlocks.WILD.get(herb), 0.5F);
            }
            Drying.add(FRESH.get(herb), herb.id, DRIED.get(herb), DRIED.get(herb));
            CompostingChanceRegistry.INSTANCE.add(FRESH.get(herb), 0.3F);
            CompostingChanceRegistry.INSTANCE.add(DRIED.get(herb), 0.3F);
        }
        Drying.add(net.minecraft.item.Items.KELP, "kelp", net.minecraft.item.Items.DRIED_KELP, net.minecraft.item.Items.DRIED_KELP);
    }

    // Sam's stewed coneys in Ithilien: two rabbits and a herb, no taters
    public static final Item STEWED_CONEY = FOOD.register("stewed_coney", Item::new, new Item.Settings().maxCount(1)
            .food(new net.minecraft.component.type.FoodComponent(10, 12F, false)).useRemainder(net.minecraft.item.Items.BOWL));

    // never held: the drying rack draws its bunches with this, the model picked by herb and how dry it is
    public static final Item HUNG_HERB_DISPLAY = ItemRegistrar.register("hung_herb_display", Item::new, new Item.Settings(), null);

    public static boolean isDried(Item item) {
        return DRIED.containsValue(item);
    }

    public static boolean isFresh(Item item) {
        return FRESH.containsValue(item);
    }
}
