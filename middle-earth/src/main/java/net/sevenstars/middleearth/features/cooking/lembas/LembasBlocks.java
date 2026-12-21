package net.sevenstars.middleearth.features.cooking.lembas;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.sound.BlockSoundGroup;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;
import net.sevenstars.middleearth.block.special.plants.WildCropBlock;

public class LembasBlocks {
    public static final Block LEMBAS_GRAIN_CROP = NatureBlockRegistryME.registerBlock("lembas_grain_crop", LembasGrainCropBlock::new,
            AbstractBlock.Settings.copy(Blocks.WHEAT), false);
    public static final Block WILD_LEMBAS_GRAIN = NatureBlockRegistryME.registerBlock("wild_lembas_grain", WildCropBlock::new,
            AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).sounds(BlockSoundGroup.CROP), true);
}
