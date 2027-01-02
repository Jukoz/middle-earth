package net.sevenstars.middleearth.block.special;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.enums.DoorHinge;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.pathing.NavigationType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.*;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.minecraft.world.explosion.Explosion;
import net.sevenstars.middleearth.MiddleEarth;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiConsumer;

public class LargeDoorBlock extends Block {

    //TODO CLEAN CLASS

    public static final IntProperty PART = IntProperty.of("part", 0, 127);
    public static final EnumProperty<Direction> HORIZONTAL_FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty OPEN = Properties.OPEN;
    public static final EnumProperty<DoorHinge> HINGE = Properties.DOOR_HINGE;

    public static final MapCodec<LargeDoorBlock> CODEC = LargeDoorBlock.createCodec(LargeDoorBlock::new);

    protected int doorHeight;
    protected int doorWidth;

    protected static final VoxelShape NORTH_SHAPE = Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, 16.0, 3.0);
    protected static final VoxelShape SOUTH_SHAPE = Block.createCuboidShape(0.0, 0.0, 13.0, 16.0, 16.0, 16.0);
    protected static final VoxelShape EAST_SHAPE = Block.createCuboidShape(13.0, 0.0, 0.0, 16.0, 16.0, 16.0);
    protected static final VoxelShape WEST_SHAPE = Block.createCuboidShape(0.0, 0.0, 0.0, 3.0, 16.0, 16.0);

    public MapCodec<? extends LargeDoorBlock> getCodec() {
        return CODEC;
    }

    public LargeDoorBlock(Settings settings) {
        super(settings.nonOpaque());
        doorHeight = 1;
        doorWidth = 1;
        this.setDefaultState((((this.stateManager.getDefaultState()).with(HORIZONTAL_FACING, Direction.NORTH)).with(getPart(), 0)).with(OPEN, false).with(HINGE, DoorHinge.LEFT));
    }

    protected boolean isSideInvisible(BlockState state, BlockState stateFrom, Direction direction) {
        boolean aligned = stateFrom.isOf(this)
                && stateFrom.get(HORIZONTAL_FACING) == state.get(HORIZONTAL_FACING)
                && stateFrom.get(OPEN) == state.get(OPEN)
                && stateFrom.get(HINGE) == state.get(HINGE);
        return aligned || super.isSideInvisible(state, stateFrom, direction);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(getPart(), HORIZONTAL_FACING, OPEN, HINGE);
    }

    //Get the origin of the door based on the state and pos
    private BlockPos getOrigin(BlockPos pos, BlockState state){
        int part = state.get(getPart());
        return columnPos(pos, state, isOpen(state), -(part / doorHeight)).down(part % doorHeight);
    }

    //Bottom of a column, counted from the hinge
    private static BlockPos columnPos(BlockPos origin, BlockState state, boolean open, int column) {
        Direction facing = state.get(HORIZONTAL_FACING);
        if(open)
            return origin.offset(facing, column);
        return origin.offset(state.get(HINGE) == DoorHinge.LEFT ? facing.rotateYClockwise() : facing.rotateYCounterclockwise(), column);
    }

    private BlockState partState(BlockState state, int column, int row) {
        return state.with(getPart(), doorHeight * column + row);
    }

    private void placeDoor(World world, BlockPos origin, BlockState state) {
        for (int j = 0; j < doorWidth; j++){
            BlockPos column = columnPos(origin, state, isOpen(state), j);
            for (int k = 0; k < doorHeight; k++) {
                world.setBlockState(column.up(k), partState(state, j, k), 3);
            }
        }
    }

    private void breakDoor(World world, BlockPos pos, BlockState state, boolean drop) {
        BlockPos origin = getOrigin(pos, state);
        //Part 0 goes first, it holds the drop and removing it breaks the rest through onStateReplaced
        for (int j = 0; j < doorWidth; j++){
            BlockPos column = columnPos(origin, state, isOpen(state), j);
            for (int k = 0; k < doorHeight; k++) {
                BlockPos partPos = column.up(k);
                if (world.getBlockState(partPos) == partState(state, j, k)) {
                    world.breakBlock(partPos, drop && j == 0 && k == 0);
                }
            }
        }
    }

    private void moveDoor(World world, BlockPos origin, BlockState state) {
        boolean opening = !isOpen(state);
        //Same flags as vanilla doors, notifying neighbors would break the door while it moves
        int flags = Block.NOTIFY_LISTENERS | Block.REDRAW_ON_MAIN_THREAD;
        for (int j = 0; j < doorWidth; j++){
            BlockPos from = columnPos(origin, state, !opening, j);
            BlockPos to = columnPos(origin, state, opening, j);
            for (int k = 0; k < doorHeight; k++) {
                BlockState part = partState(state, j, k);
                if (world.getBlockState(from.up(k)) != part) continue;
                //The hinge column turns in place
                if (j > 0) {
                    world.setBlockState(from.up(k), Blocks.AIR.getDefaultState(), flags);
                }
                world.setBlockState(to.up(k), part.with(OPEN, opening), flags);
            }
        }
    }

    //Not a shape update, structures place doors that cross a chunk border one half at a time
    @Override
    protected void onStateReplaced(BlockState state, ServerWorld world, BlockPos pos, boolean moved) {
        breakDoor(world, pos, state, true);
        super.onStateReplaced(state, world, pos, moved);
    }

    @Nullable
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        if (ctx.getBlockPos().getY() + doorHeight - 1 > ctx.getWorld().getTopYInclusive()) {
            return null;
        }

        BlockState state = this.getDefaultState().with(HORIZONTAL_FACING, ctx.getHorizontalPlayerFacing()).with(OPEN, false).with(getPart(), 0).with(HINGE, this.getHinge(ctx));

        //Check space for placement
        for (int j = 0; j < doorWidth; j++){
            BlockPos column = columnPos(ctx.getBlockPos(), state, false, j);
            for (int k = 0; k < doorHeight; k++) {
                if(!ctx.getWorld().getBlockState(column.up(k)).canReplace(ctx)){
                    return null;
                }
            }
        }
        return state;
    }

    private DoorHinge getHinge(ItemPlacementContext ctx) {
        BlockView blockView = ctx.getWorld();
        BlockPos blockPos = ctx.getBlockPos();
        Direction direction = ctx.getHorizontalPlayerFacing();
        BlockPos blockPos2 = blockPos.up();
        Direction direction2 = direction.rotateYCounterclockwise();
        BlockPos blockPos3 = blockPos.offset(direction2);
        BlockState blockState = blockView.getBlockState(blockPos3);
        BlockPos blockPos4 = blockPos2.offset(direction2);
        BlockState blockState2 = blockView.getBlockState(blockPos4);
        Direction direction3 = direction.rotateYClockwise();
        BlockPos blockPos5 = blockPos.offset(direction3);
        BlockState blockState3 = blockView.getBlockState(blockPos5);
        BlockPos blockPos6 = blockPos2.offset(direction3);
        BlockState blockState4 = blockView.getBlockState(blockPos6);
        int i = (blockState.isFullCube(blockView, blockPos3) ? -1 : 0) + (blockState2.isFullCube(blockView, blockPos4) ? -1 : 0) + (blockState3.isFullCube(blockView, blockPos5) ? 1 : 0) + (blockState4.isFullCube(blockView, blockPos6) ? 1 : 0);
        if (i != 0) {
            return i > 0 ? DoorHinge.RIGHT : DoorHinge.LEFT;
        }
        int j = direction.getOffsetX();
        int k = direction.getOffsetZ();
        Vec3d vec3d = ctx.getHitPos();
        double d = vec3d.x - (double)blockPos.getX();
        double e = vec3d.z - (double)blockPos.getZ();
        return (j >= 0 || !(e < 0.5)) && (j <= 0 || !(e > 0.5)) && (k >= 0 || !(d > 0.5)) && (k <= 0 || !(d < 0.5)) ? DoorHinge.LEFT : DoorHinge.RIGHT;
    }

    public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack itemStack) {
        if (!world.isClient()){
            placeDoor(world, pos, state);
        }
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        breakDoor(world, pos, state, !player.isCreative());
        return super.onBreak(world, pos, state, player);
    }

    @Override
    protected void onExploded(BlockState state, ServerWorld world, BlockPos pos, Explosion explosion, BiConsumer<ItemStack, BlockPos> stackMerger) {
        //Wind charges only trigger blocks
        if (explosion.getDestructionType() == Explosion.DestructionType.TRIGGER_BLOCK) return;
        //breakDoor drops the item, super would drop it again
        breakDoor(world, pos, state, true);
        onDestroyedByExplosion(world, pos, explosion);
    }

    //Check space for door opening/closing
    private boolean canToggle(BlockPos origin, BlockState state, World world) {
        //The hinge column stays where it is
        for (int j = 1; j < doorWidth; j++){
            BlockPos column = columnPos(origin, state, !isOpen(state), j);
            for (int k = 0; k < doorHeight; k++) {
                if(!world.getBlockState(column.up(k)).isReplaceable()){
                    return false;
                }
            }
        }
        return true;
    }

    //Door opening
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        BlockPos origin = getOrigin(pos, state);

        if(canToggle(origin, state, world)){
            boolean opening = !isOpen(state);
            moveDoor(world, origin, state);
            this.playOpenCloseSound(player, world, pos, opening);
            world.emitGameEvent(player, opening ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
        } else {
            player.sendMessage(Text.translatable("alert.%s.large_door.blocked".formatted(MiddleEarth.MOD_ID)), true);
        }

        return ActionResult.SUCCESS;
    }

    private void playOpenCloseSound(@Nullable Entity entity, World world, BlockPos pos, boolean open) {
        world.playSound(entity, pos, open ? SoundEvents.BLOCK_WOODEN_DOOR_OPEN : SoundEvents.BLOCK_WOODEN_DOOR_CLOSE, SoundCategory.BLOCKS, 1.5F, world.getRandom().nextFloat() * 0.1F + 0.4F);
    }

    public boolean isOpen(BlockState state) {
        return (Boolean)state.get(OPEN);
    }

    protected BlockState rotate(BlockState state, BlockRotation rotation) {
        return (BlockState)state.with(HORIZONTAL_FACING, rotation.rotate((Direction)state.get(HORIZONTAL_FACING)));
    }

    protected BlockState mirror(BlockState state, BlockMirror mirror) {
        return mirror == BlockMirror.NONE ? state : (BlockState)state.rotate(mirror.getRotation((Direction)state.get(HORIZONTAL_FACING))).cycle(HINGE);
    }

    public int getDoorHeight() {
        return doorHeight;
    }

    public int getDoorWidth() {
        return doorWidth;
    }

    public IntProperty getPart() {
        return PART;
    }

    protected boolean canPathfindThrough(BlockState state, NavigationType type) {
        return switch (type) {
            case LAND, AIR -> (Boolean) state.get(OPEN);
            case WATER -> false;
            default -> throw new MatchException((String) null, (Throwable) null);
        };
    }

    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        Direction direction = (Direction) state.get(HORIZONTAL_FACING);
        VoxelShape var10000 = null;
        if (state.get(HINGE) == DoorHinge.LEFT) {
            if (!state.get(OPEN)) {
                return switch (direction) {
                    case WEST -> EAST_SHAPE;
                    case EAST -> WEST_SHAPE;
                    case SOUTH -> NORTH_SHAPE;
                    default -> SOUTH_SHAPE;
                };
            } else {
                return switch (direction) {
                    case WEST -> SOUTH_SHAPE;
                    case EAST -> NORTH_SHAPE;
                    case SOUTH -> EAST_SHAPE;
                    default -> WEST_SHAPE;
                };
            }
        } else {
            if (!state.get(OPEN)) {
                return switch (direction) {
                    case WEST -> EAST_SHAPE;
                    case EAST -> WEST_SHAPE;
                    case SOUTH -> NORTH_SHAPE;
                    default -> SOUTH_SHAPE;
                };
            } else {
                return switch (direction) {
                    case WEST -> NORTH_SHAPE;
                    case EAST -> SOUTH_SHAPE;
                    case SOUTH -> WEST_SHAPE;
                    default -> EAST_SHAPE;
                };
            }
        }
    }
}
