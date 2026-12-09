package net.sevenstars.middleearth.block.registration;

import net.sevenstars.middleearth.features.building.StoneBlockSetRegistryME;

import net.sevenstars.middleearth.MiddleEarth;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.ExperienceDroppingBlock;
import net.minecraft.util.math.intprovider.UniformIntProvider;

import java.util.Arrays;
import java.util.List;

public class OreStoneSetRegistryME {
    public static final float STONE_STRENGTH = 2.0f;
    public static final float DEEPSLATE_STRENGTH = 2.5f;
    public static final float NURGON_STRENGTH = 3.0f;
    public static final float MEDGON_STRENGTH = 4.0f;

    public static OreRockSet STONE = registerOreSet("", STONE_STRENGTH,
            List.of(ORES.TIN_ORE, ORES.ZINC_ORE), Blocks.STONE);
    public static OreRockSet CALCITE = registerOreSet("calcite_", STONE_STRENGTH,
            Arrays.asList(ORES.COAL_ORE, ORES.COPPER_ORE, ORES.TIN_ORE, ORES.ZINC_ORE), Blocks.CALCITE);

    public static OreRockSet ASHEN = registerOreSet("ashen_", STONE_STRENGTH,
            Arrays.asList(ORES.COAL_ORE, ORES.COPPER_ORE, ORES.TIN_ORE, ORES.ZINC_ORE), StoneBlockSetRegistryME.ASHENSTONE_SET.baseBlocks.base());
    public static OreRockSet CHALK = registerOreSet("chalk_", STONE_STRENGTH,
            Arrays.asList(ORES.COAL_ORE, ORES.COPPER_ORE, ORES.TIN_ORE, ORES.ZINC_ORE), StoneBlockSetRegistryME.CHALK_SET.baseBlocks.base());
    public static OreRockSet GABBRO = registerOreSet("gabbro_", STONE_STRENGTH,
            Arrays.asList(ORES.COAL_ORE, ORES.COPPER_ORE, ORES.TIN_ORE, ORES.ZINC_ORE), StoneBlockSetRegistryME.GABBRO_SET.baseBlocks.base());
    public static OreRockSet IRONSTONE = registerOreSet("ironstone_", STONE_STRENGTH,
            Arrays.asList(ORES.COAL_ORE, ORES.COPPER_ORE, ORES.TIN_ORE, ORES.ZINC_ORE), StoneBlockSetRegistryME.IRONSTONE_SET.baseBlocks.base());
    public static OreRockSet KHAGALABAN = registerOreSet("khagalaban_", STONE_STRENGTH,
            Arrays.asList(ORES.COAL_ORE, ORES.COPPER_ORE, ORES.TIN_ORE, ORES.ZINC_ORE), StoneBlockSetRegistryME.KHAGALABAN_SET.baseBlocks.base());
    public static OreRockSet LIMESTONE = registerOreSet("limestone_", STONE_STRENGTH,
            Arrays.asList(ORES.COAL_ORE, ORES.COPPER_ORE, ORES.TIN_ORE, ORES.ZINC_ORE), StoneBlockSetRegistryME.LIMESTONE_SET.baseBlocks.base());
    public static OreRockSet SLATE = registerOreSet("slate_", STONE_STRENGTH,
            Arrays.asList(ORES.COAL_ORE, ORES.COPPER_ORE, ORES.TIN_ORE, ORES.ZINC_ORE), StoneBlockSetRegistryME.SLATE_SET.baseBlocks.base());
    public static OreRockSet TRAVERTINE = registerOreSet("travertine_", STONE_STRENGTH,
            Arrays.asList(ORES.COAL_ORE, ORES.COPPER_ORE, ORES.TIN_ORE, ORES.ZINC_ORE), StoneBlockSetRegistryME.TRAVERTINE_SET.baseBlocks.base());

    public static OreRockSet DEEPSLATE = registerOreSet("deepslate_", DEEPSLATE_STRENGTH,
            Arrays.asList(ORES.TIN_ORE, ORES.ZINC_ORE, ORES.LEAD_ORE), Blocks.DEEPSLATE);

    public static OreRockSet NURGON = registerOreSet("nurgon_", NURGON_STRENGTH,
            Arrays.asList(ORES.TIN_ORE, ORES.ZINC_ORE, ORES.LEAD_ORE, ORES.SILVER_ORE, ORES.GOLD_ORE, ORES.IRON_ORE,
                    ORES.EMERALD_ORE, ORES.RUBY_ORE, ORES.SAPPHIRE_ORE), StoneBlockSetRegistryME.NURGON_SET.baseBlocks.base());

    public static OreRockSet MEDGON = registerOreSet("medgon_", MEDGON_STRENGTH,
            Arrays.asList(ORES.LEAD_ORE, ORES.SILVER_ORE, ORES.GOLD_ORE, ORES.IRON_ORE, ORES.MITHRIL_ORE,
            ORES.ADAMANT_ORE, ORES.EMERALD_ORE, ORES.RUBY_ORE, ORES.SAPPHIRE_ORE), StoneBlockSetRegistryME.MEDGON_SET.baseBlocks.base());

    public static OreRockSet[] sets = new OreRockSet[] {
            STONE,
            CALCITE,

            ASHEN,
            CHALK,
            GABBRO,
            IRONSTONE,
            KHAGALABAN,
            LIMESTONE,
            SLATE,
            TRAVERTINE,

            DEEPSLATE,

            NURGON,

            MEDGON,
    };

    public record OreRockSet(Block coal_ore, Block copper_ore, Block tin_ore, Block zinc_ore, Block lead_ore, Block silver_ore, Block gold_ore, Block iron_ore, 
                             Block mithril_ore, Block adamant_ore, Block emerald_ore, Block ruby_ore, Block sapphire_ore, Block origin) {
    }

    public static OreRockSet registerOreSet(String rockName, float strength_mult, List<ORES> ores, Block origin) {

        Block coal_ore = null;
        Block copper_ore = null;
        Block tin_ore = null;
        Block zinc_ore = null;
        Block lead_ore = null;
        Block silver_ore = null;
        Block gold_ore = null;
        Block iron_ore = null;
        Block mithril_ore = null;
        Block adamant_ore = null;
        Block emerald_ore = null;
        Block ruby_ore = null;
        Block sapphire_ore = null;

        if(ores.contains(ORES.COAL_ORE)){
            coal_ore = NatureBlockRegistryME.registerBlock(
                    rockName + "coal_ore", (settings) -> new ExperienceDroppingBlock(UniformIntProvider.create(0, 2), settings),
                    AbstractBlock.Settings.copy(Blocks.COAL_ORE).strength(STONE_STRENGTH * strength_mult, 3*strength_mult).requiresTool(), true);
        }

        if(ores.contains(ORES.COPPER_ORE)) {
            copper_ore = NatureBlockRegistryME.registerBlock(
                    rockName + "copper_ore", Block::new, AbstractBlock.Settings.copy(Blocks.COPPER_ORE).strength(
                            STONE_STRENGTH * strength_mult, 3*strength_mult).requiresTool(), true);
        }

        if(ores.contains(ORES.TIN_ORE)) {
            tin_ore = NatureBlockRegistryME.registerBlock(
                    rockName + "tin_ore", Block::new, AbstractBlock.Settings.copy(Blocks.IRON_ORE).strength(
                            STONE_STRENGTH * strength_mult, 3*strength_mult).requiresTool(), true);
        }
        if(ores.contains(ORES.ZINC_ORE)) {
            zinc_ore = NatureBlockRegistryME.registerBlock(
                    rockName + "zinc_ore", Block::new, AbstractBlock.Settings.copy(Blocks.IRON_ORE).strength(
                            STONE_STRENGTH * strength_mult, 3*strength_mult).requiresTool(), true);
        }

        if(ores.contains(ORES.LEAD_ORE)) {
            lead_ore = NatureBlockRegistryME.registerBlock(
                    rockName + "lead_ore", Block::new, AbstractBlock.Settings.copy(Blocks.IRON_ORE).strength(
                            STONE_STRENGTH * strength_mult, 3*strength_mult).requiresTool(), true);
        }

        if(ores.contains(ORES.SILVER_ORE)) {
            silver_ore = NatureBlockRegistryME.registerBlock(
                    rockName + "silver_ore", Block::new, AbstractBlock.Settings.copy(Blocks.GOLD_ORE).strength(
                            STONE_STRENGTH * strength_mult, 3*strength_mult).requiresTool(), true);
        }

        if(ores.contains(ORES.GOLD_ORE)) {
            gold_ore = NatureBlockRegistryME.registerBlock(
                    rockName + "gold_ore", Block::new, AbstractBlock.Settings.copy(Blocks.GOLD_ORE).strength(
                            STONE_STRENGTH * strength_mult, 3*strength_mult).requiresTool(), true);
        }

        if(ores.contains(ORES.IRON_ORE)) {
            iron_ore = NatureBlockRegistryME.registerBlock(
                    rockName + "iron_ore", Block::new, AbstractBlock.Settings.copy(Blocks.IRON_ORE).strength(
                            STONE_STRENGTH * strength_mult, 3*strength_mult).requiresTool(), true);
        }

        if(ores.contains(ORES.EMERALD_ORE)) {
            emerald_ore = NatureBlockRegistryME.registerBlock(
                    rockName + "emerald_ore", Block::new, AbstractBlock.Settings.copy(Blocks.EMERALD_ORE).strength(
                            STONE_STRENGTH * strength_mult, 3*strength_mult).requiresTool(), true);
        }

        if(ores.contains(ORES.RUBY_ORE)) {
            ruby_ore = NatureBlockRegistryME.registerBlock(
                    rockName + "ruby_ore", Block::new, AbstractBlock.Settings.copy(Blocks.EMERALD_ORE).strength(
                            STONE_STRENGTH * strength_mult, 3*strength_mult).requiresTool(), true);
        }

        if(ores.contains(ORES.SAPPHIRE_ORE)) {
            sapphire_ore = NatureBlockRegistryME.registerBlock(
                    rockName + "sapphire_ore", Block::new, AbstractBlock.Settings.copy(Blocks.EMERALD_ORE).strength(
                            STONE_STRENGTH * strength_mult, 3*strength_mult).requiresTool(), true);
        }

        if(ores.contains(ORES.ADAMANT_ORE)) {
            adamant_ore = NatureBlockRegistryME.registerBlock(
                    rockName + "adamant_ore", Block::new, AbstractBlock.Settings.copy(Blocks.DIAMOND_ORE).strength(
                            STONE_STRENGTH * strength_mult, 3*strength_mult).requiresTool(), true);
        }

        if(ores.contains(ORES.MITHRIL_ORE)) {
            mithril_ore = NatureBlockRegistryME.registerBlock(
                    rockName + "mithril_ore", Block::new, AbstractBlock.Settings.copy(Blocks.DIAMOND_ORE).strength(
                            STONE_STRENGTH * strength_mult, 3*strength_mult).requiresTool(), true);
        }

        return new OreRockSet(coal_ore, copper_ore, tin_ore, zinc_ore, lead_ore, silver_ore, gold_ore, iron_ore, mithril_ore,
                adamant_ore, emerald_ore, ruby_ore, sapphire_ore, origin);
    }

    public static void registerModBlockSets() {
        MiddleEarth.LOGGER.logDebugMsg("Registering OreSets for " + MiddleEarth.MOD_ID);
    }

    enum ORES{
        COAL_ORE,
        COPPER_ORE,
        TIN_ORE,
        ZINC_ORE,
        LEAD_ORE,
        SILVER_ORE,
        GOLD_ORE,
        IRON_ORE,
        MITHRIL_ORE,
        ADAMANT_ORE,
        EMERALD_ORE,
        RUBY_ORE,
        SAPPHIRE_ORE,
        ;
    }
}
