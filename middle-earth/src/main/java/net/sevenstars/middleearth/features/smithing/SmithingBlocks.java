package net.sevenstars.middleearth.features.smithing;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.state.property.Properties;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.sevenstars.middleearth.common.registration.BlockRegistrar;
import net.sevenstars.middleearth.features.smithing.block.bellows.BellowsBlock;
import net.sevenstars.middleearth.features.smithing.block.forge.ForgeBlock;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.ShapingAnvilBlock;

public class SmithingBlocks {
    // Facing north
    private static final VoxelShape STONE_ANVIL_SHAPE = VoxelShapes.union(
            Block.createCuboidShape(1, 0, 1, 15, 10, 15),
            Block.createCuboidShape(2, 10, 3, 14, 16, 14),
            Block.createCuboidShape(3, 10, 1, 10, 14, 3));
    private static final VoxelShape TREATED_ANVIL_SHAPE = VoxelShapes.union(
            Block.createCuboidShape(1, 0, 1, 15, 6, 15),
            Block.createCuboidShape(1, 12, 4, 15, 16, 12),
            Block.createCuboidShape(4, 6, 5, 12, 12, 11));
    private static final VoxelShape DWARVEN_ANVIL_SHAPE = VoxelShapes.union(
            Block.createCuboidShape(1, 0, 1, 15, 5, 15),
            Block.createCuboidShape(2, 5, 3, 14, 12, 13),
            Block.createCuboidShape(0, 12, 3, 16, 16, 13),
            Block.createCuboidShape(0, 0, 5, 2, 7, 11),
            Block.createCuboidShape(14, 0, 5, 16, 7, 11));
    private static final VoxelShape ELVEN_ANVIL_SHAPE = VoxelShapes.union(
            Block.createCuboidShape(2, 0, 2, 14, 5, 14),
            Block.createCuboidShape(12, 12, 6, 16, 16, 10),
            Block.createCuboidShape(4, 13, 6, 12, 16, 10),
            Block.createCuboidShape(0, 14, 7, 4, 16, 9),
            Block.createCuboidShape(5, 5, 6, 11, 13, 10));
    private static final VoxelShape ORCISH_ANVIL_SHAPE = VoxelShapes.union(
            Block.createCuboidShape(3, 0, 3, 13, 10, 13),
            Block.createCuboidShape(1, 14, 7, 4, 16, 9),
            Block.createCuboidShape(4, 13, 5, 12, 16, 11),
            Block.createCuboidShape(12, 14, 7, 15, 16, 9),
            Block.createCuboidShape(5, 7, 5, 11, 13, 11));

    public static final Block FORGE = BlockRegistrar.register("forge",
            ForgeBlock::new, AbstractBlock.Settings.copy(Blocks.BRICKS).luminance(state -> state.get(Properties.LIT) ? 15 : 0).strength(1.65f).requiresTool());

    public static final Block STONE_ANVIL = BlockRegistrar.register("stone_anvil",
            settings -> new ShapingAnvilBlock(STONE_ANVIL_SHAPE, () -> SmithingBlockEntities.STONE_ANVIL, settings),
            AbstractBlock.Settings.copy(Blocks.STONE).requiresTool().nonOpaque());

    public static final Block TREATED_ANVIL = BlockRegistrar.register("treated_anvil",
            settings -> new ShapingAnvilBlock(TREATED_ANVIL_SHAPE, () -> SmithingBlockEntities.TREATED_ANVIL, settings),
            AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(1.65f).requiresTool().nonOpaque());
    public static final Block DWARVEN_TREATED_ANVIL = BlockRegistrar.register("dwarven_treated_anvil",
            settings -> new ShapingAnvilBlock(DWARVEN_ANVIL_SHAPE, () -> SmithingBlockEntities.TREATED_ANVIL, settings),
            AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(1.65f).requiresTool().nonOpaque());
    public static final Block ELVEN_TREATED_ANVIL = BlockRegistrar.register("elven_treated_anvil",
            settings -> new ShapingAnvilBlock(ELVEN_ANVIL_SHAPE, () -> SmithingBlockEntities.TREATED_ANVIL, settings),
            AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(1.65f).requiresTool().nonOpaque());
    public static final Block ORCISH_TREATED_ANVIL = BlockRegistrar.register("orcish_treated_anvil",
            settings -> new ShapingAnvilBlock(ORCISH_ANVIL_SHAPE, () -> SmithingBlockEntities.TREATED_ANVIL, settings),
            AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(1.65f).requiresTool().nonOpaque());

    public static final Block BELLOWS = BlockRegistrar.register("bellows",
            BellowsBlock::new, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque());
}
