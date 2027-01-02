package net.sevenstars.middleearth.features.farming;

import net.minecraft.block.*;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;
import net.sevenstars.middleearth.features.farming.block.crop.BellpepperCropBlock;
import net.sevenstars.middleearth.features.farming.block.crop.PipeweedCropBlock;
import net.sevenstars.middleearth.features.farming.block.crop.SeededCropBlock;
import net.sevenstars.middleearth.features.farming.block.crop.TomatoCropBlock;

public class FarmingBlocks {
    public static final Block TOMATO_CROP = NatureBlockRegistryME.registerBlock("tomato_crop",
            settings -> new TomatoCropBlock(() -> FarmingItems.TOMATO_SEEDS, settings), AbstractBlock.Settings.copy(Blocks.POTATOES), false);

    public static final Block BELL_PEPPER_CROP = NatureBlockRegistryME.registerBlock("bell_pepper_crop",
            settings -> new BellpepperCropBlock(() -> FarmingItems.BELL_PEPPER_SEEDS, settings), AbstractBlock.Settings.copy(Blocks.POTATOES), false);

    public static final Block CUCUMBER_CROP = NatureBlockRegistryME.registerBlock("cucumber_crop",
            settings -> new SeededCropBlock(() -> FarmingItems.CUCUMBER_SEEDS, settings), AbstractBlock.Settings.copy(Blocks.POTATOES), false);

    public static final Block FLAX_CROP = NatureBlockRegistryME.registerBlock("flax_crop",
            settings -> new SeededCropBlock(() -> FarmingItems.FLAX_SEEDS, settings), AbstractBlock.Settings.copy(Blocks.POTATOES), false);

    public static final Block GARLIC_CROP = NatureBlockRegistryME.registerBlock("garlic_crop",
            settings -> new SeededCropBlock(() -> FarmingItems.GARLIC, settings), AbstractBlock.Settings.copy(Blocks.POTATOES), false);

    public static final Block LEEK_CROP = NatureBlockRegistryME.registerBlock("leek_crop",
            settings -> new SeededCropBlock(() -> FarmingItems.LEEK, settings), AbstractBlock.Settings.copy(Blocks.POTATOES), false);

    public static final Block LETTUCE_CROP = NatureBlockRegistryME.registerBlock("lettuce_crop",
            settings -> new SeededCropBlock(() -> FarmingItems.LETTUCE_SEEDS, settings), AbstractBlock.Settings.copy(Blocks.POTATOES), false);

    public static final Block ONION_CROP = NatureBlockRegistryME.registerBlock("onion_crop",
            settings -> new SeededCropBlock(() -> FarmingItems.ONION, settings), AbstractBlock.Settings.copy(Blocks.POTATOES), false);

    public static final Block PIPEWEED_CROP = NatureBlockRegistryME.registerBlock("pipeweed_crop",
            settings -> new PipeweedCropBlock(() -> FarmingItems.PIPEWEED_SEEDS, settings), AbstractBlock.Settings.copy(Blocks.POTATOES), false);
}
