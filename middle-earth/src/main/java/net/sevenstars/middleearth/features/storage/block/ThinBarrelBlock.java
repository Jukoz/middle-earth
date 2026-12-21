package net.sevenstars.middleearth.features.storage.block;

import net.minecraft.block.BarrelBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.sevenstars.middleearth.MiddleEarth;
import org.jetbrains.annotations.Nullable;

public class ThinBarrelBlock extends BarrelBlock {
    private final net.sevenstars.middleearth.perf.ShapeMemo middleearth$outlineShapeMemo = new net.sevenstars.middleearth.perf.ShapeMemo();

    public ThinBarrelBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        VoxelShape shape = middleearth$outlineShapeMemo.get(state);
        return shape != null ? shape : middleearth$outlineShapeMemo.put(state, middleearth$computeOutlineShape(state));
    }

    private VoxelShape middleearth$computeOutlineShape(BlockState state) {
        return switch (state.get(FACING)){
            case UP,DOWN -> Block.createCuboidShape(1, 0, 1, 15, 16, 15);
            case NORTH,SOUTH -> Block.createCuboidShape(1, 0, 0, 15, 14, 16);
            case EAST,WEST -> Block.createCuboidShape(0, 0, 1, 16, 14, 15);
        };
    }

    @Nullable
    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new BarrelBlockEntity(pos, state){
            @Override
            protected Text getContainerName() {
                return Text.translatable("container.%s.thin_barrel".formatted(MiddleEarth.MOD_ID));
            }
        };
    }
}
