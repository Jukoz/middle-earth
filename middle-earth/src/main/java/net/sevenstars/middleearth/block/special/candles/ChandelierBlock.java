package net.sevenstars.middleearth.block.special.candles;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;
import net.sevenstars.middleearth.block.special.AbstractLightableBlock;
import org.jetbrains.annotations.Nullable;

import java.util.List;


public class ChandelierBlock extends AbstractLightableBlock {
    private static final int MAX_VARIANT = 2;
    public static final IntProperty VARIANT = IntProperty.of("variant", 1, MAX_VARIANT);

    // One list per variant, from the block corner
    public static final List<List<Vec3d>> SMALL_CANDLES = List.of(
            List.of(new Vec3d(0.0625, 0.78125, 0.0625), new Vec3d(0.0625, 0.78125, 0.9375),
                    new Vec3d(0.9375, 0.78125, 0.0625), new Vec3d(0.9375, 0.78125, 0.9375)),
            List.of(new Vec3d(0.125, 0.78125, 0.5), new Vec3d(0.5, 0.78125, 0.875),
                    new Vec3d(0.5, 0.78125, 0.125), new Vec3d(0.875, 0.78125, 0.5)));
    public static final List<List<Vec3d>> LARGE_CANDLES = List.of(
            List.of(new Vec3d(0.5, 0.78125, -0.375), new Vec3d(0.5, 0.78125, 1.375),
                    new Vec3d(-0.375, 0.78125, 0.5), new Vec3d(1.375, 0.78125, 0.5),
                    new Vec3d(-0.125, 0.78125, -0.125), new Vec3d(-0.125, 0.78125, 1.125),
                    new Vec3d(1.125, 0.78125, -0.125), new Vec3d(1.125, 0.78125, 1.125)),
            List.of(new Vec3d(-0.25, 0.78125, -0.25), new Vec3d(-0.25, 0.78125, 1.25),
                    new Vec3d(1.25, 0.78125, -0.25), new Vec3d(1.25, 0.78125, 1.25),
                    new Vec3d(-0.25, 0.78125, 0.5), new Vec3d(0.5, 0.78125, 1.25),
                    new Vec3d(0.5, 0.78125, -0.25), new Vec3d(1.25, 0.78125, 0.5)));

    private static final VoxelShape SHAPE;

    private final List<List<Vec3d>> candleOffsets;

    public ChandelierBlock(List<List<Vec3d>> candleOffsets, Settings settings) {
        super(settings);
        this.candleOffsets = candleOffsets;
        this.setDefaultState(this.getDefaultState().with(LIT, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(LIT).add(VARIANT);
    }

    @Nullable
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockState blockState = this.getDefaultState().with(VARIANT, 1);
        if (blockState.canPlaceAt(ctx.getWorld(), ctx.getBlockPos())) {
            return blockState;
        }
        return null;
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, WorldView world, ScheduledTickView tickView, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, Random random) {
        return !state.canPlaceAt(world, pos) ?
                Blocks.AIR.getDefaultState() : super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient() && player.getAbilities().allowModifyWorld) {
            if(player.isInCreativeMode() && player.getMainHandStack().isEmpty()){
                world.setBlockState(pos, state.cycle(VARIANT));
                return ActionResult.SUCCESS;
            }

            toggleWithTool(state, world, pos, player);
        }
        return ActionResult.SUCCESS;
    }

    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (state.get(LIT)) {
            for (Vec3d offset : candleOffsets.get(state.get(VARIANT) - 1)) {
                spawnCandleParticles(world, offset.add(pos.getX(), pos.getY(), pos.getZ()), random);
            }
        }
    }

    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        return Block.sideCoversSmallSquare(world, pos.up(), Direction.DOWN);
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return Fluids.EMPTY.getDefaultState();
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    static {
        SHAPE = Block.createCuboidShape(0, 2, 0, 16, 16.0, 16);
    }
}
