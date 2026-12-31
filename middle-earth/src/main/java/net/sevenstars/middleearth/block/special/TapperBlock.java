package net.sevenstars.middleearth.block.special;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.event.GameEvent;
import net.minecraft.world.tick.ScheduledTickView;
import net.sevenstars.middleearth.features.building.WoodBlockSetRegistryME;
import net.sevenstars.middleearth.item.FoodItemsME;
import org.jetbrains.annotations.Nullable;

public class TapperBlock extends HorizontalFacingBlock {
    public static final int FULL_TAP_LEVEL = 5;
    public static final IntProperty TAP_LEVEL = IntProperty.of("tap_level", 0, FULL_TAP_LEVEL);
    public static final int RANDOM_TICK_CHANCE = 7;

    public TapperBlock(Settings settings) {
        super(settings.ticksRandomly());

        this.setDefaultState(((this.stateManager.getDefaultState())
                .with(TAP_LEVEL, 0))
                .with(FACING, Direction.NORTH));
    }

    @Override
    protected boolean hasComparatorOutput(BlockState state) {
        return true;
    }

    @Override
    protected int getComparatorOutput(BlockState state, World world, BlockPos pos, Direction direction) {
        return state.get(TAP_LEVEL);
    }

    @Override
    protected MapCodec<? extends HorizontalFacingBlock> getCodec() {
        return createCodec(TapperBlock::new);
    }

    @Nullable
    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        for (Direction direction : ctx.getPlacementDirections()) {
            if (direction.getAxis().isHorizontal()) {
                BlockState blockState = this.getDefaultState().with(FACING, direction.getOpposite());
                if (blockState.canPlaceAt(ctx.getWorld(), ctx.getBlockPos())) {
                    return blockState;
                }
            }
        }
        return null;
    }

    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        BlockState behindBlock = world.getBlockState(pos.offset(state.get(FACING).getOpposite()));
        return behindBlock.isIn(BlockTags.LOGS);
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, WorldView world, ScheduledTickView tickView, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, Random random) {
        return direction == state.get(FACING).getOpposite() && !state.canPlaceAt(world, pos) ? Blocks.AIR.getDefaultState() :
                super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return switch (state.get(FACING)) {
            case SOUTH -> Block.createCuboidShape(4.0, 0.0, 0.0, 12.0, 10.0, 8.0);
            default -> Block.createCuboidShape(4.0, 0.0, 8.0, 12.0, 10.0, 16.0);
            case WEST -> Block.createCuboidShape(8.0, 0.0, 4.0, 16.0, 10.0, 12.0);
            case EAST -> Block.createCuboidShape(0.0, 0.0, 4.0, 8.0, 10.0, 12.0);
        };
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        int i = state.get(TAP_LEVEL);
        if (i >= FULL_TAP_LEVEL) {
            BlockState behindBlock = world.getBlockState(pos.offset(state.get(FACING).getOpposite()));

            Item result = Items.RESIN_CLUMP;
            if(behindBlock.getBlock() == WoodBlockSetRegistryME.MAPLE_SET.logBlocks.log() || behindBlock.getBlock() == WoodBlockSetRegistryME.SILVER_MAPLE_SET.logBlocks.log()) {
                result = FoodItemsME.MAPLE_SYRUP;
            } else if (behindBlock.getBlock() == Blocks.BIRCH_LOG) {
                result = FoodItemsME.BIRCH_WATER;
            }

            ItemStack stackResult = new ItemStack(result);
            if(result.equals(Items.RESIN_CLUMP)) {
                if (!player.getInventory().insertStack(stackResult)) {
                    player.dropItem(stackResult, false);
                }
                world.emitGameEvent(player, GameEvent.FLUID_PICKUP, pos);
                emptyBucket(state, world, pos);
                return ActionResult.SUCCESS;
            }
            else if (stack.isOf(Items.GLASS_BOTTLE)) {
                stack.decrementUnlessCreative(1, player);
                world.playSound(player, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_BOTTLE_FILL, SoundCategory.BLOCKS, 1.0F, 1.1F);

                if (stack.isEmpty()) {
                    player.setStackInHand(hand, stackResult);
                } else if (!player.getInventory().insertStack(stackResult)) {
                    player.dropItem(stackResult, false);
                }

                world.emitGameEvent(player, GameEvent.FLUID_PICKUP, pos);
                emptyBucket(state, world, pos);
                if (!world.isClient()) {
                    player.incrementStat(Stats.USED.getOrCreateStat(Items.GLASS_BOTTLE));
                }
                return ActionResult.SUCCESS;
            }
        }

        return super.onUseWithItem(stack, state, world, pos, player, hand, hit);
    }

    private void emptyBucket(BlockState state, World world, BlockPos pos) {
        if(world instanceof ServerWorld serverWorld) {
            serverWorld.setBlockState(pos, state.with(TAP_LEVEL, 0), 3);
        }
    }

    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        int rand = world.random.nextInt(RANDOM_TICK_CHANCE);
        if (rand == 0) {
            int i = state.get(TAP_LEVEL);
            if (i < FULL_TAP_LEVEL) {
                world.setBlockState(pos, state.with(TAP_LEVEL, i + 1), 3);
            }
        }
    }

    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(TAP_LEVEL, FACING);
    }

    @Override
    public BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }
}
