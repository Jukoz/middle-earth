package net.sevenstars.middleearth.features.cooking.showpiece;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

import java.util.function.Supplier;

/** The core block of a showpiece: it carries the model and takes its parts down with it. */
public class ShowpieceBlock extends HorizontalFacingBlock {
    private final Supplier<Showpiece> showpiece;
    private final Supplier<Block> partBlock;
    private final java.util.Map<BlockState, VoxelShape> collisions = new java.util.concurrent.ConcurrentHashMap<>();

    public ShowpieceBlock(Settings settings, Supplier<Showpiece> showpiece, Supplier<Block> partBlock) {
        super(settings);
        this.showpiece = showpiece;
        this.partBlock = partBlock;
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalFacingBlock> getCodec() {
        return createCodec(settings -> new ShowpieceBlock(settings, showpiece, partBlock));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    protected Supplier<Block> partBlock() {
        return partBlock;
    }

    public Showpiece showpiece() {
        return showpiece.get();
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return showpiece().shape(state.get(FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return collisions.computeIfAbsent(state, s -> showpiece().slice(s.get(FACING), BlockPos.ORIGIN));
    }

    // the model spans several blocks; full shading on a block this size would darken it on every side
    @Override
    protected float getAmbientOcclusionLightLevel(BlockState state, BlockView world, BlockPos pos) {
        return 1.0F;
    }

    @Override
    protected boolean isTransparent(BlockState state) {
        return true;
    }

    @Override
    protected void onStateReplaced(BlockState state, ServerWorld world, BlockPos pos, boolean moved) {
        Direction facing = state.get(FACING);
        for (int part = 0; part < showpiece().partCount(); part++) {
            BlockPos at = pos.add(showpiece().offset(part, facing));
            BlockState there = world.getBlockState(at);
            if (there.isOf(partBlock.get()) && there.get(ShowpiecePartBlock.PART) == part && there.get(FACING) == facing)
                world.setBlockState(at, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
        }
        super.onStateReplaced(state, world, pos, moved);
    }
}
