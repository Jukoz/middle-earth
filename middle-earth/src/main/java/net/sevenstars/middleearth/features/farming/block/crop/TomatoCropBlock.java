package net.sevenstars.middleearth.features.farming.block.crop;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemConvertible;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

import java.util.function.Supplier;

public class TomatoCropBlock extends SeededCropBlock {
    private static final VoxelShape TALL_SHAPE = Block.createCuboidShape(2.0, 0.0, 2.0, 14.0, 30.0, 14.0);

    public TomatoCropBlock(Supplier<ItemConvertible> seeds, Settings settings) {
        super(seeds, settings);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return this.getAge(state) > 1 ? TALL_SHAPE : super.getOutlineShape(state, world, pos, context);
    }
}
