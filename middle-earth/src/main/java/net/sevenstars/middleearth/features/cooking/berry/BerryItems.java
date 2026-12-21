package net.sevenstars.middleearth.features.cooking.berry;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.function.SetCountLootFunction;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.loot.provider.number.UniformLootNumberProvider;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

/**
 * Berry foods: three berries that plant their own bushes, their jams (spooned from glass bottles, which come back), Bread and
 * Jam, bacon (pigs drop it; a dagger cuts a porkchop into two) and Farmer Maggot's Mushrooms and Bacon. The berry wines
 * and juices are brews in the data files (juices are "hot" brews: served straight from the pot, never kegged).
 */
public class BerryItems {
    private static final ItemRegistrar FOOD = ItemRegistrar.forGroup(ItemGroupsME.FOOD_CONTENTS);

    public static final Item RASPBERRIES = berries("raspberries", BerryBlocks.RASPBERRY_BUSH);
    public static final Item BLACKBERRIES = berries("blackberries", BerryBlocks.BLACKBERRY_BUSH);
    public static final Item BLUEBERRIES = berries("blueberries", BerryBlocks.BLUEBERRY_BUSH);

    public static final Item RASPBERRY_JAM = jam("raspberry_jam");
    public static final Item BLACKBERRY_JAM = jam("blackberry_jam");
    public static final Item BLUEBERRY_JAM = jam("blueberry_jam");
    public static final Item BREAD_AND_JAM = FOOD.register("bread_and_jam", Item::new, food(8, 9.6F));

    public static final Item RAW_BACON = FOOD.register("raw_bacon", Item::new, food(2, 0.6F));
    public static final Item COOKED_BACON = FOOD.register("cooked_bacon", Item::new, food(4, 4.8F));
    public static final Item MUSHROOMS_AND_BACON = FOOD.register("mushrooms_and_bacon", Item::new, new Item.Settings().maxCount(1)
            .food(new FoodComponent(9, 10.8F, false)).useRemainder(Items.BOWL));

    static {
        // "and" stays lower case: named by hand in TranslationEntries
        net.sevenstars.middleearth.datageneration.content.TranslationEntries.itemEntries.removeAll(java.util.List.of(BREAD_AND_JAM, MUSHROOMS_AND_BACON));
        for (Item berry : new Item[]{RASPBERRIES, BLACKBERRIES, BLUEBERRIES}) CompostingChanceRegistry.INSTANCE.add(berry, 0.3F);
        CompostingChanceRegistry.INSTANCE.add(BerryBlocks.FIELD_MUSHROOM, 0.65F);
        CompostingChanceRegistry.INSTANCE.add(BREAD_AND_JAM, 0.85F);
    }

    private static Item berries(String name, net.minecraft.block.Block bush) {
        return FOOD.register(name, settings -> new BlockItem(bush, settings), food(2, 0.4F));
    }

    private static Item jam(String name) {
        return FOOD.register(name, Item::new, new Item.Settings().maxCount(16)
                .recipeRemainder(Items.GLASS_BOTTLE).useRemainder(Items.GLASS_BOTTLE).food(new FoodComponent(4, 2.4F, false)));
    }

    private static Item.Settings food(int nutrition, float saturation) {
        return new Item.Settings().food(new FoodComponent(nutrition, saturation, false));
    }

    /** Raw bacon beside a pig's usual drops: none to two. */
    public static void register() {
        Identifier pig = Identifier.ofVanilla("entities/pig");
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (pig.equals(key.getValue()) && source.isBuiltin()) {
                tableBuilder.pool(LootPool.builder()
                        .rolls(ConstantLootNumberProvider.create(1))
                        .with(ItemEntry.builder(RAW_BACON))
                        .apply(SetCountLootFunction.builder(UniformLootNumberProvider.create(0.0F, 2.0F))));
            }
        });
    }
}
