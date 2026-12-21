package net.sevenstars.middleearth.features.water.ice;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.MapColor;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.item.Item;
import net.minecraft.item.PlaceableOnWaterItem;
import net.minecraft.sound.BlockSoundGroup;
import net.sevenstars.middleearth.common.registration.BlockRegistrar;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.datageneration.content.TranslationEntries;
import net.sevenstars.middleearth.datageneration.content.tags.MineablePickaxe;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

import java.util.List;

/** The weather's ice: sheet ice frozen on the water itself, and the floating ice pans of freezing rivers. */
public class RiverIceBlocks {
    public static final Block SHEET_ICE = BlockRegistrar.register("sheet_ice", SheetIceBlock::new, AbstractBlock.Settings.copy(Blocks.ICE));

    public static final Block ICE_PAN = BlockRegistrar.register("ice_pan", IcePanBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.PALE_PURPLE).strength(0.3f).slipperiness(0.9f).sounds(BlockSoundGroup.GLASS)
                    .nonOpaque().ticksRandomly().pistonBehavior(PistonBehavior.DESTROY));

    public static final Item ICE_PAN_ITEM = ItemRegistrar.register("ice_pan", settings -> new PlaceableOnWaterItem(ICE_PAN, settings),
            new Item.Settings().useBlockPrefixedTranslationKey(), ItemGroupsME.NATURE_BLOCKS_CONTENTS);

    static {
        Item.BLOCK_ITEMS.put(ICE_PAN, ICE_PAN_ITEM);
        TranslationEntries.manualEntries.put("block.middle-earth.sheet_ice", "Sheet Ice");
        MineablePickaxe.blocks.addAll(List.of(SHEET_ICE, ICE_PAN));
    }
}
