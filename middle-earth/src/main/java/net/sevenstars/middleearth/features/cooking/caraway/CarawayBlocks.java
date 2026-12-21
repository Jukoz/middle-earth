package net.sevenstars.middleearth.features.cooking.caraway;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.sound.BlockSoundGroup;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;
import net.sevenstars.middleearth.block.special.plants.WildCropBlock;

public class CarawayBlocks {
    public static final Block CARAWAY_CROP = NatureBlockRegistryME.registerBlock("caraway_crop", CarawayCropBlock::new,
            AbstractBlock.Settings.copy(Blocks.BEETROOTS), false);
    public static final Block WILD_CARAWAY = NatureBlockRegistryME.registerBlock("wild_caraway", WildCropBlock::new,
            AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).sounds(BlockSoundGroup.CROP), true);
}
