package net.sevenstars.middleearth.features.cooking.berry;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.PlantBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

/**
 * The Shire field mushroom (Farmer Maggot's): unlike vanilla mushrooms it grows out in the open, on grass, podzol or
 * any other dirt, and slowly spreads to nearby open ground that sees the sky, up to five in a 9x3x9 patch.
 */
public class FieldMushroomBlock extends PlantBlock {
    public static final MapCodec<FieldMushroomBlock> CODEC = createCodec(FieldMushroomBlock::new);
    private static final VoxelShape SHAPE = Block.createCuboidShape(4.0, 0.0, 4.0, 12.0, 7.0, 12.0);

    public FieldMushroomBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends PlantBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canPlantOnTop(BlockState floor, BlockView world, BlockPos pos) {
        return floor.isIn(BlockTags.DIRT) && floor.isSideSolidFullSquare(world, pos, Direction.UP);
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (random.nextInt(25) != 0) return;
        int near = 5;
        for (BlockPos p : BlockPos.iterate(pos.add(-4, -1, -4), pos.add(4, 1, 4))) {
            if (world.getBlockState(p).isOf(this) && --near <= 0) return;
        }
        BlockPos to = pos.add(random.nextInt(3) - 1, random.nextInt(2) - random.nextInt(2), random.nextInt(3) - 1);
        if (world.isAir(to) && world.isSkyVisible(to) && state.canPlaceAt(world, to)) {
            world.setBlockState(to, state, Block.NOTIFY_LISTENERS);
        }
    }
}
