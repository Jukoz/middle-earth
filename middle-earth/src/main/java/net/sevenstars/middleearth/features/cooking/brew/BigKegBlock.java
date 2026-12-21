package net.sevenstars.middleearth.features.cooking.brew;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;

/**
 * The big keg: a 3x3x3 cask holding 48 servings. This is its centre block, which carries the brew and the model; the
 * other 26 blocks are invisible {@link BigKegPartBlock}s that hand every click to it. Breaking any part breaks the
 * whole keg, and unlike the small keg the drink inside is lost.
 */
public class BigKegBlock extends KegBlock {
    private final net.sevenstars.middleearth.perf.ShapeMemo middleearth$collisionShapeMemo = new net.sevenstars.middleearth.perf.ShapeMemo();

    public static final int CORE = 13;
    // the cask in centre-block coordinates, lying north-south; turned for east and west
    private static final VoxelShape NORTH_SOUTH = Block.createCuboidShape(-13, -16, -16, 29, 32, 32);
    private static final VoxelShape EAST_WEST = Block.createCuboidShape(-16, -16, -13, 32, 32, 29);

    public BigKegBlock(Settings settings, int capacity) {
        super(settings, capacity);
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return createCodec(settings -> new BigKegBlock(settings, capacity));
    }

    /** A part index 0..26 as an offset from the centre block. */
    public static BlockPos offset(int part) {
        return new BlockPos(part % 3 - 1, part / 3 % 3 - 1, part / 9 - 1);
    }

    public static VoxelShape shape(Direction facing) {
        return facing.getAxis() == Direction.Axis.X ? EAST_WEST : NORTH_SOUTH;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return shape(state.get(FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        VoxelShape shape = middleearth$collisionShapeMemo.get(state);
        return shape != null ? shape : middleearth$collisionShapeMemo.put(state, middleearth$computeCollisionShape(state));
    }

    private VoxelShape middleearth$computeCollisionShape(BlockState state) {
        return VoxelShapes.fullCube();
    }

    // the cask spans 27 blocks; full-cube parts would shade every face black
    @Override
    protected float getAmbientOcclusionLightLevel(BlockState state, BlockView world, BlockPos pos) {
        return 1.0F;
    }

    @Override
    protected boolean isTransparent(BlockState state) {
        return true;
    }

    @Override
    protected double particleTop() {
        return 2.02;
    }

    @Override
    protected double particleSpread() {
        return 1.6;
    }

    @Override
    protected void onStateReplaced(BlockState state, ServerWorld world, BlockPos pos, boolean moved) {
        for (int part = 0; part < 27; part++) {
            if (part == CORE) continue;
            BlockPos at = pos.add(offset(part));
            BlockState there = world.getBlockState(at);
            if (there.getBlock() instanceof BigKegPartBlock && there.get(BigKegPartBlock.PART) == part) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
            }
        }
        super.onStateReplaced(state, world, pos, moved);
    }
}
