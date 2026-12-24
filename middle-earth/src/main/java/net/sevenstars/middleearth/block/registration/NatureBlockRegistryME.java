package net.sevenstars.middleearth.block.registration;

import net.sevenstars.middleearth.features.building.WoodBlockSetRegistryME;
import net.sevenstars.middleearth.block.special.plants.FruitLeavesBlock;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.FruitTrees;
import net.sevenstars.middleearth.features.cooking.CookingItems;
import net.sevenstars.middleearth.block.special.plants.SpiceLeavesBlock;
import net.minecraft.block.MapColor;
import net.sevenstars.middleearth.block.special.plants.AeglosBlock;
import net.sevenstars.middleearth.block.special.plants.SeregonBlock;
import net.sevenstars.middleearth.block.special.plants.NightshadeBushBlock;
import net.sevenstars.middleearth.features.farming.block.crop.BellpepperCropBlock;
import net.sevenstars.middleearth.features.farming.block.crop.CucumberCropBlock;
import net.sevenstars.middleearth.features.farming.block.crop.FlaxCropBlock;
import net.sevenstars.middleearth.features.farming.block.crop.GarlicCropBlock;
import net.sevenstars.middleearth.features.farming.block.crop.LeekCropBlock;
import net.sevenstars.middleearth.features.farming.block.crop.LettuceCropBlock;
import net.sevenstars.middleearth.features.farming.block.crop.OnionCropBlock;
import net.sevenstars.middleearth.features.farming.block.crop.PipeweedCropBlock;
import net.sevenstars.middleearth.features.farming.block.crop.TomatoCropBlock;

import net.sevenstars.middleearth.common.registration.RegistrationLists;
import net.minecraft.block.piston.PistonBehavior;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.special.*;
import net.sevenstars.middleearth.block.special.hangingstuff.CustomHangingBlock;
import net.sevenstars.middleearth.block.special.hangingstuff.HangingCobwebBlock;
import net.sevenstars.middleearth.block.special.plants.*;
import net.sevenstars.middleearth.block.special.saplings.VariantSaplingBlock;
import net.sevenstars.middleearth.block.special.saplings.WeightedSaplingBlock;
import net.sevenstars.middleearth.block.special.shelobiteeggs.ShelobiteLarvaEggBlock;
import net.sevenstars.middleearth.block.special.shelobiteeggs.ShelobiteLarvaEggHangingBlock;
import net.sevenstars.middleearth.datageneration.content.TranslationEntries;
import net.sevenstars.middleearth.datageneration.content.tags.Saplings;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;
import net.sevenstars.middleearth.registries.RegistryAliasesME;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.TreeConfiguredFeatureRegistryME;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.MushroomTreeConfiguredFeatureRegistryME;
import net.minecraft.block.*;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.DyeColor;
import net.minecraft.util.Identifier;
import net.minecraft.world.gen.feature.ConfiguredFeature;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

import static net.sevenstars.middleearth.features.building.WoodBlockSetRegistryME.LEAVES_STRENGTH;
import net.minecraft.block.enums.NoteBlockInstrument;
import net.sevenstars.middleearth.block.special.gems.GemOreBlock;

public class NatureBlockRegistryME {

    /** A gem hidden in the rock, disguised as its stone; no block item (see GemOreBlock). */
    public static final Block GEM_ORE = registerBlock("gem_ore", GemOreBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.STONE_GRAY)
                    .instrument(NoteBlockInstrument.BASEDRUM).requiresTool().strength(3.0F, 6.0F)
                    // A faint glow to go with the glint; particles can't light the world themselves.
                    .luminance(state -> 2).sounds(BlockSoundGroup.STONE), false);

    public static final Block MORGUL_IVY = registerBlock("morgul_ivy",
            GlowLichenBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.LICHEN_GREEN).replaceable().noCollision().strength(0.2f).sounds(BlockSoundGroup.GLOW_LICHEN)
                    .mapColor(DyeColor.GREEN).luminance(GlowLichenBlock.getLuminanceSupplier(5)).burnable(), true);

    public static final Block CORRUPTED_MOSS_CARPET = registerBlock("corrupted_moss_carpet",
            CarpetBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.GREEN).strength(0.1f).sounds(BlockSoundGroup.MOSS_CARPET), true);

    public static final Block CORRUPTED_MOSS_BLOCK = registerBlock("corrupted_moss_block",
            Block::new, AbstractBlock.Settings.create().mapColor(MapColor.GREEN).strength(0.1f).sounds(BlockSoundGroup.MOSS_BLOCK), true);

    public static final Block CORRUPTED_MOSS = registerBlock("corrupted_moss",
            GlowLichenBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.LICHEN_GREEN).replaceable().noCollision().strength(0.2f).sounds(BlockSoundGroup.GLOW_LICHEN)
                    .mapColor(DyeColor.GREEN).burnable(), true);

    public static final Block MOSS = registerBlock("moss",
            GlowLichenBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.LICHEN_GREEN).replaceable().noCollision().strength(0.2f).sounds(BlockSoundGroup.GLOW_LICHEN)
                    .mapColor(DyeColor.GREEN).burnable(), true);

    public static final Block FOREST_MOSS = registerBlock("forest_moss",
            GlowLichenBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.LICHEN_GREEN).replaceable().noCollision().strength(0.2f).sounds(BlockSoundGroup.GLOW_LICHEN)
                    .mapColor(DyeColor.GREEN).burnable(), true);

    public static final Block FOREST_MOSS_CARPET = registerBlock("forest_moss_carpet",
            CarpetBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.GREEN).strength(0.1f).sounds(BlockSoundGroup.MOSS_CARPET), true);
    public static final Block GLOWMOSS_CARPET = registerBlock("glowmoss_carpet",
            CarpetBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.CYAN).strength(0.1f).sounds(BlockSoundGroup.MOSS_CARPET).luminance(state -> 6), true);

    public static final Block FOREST_MOSS_BLOCK = registerBlock("forest_moss_block",
            Block::new, AbstractBlock.Settings.create().mapColor(MapColor.GREEN).strength(0.1f).sounds(BlockSoundGroup.MOSS_BLOCK), true);

    public static final Block OLD_PODZOL = registerBlock("old_podzol",
            Block::new, AbstractBlock.Settings.create().mapColor(MapColor.SPRUCE_BROWN).strength(0.5F).sounds(BlockSoundGroup.GRAVEL), true);

    public static final Block LORIEN_PODZOL = registerBlock("lorien_podzol",
            Block::new, AbstractBlock.Settings.create().mapColor(MapColor.SPRUCE_BROWN).strength(0.5F).sounds(BlockSoundGroup.GRAVEL), true);

    public static final Block BLUE_FESCUE = registerBlock("blue_fescue",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block BROWN_GRASS = registerBlock("brown_grass",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block DYING_GRASS = registerBlock("dying_grass",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block GRIM_GRASS = registerBlock("grim_grass",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block MEADOWGRASS = registerBlock("meadowgrass",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block SPARSE_GRASS = registerBlock("sparse_grass",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block TEMPERATE_GRASS = registerBlock("temperate_grass",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block GRASS_TUFT = registerBlock("grass_tuft",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block HEATHER = registerBlock("heather",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block RED_HEATHER = registerBlock("red_heather",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block DEAD_HEATHER = registerBlock("dead_heather",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block DRY_HEATHER = registerBlock("dry_heather",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block HEATH = registerBlock("heath",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);

    public static final Block WHEATGRASS = registerBlock("wheatgrass",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block WILDERGRASS = registerBlock("wildergrass",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);

    public static final Block MISTWEED = registerBlock("mistweed",
            MistweedPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);

    public static final Block SEDUM = registerBlock("sedum",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block ORANGE_SEDUM = registerBlock("orange_sedum",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block RED_SEDUM = registerBlock("red_sedum",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block YELLOW_SEDUM = registerBlock("yellow_sedum",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);

    public static final Block GREEN_SHRUB = registerBlock("green_shrub",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block SMALL_DRY_SHRUB = registerBlock("small_dry_shrub",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);

    public static final Block BEACH_GRASS = registerBlock("beach_grass",
            DesertPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block COASTAL_PANIC_GRASS = registerBlock("coastal_panic_grass",
            DesertPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);

    public static final Block SHRIVELED_SHRUB = registerBlock("shriveled_shrub",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.DEAD_BUSH).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.BROWN), true);

    public static final Block CAMPION = registerBlock("campion",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.BROWN), true);
    public static final Block BLUE_BIGLEAF_HYDRANGEA = registerBlock("blue_bigleaf_hydrangea",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.BROWN), true);
    public static final Block PINK_BIGLEAF_HYDRANGEA = registerBlock("pink_bigleaf_hydrangea",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.BROWN), true);
    public static final Block WHITE_BIGLEAF_HYDRANGEA = registerBlock("white_bigleaf_hydrangea",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.BROWN), true);
    public static final Block DEAD_HEATHER_BUSH = registerBlock("dead_heather_bush",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.BROWN), true);
    public static final Block DRY_HEATHER_BUSH = registerBlock("dry_heather_bush",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.BROWN), true);
    public static final Block DEAD_RUSHES = registerBlock("dead_rushes",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.BROWN), true);
    public static final Block FALSE_OATGRASS = registerBlock("false_oatgrass",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.BROWN), true);
    public static final Block HEATHER_BUSH = registerBlock("heather_bush",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.BROWN), true);
    public static final Block LARGE_BLUE_FESCUE = registerBlock("large_blue_fescue",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.BROWN), true);
    public static final Block LARGE_BUSH = registerBlock("large_bush",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.BROWN), true);
    public static final Block LARGE_SHRIVELED_SHRUB = registerBlock("large_shriveled_shrub",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.BROWN), true);
    public static final Block RED_HEATHER_BUSH = registerBlock("red_heather_bush",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.BROWN), true);
    public static final Block RUSHES = registerBlock("rushes",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.BROWN), true);
    public static final Block WILD_GRASS = registerBlock("wild_grass",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);

    public static final Block BRACKEN = registerBlock("bracken",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block GIANT_BUTTERBUR = registerBlock("giant_butterbur",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XZ)
                    .mapColor(DyeColor.GREEN), true);

    public static final Block NETTLES = registerBlock("nettles",
            PricklyPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block THISTLE = registerBlock("thistle",
            PricklyPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);

    public static final Block ATHELAS = registerBlock("athelas",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block BRAMBLES_OF_MORDOR = registerBlock("brambles_of_mordor",
            MordorPricklyPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block ELANOR = registerBlock("elanor",
            (settings) -> new FlowerBlock(StatusEffects.GLOWING, 3, settings), AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly()
                    .sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ).mapColor(DyeColor.GREEN), true);
    public static final Block MALLOS = registerBlock("mallos",
            (settings) -> new FlowerBlock(StatusEffects.GLOWING, 3, settings), AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly()
                    .sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ).mapColor(DyeColor.GREEN), true);
    public static final Block NIPHREDIL = registerBlock("niphredil",
            (settings) -> new FlowerBlock(StatusEffects.GLOWING, 3, settings), AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly()
                    .sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ).mapColor(DyeColor.GREEN), true);
    public static final Block SIMBELMYNE = registerBlock("simbelmyne",
            (settings) -> new FlowerBlock(StatusEffects.GLOWING, 3, settings), AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly()
                    .sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ).mapColor(DyeColor.GREEN), true);

    public static final Block TAN_SHRUB = registerBlock("tan_shrub",
            DesertPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);

    public static final Block BLUE_GENTIAN = registerBlock("blue_gentian",
            (settings) -> new FlowerBlock(StatusEffects.SATURATION, 0, settings), AbstractBlock.Settings.copy(Blocks.DANDELION), true);
    public static final Block GREEN_JEWEL_CORNFLOWER = registerBlock("green_jewel_cornflower",
            (settings) -> new FlowerBlock(StatusEffects.SATURATION, 0, settings), AbstractBlock.Settings.copy(Blocks.DANDELION), true);
    public static final Block NOBLEWHITE = registerBlock("noblewhite",
            (settings) -> new FlowerBlock(StatusEffects.SATURATION, 0, settings), AbstractBlock.Settings.copy(Blocks.DANDELION), true);
    public static final Block YELLOW_FLOWER = registerBlock("yellow_flower",
            (settings) -> new FlowerBlock(StatusEffects.FIRE_RESISTANCE, 0, settings), AbstractBlock.Settings.copy(Blocks.DANDELION), true);

    public static final Block LIGHT_BLUE_FLOWERS = registerBlock("light_blue_flowers",
            (settings) -> new FlowerBlock(StatusEffects.SATURATION, 0, settings), AbstractBlock.Settings.copy(Blocks.DANDELION), true);
    public static final Block MAGENTA_FLOWERS = registerBlock("magenta_flowers",
            (settings) -> new FlowerBlock(StatusEffects.SATURATION, 0, settings), AbstractBlock.Settings.copy(Blocks.DANDELION), true);
    public static final Block ORANGE_FLOWERS = registerBlock("orange_flowers",
            (settings) -> new FlowerBlock(StatusEffects.SATURATION, 0, settings), AbstractBlock.Settings.copy(Blocks.DANDELION), true);
    public static final Block PINK_FLOWERS = registerBlock("pink_flowers",
            (settings) -> new FlowerBlock(StatusEffects.SATURATION, 0, settings), AbstractBlock.Settings.copy(Blocks.DANDELION), true);
    public static final Block PURPLE_FLOWERS = registerBlock("purple_flowers",
            (settings) -> new FlowerBlock(StatusEffects.SATURATION, 0, settings), AbstractBlock.Settings.copy(Blocks.DANDELION), true);
    public static final Block RED_FLOWERS = registerBlock("red_flowers",
            (settings) -> new FlowerBlock(StatusEffects.SATURATION, 0, settings), AbstractBlock.Settings.copy(Blocks.DANDELION), true);
    public static final Block WHITE_FLOWERS = registerBlock("white_flowers",
            (settings) -> new FlowerBlock(StatusEffects.SATURATION, 0, settings), AbstractBlock.Settings.copy(Blocks.DANDELION), true);
    public static final Block YELLOW_FLOWERS = registerBlock("yellow_flowers",
            (settings) -> new FlowerBlock(StatusEffects.SATURATION, 0, settings), AbstractBlock.Settings.copy(Blocks.DANDELION), true);

    public static final Block BLUE_LAVENDER = registerBlock("blue_lavender",
            (settings) -> new FlowerBlock(StatusEffects.SATURATION, 0, settings), AbstractBlock.Settings.copy(Blocks.DANDELION), true);
    public static final Block LAVENDER = registerBlock("lavender",
            (settings) -> new FlowerBlock(StatusEffects.SATURATION, 0, settings), AbstractBlock.Settings.copy(Blocks.DANDELION), true);
    public static final Block WHITE_LAVENDER = registerBlock("white_lavender",
            (settings) -> new FlowerBlock(StatusEffects.SATURATION, 0, settings), AbstractBlock.Settings.copy(Blocks.DANDELION), true);
    public static final Block YELLOW_TROLLIUS = registerBlock("yellow_trollius",
            (settings) -> new FlowerBlock(StatusEffects.SATURATION, 0, settings), AbstractBlock.Settings.copy(Blocks.DANDELION), true);

    public static final Block HOBBIT_SUNFLOWERS = registerBlock("hobbit_sunflowers",
            RotatableTallFlowerBlock::new, AbstractBlock.Settings.copy(Blocks.SUNFLOWER), true);

    public static final Block HOGWEED = registerBlock("hogweed",
            TallPlantBlock::new, AbstractBlock.Settings.copy(Blocks.TALL_GRASS).breakInstantly(), true);
    public static final Block SHORT_HOGWEED = registerBlock("short_hogweed",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS), true);

    public static final Block AZALEA_FLOWER_GROWTH = registerBlock("azalea_flower_growth",
            GlowLichenBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.LICHEN_GREEN).replaceable().noCollision().strength(0.2f).sounds(BlockSoundGroup.GLOW_LICHEN)
                    .mapColor(DyeColor.GREEN).burnable(), true);
    public static final Block DRY_GROWTH = registerBlock("dry_growth",
            GlowLichenBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.LICHEN_GREEN).replaceable().noCollision().strength(0.2f).sounds(BlockSoundGroup.GLOW_LICHEN)
                    .mapColor(DyeColor.GREEN).burnable(), true);
    public static final Block GREEN_GROWTH = registerBlock("green_growth",
            GlowLichenBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.LICHEN_GREEN).replaceable().noCollision().strength(0.2f).sounds(BlockSoundGroup.GLOW_LICHEN)
                    .mapColor(DyeColor.GREEN).burnable(), true);
    public static final Block IVY_GROWTH = registerBlock("ivy_growth",
            GlowLichenBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.LICHEN_GREEN).replaceable().noCollision().strength(0.2f).sounds(BlockSoundGroup.GLOW_LICHEN)
                    .mapColor(DyeColor.GREEN).burnable(), true);
    public static final Block LILAC_FLOWER_GROWTH = registerBlock("lilac_flower_growth",
            GlowLichenBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.LICHEN_GREEN).replaceable().noCollision().strength(0.2f).sounds(BlockSoundGroup.GLOW_LICHEN)
                    .mapColor(DyeColor.GREEN).burnable(), true);
    public static final Block PINK_FLOWER_GROWTH = registerBlock("pink_flower_growth",
            GlowLichenBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.LICHEN_GREEN).replaceable().noCollision().strength(0.2f).sounds(BlockSoundGroup.GLOW_LICHEN)
                    .mapColor(DyeColor.GREEN).burnable(), true);
    public static final Block RED_FLOWER_GROWTH = registerBlock("red_flower_growth",
            GlowLichenBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.LICHEN_GREEN).replaceable().noCollision().strength(0.2f).sounds(BlockSoundGroup.GLOW_LICHEN)
                    .mapColor(DyeColor.GREEN).burnable(), true);
    public static final Block THORNY_GROWTH = registerBlock("thorny_growth",
            ThornyGrowthBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.LICHEN_GREEN).replaceable().noCollision().strength(0.2f).sounds(BlockSoundGroup.GLOW_LICHEN)
                    .mapColor(DyeColor.GREEN).burnable(), true);
    public static final Block WHITE_FLOWER_GROWTH = registerBlock("white_flower_growth",
            GlowLichenBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.LICHEN_GREEN).replaceable().noCollision().strength(0.2f).sounds(BlockSoundGroup.GLOW_LICHEN)
                    .mapColor(DyeColor.GREEN).burnable(), true);
    public static final Block YELLOW_FLOWER_GROWTH = registerBlock("yellow_flower_growth",
            GlowLichenBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.LICHEN_GREEN).replaceable().noCollision().strength(0.2f).sounds(BlockSoundGroup.GLOW_LICHEN)
                    .mapColor(DyeColor.GREEN).burnable(), true);

    public static final Block CLOVERS = registerBlock("clovers",
            FlowerbedBlock::new, AbstractBlock.Settings.copy(Blocks.PINK_PETALS), true);

    public static final Block SHORT_DEAD_RUSHES = registerBlock("short_dead_rushes",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block SHORT_RUSHES = registerBlock("short_rushes",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block SHORT_REEDS = registerBlock("short_reeds",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);

    public static final Block SHORT_CATTAILS = registerBlock("short_cattails",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(MapColor.TERRACOTTA_BROWN), true);
    public static final Block SHORT_BULRUSH = registerBlock("short_bulrush",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(MapColor.TERRACOTTA_BROWN), true);

    public static final Block TALL_CATTAILS = registerBlock("tall_cattails",
            (settings) -> new CustomWaterloggableTallPlantBlock(settings, false), AbstractBlock.Settings.copy(Blocks.TALL_GRASS).breakInstantly(), true);
    public static final Block TALL_BULRUSH = registerBlock("tall_bulrush",
            (settings) -> new CustomWaterloggableTallPlantBlock(settings, false), AbstractBlock.Settings.copy(Blocks.TALL_GRASS).breakInstantly(), true);

    public static final Block SMALL_LILY_PADS = registerBlock("small_lily_pads",
            LilyPadBlock::new, AbstractBlock.Settings.copy(Blocks.LILY_PAD).noCollision(), false);
    public static final Block SMALL_FLOWERING_LILY_PADS = registerBlock("small_flowering_lily_pads",
            LilyPadBlock::new, AbstractBlock.Settings.copy(Blocks.LILY_PAD).noCollision(), false);
    public static final Block LILY_PADS = registerBlock("lily_pads",
            LilyPadBlock::new, AbstractBlock.Settings.copy(Blocks.LILY_PAD).noCollision(), false);
    public static final Block FLOWERING_LILY_PADS = registerBlock("flowering_lily_pads",
            LilyPadBlock::new, AbstractBlock.Settings.copy(Blocks.LILY_PAD).noCollision(), false);
    public static final Block LARGE_LILY_PAD = registerBlock("large_lily_pad",
            LilyPadBlock::new, AbstractBlock.Settings.copy(Blocks.LILY_PAD), false);
    public static final Block LARGE_FLOWERING_LILY_PAD = registerBlock("large_flowering_lily_pad",
            LilyPadBlock::new, AbstractBlock.Settings.copy(Blocks.LILY_PAD), false);

    public static final Block DUCKWEED = registerBlock("duckweed",
            LilyPadBlock::new, AbstractBlock.Settings.copy(Blocks.LILY_PAD).noCollision(), false);

    public static final Block FROZEN_GRASS = registerBlock("frozen_grass",
            DesertPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block FROZEN_TUFT = registerBlock("frozen_tuft",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block FROZEN_SHRUB = registerBlock("frozen_shrub",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);

    public static final Block FROZEN_GROWTH = registerBlock("frozen_growth",
            GlowLichenBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.LICHEN_GREEN).replaceable().noCollision().strength(0.2f).sounds(BlockSoundGroup.GLOW_LICHEN)
                    .mapColor(DyeColor.GREEN).burnable(), true);

    public static final Block STICKY_SNOW = registerBlock("sticky_snow",
            GlowLichenBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.WHITE).replaceable().noCollision()
                    .strength(0.2f).sounds(BlockSoundGroup.SNOW), true);
    public static final Block STICKY_ICE = registerBlock("sticky_ice",
            GlowLichenBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.LIGHT_BLUE).replaceable().noCollision()
                    .strength(0.2f).sounds(BlockSoundGroup.GLASS), true);

    public static final Block SHORT_ICICLES = registerBlock("short_icicles",
            ShortIciclesBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.LIGHT_BLUE).noCollision()
                    .strength(0.2f).sounds(BlockSoundGroup.GLASS), true);
    public static final Block DROOPING_ICICLES = registerBlock("drooping_icicles",
            DroopingIciclesBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.LIGHT_BLUE).noCollision()
                    .strength(0.2f).sounds(BlockSoundGroup.GLASS), true);

    public static final Block FLOATING_ICE = registerBlock("floating_ice",
            FloatingIceBlock::new, AbstractBlock.Settings.copy(Blocks.ICE), false);

    public static final Block SCORCHED_GRASS = registerBlock("scorched_grass",
            DesertPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block SCORCHED_TUFT = registerBlock("scorched_tuft",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);
    public static final Block SCORCHED_SHRUB = registerBlock("scorched_shrub",
            CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XYZ)
                    .mapColor(DyeColor.GREEN), true);

    public static final Block BROWN_BOLETE = registerBlock("brown_bolete",
            (settings) -> new MushroomPlantBlock(MushroomTreeConfiguredFeatureRegistryME.BROWN_BOLETTE_TREE_KEY, settings), AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM), true);
    public static final Block CAVE_AMANITA = registerBlock("cave_amanita",
            (settings) -> new MushroomPlantBlock(MushroomTreeConfiguredFeatureRegistryME.CAVE_AMANITA_TREE_KEY, settings), AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM), true);
    public static final Block DEEP_FIRECAP = registerBlock("deep_firecap",
            (settings) -> new MushroomPlantBlock(MushroomTreeConfiguredFeatureRegistryME.DEEP_FIRECAP_TREE_KEY, settings), AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM), true);
    public static final Block GHOSTSHROOM = registerBlock("ghostshroom",
            (settings) -> new MushroomPlantBlock(null, settings), AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM).luminance(state -> 4), true);
    public static final Block MORSEL = registerBlock("morsel",
            (settings) -> new MushroomPlantBlock(null, settings), AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM), true);
    public static final Block SKY_FIRECAP = registerBlock("sky_firecap",
            (settings) -> new MushroomPlantBlock(MushroomTreeConfiguredFeatureRegistryME.SKY_FIRECAP_TREE_KEY, settings), AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM), true);
    public static final Block TRUMPET_SHROOM = registerBlock("trumpet_shroom",
            (settings) -> new MushroomPlantBlock(null, settings), AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM), true);
    public static final Block TALL_TRUMPET_SHROOM = registerBlock("tall_trumpet_shroom",
            TallMushroomBlock::new, AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM), true);
    public static final Block TUBESHRROM = registerBlock("tubeshroom",
            (settings) -> new MushroomPlantBlock(null, settings), AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM).luminance(state -> 4), true);
    public static final Block TALL_TUBESHROOM = registerBlock("tall_tubeshroom",
            TallMushroomBlock::new, AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM).luminance(state -> 5), true);
    public static final Block VIOLET_CAPS = registerBlock("violet_caps",
            (settings) -> new MushroomPlantBlock(null, settings),AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM), true);
    public static final Block WHITE_MUSHROOM = registerBlock("white_mushroom",
            (settings) -> new MushroomPlantBlock(null, settings),AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM), true);
    public static final Block YELLOW_AMANITA = registerBlock("yellow_amanita",
            (settings) -> new MushroomPlantBlock(MushroomTreeConfiguredFeatureRegistryME.YELLOW_AMANITA_TREE_KEY,settings), AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM), true);

    public static final Block BROWN_BOLETE_TILLER = registerBlock("brown_bolete_tiller",
            FlowerbedMushroomBlock::new, AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM), true);
    public static final Block CAVE_AMANITA_TILLER = registerBlock("cave_amanita_tiller",
            FlowerbedMushroomBlock::new, AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM), true);
    public static final Block DEEP_FIRECAP_TILLER = registerBlock("deep_firecap_tiller",
            FlowerbedMushroomBlock::new, AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM), true);
    public static final Block GHOSTSHROOM_TILLER = registerBlock("ghostshroom_tiller",
            FlowerbedMushroomBlock::new, AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM).luminance(state -> 4), true);
    public static final Block MORSEL_TILLER = registerBlock("morsel_tiller",
            FlowerbedMushroomBlock::new, AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM), true);
    public static final Block SKY_FIRECAP_TILLER = registerBlock("sky_firecap_tiller",
            FlowerbedMushroomBlock::new, AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM), true);
    public static final Block VIOLET_CAPS_TILLER = registerBlock("violet_caps_tiller",
            FlowerbedMushroomBlock::new, AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM), true);
    public static final Block WHITE_MUSHROOM_TILLER = registerBlock("white_mushroom_tiller",
            FlowerbedMushroomBlock::new, AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM), true);
    public static final Block YELLOW_AMANITA_TILLER = registerBlock("yellow_amanita_tiller",
            FlowerbedMushroomBlock::new, AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM), true);

    public static final Block BROWN_BOLETE_BLOCK = registerBlock("brown_bolete_block",
            MushroomBlock::new, AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM_BLOCK), true);
    public static final Block CAVE_AMANITA_BLOCK = registerBlock("cave_amanita_block",
            MushroomBlock::new, AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM_BLOCK), true);
    public static final Block DEEP_FIRECAP_BLOCK = registerBlock("deep_firecap_block",
            MushroomBlock::new, AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM_BLOCK), true);
    public static final Block SKY_FIRECAP_BLOCK = registerBlock("sky_firecap_block",
            MushroomBlock::new, AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM_BLOCK), true);
    public static final Block YELLOW_AMANITA_BLOCK = registerBlock("yellow_amanita_block",
            MushroomBlock::new, AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM_BLOCK), true);

    public static final Block ASPEN_SAPLING = registerSimpleSapling("aspen_sapling", TreeConfiguredFeatureRegistryME.ASPEN_TREE_KEY);
    public static final Block ASH_SAPLING = registerSimpleSapling("ash_sapling", TreeConfiguredFeatureRegistryME.ASH_TREE_KEY);
    public static final Block BEECH_SAPLING = registerSimpleSapling("beech_sapling", TreeConfiguredFeatureRegistryME.BEECH_TREE_KEY);
    public static final Block CHESTNUT_SAPLING = registerSimpleSapling("chestnut_sapling", TreeConfiguredFeatureRegistryME.CHESTNUT_TREE_KEY);
    public static final Block HOLLY_SAPLING = registerSimpleSapling("holly_sapling", TreeConfiguredFeatureRegistryME.HOLLY_TREE_KEY);
    public static final Block LINDEN_SAPLING = registerSimpleSapling("linden_sapling", TreeConfiguredFeatureRegistryME.LINDEN_TREE_KEY);
    public static final Block ROWAN_SAPLING = registerSimpleSapling("rowan_sapling", TreeConfiguredFeatureRegistryME.ROWAN_TREE_KEY);
    public static final Block FIR_SAPLING = registerSimpleSapling("fir_sapling", TreeConfiguredFeatureRegistryME.FIR_TREE_KEY);
    public static final Block LARCH_SAPLING = registerSimpleSapling("larch_sapling", TreeConfiguredFeatureRegistryME.LARCH_TREE_KEY);
    public static final Block CINNAMON_SAPLING = registerSimpleSapling("cinnamon_sapling", TreeConfiguredFeatureRegistryME.CINNAMON_TREE_KEY);
    public static final Block CLOVE_SAPLING = registerSimpleSapling("clove_sapling", TreeConfiguredFeatureRegistryME.CLOVE_TREE_KEY);
    public static final Block NUTMEG_SAPLING = registerSimpleSapling("nutmeg_sapling", TreeConfiguredFeatureRegistryME.NUTMEG_TREE_KEY);
    // fruit and orchard trees (see FruitTrees)
    public static final Block OLIVE_SAPLING = registerSimpleSapling("olive_sapling", FruitTrees.tree("olive"));
    public static final Block APPLE_SAPLING = registerSimpleSapling("apple_sapling", FruitTrees.tree("apple"));
    public static final Block PEAR_SAPLING = registerSimpleSapling("pear_sapling", FruitTrees.tree("pear"));
    public static final Block PLUM_SAPLING = registerSimpleSapling("plum_sapling", FruitTrees.tree("plum"));
    public static final Block ALMOND_SAPLING = registerSimpleSapling("almond_sapling", FruitTrees.tree("almond"));
    public static final Block FIG_SAPLING = registerSimpleSapling("fig_sapling", FruitTrees.tree("fig"));
    public static final Block BAY_LAUREL_SAPLING = registerSimpleSapling("bay_laurel_sapling", FruitTrees.tree("bay_laurel"));
    public static final Block LEMON_SAPLING = registerSimpleSapling("lemon_sapling", FruitTrees.tree("lemon"));
    public static final Block POMEGRANATE_SAPLING = registerSimpleSapling("pomegranate_sapling", FruitTrees.tree("pomegranate"));
    public static final Block APRICOT_SAPLING = registerSimpleSapling("apricot_sapling", FruitTrees.tree("apricot"));
    public static final Block WALNUT_SAPLING = registerSimpleSapling("walnut_sapling", FruitTrees.tree("walnut"));
    public static final Block MULBERRY_SAPLING = registerSimpleSapling("mulberry_sapling", FruitTrees.tree("mulberry"));
    public static final Block POPLAR_SAPLING = registerSimpleSapling("poplar_sapling", FruitTrees.tree("poplar"));
    public static final Block LEBETHRON_SAPLING = registerWeightedSapling("lebethron_sapling", List.of(
            new WeightedSaplingBlock.WeightedTree(TreeConfiguredFeatureRegistryME.WHITE_LEBETHRON_TREE_KEY, 1, "white_lebethron_sapling"),
            new WeightedSaplingBlock.WeightedTree(TreeConfiguredFeatureRegistryME.BLACK_LEBETHRON_TREE_KEY, 39, "black_lebethron_sapling")));
    public static final Block WHITE_LEBETHRON_SAPLING = registerSimpleSapling("white_lebethron_sapling", TreeConfiguredFeatureRegistryME.WHITE_LEBETHRON_TREE_KEY);
    public static final Block MALLORN_SAPLING = registerSimpleSapling("mallorn_sapling", TreeConfiguredFeatureRegistryME.MEGA_MALLORN_TREE_KEY);
    public static final Block MAPLE_SAPLING = registerVariantSapling("maple_sapling",
            List.of(TreeConfiguredFeatureRegistryME.MAPLE_TREE_KEY, TreeConfiguredFeatureRegistryME.YELLOW_MAPLE_TREE_KEY, TreeConfiguredFeatureRegistryME.ORANGE_MAPLE_TREE_KEY, TreeConfiguredFeatureRegistryME.RED_MAPLE_TREE_KEY));
    public static final Block SILVER_MAPLE_SAPLING = registerVariantSapling("silver_maple_sapling",
            List.of(TreeConfiguredFeatureRegistryME.SILVER_MAPLE_TREE_KEY, TreeConfiguredFeatureRegistryME.SILVER_YELLOW_MAPLE_TREE_KEY, TreeConfiguredFeatureRegistryME.SILVER_ORANGE_MAPLE_TREE_KEY, TreeConfiguredFeatureRegistryME.SILVER_RED_MAPLE_TREE_KEY));
    public static final Block MIRKWOOD_SAPLING = registerSimpleSapling("mirkwood_sapling", TreeConfiguredFeatureRegistryME.SMALL_MIRKWOOD_TREE_KEY);
    public static final Block PALM_SAPLING = registerWeightedSapling("palm_sapling",
            List.of(new WeightedSaplingBlock.WeightedTree(TreeConfiguredFeatureRegistryME.WHITE_PALM_TREE_KEY, 1, "white_palm_sapling"),
                    new WeightedSaplingBlock.WeightedTree(TreeConfiguredFeatureRegistryME.PALM_TREE_KEY, 14, "palm_sapling")));
    public static final Block WHITE_PALM_SAPLING = registerSimpleSapling("white_palm_sapling", TreeConfiguredFeatureRegistryME.WHITE_PALM_TREE_KEY);
    public static final Block PINE_SAPLING = registerSimpleSapling("pine_sapling", TreeConfiguredFeatureRegistryME.PINE_TREE_KEY);
    public static final Block BLACK_PINE_SAPLING = registerSimpleSapling("black_pine_sapling", TreeConfiguredFeatureRegistryME.BLACK_PINE_TREE_KEY);
    public static final Block DELDUWATH_PINE_SAPLING = registerSimpleSapling("delduwath_pine_sapling", TreeConfiguredFeatureRegistryME.DELDUWATH_PINE_TREE_KEY);
    public static final Block THON_VELEG_SAPLING = registerMegaSapling("thon_veleg_sapling", TreeConfiguredFeatureRegistryME.THON_VELEG_TREE_KEY, TreeConfiguredFeatureRegistryME.MEGA_THON_VELEG_TREE_KEY);
    public static final Block WHITE_SPRUCE_SAPLING = registerSimpleSapling("white_spruce_sapling", TreeConfiguredFeatureRegistryME.WHITE_SPRUCE_TREE_KEY);
    public static final Block WILLOW_SAPLING = registerSimpleSapling("willow_sapling", TreeConfiguredFeatureRegistryME.WILLOW_TREE_KEY);
    public static final Block UMBRELLA_THORN_SAPLING = registerSimpleSapling("umbrella_thorn_sapling", TreeConfiguredFeatureRegistryME.UMBRELLA_THORN_TREE_KEY);

    public static final Block LEBETHRON_LEAVES = registerBlock("lebethron_leaves",
            (settings) -> new TintedParticleLeavesBlock(0.01F, settings), AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);

    public static final Block BERRY_HOLLY_LEAVES = registerBlock("berry_holly_leaves",
            (settings) -> new TintedParticleLeavesBlock(0.01F, settings), AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);

    // the flat-topped thorn acacia of Harad, Khand and Umbar
    public static final Block UMBRELLA_THORN_LEAVES = registerBlock("umbrella_thorn_leaves",
            (settings) -> new TintedParticleLeavesBlock(0.01F, settings), AbstractBlock.Settings.copy(Blocks.ACACIA_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);

    // fruiting halves of the clove and nutmeg leaves: picked by hand back to the set's plain leaves (see SpiceLeavesBlock)
    public static final Block CLOVE_BUD_LEAVES = registerBlock("clove_bud_leaves",
            (settings) -> new SpiceLeavesBlock(0.01F, settings, true, () -> WoodBlockSetRegistryME.CLOVE_SET.leaves, () -> CookingItems.CLOVES, 1, 2),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block NUTMEG_FRUIT_LEAVES = registerBlock("nutmeg_fruit_leaves",
            (settings) -> new SpiceLeavesBlock(0.01F, settings, true, () -> WoodBlockSetRegistryME.NUTMEG_SET.leaves, () -> CookingItems.NUTMEG, 1, 1),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    // fruit trees' blossom and ripe leaves: blossom sets fruit, ripe fruit is picked back to the plain leaves (see FruitLeavesBlock)
    public static final Block OLIVE_BLOSSOM_LEAVES = registerBlock("olive_blossom_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> NatureBlockRegistryME.OLIVE_FRUIT_LEAVES, 50, false, Identifier.of("middle-earth", "olives"), 2, 4),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block OLIVE_FRUIT_LEAVES = registerBlock("olive_fruit_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> WoodBlockSetRegistryME.OLIVE_SET.leaves, 1, true, Identifier.of("middle-earth", "olives"), 2, 4),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block APPLE_BLOSSOM_LEAVES = registerBlock("apple_blossom_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> NatureBlockRegistryME.APPLE_FRUIT_LEAVES, 50, false, Identifier.of("minecraft", "apple"), 1, 2),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block APPLE_FRUIT_LEAVES = registerBlock("apple_fruit_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> WoodBlockSetRegistryME.APPLE_SET.leaves, 1, true, Identifier.of("minecraft", "apple"), 1, 2),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block PEAR_BLOSSOM_LEAVES = registerBlock("pear_blossom_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> NatureBlockRegistryME.PEAR_FRUIT_LEAVES, 50, false, Identifier.of("middle-earth", "pear"), 1, 2),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block PEAR_FRUIT_LEAVES = registerBlock("pear_fruit_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> WoodBlockSetRegistryME.PEAR_SET.leaves, 1, true, Identifier.of("middle-earth", "pear"), 1, 2),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block PLUM_BLOSSOM_LEAVES = registerBlock("plum_blossom_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> NatureBlockRegistryME.PLUM_FRUIT_LEAVES, 50, false, Identifier.of("middle-earth", "plum"), 1, 3),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block PLUM_FRUIT_LEAVES = registerBlock("plum_fruit_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> WoodBlockSetRegistryME.PLUM_SET.leaves, 1, true, Identifier.of("middle-earth", "plum"), 1, 3),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    // cherry trees are green by default: plain leaves blossom (the game's pink look), set fruit, and are picked back to plain
    public static final Block CHERRY_LEAVES = registerBlock("cherry_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> NatureBlockRegistryME.CHERRY_BLOSSOM_LEAVES, 100, false, Identifier.of("middle-earth", "cherries"), 2, 4),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block CHERRY_BLOSSOM_LEAVES = registerBlock("cherry_blossom_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> NatureBlockRegistryME.CHERRY_FRUIT_LEAVES, 50, false, Identifier.of("middle-earth", "cherries"), 2, 4),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block CHERRY_FRUIT_LEAVES = registerBlock("cherry_fruit_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> NatureBlockRegistryME.CHERRY_LEAVES, 1, true, Identifier.of("middle-earth", "cherries"), 2, 4),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block ALMOND_BLOSSOM_LEAVES = registerBlock("almond_blossom_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> NatureBlockRegistryME.ALMOND_FRUIT_LEAVES, 50, false, Identifier.of("middle-earth", "almonds"), 1, 3),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block ALMOND_FRUIT_LEAVES = registerBlock("almond_fruit_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> WoodBlockSetRegistryME.ALMOND_SET.leaves, 1, true, Identifier.of("middle-earth", "almonds"), 1, 3),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    // bay laurel: fresh leaves grow among the plain ones and are picked for bay leaves, back to plain
    public static final Block BAY_LAUREL_LEAVES = registerBlock("bay_laurel_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> NatureBlockRegistryME.BAY_LAUREL_FRESH_LEAVES, 100, false, Identifier.of("middle-earth", "bay_leaf"), 1, 1),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block BAY_LAUREL_FRESH_LEAVES = registerBlock("bay_laurel_fresh_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> NatureBlockRegistryME.BAY_LAUREL_LEAVES, 1, true, Identifier.of("middle-earth", "bay_leaf"), 1, 3),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    // dates ripen on the palm's own fronds: palm leaves blossom (WoodBlockSetRegistryME), set fruit, and are picked back
    public static final Block DATE_BLOSSOM_LEAVES = registerBlock("date_blossom_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> NatureBlockRegistryME.DATE_FRUIT_LEAVES, 50, false, Identifier.of("middle-earth", "dates"), 3, 6),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block DATE_FRUIT_LEAVES = registerBlock("date_fruit_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> WoodBlockSetRegistryME.PALM_SET.leaves, 1, true, Identifier.of("middle-earth", "dates"), 3, 6),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block FIG_BLOSSOM_LEAVES = registerBlock("fig_blossom_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> NatureBlockRegistryME.FIG_FRUIT_LEAVES, 50, false, Identifier.of("middle-earth", "fig"), 1, 2),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block FIG_FRUIT_LEAVES = registerBlock("fig_fruit_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> WoodBlockSetRegistryME.FIG_SET.leaves, 1, true, Identifier.of("middle-earth", "fig"), 1, 2),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block LEMON_BLOSSOM_LEAVES = registerBlock("lemon_blossom_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> NatureBlockRegistryME.LEMON_FRUIT_LEAVES, 50, false, Identifier.of("middle-earth", "lemon"), 1, 2),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block LEMON_FRUIT_LEAVES = registerBlock("lemon_fruit_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> WoodBlockSetRegistryME.LEMON_SET.leaves, 1, true, Identifier.of("middle-earth", "lemon"), 1, 2),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block POMEGRANATE_BLOSSOM_LEAVES = registerBlock("pomegranate_blossom_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> NatureBlockRegistryME.POMEGRANATE_FRUIT_LEAVES, 50, false, Identifier.of("middle-earth", "pomegranate"), 1, 1),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block POMEGRANATE_FRUIT_LEAVES = registerBlock("pomegranate_fruit_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> WoodBlockSetRegistryME.POMEGRANATE_SET.leaves, 1, true, Identifier.of("middle-earth", "pomegranate"), 1, 1),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block APRICOT_BLOSSOM_LEAVES = registerBlock("apricot_blossom_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> NatureBlockRegistryME.APRICOT_FRUIT_LEAVES, 50, false, Identifier.of("middle-earth", "apricot"), 1, 3),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block APRICOT_FRUIT_LEAVES = registerBlock("apricot_fruit_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> WoodBlockSetRegistryME.APRICOT_SET.leaves, 1, true, Identifier.of("middle-earth", "apricot"), 1, 3),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block WALNUT_BLOSSOM_LEAVES = registerBlock("walnut_blossom_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> NatureBlockRegistryME.WALNUT_FRUIT_LEAVES, 50, false, Identifier.of("middle-earth", "walnuts"), 1, 3),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block WALNUT_FRUIT_LEAVES = registerBlock("walnut_fruit_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> WoodBlockSetRegistryME.WALNUT_SET.leaves, 1, true, Identifier.of("middle-earth", "walnuts"), 1, 3),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block MULBERRY_BLOSSOM_LEAVES = registerBlock("mulberry_blossom_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> NatureBlockRegistryME.MULBERRY_FRUIT_LEAVES, 50, false, Identifier.of("middle-earth", "mulberries"), 2, 4),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block MULBERRY_FRUIT_LEAVES = registerBlock("mulberry_fruit_leaves",
            (settings) -> new FruitLeavesBlock(settings, () -> WoodBlockSetRegistryME.MULBERRY_SET.leaves, 1, true, Identifier.of("middle-earth", "mulberries"), 2, 4),
            AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);

    public static final Block DRY_LARCH_LEAVES = registerBlock("dry_larch_leaves",
            (settings) -> new TintedParticleLeavesBlock(0.01F, settings), AbstractBlock.Settings.copy(Blocks.OAK_LEAVES)
                    .strength(LEAVES_STRENGTH).mapColor(MapColor.PALE_YELLOW).sounds(BlockSoundGroup.GRASS).burnable(), true);

    public static final Block FLOWERING_MALLORN_LEAVES = registerBlock("flowering_mallorn_leaves",
            (settings) -> new TintedParticleLeavesBlock(0.01F, settings), AbstractBlock.Settings.copy(Blocks.OAK_LEAVES)
                    .strength(LEAVES_STRENGTH).mapColor(MapColor.PALE_YELLOW).sounds(BlockSoundGroup.GRASS), true);

    public static final Block ORANGE_MAPLE_LEAVES = registerBlock("orange_maple_leaves",
            (settings) -> new TintedParticleLeavesBlock(0.01F, settings), AbstractBlock.Settings.copy(Blocks.OAK_LEAVES)
                    .strength(LEAVES_STRENGTH).mapColor(MapColor.ORANGE).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block RED_MAPLE_LEAVES = registerBlock("red_maple_leaves",
            (settings) -> new TintedParticleLeavesBlock(0.01F, settings), AbstractBlock.Settings.copy(Blocks.OAK_LEAVES)
                    .strength(LEAVES_STRENGTH).mapColor(MapColor.RED).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block YELLOW_MAPLE_LEAVES = registerBlock("yellow_maple_leaves",
            (settings) -> new TintedParticleLeavesBlock(0.01F, settings), AbstractBlock.Settings.copy(Blocks.OAK_LEAVES)
                    .strength(LEAVES_STRENGTH).mapColor(MapColor.YELLOW).sounds(BlockSoundGroup.GRASS).burnable(), true);

    public static final Block DRY_PINE_LEAVES = registerBlock("dry_pine_leaves",
            (settings) -> new TintedParticleLeavesBlock(0.01F, settings), AbstractBlock.Settings.copy(Blocks.OAK_LEAVES)
                    .strength(LEAVES_STRENGTH).mapColor(MapColor.PALE_GREEN).sounds(BlockSoundGroup.GRASS).burnable(), true);
    public static final Block PINE_BRANCHES = registerBlock("pine_branches",
            Block::new, AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).strength(LEAVES_STRENGTH).sounds(BlockSoundGroup.GRASS).burnable(), true);

    public static final Block FALLEN_LEAVES = registerBlock("fallen_leaves",
            FallenLeavesBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.GREEN).strength(0.1f).sounds(BlockSoundGroup.MOSS_CARPET).nonOpaque().replaceable().noCollision(), true);
    public static final Block FALLEN_MALLORN_LEAVES = registerBlock("fallen_mallorn_leaves",
            FallenLeavesBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.GREEN).strength(0.1f)
                    .sounds(BlockSoundGroup.MOSS_CARPET).mapColor(MapColor.YELLOW).nonOpaque().replaceable().noCollision(), true);
    public static final Block FALLEN_MIRKWOOD_LEAVES = registerBlock("fallen_mirkwood_leaves",
            FallenLeavesBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.DARK_GREEN).strength(0.1f)
                    .sounds(BlockSoundGroup.MOSS_CARPET).nonOpaque().replaceable().noCollision(), true);

    public static final Block WILLOW_VINES = registerBlock("willow_vines",
            CustomHangingBlock::new, AbstractBlock.Settings.copy(Blocks.PALE_HANGING_MOSS), true);

    public static final Block TOUGH_BERRY_BUSH = registerBlock("tough_berry_bush",
            ToughBerryBushBlock::new, AbstractBlock.Settings.copy(Blocks.SWEET_BERRY_BUSH).ticksRandomly().noCollision().breakInstantly()
                    .sounds(BlockSoundGroup.SWEET_BERRY_BUSH), false);
    public static final Block NIGHTSHADE = registerBlock("nightshade",
            NightshadeBushBlock::new, AbstractBlock.Settings.copy(Blocks.SWEET_BERRY_BUSH).ticksRandomly().noCollision().breakInstantly()
                    .sounds(BlockSoundGroup.SWEET_BERRY_BUSH), false);
    public static final Block SEREGON = registerBlock("seregon",
            SeregonBlock::new, AbstractBlock.Settings.copy(Blocks.DANDELION).offset(AbstractBlock.OffsetType.XZ).mapColor(MapColor.DARK_RED), true);
    public static final Block AEGLOS_BUSH = registerBlock("aeglos_bush",
            AeglosBlock::new, AbstractBlock.Settings.copy(Blocks.TALL_GRASS).breakInstantly().noCollision().mapColor(MapColor.WHITE), true);
    public static final Block STRAWBERRY_BUSH = registerBlock("strawberry_bush",
            StrawBerryBushBlock::new, AbstractBlock.Settings.copy(Blocks.SWEET_BERRY_BUSH).ticksRandomly().noCollision().breakInstantly().sounds(BlockSoundGroup.SWEET_BERRY_BUSH), false);

    public static final Block WILD_WHEAT = registerCrossBlock("wild_wheat",
            WildCropBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).sounds(BlockSoundGroup.CROP), true);
    public static final Block TALL_WILD_WHEAT = registerBlock("tall_wild_wheat",
            (settings) -> new CustomTallPlantBlock(settings, true), AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).sounds(BlockSoundGroup.CROP), true);
    public static final Block WILD_PIPEWEED = registerBlock("wild_pipeweed",
            (settings) -> new PickableTallPlantBlock(settings, true, WildHarvest.snip(() -> net.sevenstars.middleearth.item.ResourceItemsME.PIPEWEED, 2)), AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).sounds(BlockSoundGroup.CROP),true);
    public static final Block WILD_FLAX = registerCrossBlock("wild_flax",
            WildCropBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).sounds(BlockSoundGroup.CROP), true);
    public static final Block WILD_TOMATO = registerCrossBlock("wild_tomato",
            s -> new PickableWildCropBlock(s, WildHarvest.fruit(() -> net.sevenstars.middleearth.item.FoodItemsME.TOMATO, 2)), AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).sounds(BlockSoundGroup.CROP), true);
    public static final Block WILD_BELL_PEPPER = registerCrossBlock("wild_bell_pepper",
            s -> new PickableWildCropBlock(s, WildHarvest.fruit(() -> net.sevenstars.middleearth.item.FoodItemsME.BELL_PEPPER, 2)), AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).sounds(BlockSoundGroup.CROP), true);
    public static final Block WILD_CUCUMBER = registerCrossBlock("wild_cucumber",
            s -> new PickableWildCropBlock(s, WildHarvest.fruit(() -> net.sevenstars.middleearth.item.FoodItemsME.CUCUMBER, 1)), AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).sounds(BlockSoundGroup.CROP), true);
    public static final Block WILD_GARLIC = registerCrossBlock("wild_garlic",
            WildCropBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).sounds(BlockSoundGroup.CROP), true);
    public static final Block WILD_ONION = registerCrossBlock("wild_onion",
            WildCropBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).sounds(BlockSoundGroup.CROP), true);
    public static final Block WILD_LETTUCE = registerCrossBlock("wild_lettuce",
            WildCropBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).sounds(BlockSoundGroup.CROP), true);
    public static final Block WILD_LEEK = registerCrossBlock("wild_leek",
            WildCropBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).sounds(BlockSoundGroup.CROP), true);
    public static final Block WILD_POTATO = registerBlock("wild_potato",
            WildCropBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).sounds(BlockSoundGroup.CROP), true);
    public static final Block WILD_CARROT = registerBlock("wild_carrot",
            WildCropBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).sounds(BlockSoundGroup.CROP), true);
    public static final Block WILD_BEETROOT = registerBlock("wild_beetroot",
            WildCropBlock::new, AbstractBlock.Settings.copy(Blocks.SHORT_GRASS).sounds(BlockSoundGroup.CROP), true);


    public static final Block MIRKWOOD_ROOTS = registerBlock("mirkwood_roots",
            MangroveRootsBlock::new, AbstractBlock.Settings.copy(Blocks.MANGROVE_ROOTS), true);
    public static final Block MIRKWOOD_HANGING_ROOTS = registerBlock("mirkwood_hanging_roots",
            HangingRootsBlock::new, AbstractBlock.Settings.copy(Blocks.HANGING_ROOTS), true);

    public static final Block MIRKWOOD_VINES = registerBlock("mirkwood_vines",
            CustomHangingBlock::new, AbstractBlock.Settings.copy(Blocks.PALE_HANGING_MOSS), true);

    public static final Block HANGING_WEBS = registerBlock("hanging_webs",
            HangingCobwebBlock::new, AbstractBlock.Settings.copy(Blocks.COBWEB), true);

    public static final Block CORNER_COBWEB = registerBlock("corner_cobweb",
            CornerCobwebBlock::new, AbstractBlock.Settings.copy(Blocks.COBWEB).noCollision().pistonBehavior(PistonBehavior.DESTROY), true);

    public static final Block WEBBING = registerBlock("webbing",
            WebbingBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.WHITE).replaceable().noCollision().strength(0.2f)
                    .pistonBehavior(PistonBehavior.DESTROY).sounds(BlockSoundGroup.COBWEB).burnable().ticksRandomly(), true);

    public static final Block SHELOBITE_LARVA_EGG = registerBlock("shelobite_larva_egg",
            ShelobiteLarvaEggBlock::new, AbstractBlock.Settings.copy(Blocks.TURTLE_EGG), true);
    public static final Block HANGING_SHELOBITE_LARVA_EGG = registerBlock("hanging_shelobite_larva_egg",
            ShelobiteLarvaEggHangingBlock::new, AbstractBlock.Settings.copy(Blocks.TURTLE_EGG), true);

    public static final Block GLOWWORM_WEBBING = registerBlock("glowworm_webbing",
            GlowWormBottomBlock::new, AbstractBlock.Settings.copy(Blocks.WEEPING_VINES_PLANT).luminance(state -> 6), true);
    public static final Block GLOWWORM_MAIN = registerBlock("glowworm_main",
            GlowWormBlock::new, AbstractBlock.Settings.copy(Blocks.WEEPING_VINES).luminance(state -> 6), false);

    public static Block registerCrossBlock(String name, Function<AbstractBlock.Settings, Block> factory, AbstractBlock.Settings settings, boolean present) {
        Block resultBlock = registerBlock(name, factory, settings, present);
        RegistrationLists.NOT_TINTED_CROSS.add(resultBlock);
        return resultBlock;
    }

    public static Block registerSimpleSapling(String name, RegistryKey<ConfiguredFeature<?, ?>> treeFeature) {
        SaplingBlock saplingBlock = new SaplingBlock(new SaplingGenerator(name, Optional.empty(), Optional.ofNullable(treeFeature), Optional.empty()),
                AbstractBlock.Settings.copy(Blocks.OAK_SAPLING).registryKey(BlockRegistryME.keyOfBlock(name)));
        Block resultBlock = Registry.register(Registries.BLOCK, BlockRegistryME.keyOfBlock(name), saplingBlock);
        registerBlockItem(name, resultBlock);
        RegistrationLists.NOT_TINTED_CROSS.add(resultBlock);
        Saplings.saplings.add(resultBlock);

        TranslationEntries.blockEntries.add(resultBlock);
        RegistryAliasesME.aliases.add(new RegistryAliasesME.Alias(Registries.BLOCK, name));

        return resultBlock;
    }

    // one sapling grows the regular tree, four in a 2x2 grow the giant
    public static Block registerMegaSapling(String name, RegistryKey<ConfiguredFeature<?, ?>> treeFeature, RegistryKey<ConfiguredFeature<?, ?>> megaFeature) {
        SaplingBlock saplingBlock = new SaplingBlock(new SaplingGenerator(name, Optional.of(megaFeature), Optional.of(treeFeature), Optional.empty()),
                AbstractBlock.Settings.copy(Blocks.OAK_SAPLING).registryKey(BlockRegistryME.keyOfBlock(name)));
        Block resultBlock = Registry.register(Registries.BLOCK, BlockRegistryME.keyOfBlock(name), saplingBlock);
        registerBlockItem(name, resultBlock);
        RegistrationLists.NOT_TINTED_CROSS.add(resultBlock);
        Saplings.saplings.add(resultBlock);

        TranslationEntries.blockEntries.add(resultBlock);
        RegistryAliasesME.aliases.add(new RegistryAliasesME.Alias(Registries.BLOCK, name));

        return resultBlock;
    }

    public static Block registerVariantSapling(String name, List<RegistryKey<ConfiguredFeature<?, ?>>> treeFeatures) {
        List<SaplingGenerator> saplingGenerators = new ArrayList<>();
        for(RegistryKey<ConfiguredFeature<?,?>> treeFeature : treeFeatures) {
            saplingGenerators.add(new SaplingGenerator(name, Optional.empty(), Optional.ofNullable(treeFeature),
                            Optional.empty()));
        }
        SaplingBlock saplingBlock = new VariantSaplingBlock(AbstractBlock.Settings.copy(Blocks.OAK_SAPLING).registryKey(BlockRegistryME.keyOfBlock(name)), saplingGenerators);
        Block resultBlock = Registry.register(Registries.BLOCK, BlockRegistryME.keyOfBlock(name), saplingBlock);

        TranslationEntries.blockEntries.add(resultBlock);

        registerBlockItem(name, resultBlock);
        RegistrationLists.NOT_TINTED_CROSS.add(resultBlock);
        Saplings.saplings.add(resultBlock);
        RegistryAliasesME.aliases.add(new RegistryAliasesME.Alias(Registries.BLOCK, name));

        return resultBlock;
    }

    public static Block registerWeightedSapling(String name, List<WeightedSaplingBlock.WeightedTree> weightedTrees) {
        SaplingBlock saplingBlock = new WeightedSaplingBlock(AbstractBlock.Settings.copy(Blocks.OAK_SAPLING).registryKey(BlockRegistryME.keyOfBlock(name)), weightedTrees);

        Block resultBlock = Registry.register(Registries.BLOCK, BlockRegistryME.keyOfBlock(name), saplingBlock);

        TranslationEntries.blockEntries.add(resultBlock);

        registerBlockItem(name, resultBlock);
        RegistrationLists.NOT_TINTED_CROSS.add(resultBlock);
        Saplings.saplings.add(resultBlock);
        RegistryAliasesME.aliases.add(new RegistryAliasesME.Alias(Registries.BLOCK, name));

        return resultBlock;
    }

    public static Block registerBlock(String name, Function<AbstractBlock.Settings, Block> factory, AbstractBlock.Settings settings, boolean present) {
        Block block = (Block)factory.apply(settings.registryKey(BlockRegistryME.keyOfBlock(name)));
        if(present){
            NatureBlockRegistryME.registerBlockItem(name, block);
            TranslationEntries.blockEntries.add(block);
        }

        RegistryAliasesME.aliases.add(new RegistryAliasesME.Alias(Registries.BLOCK, name));

        return Registry.register(Registries.BLOCK, BlockRegistryME.keyOfBlock(name), block);
    }

    static void registerBlockItem(String name, Block block) {
        var item =  Registry.register(Registries.ITEM, Identifier.of(MiddleEarth.MOD_ID, name),
               new BlockItem(block, new Item.Settings().registryKey(BlockRegistryME.keyOfItem(name))));
        Item.BLOCK_ITEMS.put(block, item);

        ItemGroupsME.NATURE_BLOCKS_CONTENTS.add(item.getDefaultStack());
        RegistryAliasesME.aliases.add(new RegistryAliasesME.Alias(Registries.ITEM, name));
    }

    public static void registerModBlocks() {
        MiddleEarth.LOGGER.logDebugMsg("Registering ModBlocks for " + MiddleEarth.MOD_ID);
    }
}
