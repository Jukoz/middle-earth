package net.sevenstars.middleearth.features.storage.block.reinforcedChest;

import net.sevenstars.middleearth.features.storage.StorageBlockEntities;

import net.minecraft.sound.SoundEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

public class ReinforcedChestBlock extends ChestBlock {
    private final net.sevenstars.middleearth.perf.ShapeMemo middleearth$outlineShapeMemo = new net.sevenstars.middleearth.perf.ShapeMemo();


    public ReinforcedChestBlock(Settings settings) {
        super(() -> StorageBlockEntities.REINFORCED_CHEST, SoundEvents.BLOCK_CHEST_OPEN, SoundEvents.BLOCK_CHEST_CLOSE, settings);
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new ReinforcedChestBlockEntity(pos, state);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        Direction direction = ctx.getHorizontalPlayerFacing();
        FluidState fluidstate = ctx.getWorld().getFluidState(ctx.getBlockPos());
        return this.getDefaultState().with(FACING, direction).with(WATERLOGGED, fluidstate.getFluid() == Fluids.WATER);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        VoxelShape shape = middleearth$outlineShapeMemo.get(state);
        return shape != null ? shape : middleearth$outlineShapeMemo.put(state, middleearth$computeOutlineShape(state));
    }

    private VoxelShape middleearth$computeOutlineShape(BlockState state) {
        return Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, 16.0, 16.0);
    }
}
