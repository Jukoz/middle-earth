package net.sevenstars.middleearth.features.cooking.barley;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.sound.BlockSoundGroup;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;
import net.sevenstars.middleearth.block.special.plants.WildCropBlock;

public class BarleyBlocks {
    public static final Block BARLEY_CROP = NatureBlockRegistryME.registerBlock("barley_crop", BarleyCropBlock::new,
            AbstractBlock.Settings.copy(Blocks.WHEAT), false);
    public static final Block WILD_BARLEY = NatureBlockRegistryME.registerBlock("wild_barley", WildCropBlock::new,
            AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).sounds(BlockSoundGroup.CROP), true);
}
