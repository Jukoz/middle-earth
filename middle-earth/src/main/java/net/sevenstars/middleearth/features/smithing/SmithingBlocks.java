package net.sevenstars.middleearth.features.smithing;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.state.property.Properties;
import net.sevenstars.middleearth.features.smithing.block.SmithingStyle;
import net.sevenstars.middleearth.common.registration.BlockRegistrar;
import net.sevenstars.middleearth.features.smithing.block.bellows.BellowsBlock;
import net.sevenstars.middleearth.features.smithing.block.crucible.CrucibleBlock;
import net.sevenstars.middleearth.features.smithing.block.crucible.CruciblePieceBlock;
import net.sevenstars.middleearth.features.smithing.block.crucible.CrucibleVesselBlock;
import net.sevenstars.middleearth.features.smithing.block.forge.ForgeBlock;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.dwarvenTreatedAnvil.DwarvenShapingAnvilBlock;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.elvenTreatedAnvil.ElvenTreatedAnvilblock;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.orcishTreatedAnvil.OrcishTreatedAnvilblock;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.stoneanvil.StoneAnvilBlock;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.treatedAnvil.TreatedAnvilblock;
import net.minecraft.block.LeveledCauldronBlock;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.features.smithing.block.OilCauldron;
import net.sevenstars.middleearth.features.smithing.block.coalforge.CoalForgeBlock;
import net.sevenstars.middleearth.features.smithing.block.castingbench.CastingBenchBlock;
import net.sevenstars.middleearth.features.smithing.block.largeforge.LargeForgeBlock;

public class SmithingBlocks {
    public static final Block FORGE = BlockRegistrar.register("forge",
            ForgeBlock::new, AbstractBlock.Settings.copy(Blocks.BRICKS).luminance(state -> state.get(Properties.LIT) ? 15 : 0).strength(1.65f).requiresTool());

    public static final Block DWARVEN_FORGE = BlockRegistrar.register("dwarven_forge",
            settings -> new ForgeBlock(settings, SmithingStyle.DWARVEN), AbstractBlock.Settings.copy(Blocks.BRICKS).nonOpaque()
                    .luminance(state -> state.get(Properties.LIT) ? 15 : 0).strength(1.65f).requiresTool());
    public static final Block ELVEN_FORGE = BlockRegistrar.register("elven_forge",
            settings -> new ForgeBlock(settings, SmithingStyle.ELVEN), AbstractBlock.Settings.copy(Blocks.BRICKS).nonOpaque()
                    .luminance(state -> state.get(Properties.LIT) ? 15 : 0).strength(1.65f).requiresTool());
    public static final Block ORCISH_FORGE = BlockRegistrar.register("orcish_forge",
            settings -> new ForgeBlock(settings, SmithingStyle.ORCISH), AbstractBlock.Settings.copy(Blocks.BRICKS).nonOpaque()
                    .luminance(state -> state.get(Properties.LIT) ? 15 : 0).strength(1.65f).requiresTool());

    public static final Block COAL_FORGE = BlockRegistrar.register("coal_forge",
            CoalForgeBlock::new, AbstractBlock.Settings.copy(Blocks.COBBLESTONE)
                    .strength(2.0f).requiresTool().nonOpaque()
                    .luminance(state -> state.get(CoalForgeBlock.FIRE)
                            == CoalForgeBlock.Fire.LIT ? 12 : 0));

    public static final Block FOUNDRY = BlockRegistrar.register("foundry",
            CrucibleBlock::new, AbstractBlock.Settings.copy(Blocks.BRICKS).strength(1.65f).requiresTool().nonOpaque()
                    .luminance(state -> state.get(CrucibleBlock.LIGHT)));
    public static final Block DWARVEN_FOUNDRY = BlockRegistrar.register("dwarven_foundry",
            settings -> new CrucibleBlock(settings, SmithingStyle.DWARVEN), AbstractBlock.Settings.copy(Blocks.BRICKS).strength(1.65f).requiresTool().nonOpaque()
                    .luminance(state -> state.get(CrucibleBlock.LIGHT)));
    public static final Block ELVEN_FOUNDRY = BlockRegistrar.register("elven_foundry",
            settings -> new CrucibleBlock(settings, SmithingStyle.ELVEN), AbstractBlock.Settings.copy(Blocks.BRICKS).strength(1.65f).requiresTool().nonOpaque()
                    .luminance(state -> state.get(CrucibleBlock.LIGHT)));
    public static final Block ORCISH_FOUNDRY = BlockRegistrar.register("orcish_foundry",
            settings -> new CrucibleBlock(settings, SmithingStyle.ORCISH), AbstractBlock.Settings.copy(Blocks.BRICKS).strength(1.65f).requiresTool().nonOpaque()
                    .luminance(state -> state.get(CrucibleBlock.LIGHT)));
    public static final Block CRUCIBLE = BlockRegistrar.register("crucible",
            CrucibleVesselBlock::new, AbstractBlock.Settings.copy(Blocks.TERRACOTTA).strength(1.25f).requiresTool().nonOpaque());
    public static final Block CASTING_BENCH = BlockRegistrar.register("casting_bench",
            CastingBenchBlock::new, AbstractBlock.Settings.copy(Blocks.COBBLESTONE).strength(2.0f).requiresTool().nonOpaque());
    public static final Block LARGE_FORGE = BlockRegistrar.register("large_forge", LargeForgeBlock::new,
            AbstractBlock.Settings.copy(Blocks.STONE_BRICKS).strength(2.0f).nonOpaque().dropsNothing()
                    .luminance(state -> state.get(LargeForgeBlock.LIT) && state.get(LargeForgeBlock.CELL) == LargeForgeBlock.ANCHOR ? 13 : 0));
    // never placed: only carries the foundry's moving pieces as block models
    public static final Block FOUNDRY_PIECE = BlockRegistrar.register("foundry_piece",
            CruciblePieceBlock::new, AbstractBlock.Settings.create().noCollision().nonOpaque().dropsNothing());

    public static final Block STONE_ANVIL = BlockRegistrar.register("stone_anvil",
            StoneAnvilBlock::new, AbstractBlock.Settings.copy(Blocks.STONE).requiresTool().nonOpaque());

    public static final Block TREATED_ANVIL = BlockRegistrar.register("treated_anvil",
            TreatedAnvilblock::new, AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(1.65f).requiresTool().nonOpaque());
    public static final Block DWARVEN_TREATED_ANVIL = BlockRegistrar.register("dwarven_treated_anvil",
            DwarvenShapingAnvilBlock::new, AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(1.65f).requiresTool().nonOpaque());
    public static final Block ELVEN_TREATED_ANVIL = BlockRegistrar.register("elven_treated_anvil",
            ElvenTreatedAnvilblock::new, AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(1.65f).requiresTool().nonOpaque());
    public static final Block ORCISH_TREATED_ANVIL = BlockRegistrar.register("orcish_treated_anvil",
            OrcishTreatedAnvilblock::new, AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(1.65f).requiresTool().nonOpaque());

    public static final Block BELLOWS = BlockRegistrar.register("bellows",
            BellowsBlock::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque());

    public static final Block OIL_CAULDRON = BlockRegistrar.register("oil_cauldron",
            settings -> new LeveledCauldronBlock(Biome.Precipitation.NONE,
                    OilCauldron.BEHAVIOR, settings),
            AbstractBlock.Settings.copy(Blocks.CAULDRON).lootTable(Blocks.CAULDRON.getLootTableKey()));

    public static final Block QUENCHING_BARREL = BlockRegistrar.register("quenching_barrel",
            net.sevenstars.middleearth.features.smithing.block.QuenchingBarrelBlock::new,
            AbstractBlock.Settings.copy(Blocks.BARREL).strength(2.0f).nonOpaque());
}
