package net.sevenstars.middleearth.features.cooking.herb;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * A pole for drying herbs: hung on two cords under a ceiling (placed against the underside of a block) or held on two
 * pegs against a wall (placed against its side). Its model is drawn facing north, with the wall to the south.
 */
public class DryingRackBlock extends BlockWithEntity {
    public static final MapCodec<DryingRackBlock> CODEC = createCodec(DryingRackBlock::new);
    public static final EnumProperty<Direction> FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty HANGING = Properties.HANGING;
    private static final Map<Direction, VoxelShape> WALL = VoxelShapes.createHorizontalFacingShapeMap(Block.createCuboidShape(1, 5, 10, 15, 14, 16));
    private static final Map<Direction, VoxelShape> HUNG = VoxelShapes.createHorizontalFacingShapeMap(Block.createCuboidShape(1, 5, 6, 15, 16, 10));

    public DryingRackBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH).with(HANGING, true));
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, HANGING);
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        Direction side = ctx.getSide();
        BlockState state = side.getAxis().isHorizontal()
                ? getDefaultState().with(HANGING, false).with(FACING, side)
                : getDefaultState().with(HANGING, true).with(FACING, ctx.getHorizontalPlayerFacing());
        if (state.canPlaceAt(ctx.getWorld(), ctx.getBlockPos())) return state;
        // against a wall with no ceiling, or the other way round: try the other way
        for (Direction dir : ctx.getPlacementDirections()) {
            BlockState other = dir == Direction.UP ? getDefaultState().with(HANGING, true).with(FACING, ctx.getHorizontalPlayerFacing())
                    : dir.getAxis().isHorizontal() ? getDefaultState().with(HANGING, false).with(FACING, dir.getOpposite()) : null;
            if (other != null && other.canPlaceAt(ctx.getWorld(), ctx.getBlockPos())) return other;
        }
        return null;
    }

    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        if (state.get(HANGING)) return Block.sideCoversSmallSquare(world, pos.up(), Direction.DOWN);
        Direction facing = state.get(FACING);
        BlockPos behind = pos.offset(facing.getOpposite());
        return world.getBlockState(behind).isSideSolidFullSquare(world, behind, facing);
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, WorldView world, ScheduledTickView tickView, BlockPos pos,
                                                   Direction direction, BlockPos neighborPos, BlockState neighborState, Random random) {
        return state.canPlaceAt(world, pos) ? state : Blocks.AIR.getDefaultState();
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return (state.get(HANGING) ? HUNG : WALL).get(state.get(FACING));
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (hand != Hand.MAIN_HAND || stack.isEmpty()) return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        if (!(world.getBlockEntity(pos) instanceof DryingRackBlockEntity rack)) return ActionResult.PASS;
        return rack.hang(world, player, stack) ? ActionResult.SUCCESS : ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!player.getMainHandStack().isEmpty() || !(world.getBlockEntity(pos) instanceof DryingRackBlockEntity rack)) return ActionResult.PASS;
        return rack.take(world, player, hit.getPos()) ? ActionResult.SUCCESS : ActionResult.PASS;
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new DryingRackBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (world.isClient()) return null;
        return validateTicker(type, HerbBlocks.DRYING_RACK_ENTITY, (w, pos, s, rack) -> rack.tick((ServerWorld) w));
    }
}
