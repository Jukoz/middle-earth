package net.sevenstars.middleearth.features.crystals;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;

/** A luminous crystal on a bronze stand: always lit, no fire and no fuel. */
public class CrystalBrazierBlock extends Block {
    public static final MapCodec<CrystalBrazierBlock> CODEC = createCodec(CrystalBrazierBlock::new);
    private static final VoxelShape SHAPE = VoxelShapes.union(Block.createCuboidShape(2, 0, 2, 14, 3, 14),
            Block.createCuboidShape(1, 3, 1, 15, 5, 15), Block.createCuboidShape(3, 5, 3, 13, 16, 13));

    public CrystalBrazierBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }
}
