package net.sevenstars.middleearth.block.registration;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.ColoredFallingBlock;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.ColorCode;
import net.sevenstars.middleearth.block.special.LayersBlock;
import net.sevenstars.middleearth.features.building.StoneBlockSetRegistryME;
import net.sevenstars.middleearth.features.building.sets.builders.StoneBlockSetBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** A gravel and gravel layer for each stone, and which gravel lies over which rock. */
public final class StoneGravelsME {
    public record Gravel(Block gravel, Block layer, Supplier<StoneBlockSetBuilder> set, Block vanillaRock) {}

    public static final List<Gravel> ALL = new ArrayList<>();
    private static volatile Map<Block, Block> byRock;

    public static final Gravel DOLOMITE = add("dolomite", 0x797972, () -> StoneBlockSetRegistryME.DOLOMITE_SET, null);
    public static final Gravel SLATE = add("slate", 0x6A6A6C, () -> StoneBlockSetRegistryME.SLATE_SET, null);
    public static final Gravel NURGON = add("nurgon", 0x38383D, () -> StoneBlockSetRegistryME.NURGON_SET, null);
    public static final Gravel MEDGON = add("medgon", 0x2A2527, () -> StoneBlockSetRegistryME.MEDGON_SET, null);
    public static final Gravel CHALK = add("chalk", 0xE4E0D7, () -> StoneBlockSetRegistryME.CHALK_SET, null);
    public static final Gravel GNEISS = add("gneiss", 0x8B8381, () -> StoneBlockSetRegistryME.GNEISS_SET, null);
    public static final Gravel ZIGILABAN = add("zigilaban", 0xA79FA0, () -> StoneBlockSetRegistryME.ZIGILABAN_SET, null);
    public static final Gravel GALONN = add("galonn", 0xA89A83, () -> StoneBlockSetRegistryME.GALONN_SET, null);
    public static final Gravel LIMESTONE = add("limestone", 0x93886C, () -> StoneBlockSetRegistryME.LIMESTONE_SET, null);
    public static final Gravel IZHERABAN = add("izheraban", 0x918D7D, () -> StoneBlockSetRegistryME.IZHERABAN_SET, null);
    public static final Gravel TRAVERTINE = add("travertine", 0xC6B493, () -> StoneBlockSetRegistryME.TRAVERTINE_SET, null);
    public static final Gravel GABBRO = add("gabbro", 0x6F665B, () -> StoneBlockSetRegistryME.GABBRO_SET, null);
    public static final Gravel PUMICE = add("pumice", 0x292222, () -> StoneBlockSetRegistryME.PUMICE_SET, null);
    public static final Gravel KHAGALABAN = add("khagalaban", 0x62697D, () -> StoneBlockSetRegistryME.KHAGALABAN_SET, null);
    public static final Gravel BLUE_TUFF = add("blue_tuff", 0x71707A, () -> StoneBlockSetRegistryME.BLUE_TUFF_SET, null);
    public static final Gravel SCHIST = add("schist", 0x61656A, () -> StoneBlockSetRegistryME.SCHIST_SET, null);
    public static final Gravel IRONSTONE = add("ironstone", 0x653E26, () -> StoneBlockSetRegistryME.IRONSTONE_SET, null);
    public static final Gravel HEMATITE = add("hematite", 0x82452D, () -> StoneBlockSetRegistryME.HEMATITE_SET, null);
    public static final Gravel GREEN_TUFF = add("green_tuff", 0x657060, () -> StoneBlockSetRegistryME.GREEN_TUFF_SET, null);
    public static final Gravel JADEITE = add("jadeite", 0x316341, () -> StoneBlockSetRegistryME.JADEITE_SET, null);
    public static final Gravel QUARTZITE = add("quartzite", 0xDDB6AA, () -> StoneBlockSetRegistryME.QUARTZITE_SET, null);
    public static final Gravel BURZULABAN = add("burzulaban", 0x8A533F, () -> StoneBlockSetRegistryME.BURZULABAN_SET, null);
    public static final Gravel ARENITE = add("arenite", 0x857A68, () -> StoneBlockSetRegistryME.ARENITE_SET, null);
    public static final Gravel GRANITE = add("granite", 0x976654, () -> StoneBlockSetRegistryME.GRANITE_SET, Blocks.GRANITE);
    public static final Gravel DIORITE = add("diorite", 0xB9B9B9, () -> StoneBlockSetRegistryME.DIORITE_SET, Blocks.DIORITE);
    public static final Gravel ANDESITE = add("andesite", 0x868687, () -> StoneBlockSetRegistryME.ANDESITE_SET, Blocks.ANDESITE);
    public static final Gravel CALCITE = add("calcite", 0xDEDFDB, () -> StoneBlockSetRegistryME.CALCITE_SET, Blocks.CALCITE);
    public static final Gravel DEEPSLATE = add("deepslate", 0x515154, () -> StoneBlockSetRegistryME.DEEPSLATE_SET, Blocks.DEEPSLATE);
    public static final Gravel TUFF = add("tuff", 0x6C6D66, () -> StoneBlockSetRegistryME.TUFF_SET, Blocks.TUFF);
    public static final Gravel BASALT = add("basalt", 0x4A4A4F, () -> StoneBlockSetRegistryME.BASALT_SET, Blocks.BASALT);
    public static final Gravel BLACKSTONE = add("blackstone", 0x282126, () -> StoneBlockSetRegistryME.BLACKSTONE_SET, Blocks.BLACKSTONE);
    public static final Gravel DRIPSTONE = add("dripstone", 0x886C5C, () -> StoneBlockSetRegistryME.DRIPSTONE_SET, Blocks.DRIPSTONE_BLOCK);

    private static Gravel add(String stone, int dust, Supplier<StoneBlockSetBuilder> set, Block vanillaRock) {
        String name = stone + "_gravel";
        Block gravel = BlockRegistryME.registerMiscBlock(name,
                settings -> new ColoredFallingBlock(new ColorCode(dust), settings),
                AbstractBlock.Settings.copy(Blocks.GRAVEL).strength(BlockRegistryME.DIRT_STRENGTH).sounds(BlockSoundGroup.GRAVEL), false);
        Block layer = BlockRegistryME.registerMiscBlock(name + "_layer",
                settings -> new LayersBlock(settings, gravel), AbstractBlock.Settings.copy(gravel), false);
        Gravel g = new Gravel(gravel, layer, set, vanillaRock);
        ALL.add(g);
        return g;
    }

    /** The gravel of this rock, or null when the rock has none. */
    public static Block gravelFor(Block rock) {
        Map<Block, Block> map = byRock;
        if (map == null) {
            Map<Block, Block> built = new HashMap<>();
            for (Gravel g : ALL) {
                if (g.vanillaRock() != null) built.put(g.vanillaRock(), g.gravel());
                StoneBlockSetBuilder set = g.set().get();
                if (set != null && set.baseBlocks != null) built.put(set.baseBlocks.base(), g.gravel());
            }
            map = Map.copyOf(built);
            byRock = map;
        }
        return map.get(rock);
    }

    public static void register() {
    }

    private StoneGravelsME() {
    }
}
