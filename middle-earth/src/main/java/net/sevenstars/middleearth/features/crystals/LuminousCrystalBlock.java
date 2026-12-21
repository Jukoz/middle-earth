package net.sevenstars.middleearth.features.crystals;

import net.minecraft.block.AmethystClusterBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BuddingAmethystBlock;
import net.minecraft.block.PillarBlock;
import net.minecraft.fluid.Fluids;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;

/** Block of Luminous Crystal: a pillar that grows luminous buds on its open faces, at half the Luminous Izheraban rate. */
public class LuminousCrystalBlock extends PillarBlock {
    private static final Direction[] DIRECTIONS = Direction.values();

    public LuminousCrystalBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (random.nextInt(10) != 0) return;
        Direction direction = DIRECTIONS[random.nextInt(DIRECTIONS.length)];
        BlockPos budPos = pos.offset(direction);
        BlockState there = world.getBlockState(budPos);
        Block next = null;
        if (BuddingAmethystBlock.canGrowIn(there)) {
            next = LuminousBlocks.GROWTH.get(0);
        } else {
            for (int i = 0; i < LuminousBlocks.GROWTH.size() - 1; i++) {
                if (there.isOf(LuminousBlocks.GROWTH.get(i)) && there.get(AmethystClusterBlock.FACING) == direction) {
                    next = LuminousBlocks.GROWTH.get(i + 1);
                    break;
                }
            }
        }
        if (next != null) {
            world.setBlockState(budPos, next.getDefaultState().with(AmethystClusterBlock.FACING, direction)
                    .with(AmethystClusterBlock.WATERLOGGED, there.getFluidState().getFluid() == Fluids.WATER));
        }
    }
}
