package net.sevenstars.middleearth.datageneration.content.models;

import net.sevenstars.middleearth.features.farming.FarmingItems;

import net.sevenstars.middleearth.features.cooking.CookingItems;

import net.sevenstars.middleearth.common.registration.RegistrationLists;
import net.minecraft.item.Item;
import net.sevenstars.middleearth.block.registration.BlockRegistryME;
import net.sevenstars.middleearth.block.registration.DecorativeBlockRegistryME;
import net.sevenstars.middleearth.item.DecorativeItemsME;
import net.sevenstars.middleearth.item.FoodItemsME;
import net.sevenstars.middleearth.item.ResourceItemsME;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.item.BlockItem;

public class SimpleItemModel {
    public static List<Item> items = RegistrationLists.SIMPLE_ITEM_MODELS;
    static {
        RegistrationLists.prepend(items, new ArrayList<Item>() {
        {
            add(ResourceItemsME.MIDDLE_EARTH_MAP);

            add(ResourceItemsME.EMPTY_PHIAL);
            add(ResourceItemsME.WATER_PHIAL);
            add(ResourceItemsME.STARLIGHT_PHIAL);
            add(ResourceItemsME.PLAYER_BOOK);

            add(DecorativeItemsME.TAPPER);
            add(DecorativeItemsME.TROLL_STATUE);

            add(FoodItemsME.BIRCH_WATER);
            add(FoodItemsME.MAPLE_SYRUP);

            //Crops
            add(FoodItemsME.TOMATO);
            add(FoodItemsME.BELL_PEPPER);
            add(FoodItemsME.CUCUMBER);
            add(FarmingItems.GARLIC);
            add(FarmingItems.LEEK);
            add(FoodItemsME.LETTUCE);
            add(FarmingItems.ONION);
            add(ResourceItemsME.FLAX);

            //Pipeweed stuff
            add(ResourceItemsME.PIPEWEED);
            add(ResourceItemsME.DRIED_PIPEWEED);
            add(FarmingItems.PIPEWEED_SEEDS);

            add(FarmingItems.FLAX_SEEDS);
            add(FarmingItems.TOMATO_SEEDS);
            add(FarmingItems.BELL_PEPPER_SEEDS);
            add(FarmingItems.CUCUMBER_SEEDS);
            add(FarmingItems.LETTUCE_SEEDS);

            add(ResourceItemsME.STRAW);

            add(ResourceItemsME.PIPEWEED_BANNER_PATTERN);
            add(ResourceItemsME.GONDOR_BANNER_PATTERN);
            add(ResourceItemsME.ROHAN_BANNER_PATTERN);
            add(ResourceItemsME.LOTHLORIEN_BANNER_PATTERN);
            add(ResourceItemsME.MORDOR_BANNER_PATTERN);
            add(ResourceItemsME.MISTY_MOUNTAINS_ORCS_BANNER_PATTERN);
            add(ResourceItemsME.ISENGARD_BANNER_PATTERN);
            add(ResourceItemsME.SCREECHING_SKULL_BANNER_PATTERN);
            add(ResourceItemsME.GOBLIN_SKULL_BANNER_PATTERN);

            add(ResourceItemsME.ANVIL_BANNER_PATTERN);
            add(ResourceItemsME.BELL_BANNER_PATTERN);
            add(ResourceItemsME.BOW_BANNER_PATTERN);

            add(ResourceItemsME.DWARF_CROWN_BANNER_PATTERN);

            add(ResourceItemsME.SPIDER_BANNER_PATTERN);

            add(ResourceItemsME.GREAT_HORN_BANNER_PATTERN);
            add(ResourceItemsME.OAK_LEAF_BANNER_PATTERN);

            add(ResourceItemsME.ANTLERS_BANNER_PATTERN);
            add(ResourceItemsME.DRAGON_BANNER_PATTERN);
            add(ResourceItemsME.SNAIL_BANNER_PATTERN);

            //Food Items
            add(CookingItems.LAYERED_CAKE);
            add(FoodItemsME.BERRY_PIE);
            add(FoodItemsME.BOILED_EGG);
            add(FoodItemsME.FISH_STEW);
            add(FoodItemsME.MEAT_BOWL);
            add(FoodItemsME.MEAT_EGG_MEAL);
            add(FoodItemsME.MEAT_SKEWER);
            add(FoodItemsME.COOKED_MEAT_SKEWER);
            add(FoodItemsME.POULTRY_MEAL);
            add(FoodItemsME.VEGETABLE_SKEWER);
            add(FoodItemsME.COOKED_VEGETABLE_SKEWER);
            add(FoodItemsME.VEGETABLE_SOUP);
            add(FoodItemsME.SACK_OF_HORSEFEED);
            add(FoodItemsME.RAW_HORSE);
            add(FoodItemsME.COOKED_HORSE);

            add(FoodItemsME.LEMBAS);
            add(FoodItemsME.CRAM);
            add(FoodItemsME.MAGGOTY_BREAD);
            add(FoodItemsME.TOUGH_BERRIES);
            add(FoodItemsME.NIGHTSHADE_BERRIES);
            add(FoodItemsME.STRAWBERRIES);

            add(ResourceItemsME.GLOWWORM_BOTTLE);

            add(ResourceItemsME.COPPER_COIN);
            add(ResourceItemsME.SILVER_COIN);
            add(ResourceItemsME.GOLD_COIN);

            add(ResourceItemsME.FUR);
            add(ResourceItemsME.FABRIC);

            add(ResourceItemsME.BRIGAND_KEY);
            add(ResourceItemsME.DWARVEN_KEY);

            add(ResourceItemsME.RED_AGATE_SHARD);
            add(ResourceItemsME.CITRINE_SHARD);
            // The focused lamps show their 3D block model instead (assets/middle-earth/items).
            for (Item lapidary : ResourceItemsME.LAPIDARY_ITEMS) {
                if (!(lapidary instanceof BlockItem) // the lamps and pumps have their own models
                        && lapidary != ResourceItemsME.STANDARD_PUMP && lapidary != ResourceItemsME.NUMENOREAN_PUMP) {
                    add(lapidary);
                }
            }
            add(ResourceItemsME.QUARTZ_SHARD);

            add(ResourceItemsME.DIRTY_BONE);
            add(ResourceItemsME.FANG);
            add(ResourceItemsME.SPIDER_STINGER);

            add(ResourceItemsME.SWAN_FEATHER);

            add(ResourceItemsME.ASH);

            add(ResourceItemsME.RAW_TIN);
            add(ResourceItemsME.RAW_ZINC);
            add(ResourceItemsME.RAW_LEAD);
            add(ResourceItemsME.RAW_SILVER);
            add(ResourceItemsME.RAW_MITHRIL);
            add(ResourceItemsME.ITHILDIN_DUST);


            add(ResourceItemsME.PEBBLE);
            add(ResourceItemsME.PINECONE);
            add(ResourceItemsME.LIT_PINECONE);
            add(ResourceItemsME.BARROW_WIGHT_HAND);

            add(DecorativeBlockRegistryME.SMALL_BRONZE_CHANDELIER.asItem());
            add(DecorativeBlockRegistryME.SMALL_BRASS_CHANDELIER.asItem());
            add(DecorativeBlockRegistryME.BRONZE_CHANDELIER.asItem());
            add(DecorativeBlockRegistryME.BRASS_CHANDELIER.asItem());
            add(DecorativeBlockRegistryME.SMALL_CHANDELIER.asItem());
            add(DecorativeBlockRegistryME.CHANDELIER.asItem());

            add(DecorativeBlockRegistryME.SMALL_BLACK_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.SMALL_BLUE_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.SMALL_BROWN_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.SMALL_BURNT_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.SMALL_DARK_BLUE_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.SMALL_DARK_BROWN_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.SMALL_DARK_GREEN_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.SMALL_DARK_RED_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.SMALL_FANCY_BLUE_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.SMALL_FANCY_GREEN_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.SMALL_FANCY_RED_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.SMALL_GRAY_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.SMALL_GREEN_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.SMALL_PURPLE_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.SMALL_RED_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.SMALL_ROTTEN_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.SMALL_WHITE_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.SMALL_YELLOW_CURTAIN.asItem());

            add(DecorativeBlockRegistryME.BLACK_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.BLUE_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.BROWN_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.BURNT_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.DARK_BLUE_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.DARK_BROWN_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.DARK_GREEN_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.DARK_RED_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.FANCY_BLUE_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.FANCY_GREEN_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.FANCY_RED_CURTAIN   .asItem());
            add(DecorativeBlockRegistryME.GRAY_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.GREEN_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.PURPLE_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.RED_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.ROTTEN_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.WHITE_CURTAIN.asItem());
            add(DecorativeBlockRegistryME.YELLOW_CURTAIN.asItem());

            add(BlockRegistryME.QUARTZ_CLUSTER.asItem());
            add(BlockRegistryME.SMALL_QUARTZ_BUD.asItem());
            add(BlockRegistryME.MEDIUM_QUARTZ_BUD.asItem());
            add(BlockRegistryME.LARGE_QUARTZ_BUD.asItem());
            add(BlockRegistryME.RED_AGATE_CLUSTER.asItem());
            add(BlockRegistryME.SMALL_RED_AGATE_BUD.asItem());
            add(BlockRegistryME.MEDIUM_RED_AGATE_BUD.asItem());
            add(BlockRegistryME.LARGE_RED_AGATE_BUD.asItem());
            add(BlockRegistryME.CITRINE_CLUSTER.asItem());
            add(BlockRegistryME.SMALL_CITRINE_BUD.asItem());
            add(BlockRegistryME.MEDIUM_CITRINE_BUD.asItem());
            add(BlockRegistryME.LARGE_CITRINE_BUD.asItem());
            add(BlockRegistryME.GLOWSTONE_CLUSTER.asItem());
            add(BlockRegistryME.SMALL_GLOWSTONE_BUD.asItem());
            add(BlockRegistryME.MEDIUM_GLOWSTONE_BUD.asItem());
            add(BlockRegistryME.LARGE_GLOWSTONE_BUD.asItem());
        }
    });
    }
}
