package net.sevenstars.middleearth.features.cooking.bowl;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.component.type.UseRemainderComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;
import net.sevenstars.middleearth.MiddleEarth;
import org.jetbrains.annotations.Nullable;

/**
 * A bowl set down on its own, empty or with a dish in it. Crouch + use a bowl or a bowl dish on a block top to set it
 * down. Use it with an empty hand to eat the dish where it stands (the empty bowl stays), or to pick up an empty bowl;
 * crouch + use with an empty hand picks up a full one. It goes when picked up or when its support goes.
 */
public class SetBowlBlock extends BlockWithEntity {
    public static final MapCodec<SetBowlBlock> CODEC = createCodec(SetBowlBlock::new);
    public static final EnumProperty<Direction> FACING = Properties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE = Block.createCuboidShape(4.5, 0, 4.5, 11.5, 3, 11.5);

    public SetBowlBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH));
    }

    // after the default phase, so the forge, anvil and hearth-pot clicks get a crouched bowl first
    private static final Identifier LATE = MiddleEarth.id("set_bowl_late");

    public static void register() {
        UseBlockCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, LATE);
        UseBlockCallback.EVENT.register(LATE, (player, world, hand, hit) -> {
            if (player.isSpectator() || !player.canModifyBlocks()) return ActionResult.PASS;
            if (hand != Hand.MAIN_HAND || !player.isSneaking() || hit.getSide() != Direction.UP) return ActionResult.PASS;
            ItemStack stack = player.getMainHandStack();
            if (!isBowl(stack)) return ActionResult.PASS;
            BlockPos pos = hit.getBlockPos().up();
            BlockState placed = Bowls.SET_BOWL.getDefaultState().with(FACING, player.getHorizontalFacing().getOpposite());
            if (!world.getBlockState(pos).isReplaceable() || !world.getFluidState(pos).isEmpty() || !placed.canPlaceAt(world, pos)) return ActionResult.PASS;
            if (world.isClient()) return ActionResult.SUCCESS;
            world.setBlockState(pos, placed, Block.NOTIFY_ALL);
            if (world.getBlockEntity(pos) instanceof SetBowlBlockEntity bowl) bowl.setStack(stack.copyWithCount(1));
            if (!player.isCreative()) stack.decrement(1);
            world.playSound(null, pos, SoundEvents.BLOCK_WOOD_PLACE, SoundCategory.BLOCKS, 0.6F, 1.4F);
            return ActionResult.SUCCESS;
        });
    }

    /** An empty bowl, or a dish eaten out of one. */
    public static boolean isBowl(ItemStack stack) {
        if (stack.isOf(Items.BOWL)) return true;
        UseRemainderComponent left = stack.get(DataComponentTypes.USE_REMAINDER);
        return stack.contains(DataComponentTypes.FOOD) && left != null && left.convertInto().isOf(Items.BOWL);
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        return Block.sideCoversSmallSquare(world, pos.down(), Direction.UP);
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, WorldView world, ScheduledTickView tickView, BlockPos pos,
                                                   Direction direction, BlockPos neighborPos, BlockState neighborState, Random random) {
        return direction == Direction.DOWN && !state.canPlaceAt(world, pos) ? Blocks.AIR.getDefaultState() : state;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!player.getMainHandStack().isEmpty() || !(world.getBlockEntity(pos) instanceof SetBowlBlockEntity bowl)) return ActionResult.PASS;
        ItemStack dish = bowl.getStack();
        FoodComponent food = dish.get(DataComponentTypes.FOOD);
        if (food != null && !player.isSneaking()) {
            if (!player.canConsume(food.canAlwaysEat())) return ActionResult.PASS;
            if (!world.isClient()) {
                ItemStack left = dish.copy().finishUsing(world, player);
                bowl.setStack(left.isEmpty() ? new ItemStack(Items.BOWL) : left);
            }
            return ActionResult.SUCCESS;
        }
        if (!world.isClient()) {
            player.getInventory().offerOrDrop(dish.copy());
            bowl.setStack(ItemStack.EMPTY);
            world.removeBlock(pos, false);
            world.playSound(null, pos, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.BLOCKS, 0.5F, 1.0F);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new SetBowlBlockEntity(pos, state);
    }
}
