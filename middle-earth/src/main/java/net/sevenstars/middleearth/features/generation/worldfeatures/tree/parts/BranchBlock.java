package net.sevenstars.middleearth.features.generation.worldfeatures.tree.parts;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ConnectingBlock;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;

/**
 * Branch (4 px) and bough (8 px): a square wooden rod with a full-thickness arm toward any of its six sides, so
 * one block covers straight runs, elbows and upright pieces without fence rails or thin wall panels. Placed like
 * a log, it runs along the clicked face's axis, then also reaches toward neighbouring branches that reach toward
 * it. Arms are only ever added by neighbours, never taken away, so a cut branch keeps its stump end.
 */
public class BranchBlock extends ConnectingBlock {
    public static final MapCodec<BranchBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.floatRange(1f, 16f).fieldOf("thickness").forGetter(b -> b.thickness),
            createSettingsCodec()
    ).apply(instance, BranchBlock::new));

    private final float thickness;

    public BranchBlock(float thickness, Settings settings) {
        super(thickness, settings);
        this.thickness = thickness;
        BlockState state = getStateManager().getDefaultState().with(TreeParts.TREE_PART, false);
        for (Direction side : Direction.values()) state = state.with(FACING_PROPERTIES.get(side), false);
        setDefaultState(state);
    }

    @Override
    protected MapCodec<? extends ConnectingBlock> getCodec() {
        return CODEC;
    }

    public float thickness() {
        return thickness;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN, TreeParts.TREE_PART);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        Direction.Axis axis = ctx.getSide().getAxis();
        BlockState state = getDefaultState();
        for (Direction side : Direction.values()) {
            boolean along = side.getAxis() == axis;
            state = state.with(FACING_PROPERTIES.get(side), along || reachesToward(ctx.getWorld(), ctx.getBlockPos(), side));
        }
        return state;
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, WorldView world, ScheduledTickView tickView, BlockPos pos,
                                                   Direction direction, BlockPos neighborPos, BlockState neighborState, Random random) {
        if (!state.get(FACING_PROPERTIES.get(direction)) && reaches(neighborState, direction.getOpposite())) {
            return state.with(FACING_PROPERTIES.get(direction), true);
        }
        return state;
    }

    private static boolean reachesToward(BlockView world, BlockPos pos, Direction side) {
        return reaches(world.getBlockState(pos.offset(side)), side.getOpposite());
    }

    // Whether this neighbour is a branch with an arm pointing back along "side"
    private static boolean reaches(BlockState neighbour, Direction side) {
        return neighbour.getBlock() instanceof BranchBlock && neighbour.get(FACING_PROPERTIES.get(side));
    }
}
