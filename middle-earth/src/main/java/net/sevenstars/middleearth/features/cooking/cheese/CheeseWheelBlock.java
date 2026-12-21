package net.sevenstars.middleearth.features.cooking.cheese;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.ai.pathing.NavigationType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.event.GameEvent;
import net.minecraft.world.tick.ScheduledTickView;
import net.sevenstars.middleearth.features.cooking.brew.BrewContents;
import org.jetbrains.annotations.Nullable;

/**
 * A cheese wheel set down on a block top. An empty-handed click cuts a wedge off (four to a wheel, one quarter gone
 * each time); breaking it gives back the whole wheel, or what wedges are left of a cut one.
 */
public class CheeseWheelBlock extends BlockWithEntity {
    public static final EnumProperty<Direction> FACING = Properties.HORIZONTAL_FACING;
    public static final IntProperty WEDGES = IntProperty.of("wedges", 1, Cheese.WEDGES);
    // quarters in cutting order, north-west first, for a wheel facing north
    private static final VoxelShape[] QUARTERS = {
        Block.createCuboidShape(2, 0, 2, 8, 5, 8), Block.createCuboidShape(8, 0, 2, 14, 5, 8),
        Block.createCuboidShape(8, 0, 8, 14, 5, 14), Block.createCuboidShape(2, 0, 8, 8, 5, 14)};

    public CheeseWheelBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH).with(WEDGES, Cheese.WEDGES));
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return createCodec(CheeseWheelBlock::new);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, WEDGES);
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        // the quarters left, the cut ones gone from the start of the order, turned with the wheel
        VoxelShape shape = VoxelShapes.empty();
        int turns = switch (state.get(FACING)) { case EAST -> 1; case SOUTH -> 2; case WEST -> 3; default -> 0; };
        for (int i = Cheese.WEDGES - state.get(WEDGES); i < Cheese.WEDGES; i++) shape = VoxelShapes.union(shape, QUARTERS[(i + turns) % 4]);
        return shape;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!player.getMainHandStack().isEmpty() || !(world.getBlockEntity(pos) instanceof CheeseWheelBlockEntity wheel)) return ActionResult.PASS;
        if (world.isClient()) return ActionResult.SUCCESS;
        BrewContents cheese = wheel.cheese();
        if (cheese != null) player.getInventory().offerOrDrop(Cheese.wedges(world, cheese, 1));
        world.playSound(null, pos, SoundEvents.BLOCK_WOOL_BREAK, SoundCategory.BLOCKS, 0.8F, 1.1F);
        world.emitGameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        int left = state.get(WEDGES) - 1;
        if (left <= 0) world.removeBlock(pos, false);
        else world.setBlockState(pos, state.with(WEDGES, left), Block.NOTIFY_ALL);
        return ActionResult.SUCCESS;
    }

    // however it is broken (by hand, explosion, piston, its support going): the whole wheel, or the wedges left
    @Override
    protected java.util.List<ItemStack> getDroppedStacks(BlockState state, net.minecraft.loot.context.LootWorldContext.Builder builder) {
        if (!(builder.getOptional(net.minecraft.loot.context.LootContextParameters.BLOCK_ENTITY) instanceof CheeseWheelBlockEntity wheel) || wheel.cheese() == null)
            return java.util.List.of();
        int left = state.get(WEDGES);
        World world = builder.getWorld();
        return java.util.List.of(left == Cheese.WEDGES ? Cheese.wheel(world, wheel.cheese()) : Cheese.wedges(world, wheel.cheese(), left));
    }

    @Override
    protected void scheduledTick(BlockState state, net.minecraft.server.world.ServerWorld world, BlockPos pos, Random random) {
        if (!state.canPlaceAt(world, pos)) world.breakBlock(pos, true);
    }

    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        return Block.sideCoversSmallSquare(world, pos.down(), Direction.UP);
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, WorldView world, ScheduledTickView tickView, BlockPos pos, Direction direction,
                                                   BlockPos neighborPos, BlockState neighborState, Random random) {
        // broken next tick rather than swapped for air here, so it still drops
        if (direction == Direction.DOWN && !state.canPlaceAt(world, pos)) tickView.scheduleBlockTick(pos, this, 1);
        return super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected boolean canPathfindThrough(BlockState state, NavigationType type) {
        return false;
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new CheeseWheelBlockEntity(pos, state);
    }
}
