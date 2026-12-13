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
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.minecraft.world.explosion.Explosion;
import net.sevenstars.middleearth.MiddleEarth;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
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
    public BlockPos getOrigin(BlockPos pos, BlockState state){
        BlockPos blockPos;
        int part = state.get(getPart());

        int column = part / doorHeight;
        int line = part % doorHeight;

        if (state.get(OPEN)) {
            blockPos = pos.offset(state.get(HORIZONTAL_FACING).rotateYClockwise().rotateYClockwise(), column);
            for (int i = 0; i < line; i++) {
                blockPos = blockPos.down();
            }
        } else {
            if(state.get(HINGE) == DoorHinge.LEFT) {
                blockPos = pos.offset(state.get(HORIZONTAL_FACING).rotateYCounterclockwise(), column);
            }else{
                blockPos = pos.offset(state.get(HORIZONTAL_FACING).rotateYClockwise(), column);
            }
            for (int i = 0; i < line; i++) {
                blockPos = blockPos.down();
            }
        }

       return blockPos;
    }

    @Nullable
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockState placed = this.getDefaultState().with(HORIZONTAL_FACING, ctx.getHorizontalPlayerFacing()).with(OPEN, false).with(getPart(), 0).with(HINGE, this.getHinge(ctx));
        //Check space for placement
        for(BlockPos cell : leafCells(ctx.getBlockPos(), placed, false)) {
            if(!ctx.getWorld().getBlockState(cell).canReplace(ctx)) {
                return null;
            }
        }
        return placed;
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
        int j = direction.getOffsetX();
        int k = direction.getOffsetZ();
        Vec3d vec3d = ctx.getHitPos();
        double d = vec3d.x - (double)blockPos.getX();
        double e = vec3d.z - (double)blockPos.getZ();
        return (j >= 0 || !(e < 0.5)) && (j <= 0 || !(e > 0.5)) && (k >= 0 || !(d > 0.5)) && (k <= 0 || !(d < 0.5)) ? DoorHinge.LEFT : DoorHinge.RIGHT;
    }

    public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack itemStack) {
        if (!world.isClient()){
            //Places all additional blocks after placement is checked
            List<BlockPos> cells = leafCells(pos, state, false);
            for (int part = 0; part < cells.size(); part++) {
                world.setBlockState(cells.get(part), state.with(getPart(), part), 3);
            }
        }
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        //Breaks all blocks based on origin
        List<BlockPos> cells = leafCells(getOrigin(pos, state), state, state.get(OPEN));
        for (int part = 0; part < cells.size(); part++) {
            world.breakBlock(cells.get(part), part == 0 && !player.isCreative());
        }

        return super.onBreak(world, pos, state, player);
    }

    @Override
    protected void onExploded(BlockState state, ServerWorld world, BlockPos pos, Explosion explosion, BiConsumer<ItemStack, BlockPos> stackMerger) {
        //Breaks all blocks based on origin
        List<BlockPos> cells = leafCells(getOrigin(pos, state), state, state.get(OPEN));
        for (int part = 0; part < cells.size(); part++) {
            world.breakBlock(cells.get(part), part == 0);
        }

        super.onExploded(state, world, pos, explosion, stackMerger);
    }

    //The cells the leaves fill from the origin, a column at a time and bottom to top, so a cell's index is its part. Open leaves swing out along the facing, shut ones lie along the hinge side
    private List<BlockPos> leafCells(BlockPos origin, BlockState state, boolean open) {
        Direction facing = state.get(HORIZONTAL_FACING);
        Direction along = open ? facing : state.get(HINGE) == DoorHinge.LEFT ? facing.rotateYClockwise() : facing.rotateYCounterclockwise();
        List<BlockPos> cells = new ArrayList<>();
        for (int column = 0; column < doorWidth; column++) {
            for (int row = 0; row < doorHeight; row++) {
                cells.add(origin.offset(along, column).up(row));
            }
        }
        return cells;
    }

    //Check space for door opening/closing: the first column is the door's own, so only the cells the leaves swing into count
    private boolean canToggle(BlockPos origin, BlockState state, World world) {
        for (BlockPos cell : leafCells(origin, state, !state.get(OPEN)).subList(doorHeight, doorWidth * doorHeight)) {
            if(!world.getBlockState(cell).isReplaceable()){
                return false;
            }
        }
        return true;
    }

    //Door opening
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if(!setOpen(player, world, state, pos, !state.get(OPEN))) {
            player.sendMessage(Text.translatable("alert.%s.large_door.blocked".formatted(MiddleEarth.MOD_ID)), true);
        }

        return ActionResult.SUCCESS;
    }

    // False when it is already so, or when there is no room for the leaves to swing
    public boolean setOpen(@Nullable Entity entity, World world, BlockState state, BlockPos pos, boolean open) {
        BlockPos origin = getOrigin(pos, state);

        if(state.get(OPEN) != open && canToggle(origin,state,world)){
            //Remove blocks
            for (BlockPos cell : leafCells(origin, state, !open)) {
                world.setBlockState(cell, Blocks.AIR.getDefaultState(), 3);
            }

            //Place Blocks
            List<BlockPos> cells = leafCells(origin, state, open);
            for (int part = 0; part < cells.size(); part++) {
                world.setBlockState(cells.get(part), state.with(OPEN, open).with(getPart(), part), 3);
            }
            this.playOpenCloseSound(entity, world, pos, (Boolean)state.get(OPEN));
            world.emitGameEvent(entity, this.isOpen(state) ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
            return true;
        }

        return false;
    }

    // The cells the leaves fill when shut
    public Box getShutBox(BlockPos origin, BlockState state) {
        List<BlockPos> cells = leafCells(origin, state, false);
        return new Box(cells.getFirst()).union(new Box(cells.getLast()));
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
        return mirror == BlockMirror.NONE ? state : (BlockState)state.rotate(mirror.getRotation((Direction)state.get(HORIZONTAL_FACING)));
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
