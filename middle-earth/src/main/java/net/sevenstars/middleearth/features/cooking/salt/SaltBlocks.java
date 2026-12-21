package net.sevenstars.middleearth.features.cooking.salt;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.MapColor;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.sevenstars.middleearth.common.registration.BlockRegistrar;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

/**
 * Rock salt: white along the western coasts and seafloor, pink in the south and east. Mined with a pickaxe for
 * 1-3 salt (Fortune adds more); silk touch keeps the block.
 */
public class SaltBlocks {
    private static final ItemRegistrar NATURE = ItemRegistrar.forGroup(ItemGroupsME.NATURE_BLOCKS_CONTENTS);
    private static final ItemRegistrar FOOD = ItemRegistrar.forGroup(ItemGroupsME.FOOD_CONTENTS);

    public static final Block WHITE_ROCK_SALT = rock("white_rock_salt", MapColor.WHITE);
    public static final Block PINK_ROCK_SALT = rock("pink_rock_salt", MapColor.PINK);

    public static final Item WHITE_ROCK_SALT_ITEM = blockItem("white_rock_salt", WHITE_ROCK_SALT);
    public static final Item PINK_ROCK_SALT_ITEM = blockItem("pink_rock_salt", PINK_ROCK_SALT);
    public static final Item PINK_SALT = FOOD.register("pink_salt", Item::new, new Item.Settings());

    private static Block rock(String name, MapColor color) {
        return BlockRegistrar.register(name, Block::new,
            AbstractBlock.Settings.copy(Blocks.CALCITE).mapColor(color).strength(1.2F).requiresTool());
    }

    private static Item blockItem(String name, Block block) {
        Item item = NATURE.register(name, settings -> new BlockItem(block, settings), new Item.Settings().useBlockPrefixedTranslationKey());
        Item.BLOCK_ITEMS.put(block, item);
        return item;
    }
}
