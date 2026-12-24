package net.sevenstars.middleearth.block.special.ruintraps;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.BrushableBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

// A heap of leavings lying on the ground of an old ruin (fallen rubble, bones and armour, a rotted crate, a broken
// urn) that a brush sifts for a find. Once brushed out nothing is left of it
public class RemnantPileBlock extends BrushableBlock {
    private final VoxelShape shape;

    public RemnantPileBlock(VoxelShape shape, SoundEvent brushing, SoundEvent brushed, Settings settings) {
        super(Blocks.AIR, brushing, brushed, settings);
        this.shape = shape;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return shape;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return shape;
    }

    static VoxelShape heap(double height) {
        return Block.createCuboidShape(1, 0, 1, 15, height, 15);
    }
}
