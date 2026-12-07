package net.sevenstars.middleearth.block.special.optics;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.util.function.BooleanBiFunction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;

import java.util.Map;

/** The Crystal Mirror from the assets repo: a standing crystal pane on a turned stand, its face toward whoever set it down. No behaviour yet. */
public class CrystalMirrorBlock extends HorizontalFacingBlock {
    public static final MapCodec<CrystalMirrorBlock> CODEC = createCodec(CrystalMirrorBlock::new);
    private static final Map<Direction, VoxelShape> OUTLINE = VoxelShapes.createHorizontalFacingShapeMap(VoxelShapes.union(
        Block.createCuboidShape(0, 0, 0, 16, 4, 16), Block.createCuboidShape(6, 4, 6, 10, 10, 10),
        Block.createCuboidShape(1, 10, 7, 15, 12, 9), Block.createCuboidShape(-3, 10, 7.5, 19, 24, 8.5),
        Block.createCuboidShape(1, 14, 6, 15, 28, 10), Block.createCuboidShape(2, 15, 10, 14, 27, 12)));
    // what it stands in: its own column, as tall as the frame
    private static final VoxelShape COLUMN = Block.createCuboidShape(0, 0, 0, 16, 28, 16);

    public CrystalMirrorBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalFacingBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return OUTLINE.get(state.get(FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return VoxelShapes.combineAndSimplify(OUTLINE.get(state.get(FACING)), COLUMN, BooleanBiFunction.AND);
    }
}
