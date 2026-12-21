package net.sevenstars.middleearth.features.building.block.verticalSlabs;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.TransparentBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;

public class TransparentVerticalSlab extends VerticalSlabBlock{
    private final net.sevenstars.middleearth.perf.ShapeMemo middleearth$cameraCollisionShapeMemo = new net.sevenstars.middleearth.perf.ShapeMemo();

    protected MapCodec<? extends TransparentVerticalSlab> getCodec() {
        return createCodec(TransparentVerticalSlab::new);
    }

    public TransparentVerticalSlab(Settings settings) {
        super(settings);
    }

    protected boolean isTransparent(BlockState state) {
        return true;
    }

    protected boolean isSideInvisible(BlockState state, BlockState stateFrom, Direction direction) {
        return stateFrom.isOf(this) ? true : super.isSideInvisible(state, stateFrom, direction);
    }

    protected VoxelShape getCameraCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        VoxelShape shape = middleearth$cameraCollisionShapeMemo.get(state);
        return shape != null ? shape : middleearth$cameraCollisionShapeMemo.put(state, middleearth$computeCameraCollisionShape(state));
    }

    private VoxelShape middleearth$computeCameraCollisionShape(BlockState state) {
        return VoxelShapes.empty();
    }

    protected float getAmbientOcclusionLightLevel(BlockState state, BlockView world, BlockPos pos) {
        return 1.0F;
    }
}
