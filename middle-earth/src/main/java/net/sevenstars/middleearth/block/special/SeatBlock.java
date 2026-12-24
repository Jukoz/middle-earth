package net.sevenstars.middleearth.block.special;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.entity.EntitiesME;
import net.sevenstars.middleearth.entity.seat.SeatEntity;
import net.sevenstars.middleearth.utils.BlockTagsME;
import org.jetbrains.annotations.Nullable;

import java.util.stream.Stream;

public class SeatBlock extends Block {
    public static final EnumProperty<Direction> FACING = HorizontalFacingBlock.FACING;
    public static final BooleanProperty WATERLOGGED = Properties.WATERLOGGED;
    public static final BooleanProperty OCCUPIED = Properties.OCCUPIED;

    public SeatBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH).with(WATERLOGGED, false).with(OCCUPIED, false));
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if(world.isClient())
            return ActionResult.CONSUME;
        if(player.isSneaking() || player.isSpectator() || player.hasVehicle())
            return ActionResult.FAIL;
        if(player.shouldCancelInteraction())
            return ActionResult.SUCCESS;
        if(!isFree(world, pos)) {
            String key = world.getBlockState(pos.up()).isOpaque() ? "alert.%s.seat.space_not_empty" : "alert.%s.seat.occupied";
            player.sendMessage(Text.translatable(key.formatted(MiddleEarth.MOD_ID)), true);
            return ActionResult.SUCCESS;
        }
        return seat(world, pos, player) ? ActionResult.SUCCESS : ActionResult.CONSUME;
    }

    // A seat nobody is on, with room for a head over it
    public static boolean isFree(World world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return state.getBlock() instanceof SeatBlock && !state.get(OCCUPIED) && !world.getBlockState(pos.up()).isOpaque();
    }

    // The way one sits on it: to a table beside it, else the way it faces
    protected Direction front(World world, BlockPos pos, BlockState state) {
        Direction facing = state.get(FACING);
        return Stream.of(facing, facing.getOpposite(), facing.rotateYClockwise(), facing.rotateYCounterclockwise())
                .filter(side -> world.getBlockState(pos.offset(side)).isIn(BlockTagsME.TABLE)).findFirst().orElse(facing);
    }

    public static boolean seat(World world, BlockPos pos, LivingEntity rider) {
        BlockState state = world.getBlockState(pos);
        float yaw = ((SeatBlock) state.getBlock()).front(world, pos, state).getPositiveHorizontalDegrees();
        SeatEntity seat = new SeatEntity(EntitiesME.SEAT_ENTITY, world);
        seat.refreshPositionAndAngles(pos.toCenterPos(), yaw, 0);
        seat.setNoGravity(true);
        seat.setSilent(true);
        seat.setInvisible(true);
        seat.setInvulnerable(true);
        if(!world.spawnEntity(seat))
            return false;
        rider.startRiding(seat, true, true);
        rider.setYaw(yaw);
        rider.setHeadYaw(yaw);
        world.setBlockState(pos, state.with(OCCUPIED, true));
        return true;
    }

    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(Properties.HORIZONTAL_FACING, WATERLOGGED, OCCUPIED);
    }

    @Nullable
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return this.getDefaultState().with(Properties.HORIZONTAL_FACING, ctx.getHorizontalPlayerFacing().getOpposite()).with(WATERLOGGED, ctx.getWorld().getFluidState(ctx.getBlockPos()).getFluid() == Fluids.WATER);
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, WorldView world, ScheduledTickView tickView, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, Random random) {
        if (state.get(WATERLOGGED)) {
            tickView.scheduleFluidTick(pos, Fluids.WATER, Fluids.WATER.getTickRate(world));
        }

        return super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.get(WATERLOGGED) ? Fluids.WATER.getStill(false) : super.getFluidState(state);
    }

    @Override
    public BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, BlockMirror mirror) {
        Direction direction = state.get(FACING);
        switch (mirror) {
            case LEFT_RIGHT -> {
                if (direction.getAxis() != Direction.Axis.Z) break;
                return state.rotate(BlockRotation.CLOCKWISE_180);
            }
            case FRONT_BACK -> {
                if (direction.getAxis() != Direction.Axis.X) break;
                return state.rotate(BlockRotation.CLOCKWISE_180);
            }
        }
        return super.mirror(state, mirror);
    }
}
