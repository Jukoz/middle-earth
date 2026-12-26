package net.sevenstars.middleearth.block.special.plants;

import net.minecraft.block.BlockState;
import net.minecraft.block.TallPlantBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldView;

public class TallMushroomBlock extends TallPlantBlock {
    public TallMushroomBlock(Settings settings) {
        super(settings);
    }

    @Override
    public boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        if (state.get(HALF) == DoubleBlockHalf.UPPER) {
            BlockState blockState = world.getBlockState(pos.down());
            return blockState.isOf(this) && blockState.get(HALF) == DoubleBlockHalf.LOWER;
        }
        BlockState floor = world.getBlockState(pos.down());
        return floor.isIn(BlockTags.MUSHROOM_GROW_BLOCK) || world.getBaseLightLevel(pos, 0) < 13 && floor.isOpaqueFullCube();
    }
}
