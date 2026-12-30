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
import net.minecraft.world.World;
import net.minecraft.world.WorldView;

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

    // From age 2 on it is taller than one block
    private int getAgeLimit(BlockView world, BlockPos pos) {
        return world.getBlockState(pos.up()).isAir() ? this.getMaxAge() : 1;
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (this.getAge(state) < this.getAgeLimit(world, pos)) {
            super.randomTick(state, world, pos, random);
        }
    }

    @Override
    public boolean isFertilizable(WorldView world, BlockPos pos, BlockState state) {
        return this.getAge(state) < this.getAgeLimit(world, pos);
    }

    @Override
    public void applyGrowth(World world, BlockPos pos, BlockState state) {
        int age = Math.min(this.getAgeLimit(world, pos), this.getAge(state) + this.getGrowthAmount(world));
        world.setBlockState(pos, this.withAge(age), Block.NOTIFY_LISTENERS);
    }
}
