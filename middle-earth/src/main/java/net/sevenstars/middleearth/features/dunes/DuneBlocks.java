package net.sevenstars.middleearth.features.dunes;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.ColoredFallingBlock;
import net.minecraft.item.Item;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.ColorCode;
import net.sevenstars.middleearth.common.registration.BlockRegistrar;
import net.sevenstars.middleearth.datageneration.content.tags.MineablePickaxe;
import net.sevenstars.middleearth.datageneration.content.tags.MineableShovel;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

import java.util.List;

/** Harad's dune sand and the layered dune rock under it, from the assets repo's dune_sand textures. */
public class DuneBlocks {
    public static final Block DUNE_SAND = nature("dune_sand",
            s -> new ColoredFallingBlock(new ColorCode(0xD9A86C), s), AbstractBlock.Settings.copy(Blocks.SAND).sounds(BlockSoundGroup.SAND));
    public static final Block DUNE_SAND_SLATE = nature("dune_sand_slate", Block::new, AbstractBlock.Settings.copy(Blocks.SANDSTONE));
    public static final Block DUNE_SANDSTONE = nature("dune_sandstone", Block::new, AbstractBlock.Settings.copy(Blocks.SANDSTONE));
    public static final Block VARNISHED_DUNE_SANDSTONE = nature("varnished_dune_sandstone", Block::new, AbstractBlock.Settings.copy(Blocks.SANDSTONE));

    static {
        MineableShovel.blocks.add(DUNE_SAND);
        MineablePickaxe.blocks.addAll(List.of(DUNE_SAND_SLATE, DUNE_SANDSTONE, VARNISHED_DUNE_SANDSTONE));
    }

    private static Block nature(String name, java.util.function.Function<AbstractBlock.Settings, Block> factory, AbstractBlock.Settings settings) {
        return BlockRegistrar.registerWithItem(name, factory, settings, new Item.Settings(), ItemGroupsME.NATURE_BLOCKS_CONTENTS);
    }
}
