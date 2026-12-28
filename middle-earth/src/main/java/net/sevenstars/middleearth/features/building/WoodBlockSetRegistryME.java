package net.sevenstars.middleearth.features.building;

import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;

import net.fabricmc.fabric.api.registry.StrippableBlockRegistry;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.MapColor;
import net.minecraft.block.TintedParticleLeavesBlock;
import net.minecraft.block.enums.NoteBlockInstrument;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.BlockSoundGroup;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.special.plants.BerryHollyLeavesBlock;
import net.sevenstars.middleearth.block.special.plants.CustomLeavesBlock;
import net.sevenstars.middleearth.features.building.sets.BlockSetRegistration;
import net.sevenstars.middleearth.features.building.sets.WoodBlockTypes;
import net.sevenstars.middleearth.features.building.sets.builders.WoodBlockSetBuilder;
import net.sevenstars.middleearth.datageneration.content.tags.ModdedStrippedLogs;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static net.sevenstars.middleearth.features.building.sets.BlockSetRegistration.getVanillaOrCreateNew;

public class WoodBlockSetRegistryME {
    public static final float WOOD_STRENGTH = 2.0f;
    public static final float WOOD_BLAST_RESISTANCE = 3.0f;
    public static final float LEAVES_STRENGTH = 0.1f;

    public static List<WoodBlockSetBuilder> woodSetsList = new ArrayList<>();

    public static WoodBlockSetBuilder OAK_SET = registerWoodSet(new WoodBlockSetBuilder("oak",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.OAK_TAN, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, Blocks.OAK_SAPLING)
            .vanilla(true)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.LEAVES));

    public static WoodBlockSetBuilder SPRUCE_SET = registerWoodSet(new WoodBlockSetBuilder("spruce",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.SPRUCE_BROWN, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, Blocks.SPRUCE_SAPLING)
            .vanilla(true)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.LEAVES));

    public static WoodBlockSetBuilder BIRCH_SET = registerWoodSet(new WoodBlockSetBuilder("birch",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.PALE_YELLOW, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, Blocks.BIRCH_SAPLING)
            .vanilla(true)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.LEAVES));

    public static WoodBlockSetBuilder JUNGLE_SET = registerWoodSet(new WoodBlockSetBuilder("jungle",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.DIRT_BROWN, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, Blocks.JUNGLE_SAPLING)
            .vanilla(true)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.LEAVES));

    public static WoodBlockSetBuilder ACACIA_SET = registerWoodSet(new WoodBlockSetBuilder("acacia",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.ORANGE, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, Blocks.ACACIA_SAPLING)
            .vanilla(true)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.LEAVES));

    public static WoodBlockSetBuilder DAK_OAK_SET = registerWoodSet(new WoodBlockSetBuilder("dark_oak",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.BROWN, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, Blocks.DARK_OAK_SAPLING)
            .vanilla(true)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.LEAVES));

    public static WoodBlockSetBuilder MANGROVE_SET = registerWoodSet(new WoodBlockSetBuilder("mangrove",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.RED, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, Blocks.MANGROVE_PROPAGULE)
            .vanilla(true)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.LEAVES));

    public static WoodBlockSetBuilder CHERRY_SET = registerWoodSet(new WoodBlockSetBuilder("cherry",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.TERRACOTTA_WHITE, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, Blocks.CHERRY_SAPLING)
            .vanilla(true)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.LEAVES));

    public static WoodBlockSetBuilder PALE_OAK_SET = registerWoodSet(new WoodBlockSetBuilder("pale_oak",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.OFF_WHITE, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, Blocks.PALE_OAK_SAPLING)
            .vanilla(true)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.LEAVES));

    public static WoodBlockSetBuilder BAMBOO = registerWoodSet(new WoodBlockSetBuilder("bamboo",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.OFF_WHITE, NoteBlockInstrument.BASS, BlockSoundGroup.BAMBOO_WOOD, Blocks.BAMBOO_SAPLING)
            .vanilla(true)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS));

    public static WoodBlockSetBuilder CRIMSON_SET = registerWoodSet(new WoodBlockSetBuilder("crimson",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.DULL_PINK, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, Blocks.CRIMSON_FUNGUS)
            .vanilla(true)
            .addToSet(WoodBlockTypes.NETHER_STEM_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_STEM_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS));

    public static WoodBlockSetBuilder WARPED_SET = registerWoodSet(new WoodBlockSetBuilder("warped",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.DARK_AQUA, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, Blocks.WARPED_FUNGUS)
            .vanilla(true)
            .addToSet(WoodBlockTypes.NETHER_STEM_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_STEM_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS));

    public static WoodBlockSetBuilder ASPEN_SET = registerWoodSet(new WoodBlockSetBuilder("aspen",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.SPRUCE_BROWN, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, NatureBlockRegistryME.ASPEN_SAPLING)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.LEAVES)
            .leavesColor(MapColor.YELLOW));

    public static WoodBlockSetBuilder BEECH_SET = registerWoodSet(new WoodBlockSetBuilder("beech",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.LIGHT_GRAY, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, NatureBlockRegistryME.BEECH_SAPLING).grayscaleLeaves()
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS)
            .addToSet(WoodBlockTypes.LEAVES)
            .leavesColor(MapColor.DARK_GREEN));

    public static WoodBlockSetBuilder DEADWOOD_SET = registerWoodSet(new WoodBlockSetBuilder("deadwood",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.LIGHT_GRAY, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, null)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS));

    public static WoodBlockSetBuilder LARCH_SET = registerWoodSet(new WoodBlockSetBuilder("larch",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.DIRT_BROWN, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, NatureBlockRegistryME.LARCH_SAPLING)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS)
            .addToSet(WoodBlockTypes.LEAVES));

    public static WoodBlockSetBuilder BLACK_LEBETHRON_SET = registerWoodSet(new WoodBlockSetBuilder("black_lebethron",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.BLACK, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, NatureBlockRegistryME.LEBETHRON_SAPLING)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS));

    public static WoodBlockSetBuilder WHITE_LEBETHRON_SET = registerWoodSet(new WoodBlockSetBuilder("white_lebethron",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.WHITE, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, NatureBlockRegistryME.WHITE_LEBETHRON_SAPLING)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS));

    public static WoodBlockSetBuilder CHESTNUT_SET = registerWoodSet(new WoodBlockSetBuilder("chestnut",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.TERRACOTTA_YELLOW, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, NatureBlockRegistryME.CHESTNUT_SAPLING)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS)
            .addToSet(WoodBlockTypes.LEAVES)
            .leavesColor(MapColor.PALE_GREEN));

    public static WoodBlockSetBuilder FIR_SET = registerWoodSet(new WoodBlockSetBuilder("fir",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.SPRUCE_BROWN, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, NatureBlockRegistryME.FIR_SAPLING)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS)
            .addToSet(WoodBlockTypes.LEAVES));

    public static WoodBlockSetBuilder HOLLY_SET = registerWoodSet(new WoodBlockSetBuilder("holly",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.WHITE_GRAY, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, NatureBlockRegistryME.HOLLY_SAPLING)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS)
            .addToSet(WoodBlockTypes.LEAVES));

    public static WoodBlockSetBuilder MALLORN_SET = registerWoodSet(new WoodBlockSetBuilder("mallorn",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.WHITE, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, NatureBlockRegistryME.MALLORN_SAPLING)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS)
            .addToSet(WoodBlockTypes.LEAVES));

    public static WoodBlockSetBuilder MAPLE_SET = registerWoodSet(new WoodBlockSetBuilder("maple",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.BROWN, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, NatureBlockRegistryME.MAPLE_SAPLING)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS)
            .addToSet(WoodBlockTypes.LEAVES)
            .leavesColor(MapColor.TERRACOTTA_LIME));

    public static WoodBlockSetBuilder SILVER_MAPLE_SET = registerWoodSet(new WoodBlockSetBuilder("silver_maple",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.OFF_WHITE, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, NatureBlockRegistryME.SILVER_MAPLE_SAPLING)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS));

    public static WoodBlockSetBuilder MIRKWOOD_SET = registerWoodSet(new WoodBlockSetBuilder("mirkwood",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.TERRACOTTA_BROWN, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, NatureBlockRegistryME.MIRKWOOD_SAPLING)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS)
            .addToSet(WoodBlockTypes.LEAVES)
            .leavesColor(MapColor.DARK_GREEN));

    public static WoodBlockSetBuilder PALM_SET = registerWoodSet(new WoodBlockSetBuilder("palm",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.DIRT_BROWN, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, NatureBlockRegistryME.PALM_SAPLING)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS)
            .addToSet(WoodBlockTypes.LEAVES));

    public static WoodBlockSetBuilder WHITE_PALM_SET = registerWoodSet(new WoodBlockSetBuilder("white_palm",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.OFF_WHITE, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, NatureBlockRegistryME.WHITE_PALM_SAPLING)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS));

    public static WoodBlockSetBuilder PINE_SET = registerWoodSet(new WoodBlockSetBuilder("pine",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.BROWN, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, NatureBlockRegistryME.PINE_SAPLING)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS)
            .addToSet(WoodBlockTypes.LEAVES));

    public static WoodBlockSetBuilder BLACK_PINE_SET = registerWoodSet(new WoodBlockSetBuilder("black_pine",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.TERRACOTTA_ORANGE, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, NatureBlockRegistryME.BLACK_PINE_SAPLING)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS)
            .addToSet(WoodBlockTypes.LEAVES));

    public static WoodBlockSetBuilder WHITE_SPRUCE_SET = registerWoodSet(new WoodBlockSetBuilder("white_spruce",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.SPRUCE_BROWN, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, NatureBlockRegistryME.WHITE_SPRUCE_SAPLING)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS)
            .addToSet(WoodBlockTypes.LEAVES));

    public static WoodBlockSetBuilder WILLOW_SET = registerWoodSet(new WoodBlockSetBuilder("willow",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.BROWN, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, NatureBlockRegistryME.WILLOW_SAPLING)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS)
            .addToSet(WoodBlockTypes.LEAVES)
            .leavesColor(MapColor.TERRACOTTA_GREEN));

    public static WoodBlockSetBuilder ROTTEN_SET = registerWoodSet(new WoodBlockSetBuilder("rotten",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.PALE_GREEN, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, null)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS));

    public static WoodBlockSetBuilder SCORCHED_SET = registerWoodSet(new WoodBlockSetBuilder("scorched",
            WOOD_STRENGTH, WOOD_BLAST_RESISTANCE, MapColor.BLACK, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, null)
            .addToSet(WoodBlockTypes.LOG_BLOCKS)
            .addToSet(WoodBlockTypes.STRIPPED_LOG_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.ROOFING_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS));

    public static WoodBlockSetBuilder MUSHROOM_SET = registerWoodSet(new WoodBlockSetBuilder("mushroom",
            2f, 0f, MapColor.WHITE_GRAY, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, null)
            .addToSet(WoodBlockTypes.MUSHROOM_STEM_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS));

    public static WoodBlockSetBuilder DARK_MUSHROOM_SET = registerWoodSet(new WoodBlockSetBuilder("dark_mushroom",
            2f, 0f, MapColor.TERRACOTTA_BLACK, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, null)
            .addToSet(WoodBlockTypes.MUSHROOM_STEM_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS));

    public static WoodBlockSetBuilder GRAY_MUSHROOM_SET = registerWoodSet(new WoodBlockSetBuilder("gray_mushroom",
            2f, 0f, MapColor.GRAY, NoteBlockInstrument.BASS, BlockSoundGroup.WOOD, null)
            .addToSet(WoodBlockTypes.MUSHROOM_STEM_BLOCKS)
            .addToSet(WoodBlockTypes.PLANK_BLOCKS)
            .addToSet(WoodBlockTypes.REDSTONE_BLOCKS)
            .addToSet(WoodBlockTypes.FURNITURE_BLOCKS)
            .addToSet(WoodBlockTypes.SHINGLE_BLOCKS));

    private static WoodBlockSetBuilder registerWoodSet(WoodBlockSetBuilder set) {
        List<ItemStack> item_group = ItemGroupsME.WOOD_BLOCKS_CONTENTS;
        boolean burns = !set.existingList.contains(WoodBlockTypes.NETHER_STEM_BLOCKS);

        set.existingList.forEach((woodStoneTypes) -> {
            switch (woodStoneTypes) {
                case LOG_BLOCKS -> {
                    set.logBlocks = BlockSetRegistration.createWoodSet(woodStoneTypes.getPrefix() + set.setName + woodStoneTypes.getSuffix(), set.hardness, set.blastResistance, set.mapColor, set.instrument, set.soundGroup, item_group);
                    ItemGroupsME.NATURE_BLOCKS_CONTENTS.add(set.logBlocks.log().asItem().getDefaultStack());
                }
                case MUSHROOM_STEM_BLOCKS -> {
                    set.mushroomStemBlocks = BlockSetRegistration.createMushroomStemSet(woodStoneTypes.getPrefix() + set.setName + woodStoneTypes.getSuffix(), set.hardness, set.blastResistance, set.mapColor, set.instrument, set.soundGroup, item_group);
                    ItemGroupsME.NATURE_BLOCKS_CONTENTS.add(set.mushroomStemBlocks.stem().asItem().getDefaultStack());
                }
                case NETHER_STEM_BLOCKS -> {
                    set.logBlocks = BlockSetRegistration.createStemSet(woodStoneTypes.getPrefix() + set.setName + woodStoneTypes.getSuffix(), set.hardness, set.blastResistance, set.mapColor, set.instrument, set.soundGroup, item_group);
                    ItemGroupsME.NATURE_BLOCKS_CONTENTS.add(set.logBlocks.log().asItem().getDefaultStack());
                }
                case STRIPPED_LOG_BLOCKS -> {
                    set.strippedLogBlocks = BlockSetRegistration.createWoodSet(woodStoneTypes.getPrefix() + set.setName + woodStoneTypes.getSuffix(), set.hardness, set.blastResistance, set.mapColor, set.instrument, set.soundGroup, item_group);
                    StrippableBlockRegistry.register(set.logBlocks.log(), set.strippedLogBlocks.log());
                    StrippableBlockRegistry.register(set.logBlocks.wood(), set.strippedLogBlocks.wood());
                    if (!set.vanilla) ModdedStrippedLogs.strippedLogs.add(set.strippedLogBlocks.log());
                }
                case STRIPPED_STEM_BLOCKS -> {
                    set.strippedLogBlocks = BlockSetRegistration.createStemSet(woodStoneTypes.getPrefix() + set.setName + woodStoneTypes.getSuffix(), set.hardness, set.blastResistance, set.mapColor, set.instrument, set.soundGroup, item_group);
                    StrippableBlockRegistry.register(set.logBlocks.log(), set.strippedLogBlocks.log());
                    StrippableBlockRegistry.register(set.logBlocks.wood(), set.strippedLogBlocks.wood());
                    if (!set.vanilla) ModdedStrippedLogs.strippedLogs.add(set.strippedLogBlocks.log());
                }
                case PLANK_BLOCKS ->
                        set.planksBlocks = BlockSetRegistration.createPlanksSet(woodStoneTypes.getPrefix() + set.setName + woodStoneTypes.getSuffix(), set.hardness, set.blastResistance, set.mapColor, set.instrument, set.soundGroup, item_group, burns);
                case REDSTONE_BLOCKS ->
                        set.redstoneBlocks = BlockSetRegistration.createWoodRedstoneSet(woodStoneTypes.getPrefix() + set.setName + woodStoneTypes.getSuffix(), set.hardness, set.blastResistance, set.mapColor, set.soundGroup, set.planksBlocks.base(), item_group);
                case FURNITURE_BLOCKS -> {
                    set.furnitureBlocks = BlockSetRegistration.createWoodFurnitureSet(woodStoneTypes.getPrefix() + set.setName + woodStoneTypes.getSuffix(), set.hardness, set.blastResistance, set.mapColor, set.soundGroup, set.planksBlocks.base(), item_group, burns);
                    ItemGroupsME.DECORATIVES_BLOCKS_CONTENT.add(set.furnitureBlocks.stool().asItem().getDefaultStack());
                    ItemGroupsME.DECORATIVES_BLOCKS_CONTENT.add(set.furnitureBlocks.bench().asItem().getDefaultStack());
                    ItemGroupsME.DECORATIVES_BLOCKS_CONTENT.add(set.furnitureBlocks.table().asItem().getDefaultStack());
                    ItemGroupsME.DECORATIVES_BLOCKS_CONTENT.add(set.furnitureBlocks.chair().asItem().getDefaultStack());
                    ItemGroupsME.DECORATIVES_BLOCKS_CONTENT.add(set.furnitureBlocks.ladder().asItem().getDefaultStack());
                }
                case ROOFING_BLOCKS -> {
                    set.roofingBlocks = BlockSetRegistration.createRegularSet(woodStoneTypes.getPrefix() + set.setName + woodStoneTypes.getSuffix(), set.hardness, set.blastResistance, set.mapColor, set.instrument, set.soundGroup, false, item_group, false);
                    if (burns) BlockSetRegistration.registerBurnableWood(set.roofingBlocks);
                }
                case SHINGLE_BLOCKS -> {
                    set.shinglesBlocks = BlockSetRegistration.createRegularSet(woodStoneTypes.getPrefix() + set.setName + woodStoneTypes.getSuffix(), set.hardness, set.blastResistance, set.mapColor, set.instrument, set.soundGroup, false, item_group, false);
                    if (burns) BlockSetRegistration.registerBurnableWood(set.shinglesBlocks);
                }
                case LEAVES -> {
                    Function<AbstractBlock.Settings, Block> factory = switch (set.setName) {
                        case "mallorn" -> settings -> new CustomLeavesBlock(0.01F, settings, false);
                        case "holly" -> settings -> new BerryHollyLeavesBlock(0.01F, settings);
                        // Palm fronds only touch the crown and each other diagonally
                        case "palm", "white_palm" -> settings -> new CustomLeavesBlock(0.01F, settings, true);
                        default -> settings -> new TintedParticleLeavesBlock(0.01F, settings);
                    };
                    MapColor leavesColor = set.setName.equals("mallorn") || set.setName.equals("holly") ? MapColor.YELLOW : set.leavesMapColor;
                    set.leaves = getVanillaOrCreateNew(woodStoneTypes.getPrefix() + set.setName + woodStoneTypes.getSuffix(), factory,
                            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).mapColor(leavesColor).sounds(BlockSoundGroup.GRASS).burnable(), item_group);
                }
            }
        });

        woodSetsList.add(set);

        return set;
    }

    public static void registerModBlockSets() {
        MiddleEarth.LOGGER.logDebugMsg("Registering Wood Block Sets for " + MiddleEarth.MOD_ID);
    }
}
