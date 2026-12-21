package net.sevenstars.middleearth.features.cooking.brew;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;
import org.jetbrains.annotations.Nullable;

/**
 * Drinks set down on a block top: up to four vessels, one per quarter. Crouch + use a vessel on a block top or on this
 * to set it down; use a full one to drink it where it stands (the empty vessel stays), use an empty one to pick it up,
 * crouch + use with an empty hand to pick up any one. The block goes when the last vessel does.
 */
public class SetDrinksBlock extends BlockWithEntity {
    private final net.sevenstars.middleearth.perf.ShapeMemo middleearth$outlineShapeMemo = new net.sevenstars.middleearth.perf.ShapeMemo();
    private final net.sevenstars.middleearth.perf.ShapeMemo middleearth$collisionShapeMemo = new net.sevenstars.middleearth.perf.ShapeMemo();

    public static final BooleanProperty[] SLOTS = {BooleanProperty.of("slot_0"), BooleanProperty.of("slot_1"),
        BooleanProperty.of("slot_2"), BooleanProperty.of("slot_3")};
    private static final VoxelShape[] SLOT_SHAPES = {Block.createCuboidShape(1, 0, 1, 8, 9, 8), Block.createCuboidShape(8, 0, 1, 15, 9, 8),
        Block.createCuboidShape(1, 0, 8, 8, 9, 15), Block.createCuboidShape(8, 0, 8, 15, 9, 15)};

    public SetDrinksBlock(Settings settings) {
        super(settings);
        BlockState state = getDefaultState();
        for (BooleanProperty slot : SLOTS) state = state.with(slot, false);
        setDefaultState(state);
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return createCodec(SetDrinksBlock::new);
    }

    /** The quarter of a block a hit falls in: 0 north-west, 1 north-east, 2 south-west, 3 south-east. */
    public static int slotAt(BlockPos pos, Vec3d hit) {
        double x = hit.x - pos.getX(), z = hit.z - pos.getZ();
        return (x >= 0.5 ? 1 : 0) + (z >= 0.5 ? 2 : 0);
    }

    /** Sets a vessel down for a crouching player using it on a block; PASS when it can't go there. */
    public static ActionResult setDown(ItemUsageContext context) {
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        BlockState clicked = world.getBlockState(pos);
        int slot = slotAt(pos, context.getHitPos());
        if (!clicked.isOf(BrewBlocks.SET_DRINKS)) {
            if (context.getSide() != Direction.UP) return ActionResult.PASS;
            pos = pos.up();
            if (!world.getBlockState(pos).isReplaceable() || !world.getFluidState(pos).isEmpty()) return ActionResult.PASS;
            BlockState placed = BrewBlocks.SET_DRINKS.getDefaultState();
            if (!placed.canPlaceAt(world, pos)) return ActionResult.PASS;
            if (world.isClient()) return ActionResult.SUCCESS;
            world.setBlockState(pos, placed, Block.NOTIFY_ALL);
        } else if (clicked.get(SLOTS[slot])) {
            return ActionResult.FAIL;
        } else if (world.isClient()) {
            return ActionResult.SUCCESS;
        }
        if (world.getBlockEntity(pos) instanceof SetDrinksBlockEntity drinks) {
            ItemStack held = context.getStack();
            drinks.put(slot, held.copyWithCount(1));
            if (context.getPlayer() == null || !context.getPlayer().isCreative()) held.decrement(1);
            world.playSound(null, pos, SoundEvents.BLOCK_DECORATED_POT_INSERT, SoundCategory.BLOCKS, 0.6F, 1.2F);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        int slot = slotAt(pos, hit.getPos());
        if (!state.get(slot(slot)) || !(world.getBlockEntity(pos) instanceof SetDrinksBlockEntity drinks)) return ActionResult.PASS;
        ItemStack vessel = drinks.get(slot);
        if (world.isClient()) return ActionResult.SUCCESS;
        if (DrinkVesselItem.isFull(vessel) && !player.isSneaking()) {
            vessel.getItem().finishUsing(vessel.copy(), world, player);
            world.playSound(null, pos, SoundEvents.ENTITY_GENERIC_DRINK.value(), SoundCategory.PLAYERS, 0.8F, 1.0F);
            drinks.put(slot, new ItemStack(vessel.getItem()));
        } else {
            player.giveOrDropStack(vessel.copy());
            drinks.put(slot, ItemStack.EMPTY);
        }
        return ActionResult.SUCCESS;
    }

    private static BooleanProperty slot(int slot) {
        return SLOTS[slot];
    }

    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        return Block.sideCoversSmallSquare(world, pos.down(), Direction.UP);
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, WorldView world, ScheduledTickView tickView, BlockPos pos, Direction direction,
                                                   BlockPos neighborPos, BlockState neighborState, Random random) {
        return !state.canPlaceAt(world, pos) ? Blocks.AIR.getDefaultState()
            : super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        VoxelShape shape = middleearth$outlineShapeMemo.get(state);
        return shape != null ? shape : middleearth$outlineShapeMemo.put(state, middleearth$computeOutlineShape(state));
    }

    private VoxelShape middleearth$computeOutlineShape(BlockState state) {
        VoxelShape shape = VoxelShapes.empty();
        for (int i = 0; i < 4; i++) if (state.get(SLOTS[i])) shape = VoxelShapes.union(shape, SLOT_SHAPES[i]);
        return shape.isEmpty() ? SLOT_SHAPES[0] : shape;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        VoxelShape shape = middleearth$collisionShapeMemo.get(state);
        return shape != null ? shape : middleearth$collisionShapeMemo.put(state, middleearth$computeCollisionShape(state));
    }

    private VoxelShape middleearth$computeCollisionShape(BlockState state) {
        return VoxelShapes.empty();
    }

    // a sparkling wine set down sends up a few small bubbles from its vessel
    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (!(world.getBlockEntity(pos) instanceof SetDrinksBlockEntity drinks)) return;
        for (int i = 0; i < 4; i++) {
            BrewContents drink = drinks.get(i).get(net.sevenstars.middleearth.item.DataComponentTypesME.BREW);
            if (drink == null || !Dorwinion.sparkling(drink) || random.nextInt(3) != 0) continue;
            double x = pos.getX() + (i % 2 == 0 ? 0.25 : 0.75) + (random.nextDouble() - 0.5) * 0.1;
            double z = pos.getZ() + (i < 2 ? 0.25 : 0.75) + (random.nextDouble() - 0.5) * 0.1;
            world.addParticleClient(net.minecraft.particle.ParticleTypes.BUBBLE_POP, x, pos.getY() + 0.45 + random.nextDouble() * 0.1, z, 0, 0.02, 0);
        }
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(SLOTS);
    }

    @Nullable
    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new SetDrinksBlockEntity(pos, state);
    }
}
