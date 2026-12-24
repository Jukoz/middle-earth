package net.sevenstars.middleearth.block.special;

import net.minecraft.block.BlockState;
import net.minecraft.block.Waterloggable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

public abstract class ChairBlock extends SeatBlock implements Waterloggable {
    public ChairBlock(Settings settings) {
        super(settings);
    }

    // Its back is behind the sitter, table or not
    @Override
    protected Direction front(World world, BlockPos pos, BlockState state) {
        return state.get(FACING);
    }
}
