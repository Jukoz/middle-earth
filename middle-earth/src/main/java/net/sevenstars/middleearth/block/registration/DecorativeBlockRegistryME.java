package net.sevenstars.middleearth.block.registration;

import net.sevenstars.middleearth.block.special.skull.OrcSkullBlock;
import net.sevenstars.middleearth.features.storage.block.CrateBlock;
import net.sevenstars.middleearth.features.storage.block.ThinBarrelBlock;

import net.sevenstars.middleearth.common.registration.BlockRegistrar;
import net.minecraft.block.piston.PistonBehavior;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.special.*;
import net.sevenstars.middleearth.block.special.artefact.arkenstone.ArkenstoneBlock;
import net.sevenstars.middleearth.block.special.artefact.arkenstone.ArkenstoneWallBlock;
import net.sevenstars.middleearth.features.artisan.block.ArtisanTable;
import net.sevenstars.middleearth.block.special.beds.CustomBedBlock;
import net.sevenstars.middleearth.block.special.candles.*;
import net.sevenstars.middleearth.block.special.curtains.CurtainsBlock;
import net.sevenstars.middleearth.block.special.curtains.SmallCurtainsBlock;
import net.sevenstars.middleearth.block.special.doors.*;
import net.sevenstars.middleearth.block.special.fireBlocks.*;
import net.sevenstars.middleearth.block.special.fire_of_orthanc.FireOfOrthancBlock;
import net.sevenstars.middleearth.features.inscription.block.InscriptionTableblock;
import net.sevenstars.middleearth.features.cooking.block.plate.PlateBlock;
import net.sevenstars.middleearth.block.special.pots.AmphoraBlock;
import net.sevenstars.middleearth.block.special.pots.FatPotBlock;
import net.sevenstars.middleearth.block.special.pots.JarBlock;
import net.sevenstars.middleearth.block.special.pots.JugBlock;
import net.sevenstars.middleearth.features.storage.block.reinforcedChest.ReinforcedChestBlock;
import net.sevenstars.middleearth.features.storage.block.sack.SackBlock;
import net.sevenstars.middleearth.block.special.skull.OldSkullBlock;
import net.sevenstars.middleearth.block.special.statues.FlipStatueBlock;
import net.sevenstars.middleearth.block.special.statues.StatueBlock;
import net.sevenstars.middleearth.block.special.structureManager.StructureManagerBlock;
import net.sevenstars.middleearth.block.special.structureManager.marker.StructureMarkerBlock;
import net.sevenstars.middleearth.block.special.toggeable_lights.*;
import net.sevenstars.middleearth.block.special.torches.METorchBlock;
import net.sevenstars.middleearth.block.special.torches.MEWallTorchBlock;
import net.sevenstars.middleearth.block.special.torches.OrcSconceBlock;
import net.sevenstars.middleearth.features.storage.block.wood_pile.WoodPileBlock;
import net.sevenstars.middleearth.datageneration.content.TranslationEntries;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;
import net.minecraft.block.*;
import net.minecraft.block.enums.NoteBlockInstrument;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.property.Properties;
import net.minecraft.util.DyeColor;
import net.sevenstars.middleearth.registries.RegistryAliasesME;

import java.util.function.Function;
import java.util.function.ToIntFunction;
import java.util.List;
import net.sevenstars.middleearth.block.special.beamlamp.BeamLampBlock;
import net.sevenstars.middleearth.block.special.beamlamp.BeamLampKind;
import net.sevenstars.middleearth.block.special.beamlight.BeamLightBlock;
import net.sevenstars.middleearth.block.special.lapidarytable.LapidaryTableBlock;
import net.sevenstars.middleearth.block.special.refinery.RefineryHearthBlock;
import net.sevenstars.middleearth.block.special.refinery.RefineryPartBlock;
import net.sevenstars.middleearth.block.special.refinery.RefineryTheme;
import net.sevenstars.middleearth.block.special.optics.CrystalMirrorBlock;
import net.sevenstars.middleearth.block.special.optics.LightConcentratorBlock;
import net.sevenstars.middleearth.block.special.ringlore.RingLoreGroundTomeBlock;

public class DecorativeBlockRegistryME {

    public static final Block SILVER_LANTERN = registerBlock("silver_lantern",
            SilverLanternBlock::new, AbstractBlock.Settings.create().luminance(createLightLevelFromLitBlockState(15)).strength(1.0f).sounds(BlockSoundGroup.LANTERN));
    public static final Block WALL_SILVER_LANTERN = registerBlock("silver_lantern_wall",
            WallSilverLanternBlock::new, AbstractBlock.Settings.create().luminance(createLightLevelFromLitBlockState(15)).strength(1.0f).sounds(BlockSoundGroup.LANTERN));

    public static final Block LEAD_LANTERN = registerBlock("lead_lantern",
            LeadLanternBlock::new, AbstractBlock.Settings.create().luminance(createLightLevelFromLitBlockState(15)).strength(1.0f).sounds(BlockSoundGroup.LANTERN));
    public static final Block WALL_LEAD_LANTERN = registerBlock("lead_lantern_wall",
            WallLeadLanternBlock::new, AbstractBlock.Settings.create().luminance(createLightLevelFromLitBlockState(15)).strength(1.0f).sounds(BlockSoundGroup.LANTERN));

    public static final Block CRUDE_LANTERN = registerBlock("crude_lantern",
            CrudeLanternBlock::new, AbstractBlock.Settings.create().luminance(createLightLevelFromLitBlockState(15)).strength(1.0f).sounds(BlockSoundGroup.LANTERN).nonOpaque());
    public static final Block WALL_CRUDE_LANTERN = registerBlock("crude_lantern_wall",
            WallCrudeLanternBlock::new, AbstractBlock.Settings.create().luminance(createLightLevelFromLitBlockState(15)).strength(1.0f).sounds(BlockSoundGroup.LANTERN));

    public static final Block ELVEN_LANTERN = registerBlock("elven_lantern",
            ElvenLanternBlock::new, AbstractBlock.Settings.create().luminance(createLightLevelFromLitBlockState(15)).strength(1.0f).sounds(BlockSoundGroup.LANTERN));
    public static final Block WALL_ELVEN_LANTERN = registerBlock("elven_lantern_wall",
            WallElvenLanternBlock::new, AbstractBlock.Settings.create().luminance(createLightLevelFromLitBlockState(15)).strength(1.0f).sounds(BlockSoundGroup.LANTERN));

    public static final Block DWARVEN_LANTERN = registerBlock("dwarven_lantern",
            DwarvenLanternBlock::new, AbstractBlock.Settings.create().luminance(createLightLevelFromLitBlockState(15)).strength(1.0f).sounds(BlockSoundGroup.LANTERN).nonOpaque());
    public static final Block WALL_DWARVEN_LANTERN = registerBlock("dwarven_lantern_wall",
            WallDwarvenLanternBlock::new, AbstractBlock.Settings.create().luminance(createLightLevelFromLitBlockState(15)).strength(1.0f).sounds(BlockSoundGroup.LANTERN));
    
    public static final Block CRYSTAL_LAMP = registerBlock("crystal_lamp",
            CrystalLampBlock::new, AbstractBlock.Settings.create().luminance(createLightLevelFromLitBlockState(15)).strength(1.0f).sounds(BlockSoundGroup.LANTERN).nonOpaque());
    public static final Block WALL_CRYSTAL_LAMP = registerBlock("crystal_lamp_wall",
            WallCrystalLampBlock::new, AbstractBlock.Settings.create().luminance(createLightLevelFromLitBlockState(15)).strength(1.0f).sounds(BlockSoundGroup.LANTERN));

    public static final Block TREATED_STEEL_LANTERN = registerBlock("treated_steel_lantern",
            ShireLanternBlock::new, AbstractBlock.Settings.create().luminance(createLightLevelFromLitBlockState(15)).strength(1.0f).sounds(BlockSoundGroup.LANTERN).nonOpaque());
    public static final Block WALL_TREATED_STEEL_LANTERN = registerBlock("treated_steel_lantern_wall",
            WallShireLanternBlock::new, AbstractBlock.Settings.create().luminance(createLightLevelFromLitBlockState(15)).strength(1.0f).sounds(BlockSoundGroup.LANTERN));


    public static final Block LAPIDARY_TABLE = registerBlock("lapidary_table",
            LapidaryTableBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN)
                    .instrument(NoteBlockInstrument.BASS).strength(2.5F)
                    .sounds(BlockSoundGroup.WOOD).nonOpaque().dynamicBounds()
                    // the study half's candle is always lit: a mild glow
                    .luminance(state -> state.get(LapidaryTableBlock.PART)
                            == LapidaryTableBlock.Part.STUDY ? 5 : 0));

    public static final Block STRUCTURE_MANAGER = registerBlock("structure_manager",
            StructureManagerBlock::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque());
    public static final Block ORC_STRUCTURE_MANAGER = registerBlock("orc_structure_manager",
            StructureManagerBlock::new, AbstractBlock.Settings.copy(Blocks.DARK_OAK_PLANKS).nonOpaque());
    public static final Block STRUCTURE_MARKER = registerBlock("structure_marker",
            StructureMarkerBlock::new, AbstractBlock.Settings.create().strength(-1.0F, 3600000.8F).noCollision().dropsNothing().nonOpaque().allowsSpawning(Blocks::never).noBlockBreakParticles().pistonBehavior(PistonBehavior.BLOCK));

    public static final Block BRIGAND_TRIAL_SPAWNER = registerBlock("brigand_trial_spawner",
            TrialSpawnerBlock::new, AbstractBlock.Settings.copy(Blocks.TRIAL_SPAWNER));
    public static final Block BRIGAND_VAULT = registerBlock("brigand_vault",
            VaultBlock::new, AbstractBlock.Settings.copy(Blocks.VAULT).nonOpaque());
    public static final Block SPIDER_TRIAL_SPAWNER = registerBlock("spider_trial_spawner",
            TrialSpawnerBlock::new, AbstractBlock.Settings.copy(Blocks.TRIAL_SPAWNER));
    public static final Block SPIDER_VAULT = registerBlock("spider_vault",
            VaultBlock::new, AbstractBlock.Settings.copy(Blocks.VAULT).nonOpaque());
    public static final Block BARROW_SARCOPHAGUS_SPAWNER = registerBlock("barrow_sarcophagus_spawner",
            net.sevenstars.middleearth.block.special.trial.BarrowTrialSpawner::new, AbstractBlock.Settings.copy(Blocks.TRIAL_SPAWNER));
    public static final Block BARROW_VAULT = registerBlock("barrow_vault",
            VaultBlock::new, AbstractBlock.Settings.copy(Blocks.VAULT).nonOpaque());

    public static final Block OLD_SKULL = registerBlockWithItem("old_skull",
            OldSkullBlock::new, AbstractBlock.Settings.copy(Blocks.SKELETON_SKULL).nonOpaque().sounds(BlockSoundGroup.BONE));
    public static final Block SKELETON = registerBlockWithItem("skeleton",
            SkeletonBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.PALE_YELLOW)
                    .instrument(NoteBlockInstrument.XYLOPHONE).strength(0.5F).sounds(BlockSoundGroup.BONE));
    public static final Block ORC_SKULL = registerBlockWithItem("orc_skull",
            OrcSkullBlock::new, AbstractBlock.Settings.copy(Blocks.SKELETON_SKULL).nonOpaque().sounds(BlockSoundGroup.BONE));
    public static final Block ORC_SKELETON = registerBlockWithItem("orc_skeleton",
            SkeletonBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.PALE_YELLOW)
                    .instrument(NoteBlockInstrument.XYLOPHONE).strength(0.5F).sounds(BlockSoundGroup.BONE));

    public static final Block CANDLESTICK = registerBlockWithItem("candlestick",
            CandleStickBlock::new, AbstractBlock.Settings.copy(Blocks.CANDLE).luminance(createLightLevelFromLitBlockState(15)).nonOpaque());
    public static final Block CERAMIC_LAMP = registerBlockWithItem("ceramic_lamp",
            CeramicLampBlock::new, AbstractBlock.Settings.copy(Blocks.FLOWER_POT).luminance(createLightLevelFromLitBlockState(15)).nonOpaque());
    public static final Block CANDLE_HOLDER = registerBlockWithItem("candle_holder",
            CandleHolderBlock::new, AbstractBlock.Settings.copy(Blocks.CANDLE).luminance(createLightLevelFromLitBlockState(6)).nonOpaque());
    public static final Block SKULL_CANDLE = registerBlockWithItem("skull_candle",
            SkullCandleBlock::new, AbstractBlock.Settings.copy(Blocks.CANDLE).luminance(createLightLevelFromLitBlockState(15)).nonOpaque());
    public static final Block CANDLE_HEAP = registerBlockWithItem("candle_heap",
            CandleHeapBlock::new, AbstractBlock.Settings.copy(Blocks.CANDLE).nonOpaque().luminance(createLightLevelFromLitBlockState(10)));
    public static final Block SMALL_BRONZE_CHANDELIER = registerBlockWithItem("small_bronze_chandelier",
            SmallChandelierBlock::new, AbstractBlock.Settings.copy(Blocks.CANDLE).luminance(createLightLevelFromLitBlockState(15)).nonOpaque());
    public static final Block SMALL_BRASS_CHANDELIER = registerBlockWithItem("small_brass_chandelier",
            SmallChandelierBlock::new, AbstractBlock.Settings.copy(Blocks.CANDLE).luminance(createLightLevelFromLitBlockState(15)).nonOpaque());
    public static final Block BRONZE_CHANDELIER = registerBlockWithItem("bronze_chandelier",
            ChandelierBlock::new, AbstractBlock.Settings.copy(Blocks.CANDLE).luminance(createLightLevelFromLitBlockState(15)).nonOpaque());
    public static final Block BRASS_CHANDELIER = registerBlockWithItem("brass_chandelier",
            ChandelierBlock::new, AbstractBlock.Settings.copy(Blocks.CANDLE).luminance(createLightLevelFromLitBlockState(15)).nonOpaque());
    public static final Block SMALL_CHANDELIER = registerBlockWithItem("small_chandelier",
            SmallChandelierBlock::new, AbstractBlock.Settings.copy(Blocks.CANDLE).luminance(createLightLevelFromLitBlockState(15)).nonOpaque());
    public static final Block CHANDELIER = registerBlockWithItem("chandelier",
            ChandelierBlock::new, AbstractBlock.Settings.copy(Blocks.CANDLE).luminance(createLightLevelFromLitBlockState(15)).nonOpaque());

    public static final Block STONE_LECTERN = registerBlockWithItem("stone_lectern",
            StoneLecternBlock::new, AbstractBlock.Settings.copy(Blocks.STONE).nonOpaque().requiresTool());
    public static final Block CHISELED_DOLOMITE_BOOKSHELF = registerBlockWithItem("chiseled_dolomite_bookshelf",
            ChiseledBookshelfBlock::new, AbstractBlock.Settings.copy(Blocks.CHISELED_BOOKSHELF).nonOpaque().requiresTool().sounds(BlockSoundGroup.STONE));
    public static final Block DOLOMITE_BOOKSHELF = registerBlockWithItem("dolomite_bookshelf",
            Block::new, AbstractBlock.Settings.copy(Blocks.BOOKSHELF).nonOpaque().requiresTool().sounds(BlockSoundGroup.STONE));

    public static final Block BASALT_STATUE = registerBlock("basalt_statue",
            StatueBlock::new, AbstractBlock.Settings.copy(Blocks.BASALT).nonOpaque().requiresTool());
    public static final Block CALCITE_STATUE = registerBlock("calcite_statue",
            StatueBlock::new, AbstractBlock.Settings.copy(Blocks.CALCITE).nonOpaque().requiresTool());
    public static final Block DEEPSLATE_STATUE = registerBlock("deepslate_statue",
            StatueBlock::new, AbstractBlock.Settings.copy(Blocks.DEEPSLATE).nonOpaque().requiresTool());
    public static final Block DIORITE_STATUE = registerBlock("diorite_statue",
            FlipStatueBlock::new, AbstractBlock.Settings.copy(Blocks.DIORITE).nonOpaque().requiresTool());
    public static final Block GABBRO_STATUE = registerBlock("gabbro_statue",
            FlipStatueBlock::new, AbstractBlock.Settings.copy(Blocks.STONE).nonOpaque().requiresTool());
    public static final Block GALONN_STATUE = registerBlock("galonn_statue",
            StatueBlock::new, AbstractBlock.Settings.copy(Blocks.STONE).nonOpaque().requiresTool());
    // the galonn statue in white marble, for First Age elven ruins
    public static final Block NOLDORIN_STATUE = registerBlock("noldorin_statue",
            StatueBlock::new, AbstractBlock.Settings.copy(Blocks.CALCITE).nonOpaque().requiresTool());
    // weathered versions for the ruins: aged, cracked, mossy, and broken with its head on the ground
    public static final Block NOLDORIN_STATUE_AGED = registerBlock("noldorin_statue_aged",
            StatueBlock::new, AbstractBlock.Settings.copy(Blocks.CALCITE).nonOpaque().requiresTool());
    public static final Block NOLDORIN_STATUE_CRACKED = registerBlock("noldorin_statue_cracked",
            StatueBlock::new, AbstractBlock.Settings.copy(Blocks.CALCITE).nonOpaque().requiresTool());
    public static final Block NOLDORIN_STATUE_MOSSY = registerBlock("noldorin_statue_mossy",
            StatueBlock::new, AbstractBlock.Settings.copy(Blocks.CALCITE).nonOpaque().requiresTool());
    public static final Block NOLDORIN_STATUE_RUINED = registerBlock("noldorin_statue_ruined",
            StatueBlock::new, AbstractBlock.Settings.copy(Blocks.CALCITE).nonOpaque().requiresTool());
    public static final Block KHAGALABAN_STATUE = registerBlock("khagalaban_statue",
            StatueBlock::new, AbstractBlock.Settings.copy(Blocks.STONE).nonOpaque().requiresTool());
    public static final Block MEDGON_SPIKE = registerBlock("medgon_spike",
            StatueBlock::new, AbstractBlock.Settings.copy(Blocks.STONE).nonOpaque().requiresTool());
    public static final Block PUMICE_STATUE = registerBlock("pumice_statue",
            StatueBlock::new, AbstractBlock.Settings.copy(Blocks.BASALT).nonOpaque().requiresTool());
    public static final Block TUFF_STATUE = registerBlock("tuff_statue",
            StatueBlock::new, AbstractBlock.Settings.copy(Blocks.TUFF).nonOpaque().requiresTool());
    public static final Block ZIGILABAN_STATUE = registerBlock("zigilaban_statue",
            StatueBlock::new, AbstractBlock.Settings.copy(Blocks.TUFF).nonOpaque().requiresTool());

    public static final Block ORCISH_DRUM = registerBlockWithItem("orcish_drum",
            OrcishDrumBlock::new, AbstractBlock.Settings.copy(Blocks.NOTE_BLOCK).nonOpaque());

    public static final Block FIRE_OF_ORTHANC = registerBlock("fire_of_orthanc",
            FireOfOrthancBlock::new, AbstractBlock.Settings.create().requiresTool().mapColor(MapColor.BLACK)
                    .sounds(BlockSoundGroup.METAL).strength(6f).burnable().solidBlock(Blocks::never).nonOpaque());
    public static final Block TORCH_OF_ORTHANC = registerBlock("torch_of_orthanc",
            (settings) -> new TorchOfOrthancBlock(settings, ParticleTypes.FLAME), AbstractBlock.Settings.copy(Blocks.TORCH).luminance(createLightLevelFromLitBlockState(15)).nonOpaque().requiresTool());

    public static final Block TAPPER = registerBlock("tapper",
            TapperBlock::new, AbstractBlock.Settings.copy(Blocks.OAK_WOOD).breakInstantly().nonOpaque());

    public static final Block BEAM_AGED_WOOD = registerBlockWithItem("beam_aged_wood",
            WoodBeam::new, AbstractBlock.Settings.copy(Blocks.OAK_WOOD));
    public static final Block BEAM_TREATED_WOOD = registerBlockWithItem("beam_treated_wood",
            WoodBeam::new, AbstractBlock.Settings.copy(Blocks.OAK_WOOD));

    public static final Block WOOD_FRAMED_WINDOW = registerBlockWithItem("wood_framed_window",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block WOOD_FRAMED_WINDOW_PANE = registerBlockWithItem("wood_framed_window_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));

    public static final Block AGED_WOOD_WINDOW = registerBlockWithItem("aged_wood_window",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block AGED_WOOD_WINDOW_PANE = registerBlockWithItem("aged_wood_window_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE).sounds(BlockSoundGroup.WOOD).burnable());

    public static final Block SIMPLE_OAK_WINDOW = registerBlockWithItem("simple_oak_window",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block SIMPLE_OAK_WINDOW_PANE = registerBlockWithItem("simple_oak_window_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE).sounds(BlockSoundGroup.WOOD).burnable());

    public static final Block WATTLE_AND_BRICK_WINDOW = registerBlockWithItem("wattle_and_brick_window",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block WATTLE_AND_BRICK_WINDOW_PANE = registerBlockWithItem("wattle_and_brick_window_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));

    public static final Block WATTLE_FRAMED_WINDOW = registerBlockWithItem("wattle_framed_window",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block WATTLE_FRAMED_WINDOW_PANE = registerBlockWithItem("wattle_framed_window_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));

    public static final Block DARK_WATTLE_FRAMED_WINDOW = registerBlockWithItem("dark_wattle_framed_window",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block DARK_WATTLE_FRAMED_WINDOW_PANE = registerBlockWithItem("dark_wattle_framed_window_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));

    public static final Block BLACK_WATTLE_FRAMED_WINDOW = registerBlockWithItem("black_wattle_framed_window",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block BLACK_WATTLE_FRAMED_WINDOW_PANE = registerBlockWithItem("black_wattle_framed_window_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));

    public static final Block GREEN_WATTLE_FRAMED_WINDOW = registerBlockWithItem("green_wattle_framed_window",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block GREEN_WATTLE_FRAMED_WINDOW_PANE = registerBlockWithItem("green_wattle_framed_window_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));

    public static final Block RED_WATTLE_FRAMED_WINDOW = registerBlockWithItem("red_wattle_framed_window",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block RED_WATTLE_FRAMED_WINDOW_PANE = registerBlockWithItem("red_wattle_framed_window_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));

    public static final Block WHITE_WATTLE_FRAMED_WINDOW = registerBlockWithItem("white_wattle_framed_window",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block WHITE_WATTLE_FRAMED_WINDOW_PANE = registerBlockWithItem("white_wattle_framed_window_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));

    public static final Block MUD_BRICK_ROUND_WINDOW = registerBlockWithItem("mud_brick_round_window",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block MUD_BRICK_ROUND_WINDOW_PANE = registerBlockWithItem("mud_brick_round_window_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));

    public static final Block WHITE_DAUB_ROUND_WINDOW = registerBlockWithItem("white_daub_round_window",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block WHITE_DAUB_ROUND_WINDOW_PANE = registerBlockWithItem("white_daub_round_window_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));
    public static final Block YELLOW_DAUB_ROUND_WINDOW = registerBlockWithItem("yellow_daub_round_window",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block YELLOW_DAUB_ROUND_WINDOW_PANE = registerBlockWithItem("yellow_daub_round_window_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));

    public static final Block WHITE_DAUB_HOBBIT_WINDOW = registerBlockWithItem("white_daub_hobbit_window",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block WHITE_DAUB_HOBBIT_WINDOW_PANE = registerBlockWithItem("white_daub_hobbit_window_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));
    public static final Block YELLOW_DAUB_HOBBIT_WINDOW = registerBlockWithItem("yellow_daub_hobbit_window",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block YELLOW_DAUB_HOBBIT_WINDOW_PANE = registerBlockWithItem("yellow_daub_hobbit_window_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));

    public static final Block PLASTER_HOBBIT_WINDOW = registerBlockWithItem("plaster_hobbit_window",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block PLASTER_HOBBIT_WINDOW_PANE = registerBlockWithItem("plaster_hobbit_window_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));

    public static final Block PLASTER_ROUND_WINDOW = registerBlockWithItem("plaster_round_window",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block PLASTER_ROUND_WINDOW_PANE = registerBlockWithItem("plaster_round_window_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));

    public static final Block LEAD_GLASS = registerBlockWithItem("lead_glass",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block BLACK_STAINED_LEAD_GLASS = registerBlockWithItem("black_stained_lead_glass",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block BLUE_STAINED_LEAD_GLASS = registerBlockWithItem("blue_stained_lead_glass",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block BROWN_STAINED_LEAD_GLASS = registerBlockWithItem("brown_stained_lead_glass",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block CYAN_STAINED_LEAD_GLASS = registerBlockWithItem("cyan_stained_lead_glass",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block GRAY_STAINED_LEAD_GLASS = registerBlockWithItem("gray_stained_lead_glass",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block GREEN_STAINED_LEAD_GLASS = registerBlockWithItem("green_stained_lead_glass",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block LIGHT_BLUE_STAINED_LEAD_GLASS = registerBlockWithItem("light_blue_stained_lead_glass",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block LIGHT_GRAY_STAINED_LEAD_GLASS = registerBlockWithItem("light_gray_stained_lead_glass",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block LIME_STAINED_LEAD_GLASS = registerBlockWithItem("lime_stained_lead_glass",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block MAGENTA_STAINED_LEAD_GLASS = registerBlockWithItem("magenta_stained_lead_glass",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block ORANGE_STAINED_LEAD_GLASS = registerBlockWithItem("orange_stained_lead_glass",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block PINK_STAINED_LEAD_GLASS = registerBlockWithItem("pink_stained_lead_glass",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block PURPLE_STAINED_LEAD_GLASS = registerBlockWithItem("purple_stained_lead_glass",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block RED_STAINED_LEAD_GLASS = registerBlockWithItem("red_stained_lead_glass",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block WHITE_STAINED_LEAD_GLASS = registerBlockWithItem("white_stained_lead_glass",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block YELLOW_STAINED_LEAD_GLASS = registerBlockWithItem("yellow_stained_lead_glass",
            TransparentBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS));
    public static final Block LEAD_GLASS_PANE = registerBlockWithItem("lead_glass_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));
    public static final Block BLACK_STAINED_LEAD_GLASS_PANE = registerBlockWithItem("black_stained_lead_glass_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));
    public static final Block BLUE_STAINED_LEAD_GLASS_PANE = registerBlockWithItem("blue_stained_lead_glass_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));
    public static final Block BROWN_STAINED_LEAD_GLASS_PANE = registerBlockWithItem("brown_stained_lead_glass_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));
    public static final Block CYAN_STAINED_LEAD_GLASS_PANE = registerBlockWithItem("cyan_stained_lead_glass_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));
    public static final Block GRAY_STAINED_LEAD_GLASS_PANE = registerBlockWithItem("gray_stained_lead_glass_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));
    public static final Block GREEN_STAINED_LEAD_GLASS_PANE = registerBlockWithItem("green_stained_lead_glass_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));
    public static final Block LIGHT_BLUE_STAINED_LEAD_GLASS_PANE = registerBlockWithItem("light_blue_stained_lead_glass_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));
    public static final Block LIGHT_GRAY_STAINED_LEAD_GLASS_PANE = registerBlockWithItem("light_gray_stained_lead_glass_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));
    public static final Block LIME_STAINED_LEAD_GLASS_PANE = registerBlockWithItem("lime_stained_lead_glass_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));
    public static final Block MAGENTA_STAINED_LEAD_GLASS_PANE = registerBlockWithItem("magenta_stained_lead_glass_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));
    public static final Block ORANGE_STAINED_LEAD_GLASS_PANE = registerBlockWithItem("orange_stained_lead_glass_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));
    public static final Block PINK_STAINED_LEAD_GLASS_PANE = registerBlockWithItem("pink_stained_lead_glass_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));
    public static final Block PURPLE_STAINED_LEAD_GLASS_PANE = registerBlockWithItem("purple_stained_lead_glass_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));
    public static final Block RED_STAINED_LEAD_GLASS_PANE = registerBlockWithItem("red_stained_lead_glass_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));
    public static final Block WHITE_STAINED_LEAD_GLASS_PANE = registerBlockWithItem("white_stained_lead_glass_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));
    public static final Block YELLOW_STAINED_LEAD_GLASS_PANE = registerBlockWithItem("yellow_stained_lead_glass_pane",
            PaneBlock::new, AbstractBlock.Settings.copy(Blocks.GLASS_PANE));

    public static final Block BLUE_CUSHION = registerBlockWithItem("blue_cushion",
            CushionBlock::new, AbstractBlock.Settings.copy(Blocks.OAK_SLAB).nonOpaque());
    public static final Block BROWN_CUSHION = registerBlockWithItem("brown_cushion",
            CushionBlock::new, AbstractBlock.Settings.copy(Blocks.OAK_SLAB).nonOpaque());
    public static final Block DARK_BLUE_CUSHION = registerBlockWithItem("dark_blue_cushion",
            CushionBlock::new, AbstractBlock.Settings.copy(Blocks.OAK_SLAB).nonOpaque());
    public static final Block DARK_BROWN_CUSHION = registerBlockWithItem("dark_brown_cushion",
            CushionBlock::new, AbstractBlock.Settings.copy(Blocks.OAK_SLAB).nonOpaque());
    public static final Block DARK_GREEN_CUSHION = registerBlockWithItem("dark_green_cushion",
            CushionBlock::new, AbstractBlock.Settings.copy(Blocks.OAK_SLAB).nonOpaque());
    public static final Block DARK_RED_CUSHION = registerBlockWithItem("dark_red_cushion",
            CushionBlock::new, AbstractBlock.Settings.copy(Blocks.OAK_SLAB).nonOpaque());
    public static final Block GREEN_CUSHION = registerBlockWithItem("green_cushion",
            CushionBlock::new, AbstractBlock.Settings.copy(Blocks.OAK_SLAB).nonOpaque());
    public static final Block RED_CUSHION = registerBlockWithItem("red_cushion",
            CushionBlock::new, AbstractBlock.Settings.copy(Blocks.OAK_SLAB).nonOpaque());

    public static final Block SMALL_BLACK_CURTAIN = registerBlockWithItem("small_black_curtain",
            SmallCurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block SMALL_BLUE_CURTAIN = registerBlockWithItem("small_blue_curtain",
            SmallCurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block SMALL_BROWN_CURTAIN = registerBlockWithItem("small_brown_curtain",
            SmallCurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block SMALL_BURNT_CURTAIN = registerBlockWithItem("small_burnt_curtain",
            SmallCurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block SMALL_DARK_BLUE_CURTAIN = registerBlockWithItem("small_dark_blue_curtain",
            SmallCurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block SMALL_DARK_BROWN_CURTAIN = registerBlockWithItem("small_dark_brown_curtain",
            SmallCurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block SMALL_DARK_GREEN_CURTAIN = registerBlockWithItem("small_dark_green_curtain",
            SmallCurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block SMALL_DARK_RED_CURTAIN = registerBlockWithItem("small_dark_red_curtain",
            SmallCurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block SMALL_FANCY_BLUE_CURTAIN = registerBlockWithItem("small_fancy_blue_curtain",
            SmallCurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block SMALL_FANCY_GREEN_CURTAIN = registerBlockWithItem("small_fancy_green_curtain",
            SmallCurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block SMALL_FANCY_RED_CURTAIN = registerBlockWithItem("small_fancy_red_curtain",
            SmallCurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block SMALL_GRAY_CURTAIN = registerBlockWithItem("small_gray_curtain",
            SmallCurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block SMALL_GREEN_CURTAIN = registerBlockWithItem("small_green_curtain",
            SmallCurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block SMALL_PURPLE_CURTAIN = registerBlockWithItem("small_purple_curtain",
            SmallCurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block SMALL_RED_CURTAIN = registerBlockWithItem("small_red_curtain",
            SmallCurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block SMALL_ROTTEN_CURTAIN = registerBlockWithItem("small_rotten_curtain",
            SmallCurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block SMALL_WHITE_CURTAIN = registerBlockWithItem("small_white_curtain",
            SmallCurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block SMALL_YELLOW_CURTAIN = registerBlockWithItem("small_yellow_curtain",
            SmallCurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));

    public static final Block BLACK_CURTAIN = registerBlockWithItem("black_curtain",
            CurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block BLUE_CURTAIN = registerBlockWithItem("blue_curtain",
            CurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block BROWN_CURTAIN = registerBlockWithItem("brown_curtain",
            CurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block BURNT_CURTAIN = registerBlockWithItem("burnt_curtain",
            CurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block DARK_BLUE_CURTAIN = registerBlockWithItem("dark_blue_curtain",
            CurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block DARK_BROWN_CURTAIN = registerBlockWithItem("dark_brown_curtain",
            CurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block DARK_GREEN_CURTAIN = registerBlockWithItem("dark_green_curtain",
            CurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block DARK_RED_CURTAIN = registerBlockWithItem("dark_red_curtain",
            CurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block FANCY_BLUE_CURTAIN = registerBlockWithItem("fancy_blue_curtain",
            CurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block FANCY_GREEN_CURTAIN = registerBlockWithItem("fancy_green_curtain",
            CurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block FANCY_RED_CURTAIN = registerBlockWithItem("fancy_red_curtain",
            CurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block GRAY_CURTAIN = registerBlockWithItem("gray_curtain",
            CurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block GREEN_CURTAIN = registerBlockWithItem("green_curtain",
            CurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block PURPLE_CURTAIN = registerBlockWithItem("purple_curtain",
            CurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block RED_CURTAIN = registerBlockWithItem("red_curtain",
            CurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block ROTTEN_CURTAIN = registerBlockWithItem("rotten_curtain",
            CurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block WHITE_CURTAIN = registerBlockWithItem("white_curtain",
            CurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block YELLOW_CURTAIN = registerBlockWithItem("yellow_curtain",
            CurtainsBlock::new, AbstractBlock.Settings.copy(Blocks.RED_CARPET).noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));

    public static final Block PAPER_SHEET = registerBlockWithItem("paper_sheet",
            PaperSheetBlock::new, AbstractBlock.Settings.copy(Blocks.SUGAR_CANE).nonOpaque());

    public static final Block TREATED_WOOD_STOOL = registerBlockWithItem("treated_wood_stool",
            WoodStoolBlock::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque());
    public static final Block TREATED_WOOD_BENCH = registerBlockWithItem("treated_wood_bench",
            WoodBenchBlock::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque());
    public static final Block TREATED_WOOD_TABLE = registerBlockWithItem("treated_wood_table",
            WoodTableBlock::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque());
    public static final Block TREATED_WOOD_CHAIR = registerBlockWithItem("treated_wood_chair",
            WoodChairBlock::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque());
    //endregion

    public static final Block WOODEN_BUCKET = registerBlockWithItem("wooden_bucket",
            WoodenBucketBlock::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque());

    public static final Block WATERING_CAN = registerBlock("watering_can",
            WateringCanBlock::new, AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).nonOpaque().requiresTool());
    public static final Block POTTED_ASPEN_SAPLING = registerBlock("potted_aspen_sapling",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.ASPEN_SAPLING, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_ASH_SAPLING = registerBlock("potted_ash_sapling",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.ASH_SAPLING, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_LINDEN_SAPLING = registerBlock("potted_linden_sapling",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.LINDEN_SAPLING, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_ROWAN_SAPLING = registerBlock("potted_rowan_sapling",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.ROWAN_SAPLING, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_BEECH_SAPLING = registerBlock("potted_beech_sapling",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.BEECH_SAPLING, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_CHESTNUT_SAPLING = registerBlock("potted_chestnut_sapling",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.CHESTNUT_SAPLING, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_HOLLY_SAPLING = registerBlock("potted_holly_sapling",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.HOLLY_SAPLING, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_FIR_SAPLING = registerBlock("potted_fir_sapling",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.FIR_SAPLING, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_LARCH_SAPLING = registerBlock("potted_larch_sapling",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.LARCH_SAPLING, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_LEBETHRON_SAPLING = registerBlock("potted_lebethron_sapling",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.LEBETHRON_SAPLING, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_WHITE_LEBETHRON_SAPLING = registerBlock("potted_white_lebethron_sapling",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.WHITE_LEBETHRON_SAPLING, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_MALLORN_SAPLING = registerBlock("potted_mallorn_sapling",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.MALLORN_SAPLING, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_MAPLE_SAPLING = registerBlock("potted_maple_sapling",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.MAPLE_SAPLING, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_SILVER_MAPLE_SAPLING = registerBlock("potted_silver_maple_sapling",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.SILVER_MAPLE_SAPLING, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_MIRKWOOD_SAPLING = registerBlock("potted_mirkwood_sapling",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.MIRKWOOD_SAPLING, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_PALM_SAPLING = registerBlock("potted_palm_sapling",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.PALM_SAPLING, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_WHITE_PALM_SAPLING = registerBlock("potted_white_palm_sapling",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.WHITE_PALM_SAPLING, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_PINE_SAPLING = registerBlock("potted_pine_sapling",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.PINE_SAPLING, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_BLACK_PINE_SAPLING = registerBlock("potted_black_pine_sapling",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.BLACK_PINE_SAPLING, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_DELDUWATH_PINE_SAPLING = registerBlock("potted_delduwath_pine_sapling",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.DELDUWATH_PINE_SAPLING, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_THON_VELEG_SAPLING = registerBlock("potted_thon_veleg_sapling",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.THON_VELEG_SAPLING, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_WHITE_SPRUCE_SAPLING = registerBlock("potted_white_spruce_sapling",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.WHITE_SPRUCE_SAPLING, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_WILLOW_SAPLING = registerBlock("potted_willow_sapling",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.WILLOW_SAPLING, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_UMBRELLA_THORN_SAPLING = registerBlock("potted_umbrella_thorn_sapling",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.UMBRELLA_THORN_SAPLING, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));

    public static final Block POTTED_GREEN_SHRUB = registerBlock("potted_green_shrub",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.GREEN_SHRUB, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_ELANOR = registerBlock("potted_elanor",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.ELANOR, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_MALLOS = registerBlock("potted_mallos",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.MALLOS, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_NIPHREDIL = registerBlock("potted_niphredil",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.NIPHREDIL, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_SIMBELMYNE = registerBlock("potted_simbelmyne",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.SIMBELMYNE, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_YELLOW_FLOWER = registerBlock("potted_yellow_flower",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.YELLOW_FLOWER, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_YELLOW_TROLLIUS = registerBlock("potted_yellow_trollius",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.YELLOW_TROLLIUS, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_TAN_SHRUB = registerBlock("potted_tan_shrub",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.TAN_SHRUB, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_BLUE_GENTIAN = registerBlock("potted_blue_gentian",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.BLUE_GENTIAN, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_GREEN_JEWEL_CORNFLOWER = registerBlock("potted_green_jewel_cornflower",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.GREEN_JEWEL_CORNFLOWER, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_NOBLEWHITE = registerBlock("potted_noblewhite",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.NOBLEWHITE, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_SCORCHED_SHRUB = registerBlock("potted_scorched_shrub",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.SCORCHED_SHRUB, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_FROZEN_SHRUB = registerBlock("potted_frozen_shrub",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.FROZEN_SHRUB, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    
    public static final Block POTTED_CAVE_AMANITA = registerBlock("potted_cave_amanita",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.CAVE_AMANITA, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_DEEP_FIRECAP = registerBlock("potted_deep_firecap",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.DEEP_FIRECAP, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_GHOSTSHROOM = registerBlock("potted_ghostshroom",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.GHOSTSHROOM, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_MORSEL = registerBlock("potted_morsel",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.MORSEL, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_SKYFIRECAP = registerBlock("potted_sky_firecap",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.SKY_FIRECAP, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_TRUMPET_SHROOM = registerBlock("potted_trumpet_shroom",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.TRUMPET_SHROOM, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_TUBESHROOM = registerBlock("potted_tubeshroom",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.TUBESHRROM, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_VIOLET_CAPS = registerBlock("potted_violet_caps",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.VIOLET_CAPS, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_WHITE_MUSHROOM = registerBlock("potted_white_mushroom",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.WHITE_MUSHROOM, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block POTTED_YELLOW_AMANITA = registerBlock("potted_yellow_amanita",
            (settings) -> new FlowerPotBlock(NatureBlockRegistryME.YELLOW_AMANITA, settings),  AbstractBlock.Settings.create().breakInstantly().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));

    public static final Block BROWN_JUG = registerBlockWithItem("brown_jug",
            JugBlock::new, AbstractBlock.Settings.copy(Blocks.DECORATED_POT).nonOpaque());
    public static final Block GRAY_POT = registerBlockWithItem("gray_pot",
            JugBlock::new, AbstractBlock.Settings.copy(Blocks.DECORATED_POT).nonOpaque());
    public static final Block LARGE_JUG = registerBlockWithItem("large_jug",
            JugBlock::new, AbstractBlock.Settings.copy(Blocks.DECORATED_POT).nonOpaque());

    public static final Block AMPHORA = registerBlockWithItem("amphora",
            AmphoraBlock::new, AbstractBlock.Settings.copy(Blocks.DECORATED_POT).nonOpaque());
    public static final Block BROWN_AMPHORA = registerBlockWithItem("brown_amphora",
            AmphoraBlock::new, AbstractBlock.Settings.copy(Blocks.DECORATED_POT).nonOpaque());
    public static final Block GRAY_VASE = registerBlockWithItem("gray_vase",
            AmphoraBlock::new, AbstractBlock.Settings.copy(Blocks.DECORATED_POT).nonOpaque());
    public static final Block DWARVEN_VASE = registerBlockWithItem("dwarven_vase",
            AmphoraBlock::new, AbstractBlock.Settings.copy(Blocks.DECORATED_POT).nonOpaque());

    public static final Block BROWN_JAR = registerBlockWithItem("brown_jar",
            JarBlock::new, AbstractBlock.Settings.copy(Blocks.DECORATED_POT).nonOpaque());
    public static final Block CLAY_JAR = registerBlockWithItem("clay_jar",
            JarBlock::new, AbstractBlock.Settings.copy(Blocks.DECORATED_POT).nonOpaque());
    public static final Block GRAY_JAR = registerBlockWithItem("gray_jar",
            JarBlock::new, AbstractBlock.Settings.copy(Blocks.DECORATED_POT).nonOpaque());

    public static final Block BROWN_FAT_POT = registerBlockWithItem("brown_fat_pot",
            FatPotBlock::new, AbstractBlock.Settings.copy(Blocks.DECORATED_POT).nonOpaque());
    public static final Block FAT_POT = registerBlockWithItem("fat_pot",
            FatPotBlock::new, AbstractBlock.Settings.copy(Blocks.DECORATED_POT).nonOpaque());
    public static final Block GRAY_FAT_POT = registerBlockWithItem("gray_fat_pot",
            FatPotBlock::new, AbstractBlock.Settings.copy(Blocks.DECORATED_POT).nonOpaque());
    public static final Block POT_OF_GOLD = registerBlockWithItem("pot_of_gold",
            FatPotBlock::new, AbstractBlock.Settings.copy(Blocks.DECORATED_POT).nonOpaque());

    public static final Block GOLDEN_CHALICE = registerBlockWithItem("golden_chalice",
            ChaliceBlock::new, AbstractBlock.Settings.copy(Blocks.GOLD_BLOCK).nonOpaque());

    public static final Block COPPER_TREASURE_HEAP_LAYER = registerBlockWithItem("copper_treasure_heap_layer",
            LayersAltBlock::new, AbstractBlock.Settings.copy(Blocks.GOLD_BLOCK).nonOpaque());
    public static final Block SILVER_TREASURE_HEAP_LAYER = registerBlockWithItem("silver_treasure_heap_layer",
            LayersAltBlock::new, AbstractBlock.Settings.copy(Blocks.GOLD_BLOCK).nonOpaque());
    public static final Block GOLD_TREASURE_HEAP_LAYER = registerBlockWithItem("gold_treasure_heap_layer",
            LayersAltBlock::new, AbstractBlock.Settings.copy(Blocks.GOLD_BLOCK).nonOpaque());

    public static final Block COPPER_COIN_PILE = registerBlockWithItem("copper_coin_pile",
            CoinPileBlock::new, AbstractBlock.Settings.copy(Blocks.GOLD_BLOCK).noCollision().nonOpaque());
    public static final Block SILVER_COIN_PILE = registerBlockWithItem("silver_coin_pile",
            CoinPileBlock::new, AbstractBlock.Settings.copy(Blocks.GOLD_BLOCK).noCollision().nonOpaque());
    public static final Block GOLD_COIN_PILE = registerBlockWithItem("gold_coin_pile",
            CoinPileBlock::new, AbstractBlock.Settings.copy(Blocks.GOLD_BLOCK).noCollision().nonOpaque());

    public static final Block CRUDE_ROD = registerBlockWithItem("crude_rod",
            DecorativeRodBlock::new, AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).nonOpaque().requiresTool());
    public static final Block TREATED_STEEL_ROD = registerBlockWithItem("treated_steel_rod",
            DecorativeRodBlock::new, AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).nonOpaque().requiresTool());

    public static final Block ROPE = registerBlockWithItem("rope",
            ChainBlock::new, AbstractBlock.Settings.copy(Blocks.WHITE_WOOL).noCollision());

    public static final Block BRONZE_CHAIN = registerBlockWithItem("bronze_chain",
            ChainBlock::new, AbstractBlock.Settings.copy(Blocks.COPPER_CHAINS.unaffected()));
    public static final Block BRASS_CHAIN = registerBlockWithItem("brass_chain",
            ChainBlock::new, AbstractBlock.Settings.copy(Blocks.COPPER_CHAINS.unaffected()));
    public static final Block BRONZE_BROAD_CHAIN = registerBlockWithItem("bronze_broad_chain",
            ChainBlock::new, AbstractBlock.Settings.copy(Blocks.COPPER_CHAINS.unaffected()));
    public static final Block BRASS_BROAD_CHAIN = registerBlockWithItem("brass_broad_chain",
            ChainBlock::new, AbstractBlock.Settings.copy(Blocks.COPPER_CHAINS.unaffected()));
    public static final Block CRUDE_CHAIN = registerBlockWithItem("crude_chain",
            ChainBlock::new, AbstractBlock.Settings.copy(Blocks.COPPER_CHAINS.oxidized()));
    public static final Block CRUDE_BROAD_CHAIN = registerBlockWithItem("crude_broad_chain",
            ChainBlock::new, AbstractBlock.Settings.copy(Blocks.COPPER_CHAINS.oxidized()));
    public static final Block SPIKY_CHAIN = registerBlockWithItem("spiky_chain",
            ChainBlock::new, AbstractBlock.Settings.copy(Blocks.IRON_CHAIN));

    public static final Block CHIMNEY = registerBlockWithItem("chimney",
            ChimneyBlock::new, AbstractBlock.Settings.copy(Blocks.STONE_BRICKS).requiresTool());

    public static final Block BIG_BRAZIER = registerBlockWithItem("big_brazier",
            BrazierBlock::new, AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).luminance(createLightLevelFromLitBlockState(15)).nonOpaque().requiresTool());
    public static final Block SMALL_BRAZIER = registerBlockWithItem("small_brazier",
            SmallBrazierBlock::new, AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).luminance(createLightLevelFromLitBlockState(15)).nonOpaque().requiresTool());

    public static final Block GILDED_BIG_BRAZIER = registerBlockWithItem("gilded_big_brazier",
            GildedBrazierBlock::new, AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).luminance(createLightLevelFromLitBlockState(15)).nonOpaque().requiresTool());
    public static final Block GILDED_SMALL_BRAZIER = registerBlockWithItem("gilded_small_brazier",
            GildedSmallBrazierBlock::new, AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).luminance(createLightLevelFromLitBlockState(15)).nonOpaque().requiresTool());

    public static final Block FIRE_BOWL = registerBlockWithItem("fire_bowl",
            FireBowlBlock::new, AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).luminance(createLightLevelFromLitBlockState(15)).nonOpaque().requiresTool());

    public static final Block BONFIRE = registerBlockWithItem("bonfire",
            BonfireBlock::new, AbstractBlock.Settings.copy(Blocks.CAMPFIRE).luminance(createLightLevelFromLitBlockState(15)).nonOpaque().requiresTool());

    public static final Block SCONCE = registerBlock("sconce",
            METorchBlock::new, AbstractBlock.Settings.copy(Blocks.LANTERN).luminance(createLightLevelFromLitBlockState(15)).nonOpaque().requiresTool());
    public static final Block WALL_SCONCE = registerBlock("wall_sconce",
            MEWallTorchBlock::new, AbstractBlock.Settings.copy(Blocks.LANTERN).luminance(createLightLevelFromLitBlockState(15)).nonOpaque().requiresTool());

    public static final Block GILDED_SCONCE = registerBlock("gilded_sconce",
            METorchBlock::new, AbstractBlock.Settings.copy(Blocks.LANTERN).luminance(createLightLevelFromLitBlockState(15)).nonOpaque().requiresTool());
    public static final Block GILDED_WALL_SCONCE = registerBlock("gilded_wall_sconce",
            MEWallTorchBlock::new, AbstractBlock.Settings.copy(Blocks.LANTERN).luminance(createLightLevelFromLitBlockState(15)).nonOpaque().requiresTool());

    public static final Block ORCISH_SCONCE = registerBlock("orcish_sconce",
            OrcSconceBlock::new, AbstractBlock.Settings.copy(Blocks.LANTERN).luminance(createLightLevelFromLitBlockState(15)).nonOpaque().requiresTool());
    public static final Block ORCISH_WALL_SCONCE = registerBlock("orcish_wall_sconce",
            MEWallTorchBlock::new, AbstractBlock.Settings.copy(Blocks.LANTERN).luminance(createLightLevelFromLitBlockState(15)).nonOpaque().requiresTool());

    public static final Block GROUND_BOOK = registerBlockWithItem("ground_book",
            GroundBookBlock::new, AbstractBlock.Settings.create().breakInstantly().nonOpaque().noCollision());
    public static final Block DWARVEN_GROUND_BOOK = registerBlockWithItem("dwarven_ground_book",
            DwarvenGroundBookBlock::new, AbstractBlock.Settings.create().breakInstantly().nonOpaque().noCollision());
    // set down from a Ring Lore Tome item, which it keeps and drops; no block item of its own
    public static final Block RING_LORE_GROUND_TOME = registerBlock("ring_lore_ground_tome",
            RingLoreGroundTomeBlock::new,
            AbstractBlock.Settings.create().breakInstantly().nonOpaque().noCollision().dropsNothing()
                    .sounds(BlockSoundGroup.CHISELED_BOOKSHELF)
                    .pistonBehavior(PistonBehavior.DESTROY));
    // controller of the Metallurgic Refinery multiblock; placed first at the bottom centre
    public static final Block REFINERY_HEARTH = registerBlockWithItem("refinery_hearth",
            RefineryHearthBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.STONE_GRAY)
                    .instrument(NoteBlockInstrument.BASEDRUM).requiresTool().strength(3.5F)
                    .sounds(BlockSoundGroup.STONE).nonOpaque());
    // the cells of a formed refinery, one block per theme; no item, and they drop nothing themselves (the Hearth gives back the real block)
    public static final Block MORGUL_REFINERY_PART = registerRefineryPart(RefineryTheme.BLACK_SPEECH);
    public static final Block KHAZAD_REFINERY_PART = registerRefineryPart(RefineryTheme.KHUZDUL);
    public static final Block EDHEL_REFINERY_PART = registerRefineryPart(RefineryTheme.SINDARIN);
    public static final Block EDAIN_REFINERY_PART = registerRefineryPart(RefineryTheme.ADUNAIC);
    public static final List<Block> REFINERY_PARTS = List.of(MORGUL_REFINERY_PART, KHAZAD_REFINERY_PART, EDHEL_REFINERY_PART, EDAIN_REFINERY_PART);

    private static Block registerRefineryPart(RefineryTheme theme) {
        return registerBlock(theme.partId(), settings -> new RefineryPartBlock(theme, settings),
                AbstractBlock.Settings.create().mapColor(MapColor.STONE_GRAY).requiresTool().strength(3.5F)
                        .sounds(BlockSoundGroup.STONE).nonOpaque().dropsNothing()
                        .luminance(RefineryPartBlock::luminance)
                        .pistonBehavior(PistonBehavior.BLOCK));
    }

    public static final Block TREATED_WOOD_LADDER = registerBlockWithItem("treated_wood_ladder",
            ThickLadderBlock::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).sounds(BlockSoundGroup.LADDER).burnable());

    public static final Block ROPE_LADDER = registerBlockWithItem("rope_ladder",
            ThickLadderBlock::new, AbstractBlock.Settings.copy(Blocks.WHITE_WOOL).sounds(BlockSoundGroup.WOOL).burnable());

    public static final Block TALL_BLACK_PINE_DOOR = registerBlock("tall_black_pine_door",
            LargeDoor3x1::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).pistonBehavior(PistonBehavior.BLOCK));
    public static final Block TALL_FIR_DOOR = registerBlock("tall_fir_door",
            LargeDoor3x1::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).pistonBehavior(PistonBehavior.BLOCK));

    public static final Block OAK_STABLE_DOOR = registerBlock("oak_stable_door",
            LargeDoor4x2::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque().pistonBehavior(PistonBehavior.BLOCK));
    public static final Block REINFORCED_BLACK_PINE_DOOR = registerBlock("reinforced_black_pine_door",
            LargeDoor4x2::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque().pistonBehavior(PistonBehavior.BLOCK));
    public static final Block REINFORCED_SPRUCE_DOOR = registerBlock("reinforced_spruce_door",
            LargeDoor4x2::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque().pistonBehavior(PistonBehavior.BLOCK));
    public static final Block SIMPLE_LARCH_GATE = registerBlock("simple_larch_gate",
            LargeDoor4x2::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque().pistonBehavior(PistonBehavior.BLOCK));
    public static final Block RICKETY_SIMPLE_LARCH_DOOR = registerBlock("rickety_simple_larch_door",
            LargeDoor4x2::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque().pistonBehavior(PistonBehavior.BLOCK));
    public static final Block SPRUCE_STABLE_DOOR = registerBlock("spruce_stable_door",
            LargeDoor4x2::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque().pistonBehavior(PistonBehavior.BLOCK));

    public static final Block LARGE_STURDY_DOOR = registerBlock("large_sturdy_door",
            LargeDoor5x3::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque().pistonBehavior(PistonBehavior.BLOCK));

    public static final Block LARGE_BEECH_FENCE_GATE = registerBlock("large_beech_fence_gate",
            LargeDoor1x2::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque().pistonBehavior(PistonBehavior.BLOCK));

    public static final Block LARCH_HOBBIT_DOOR = registerBlock("larch_hobbit_door",
            LargeDoor2x2::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque().pistonBehavior(PistonBehavior.BLOCK));
    public static final Block SPRUCE_HOBBIT_DOOR = registerBlock("spruce_hobbit_door",
            LargeDoor2x2::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque().pistonBehavior(PistonBehavior.BLOCK));

    public static final Block BLUE_HOBBIT_DOOR = registerBlock("blue_hobbit_door",
            LargeDoor2x2::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque().pistonBehavior(PistonBehavior.BLOCK));
    public static final Block GREEN_HOBBIT_DOOR = registerBlock("green_hobbit_door",
            LargeDoor2x2::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque().pistonBehavior(PistonBehavior.BLOCK));
    public static final Block LIGHT_BLUE_HOBBIT_DOOR = registerBlock("light_blue_hobbit_door",
            LargeDoor2x2::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque().pistonBehavior(PistonBehavior.BLOCK));
    public static final Block RED_HOBBIT_DOOR = registerBlock("red_hobbit_door",
            LargeDoor2x2::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque().pistonBehavior(PistonBehavior.BLOCK));
    public static final Block YELLOW_HOBBIT_DOOR = registerBlock("yellow_hobbit_door",
            LargeDoor2x2::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque().pistonBehavior(PistonBehavior.BLOCK));

    public static final Block GREAT_GONDORIAN_GATE = registerBlock("great_gondorian_gate",
            LargeDoor10x5::new, AbstractBlock.Settings.copy(Blocks.IRON_DOOR).nonOpaque().pistonBehavior(PistonBehavior.BLOCK));

    public static final Block GREAT_DWARVEN_GATE = registerBlock("great_dwarven_gate",
            LargeDoor5x2::new, AbstractBlock.Settings.copy(Blocks.IRON_DOOR).nonOpaque().pistonBehavior(PistonBehavior.BLOCK));
    public static final Block HIDDEN_DWARVEN_DOOR = registerBlock("hidden_dwarven_door",
            LargeThickDoor3x2::new, AbstractBlock.Settings.copy(Blocks.STONE).nonOpaque().pistonBehavior(PistonBehavior.BLOCK));
    public static final Block VARNISHED_DWARVEN_DOOR = registerBlock("varnished_dwarven_door",
            LargeDoor4x2::new, AbstractBlock.Settings.copy(Blocks.IRON_DOOR).nonOpaque().pistonBehavior(PistonBehavior.BLOCK));
    public static final Block RUINED_DWARVEN_DOOR = registerBlock("ruined_dwarven_door",
            LargeDoor4x2::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque().pistonBehavior(PistonBehavior.BLOCK));

    public static final Block GREAT_ELVEN_GATE = registerBlock("great_elven_gate",
            LargeDoor6x2::new, AbstractBlock.Settings.copy(Blocks.OAK_DOOR).nonOpaque().pistonBehavior(PistonBehavior.BLOCK));

    public static final Block GREAT_ORCISH_GATE = registerBlock("great_orcish_gate",
            LargeDoor10x4::new, AbstractBlock.Settings.copy(Blocks.IRON_DOOR).nonOpaque().pistonBehavior(PistonBehavior.BLOCK));

    public static final Block FANCY_BED = registerBlockWithItem("fancy_bed",
            (settings) -> new CustomBedBlock(DyeColor.BLACK, settings), AbstractBlock.Settings.copy(Blocks.BLACK_BED),
            new Item.Settings().maxCount(1));
    public static final Block FUR_BED = registerBlockWithItem("fur_bed",
            (settings) -> new CustomBedBlock(DyeColor.BLACK, settings), AbstractBlock.Settings.copy(Blocks.BLACK_BED),
            new Item.Settings().maxCount(1));
    public static final Block STRAW_BED = registerBlockWithItem("straw_bed",
            (settings) -> new CustomBedBlock(DyeColor.BLACK, settings), AbstractBlock.Settings.copy(Blocks.BLACK_BED),
            new Item.Settings().maxCount(1));

    public static final Block ARKENSTONE = registerBlock("arkenstone",
            ArkenstoneBlock::new, AbstractBlock.Settings.copy(Blocks.AMETHYST_BLOCK).luminance((state -> 7)).nonOpaque().requiresTool());
    public static final Block WALL_ARKENSTONE = registerBlock("wall_arkenstone",
            ArkenstoneWallBlock::new, AbstractBlock.Settings.copy(Blocks.AMETHYST_BLOCK).luminance((state -> 7)).nonOpaque().requiresTool());

    /** The lapidary arts' focused lamps (their items are in ResourceItemsME). */
    public static final Block CITRINE_BULLSEYE_LAMP = registerBlock("citrine_bullseye_lamp",
            settings -> new BeamLampBlock(BeamLampKind.BULLSEYE, settings),
            AbstractBlock.Settings.create().luminance(state -> state.get(Properties.LIT) ? BeamLampKind.GLOW : 0)
                    .strength(1.0f).nonOpaque().sounds(BlockSoundGroup.LANTERN).pistonBehavior(PistonBehavior.DESTROY));
    public static final Block MIRDAIN_BEAM_LAMP = registerBlock("mirdain_beam_lamp",
            settings -> new BeamLampBlock(BeamLampKind.MIRDAIN, settings),
            AbstractBlock.Settings.create().luminance(state -> state.get(Properties.LIT) ? BeamLampKind.GLOW : 0)
                    .strength(1.0f).nonOpaque().sounds(BlockSoundGroup.LANTERN).pistonBehavior(PistonBehavior.DESTROY));

    /** From the assets repo's crystal and light set; placeable, no behaviour yet. */
    public static final Block CRYSTAL_MIRROR = registerBlockWithItem("crystal_mirror", CrystalMirrorBlock::new,
            AbstractBlock.Settings.copy(Blocks.SPRUCE_PLANKS).strength(1.0f).nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block LIGHT_CONCENTRATOR = registerBlockWithItem("light_concentrator", LightConcentratorBlock::new,
            AbstractBlock.Settings.copy(Blocks.SPRUCE_PLANKS).strength(1.5f).nonOpaque());

    public static final Block REINFORCED_SCAFFOLDING = registerBlock("reinforced_scaffolding",
            ReinforcedScaffoldingBlock::new, AbstractBlock.Settings.copy(Blocks.SCAFFOLDING).mapColor(MapColor.SPRUCE_BROWN)
                    .sounds(BlockSoundGroup.WOOD).allowsSpawning(Blocks::never).pistonBehavior(PistonBehavior.DESTROY).solidBlock(Blocks::never));

    public static final Block BEAM_LIGHT = registerBlock("beam_light", BeamLightBlock::new,
            AbstractBlock.Settings.create().replaceable().noCollision().dropsNothing().nonOpaque().noBlockBreakParticles()
                    .luminance(state -> state.get(BeamLightBlock.LEVEL))
                    .pistonBehavior(PistonBehavior.DESTROY));

    // mended from finds in the island ruins
    public static final Block NOLDORIN_VASE = registerBlockWithItem("noldorin_vase",
            net.sevenstars.middleearth.block.special.relics.NoldorinVaseBlock::new, AbstractBlock.Settings.create().strength(0.6f).sounds(BlockSoundGroup.DECORATED_POT).nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
    public static final Block NOLDORIN_MOSAIC = registerBlockWithItem("noldorin_mosaic",
            Block::new, AbstractBlock.Settings.copy(Blocks.CALCITE).requiresTool());
    // Opens the customisation screen for every race
    public static final Block STANDING_MIRROR = registerBlockWithItem("standing_mirror",
            net.sevenstars.middleearth.block.special.StandingMirrorBlock::new, AbstractBlock.Settings.create().strength(1.5f).sounds(BlockSoundGroup.WOOD).nonOpaque().pistonBehavior(PistonBehavior.DESTROY), new Item.Settings().maxCount(1));

    public static Block registerBlock(String name, Function<AbstractBlock.Settings, Block> factory, AbstractBlock.Settings settings) {
        return BlockRegistrar.register(name, factory, settings);
    }

    public static Block registerBlockWithItem(String name, Function<AbstractBlock.Settings, Block> factory, AbstractBlock.Settings settings) {
        return registerBlockWithItem(name, factory, settings, new Item.Settings());
    }

    public static Block registerBlockWithItem(String name, Function<AbstractBlock.Settings, Block> factory, AbstractBlock.Settings settings, Item.Settings itemSettings) {
        return BlockRegistrar.registerWithItem(name, factory, settings, itemSettings, ItemGroupsME.DECORATIVES_BLOCKS_CONTENT);
    }

    private static ToIntFunction<BlockState> createLightLevelFromLitBlockState(int litLevel) {
        return (state) -> (Boolean) state.get(Properties.LIT) ? litLevel : 0;
    }

    public static void registerModBlocks() {
        MiddleEarth.LOGGER.logDebugMsg("Registering ModBlocks for " + MiddleEarth.MOD_ID);
    }
}
