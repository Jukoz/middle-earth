package net.sevenstars.middleearth.features.farming.block.crop;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemConvertible;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

import java.util.function.Supplier;

public class PipeweedCropBlock extends SeededCropBlock {
    private static final VoxelShape[] AGE_TO_SHAPE = new VoxelShape[]{
            Block.createCuboidShape(2.0, 0.0, 2.0, 14.0, 6.0, 14.0),  // Shape for age 0
            Block.createCuboidShape(2.0, 0.0, 2.0, 14.0, 12.0, 14.0), // Shape for age 1
            Block.createCuboidShape(2.0, 0.0, 2.0, 14.0, 22.0, 14.0), // Shape for age 2
            Block.createCuboidShape(2.0, 0.0, 2.0, 14.0, 30.0, 14.0)  // Shape for age 3
    };

    public PipeweedCropBlock(Supplier<ItemConvertible> seeds, Settings settings) {
        super(seeds, settings);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return AGE_TO_SHAPE[this.getAge(state)];
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        int currentAge = this.getAge(state);
        if (world.getBlockState(pos.up()).isAir()) {
            super.randomTick(state, world, pos, random);
        } else {
            if (currentAge < 1) {
                world.setBlockState(pos, this.withAge(currentAge + 1), 2);
            }
        }
    }
}
