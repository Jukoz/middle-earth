package net.sevenstars.middleearth.features.farming.stake;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.MapColor;
import net.minecraft.block.enums.NoteBlockInstrument;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.sound.BlockSoundGroup;
import net.sevenstars.middleearth.common.registration.BlockRegistrar;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.features.cooking.brew.BrewItems;
import net.sevenstars.middleearth.features.cooking.brew.GrapeBushBlock;
import net.sevenstars.middleearth.features.farming.FarmingItems;
import net.sevenstars.middleearth.item.FoodItemsME;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

import java.util.function.Supplier;

/**
 * Crop stakes and the vine crops that climb them: grapes, tomatoes, cucumbers, hops and beans. Hop and bean seeds only
 * come from their wild plants, which grow on their own in the world and drop a seed now and then when picked.
 */
public class StakedCrops {
    private static final ItemRegistrar RESOURCES = ItemRegistrar.forGroup(ItemGroupsME.RESOURCES_CONTENTS);
    private static final ItemRegistrar FOOD = ItemRegistrar.forGroup(ItemGroupsME.FOOD_CONTENTS);

    public static final Block CROP_STAKE = BlockRegistrar.register("crop_stake", CropStakeBlock::new,
        AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).instrument(NoteBlockInstrument.BASS).burnable().strength(0.5F).nonOpaque().sounds(BlockSoundGroup.WOOD));

    public static final Block RED_GRAPE_VINE = crop("red_grape_vine", () -> StakedCrops.RED_GRAPE_SEEDS, () -> BrewItems.RED_GRAPES, 2, 4);
    public static final Block WHITE_GRAPE_VINE = crop("white_grape_vine", () -> StakedCrops.WHITE_GRAPE_SEEDS, () -> BrewItems.WHITE_GRAPES, 2, 4);
    public static final Block STAKED_TOMATOES = crop("staked_tomatoes", () -> FarmingItems.TOMATO_SEEDS, () -> FoodItemsME.TOMATO, 1, 3);
    public static final Block STAKED_CUCUMBERS = crop("staked_cucumbers", () -> FarmingItems.CUCUMBER_SEEDS, () -> FoodItemsME.CUCUMBER, 1, 2);
    public static final Block HOP_VINE = crop("hop_vine", () -> StakedCrops.HOP_SEEDS, () -> StakedCrops.HOPS, 2, 4);
    public static final Block STAKED_BEANS = crop("staked_beans", () -> StakedCrops.BEAN_SEEDS, () -> StakedCrops.GREEN_BEANS, 2, 4);

    public static final Block WILD_HOPS = wild("wild_hops", () -> StakedCrops.HOPS, () -> StakedCrops.HOP_SEEDS);
    public static final Block WILD_BEANS = wild("wild_beans", () -> StakedCrops.GREEN_BEANS, () -> StakedCrops.BEAN_SEEDS);

    // the wild bushes, for building; placed small, they grow and fruit like wild ones
    private static final ItemRegistrar NATURE = ItemRegistrar.forGroup(ItemGroupsME.NATURE_BLOCKS_CONTENTS);
    public static final Item RED_GRAPE_BUSH_ITEM = NATURE.register("red_grape_bush", settings -> new BlockItem(net.sevenstars.middleearth.features.cooking.brew.BrewBlocks.RED_GRAPE_BUSH, settings), new Item.Settings().useBlockPrefixedTranslationKey());
    public static final Item WHITE_GRAPE_BUSH_ITEM = NATURE.register("white_grape_bush", settings -> new BlockItem(net.sevenstars.middleearth.features.cooking.brew.BrewBlocks.WHITE_GRAPE_BUSH, settings), new Item.Settings().useBlockPrefixedTranslationKey());
    public static final Item WILD_HOPS_ITEM = NATURE.register("wild_hops", settings -> new BlockItem(WILD_HOPS, settings), new Item.Settings().useBlockPrefixedTranslationKey());
    public static final Item WILD_BEANS_ITEM = NATURE.register("wild_beans", settings -> new BlockItem(WILD_BEANS, settings), new Item.Settings().useBlockPrefixedTranslationKey());

    public static final Item CROP_STAKE_ITEM = RESOURCES.register("crop_stake", settings -> new BlockItem(CROP_STAKE, settings), new Item.Settings().useBlockPrefixedTranslationKey());
    static {
        Item.BLOCK_ITEMS.put(CROP_STAKE, CROP_STAKE_ITEM);
        Item.BLOCK_ITEMS.put(net.sevenstars.middleearth.features.cooking.brew.BrewBlocks.RED_GRAPE_BUSH, RED_GRAPE_BUSH_ITEM);
        Item.BLOCK_ITEMS.put(net.sevenstars.middleearth.features.cooking.brew.BrewBlocks.WHITE_GRAPE_BUSH, WHITE_GRAPE_BUSH_ITEM);
        Item.BLOCK_ITEMS.put(WILD_HOPS, WILD_HOPS_ITEM);
        Item.BLOCK_ITEMS.put(WILD_BEANS, WILD_BEANS_ITEM);
    }
    public static final Item RED_GRAPE_SEEDS = RESOURCES.register("red_grape_seeds", settings -> new StakeSeedItem(() -> RED_GRAPE_VINE, settings), new Item.Settings());
    public static final Item WHITE_GRAPE_SEEDS = RESOURCES.register("white_grape_seeds", settings -> new StakeSeedItem(() -> WHITE_GRAPE_VINE, settings), new Item.Settings());

    // hops go in ale and stout; beans are eaten raw, cooked on a grille or fire, or put in a stew
    public static final Item HOPS = RESOURCES.register("hops", Item::new, new Item.Settings());
    public static final Item HOP_SEEDS = RESOURCES.register("hop_seeds", settings -> new StakeSeedItem(() -> HOP_VINE, settings), new Item.Settings());
    public static final Item GREEN_BEANS = FOOD.register("green_beans", Item::new, food(2, 0.3F));
    public static final Item COOKED_GREEN_BEANS = FOOD.register("cooked_green_beans", Item::new, food(4, 0.5F));
    public static final Item BEAN_SEEDS = RESOURCES.register("bean_seeds", settings -> new StakeSeedItem(() -> STAKED_BEANS, settings), new Item.Settings());

    private static Item.Settings food(int nutrition, float modifier) {
        return new Item.Settings().food(new net.minecraft.component.type.FoodComponent.Builder().nutrition(nutrition).saturationModifier(modifier).build());
    }

    private static Block wild(String name, Supplier<Item> fruit, Supplier<Item> seeds) {
        return BlockRegistrar.register(name, settings -> new GrapeBushBlock(settings, fruit, seeds),
            AbstractBlock.Settings.copy(Blocks.SWEET_BERRY_BUSH).ticksRandomly().noCollision().breakInstantly().sounds(BlockSoundGroup.SWEET_BERRY_BUSH));
    }

    private static Block crop(String name, Supplier<Item> seeds, Supplier<Item> fruit, int min, int max) {
        return BlockRegistrar.register(name, settings -> new StakedCropBlock(settings, seeds, fruit, min, max),
            AbstractBlock.Settings.copy(Blocks.POTATOES).sounds(BlockSoundGroup.CROP));
    }
}
